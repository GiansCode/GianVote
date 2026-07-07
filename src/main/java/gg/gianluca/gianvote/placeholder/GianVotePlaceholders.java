package gg.gianluca.gianvote.placeholder;

import gg.gianluca.gianvote.GianVotePlugin;
import gg.gianluca.gianvote.leaderboard.LeaderboardEntry;
import gg.gianluca.gianvote.leaderboard.LeaderboardType;
import gg.gianluca.gianvote.party.VoteParty;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * PlaceholderAPI expansion exposing GianVote data.
 *
 * <ul>
 *   <li>{@code %gianvote_votes%} - the player's vote count
 *   <li>{@code %gianvote_voteparty_<id>_current%} - a party's progress
 *   <li>{@code %gianvote_voteparty_<id>_needed%} - a party's threshold
 *   <li>{@code %gianvote_voteparty_<id>_remaining%} - votes remaining for a party
 *   <li>{@code %gianvote_voteparty_<id>_running%} - whether a party is running
 *   <li>{@code %gianvote_voteparty_<id>_name%} - a party's display name
 *   <li>{@code %gianvote_voteparty_current%} (etc.) - the first defined party (legacy)
 *   <li>{@code %gianvote_top_<type>_<position>_name%} - leaderboard entry name
 *   <li>{@code %gianvote_top_<type>_<position>_value%} - leaderboard entry value
 *   <li>{@code %gianvote_rank_<type>%} - the player's cached leaderboard rank (or {@code -})
 *   <li>{@code %gianvote_stat_<type>%} - the player's cached leaderboard value
 * </ul>
 *
 * <p>{@code <type>} is one of {@code votes}, {@code bosses} or {@code damage}. Leaderboard
 * placeholders are served from a periodically refreshed cache so they are safe to poll frequently.
 */
public final class GianVotePlaceholders extends PlaceholderExpansion {

  private final GianVotePlugin plugin;

  public GianVotePlaceholders(GianVotePlugin plugin) {
    this.plugin = plugin;
  }

  @Override
  public @NotNull String getIdentifier() {
    return "gianvote";
  }

  @Override
  public @NotNull String getAuthor() {
    return "Gianluca";
  }

  @Override
  public @NotNull String getVersion() {
    return plugin.getPluginMeta().getVersion();
  }

  @Override
  public boolean persist() {
    return true;
  }

  @Override
  public @Nullable String onRequest(OfflinePlayer player, @NotNull String params) {
    String lower = params.toLowerCase();
    if (lower.startsWith("top_")) {
      return leaderboardEntry(lower);
    }
    if (lower.startsWith("rank_")) {
      return playerRank(player, LeaderboardType.fromToken(lower.substring("rank_".length())));
    }
    if (lower.startsWith("stat_")) {
      return playerStat(player, LeaderboardType.fromToken(lower.substring("stat_".length())));
    }
    if (lower.startsWith("voteparty_")) {
      return voteParty(lower.substring("voteparty_".length()));
    }
    if (lower.equals("votes")) {
      return player == null
          ? "0"
          : String.valueOf(plugin.voteManager().getCached(player.getUniqueId()));
    }
    return null;
  }

  @Nullable
  private String voteParty(String rest) {
    // Format: <id>_<field>, or a bare <field> for the first (legacy) party.
    int split = rest.lastIndexOf('_');
    if (split < 0) {
      return partyField(plugin.partyManager().first(), rest);
    }
    VoteParty party = plugin.partyManager().party(rest.substring(0, split));
    if (party != null) {
      return partyField(party, rest.substring(split + 1));
    }
    // Fall back to the legacy first party when the id is unknown (e.g. bare "current").
    return partyField(plugin.partyManager().first(), rest);
  }

  @Nullable
  private String partyField(@Nullable VoteParty party, String field) {
    if (party == null) {
      return null;
    }
    return switch (field) {
      case "current" -> String.valueOf(party.getProgress());
      case "needed" -> String.valueOf(party.getNeeded());
      case "remaining" -> String.valueOf(party.getRemaining());
      case "running" -> String.valueOf(party.isRunning());
      case "name" -> party.displayName();
      default -> null;
    };
  }

  @Nullable
  private String leaderboardEntry(String lower) {
    // Format: top_<type>_<position>_<name|value>
    String[] parts = lower.split("_");
    if (parts.length < 3) {
      return null;
    }
    LeaderboardType type = LeaderboardType.fromToken(parts[1]);
    if (type == null) {
      return null;
    }
    int position;
    try {
      position = Integer.parseInt(parts[2]);
    } catch (NumberFormatException ex) {
      return null;
    }
    boolean wantValue = parts.length >= 4 && parts[3].equals("value");
    LeaderboardEntry entry = plugin.leaderboardService().entry(type, position);
    if (entry == null) {
      return wantValue ? type.format(0) : "---";
    }
    return wantValue ? entry.value() : entry.name();
  }

  @Nullable
  private String playerRank(@Nullable OfflinePlayer player, @Nullable LeaderboardType type) {
    if (player == null || type == null) {
      return null;
    }
    for (LeaderboardEntry entry : plugin.leaderboardService().top(type)) {
      if (entry.uuid().equals(player.getUniqueId())) {
        return String.valueOf(entry.position());
      }
    }
    return "-";
  }

  @Nullable
  private String playerStat(@Nullable OfflinePlayer player, @Nullable LeaderboardType type) {
    if (player == null || type == null) {
      return null;
    }
    for (LeaderboardEntry entry : plugin.leaderboardService().top(type)) {
      if (entry.uuid().equals(player.getUniqueId())) {
        return entry.value();
      }
    }
    if (type == LeaderboardType.VOTES) {
      return String.valueOf(plugin.voteManager().getCached(player.getUniqueId()));
    }
    return type.format(0);
  }
}
