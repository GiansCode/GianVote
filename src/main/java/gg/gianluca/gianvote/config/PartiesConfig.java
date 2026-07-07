package gg.gianluca.gianvote.config;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.jetbrains.annotations.Nullable;

/**
 * Immutable, strongly typed view over {@code parties.yml}: an ordered collection of named vote
 * parties, each with its own vote threshold ("interval"), boss, boss bar and rewards.
 */
public final class PartiesConfig {

  private final Map<String, PartySettings> parties;

  private PartiesConfig(Map<String, PartySettings> parties) {
    this.parties = Collections.unmodifiableMap(parties);
  }

  /** Loads every party defined under the top-level {@code parties:} section. */
  public static PartiesConfig load(FileConfiguration config) {
    Map<String, PartySettings> parties = new LinkedHashMap<>();
    ConfigurationSection root = config.getConfigurationSection("parties");
    if (root != null) {
      for (String id : root.getKeys(false)) {
        ConfigurationSection section = root.getConfigurationSection(id);
        if (section != null) {
          parties.put(id, loadParty(id, section));
        }
      }
    }
    return new PartiesConfig(parties);
  }

  private static PartySettings loadParty(String id, ConfigurationSection section) {
    BossSettings boss = loadBoss(section.getConfigurationSection("vote-boss"));
    return new PartySettings(
        id,
        section.getBoolean("enabled", true),
        section.getString("display-name", id),
        Math.max(1, section.getInt("votes-needed", 100)),
        Math.max(0, section.getInt("countdown-seconds", 10)),
        boss);
  }

  private static BossSettings loadBoss(@Nullable ConfigurationSection section) {
    if (section == null) {
      return new BossSettings(
          List.of(),
          "RAVAGER",
          "null",
          100.0,
          new BossBarSettings(false, "", "RED", "PROGRESS"),
          new PartyRewards(List.of(), Map.of(), Map.of()));
    }

    BossBarSettings bossBar =
        new BossBarSettings(
            section.getBoolean("boss-bar.enabled", true),
            section.getString(
                "boss-bar.title",
                "<red><bold>Vote Boss</bold></red> <dark_gray>| <red>%current_health%</red>"),
            section.getString("boss-bar.color", "RED"),
            section.getString("boss-bar.overlay", "PROGRESS"));

    List<String> killer = section.getStringList("rewards.killer");
    Map<Integer, List<String>> mostDamage = new LinkedHashMap<>();
    ConfigurationSection damageSection = section.getConfigurationSection("rewards.most-damage");
    if (damageSection != null) {
      for (String key : damageSection.getKeys(false)) {
        try {
          mostDamage.put(Integer.parseInt(key), damageSection.getStringList(key));
        } catch (NumberFormatException ignored) {
          // Skip non-numeric ranking keys.
        }
      }
    }

    Map<String, ChanceRewardGroup> everyoneElse = new LinkedHashMap<>();
    ConfigurationSection everyoneSection = section.getConfigurationSection("rewards.everyone-else");
    if (everyoneSection != null) {
      for (String key : everyoneSection.getKeys(false)) {
        everyoneElse.put(
            key,
            new ChanceRewardGroup(
                everyoneSection.getDouble(key + ".chance", 100.0),
                everyoneSection.getStringList(key + ".rewards")));
      }
    }

    return new BossSettings(
        section.getStringList("name"),
        section.getString("mob.vanilla", "RAVAGER"),
        section.getString("mob.mythic-mobs", "null"),
        section.getDouble("mob.health", 100.0),
        bossBar,
        new PartyRewards(
            killer,
            Collections.unmodifiableMap(mostDamage),
            Collections.unmodifiableMap(everyoneElse)));
  }

  /** Every configured party, keyed by id, in the order they appear in the file. */
  public Map<String, PartySettings> parties() {
    return parties;
  }

  /** Looks up a party by id, or {@code null} when it does not exist. */
  @Nullable
  public PartySettings get(String id) {
    return parties.get(id);
  }

  /** The first defined party (used for legacy, id-less placeholders/API), or {@code null}. */
  @Nullable
  public PartySettings first() {
    return parties.isEmpty() ? null : parties.values().iterator().next();
  }
}
