package gg.gianluca.gianvote.storage;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.jetbrains.annotations.Nullable;

/**
 * Flat-file vote storage backed by a single {@code votes.yml}. The file is read once into memory on
 * {@link #init()} and only written when {@link #saveVotes} / {@link #setMeta} are called, so vote
 * lookups never touch disk.
 */
public final class FlatFileStorage implements VoteStorage {

  private final File file;
  private final Object lock = new Object();
  private YamlConfiguration yaml;

  public FlatFileStorage(File dataFolder) {
    this.file = new File(dataFolder, "votes.yml");
  }

  @Override
  public void init() throws IOException {
    synchronized (lock) {
      if (!file.exists()) {
        File parent = file.getParentFile();
        if (parent != null) {
          parent.mkdirs();
        }
        file.createNewFile();
      }
      yaml = YamlConfiguration.loadConfiguration(file);
    }
  }

  @Override
  public int loadVotes(UUID uuid) {
    synchronized (lock) {
      return yaml.getInt("votes." + uuid, 0);
    }
  }

  @Override
  public void saveVotes(Map<UUID, Integer> entries) {
    if (entries.isEmpty()) {
      return;
    }
    synchronized (lock) {
      for (Map.Entry<UUID, Integer> entry : entries.entrySet()) {
        yaml.set("votes." + entry.getKey(), entry.getValue());
      }
      save();
    }
  }

  @Override
  public double getStat(UUID uuid, String stat) {
    synchronized (lock) {
      return readStat(uuid, stat);
    }
  }

  @Override
  public void addStat(UUID uuid, String stat, double amount) {
    synchronized (lock) {
      yaml.set(statPath(stat) + "." + uuid, readStat(uuid, stat) + amount);
      save();
    }
  }

  @Override
  public void addStats(String stat, Map<UUID, Double> amounts) {
    if (amounts.isEmpty()) {
      return;
    }
    synchronized (lock) {
      for (Map.Entry<UUID, Double> entry : amounts.entrySet()) {
        yaml.set(
            statPath(stat) + "." + entry.getKey(),
            readStat(entry.getKey(), stat) + entry.getValue());
      }
      save();
    }
  }

  @Override
  public List<StatEntry> topStats(String stat, int limit) {
    synchronized (lock) {
      List<StatEntry> entries = new ArrayList<>();
      ConfigurationSection section = yaml.getConfigurationSection(statPath(stat));
      if (section != null) {
        for (String key : section.getKeys(false)) {
          try {
            entries.add(new StatEntry(UUID.fromString(key), section.getDouble(key)));
          } catch (IllegalArgumentException ignored) {
            // Skip malformed UUID keys.
          }
        }
      }
      entries.sort(Comparator.comparingDouble(StatEntry::value).reversed());
      return entries.size() > limit ? new ArrayList<>(entries.subList(0, limit)) : entries;
    }
  }

  @Override
  public int rank(UUID uuid, String stat) {
    synchronized (lock) {
      double value = readStat(uuid, stat);
      int higher = 0;
      ConfigurationSection section = yaml.getConfigurationSection(statPath(stat));
      if (section != null) {
        for (String key : section.getKeys(false)) {
          if (section.getDouble(key) > value) {
            higher++;
          }
        }
      }
      return higher + 1;
    }
  }

  private double readStat(UUID uuid, String stat) {
    return yaml.getDouble(statPath(stat) + "." + uuid, 0.0);
  }

  private static String statPath(String stat) {
    return stat.equals("votes") ? "votes" : "stats." + stat;
  }

  @Override
  @Nullable
  public String getMeta(String key) {
    synchronized (lock) {
      return yaml.getString("meta." + key);
    }
  }

  @Override
  public void setMeta(String key, String value) {
    synchronized (lock) {
      yaml.set("meta." + key, value);
      save();
    }
  }

  @Override
  public void close() {
    synchronized (lock) {
      save();
    }
  }

  private void save() {
    try {
      yaml.save(file);
    } catch (IOException ex) {
      throw new RuntimeException("Failed to save votes.yml", ex);
    }
  }
}
