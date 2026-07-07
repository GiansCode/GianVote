package gg.gianluca.gianvote.leaderboard;

import org.jetbrains.annotations.Nullable;

/**
 * The leaderboards GianVote tracks. Each type maps a short command/placeholder token to the storage
 * stat key it is backed by.
 */
public enum LeaderboardType {
  VOTES("votes", "votes", "Most Votes", false),
  BOSSES("bosses", "bosses_killed", "Most Bosses Killed", false),
  DAMAGE("damage", "damage_done", "Most Damage Done", true);

  private final String token;
  private final String statKey;
  private final String displayName;
  private final boolean decimal;

  LeaderboardType(String token, String statKey, String displayName, boolean decimal) {
    this.token = token;
    this.statKey = statKey;
    this.displayName = displayName;
    this.decimal = decimal;
  }

  /** The short token used in commands and placeholders (e.g. {@code votes}, {@code bosses}). */
  public String token() {
    return token;
  }

  /** The underlying storage stat key. */
  public String statKey() {
    return statKey;
  }

  /** A human-friendly display name for the leaderboard. */
  public String displayName() {
    return displayName;
  }

  /** Formats a raw stat value for display (integer for counts, one decimal for damage). */
  public String format(double value) {
    return decimal ? String.format("%.1f", value) : String.valueOf((long) value);
  }

  /** Resolves a type from its token, or {@code null} when unknown. */
  @Nullable
  public static LeaderboardType fromToken(String token) {
    for (LeaderboardType type : values()) {
      if (type.token.equalsIgnoreCase(token)) {
        return type;
      }
    }
    return null;
  }
}
