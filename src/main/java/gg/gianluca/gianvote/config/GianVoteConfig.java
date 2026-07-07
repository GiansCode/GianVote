package gg.gianluca.gianvote.config;

import gg.gianluca.gianvote.config.StorageSettings.SqlSettings;
import gg.gianluca.gianvote.storage.StorageType;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;

/** Immutable, strongly typed view over {@code config.yml}. */
public final class GianVoteConfig {

  private final StorageSettings storage;
  private final boolean stackRewards;
  private final List<RewardTier> voteRewardTiers;
  private final BonusSettings bonusSettings;
  private final LeaderboardSettings leaderboardSettings;
  private final VoteCommandSettings voteCommandSettings;

  private GianVoteConfig(
      StorageSettings storage,
      boolean stackRewards,
      List<RewardTier> voteRewardTiers,
      BonusSettings bonusSettings,
      LeaderboardSettings leaderboardSettings,
      VoteCommandSettings voteCommandSettings) {
    this.storage = storage;
    this.stackRewards = stackRewards;
    this.voteRewardTiers = voteRewardTiers;
    this.bonusSettings = bonusSettings;
    this.leaderboardSettings = leaderboardSettings;
    this.voteCommandSettings = voteCommandSettings;
  }

  /** Loads a configuration snapshot from the given file configuration. */
  public static GianVoteConfig load(FileConfiguration config) {
    return new GianVoteConfig(
        loadStorage(config),
        config.getBoolean("vote-rewards.stack-rewards", false),
        loadTiers(config),
        loadBonus(config),
        loadLeaderboard(config),
        loadVoteCommand(config));
  }

  private static VoteCommandSettings loadVoteCommand(FileConfiguration config) {
    return new VoteCommandSettings(
        config.getBoolean("vote-command.register", false),
        config.getBoolean("vote-command.needs-permission", false),
        config.getStringList("vote-command.actions"));
  }

  private static LeaderboardSettings loadLeaderboard(FileConfiguration config) {
    return new LeaderboardSettings(
        Math.max(1, config.getInt("leaderboard.size", 10)),
        Math.max(1, config.getLong("leaderboard.refresh-seconds", 120)));
  }

  private static StorageSettings loadStorage(FileConfiguration config) {
    SqlSettings sql =
        new SqlSettings(
            config.getString("storage.sql.host", "localhost"),
            config.getInt("storage.sql.port", 3306),
            config.getString("storage.sql.database", "gianvote"),
            config.getString("storage.sql.username", "root"),
            config.getString("storage.sql.password", ""),
            config.getBoolean("storage.sql.use-ssl", false),
            Math.max(1, config.getInt("storage.sql.pool-size", 8)),
            config.getString("storage.sql.table-prefix", "gianvote_"));
    return new StorageSettings(
        StorageType.fromString(config.getString("storage.type", "FLATFILE")),
        Math.max(5, config.getLong("storage.save-interval-seconds", 300)),
        sql);
  }

  private static List<RewardTier> loadTiers(FileConfiguration config) {
    List<RewardTier> tiers = new ArrayList<>();
    ConfigurationSection section = config.getConfigurationSection("vote-rewards.tiers");
    if (section != null) {
      for (String key : section.getKeys(false)) {
        tiers.add(
            new RewardTier(
                key,
                section.getInt(key + ".weight", 0),
                section.getString(key + ".permission", ""),
                section.getStringList(key + ".rewards")));
      }
    }
    tiers.sort(Comparator.comparingInt(RewardTier::weight).reversed());
    return Collections.unmodifiableList(tiers);
  }

  private static BonusSettings loadBonus(FileConfiguration config) {
    Map<String, List<String>> rewards = new LinkedHashMap<>();
    ConfigurationSection section = config.getConfigurationSection("bonus-rewards.rewards");
    if (section != null) {
      for (String key : section.getKeys(false)) {
        rewards.put(key, section.getStringList(key));
      }
    }
    return new BonusSettings(
        config.getBoolean("bonus-rewards.enabled", false),
        Math.max(0, config.getInt("bonus-rewards.min-amount", 1)),
        Math.max(0, config.getInt("bonus-rewards.max-amount", 1)),
        Collections.unmodifiableMap(rewards));
  }

  public StorageSettings storage() {
    return storage;
  }

  public boolean stackRewards() {
    return stackRewards;
  }

  public List<RewardTier> voteRewardTiers() {
    return voteRewardTiers;
  }

  public BonusSettings bonusSettings() {
    return bonusSettings;
  }

  public LeaderboardSettings leaderboardSettings() {
    return leaderboardSettings;
  }

  public VoteCommandSettings voteCommandSettings() {
    return voteCommandSettings;
  }
}
