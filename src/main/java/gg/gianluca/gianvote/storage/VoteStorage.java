package gg.gianluca.gianvote.storage;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.jetbrains.annotations.Nullable;

/**
 * Persistence backend for vote counts and small pieces of plugin metadata (such as the vote party
 * progress and boss spawn location).
 *
 * <p>All methods are blocking and are always invoked from asynchronous threads by {@link
 * VoteManager}; implementations therefore do not need to schedule work themselves but must be
 * thread-safe.
 */
public interface VoteStorage {

  /** Opens connections/files and creates any required structures. */
  void init() throws Exception;

  /** Loads the vote count for a player, returning {@code 0} when none is stored. */
  int loadVotes(UUID uuid);

  /** Persists a batch of dirty vote counts in a single operation. */
  void saveVotes(Map<UUID, Integer> entries);

  /**
   * Reads a numeric stat for a player. The stat key {@code "votes"} maps to the vote count; any
   * other key is a secondary stat (e.g. {@code "bosses_killed"}, {@code "damage_done"}).
   */
  double getStat(UUID uuid, String stat);

  /** Increments a secondary stat for a player by the given amount. */
  void addStat(UUID uuid, String stat, double amount);

  /** Increments a secondary stat for many players in one operation. */
  void addStats(String stat, Map<UUID, Double> amounts);

  /** Returns the top players for a stat, highest value first. */
  List<StatEntry> topStats(String stat, int limit);

  /** Returns a player's one-based rank for a stat (players with a strictly greater value plus one). */
  int rank(UUID uuid, String stat);

  /** Reads a metadata value, or {@code null} when absent. */
  @Nullable
  String getMeta(String key);

  /** Writes a metadata value. */
  void setMeta(String key, String value);

  /** Flushes and closes the backend. */
  void close();
}
