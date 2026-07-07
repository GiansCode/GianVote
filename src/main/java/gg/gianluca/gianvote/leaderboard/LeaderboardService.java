package gg.gianluca.gianvote.leaderboard;

import gg.gianluca.gianvote.GianVotePlugin;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.scheduler.BukkitTask;
import org.jetbrains.annotations.Nullable;

/**
 * Maintains cached leaderboard snapshots so commands and (frequently polled) PlaceholderAPI
 * placeholders never touch storage on the calling thread. Snapshots are rebuilt asynchronously on a
 * fixed interval.
 */
public final class LeaderboardService {

  private final GianVotePlugin plugin;
  private final int size;
  private final long refreshTicks;

  private final Map<LeaderboardType, List<LeaderboardEntry>> cache = new ConcurrentHashMap<>();
  private BukkitTask task;

  public LeaderboardService(GianVotePlugin plugin, int size, long refreshSeconds) {
    this.plugin = plugin;
    this.size = Math.max(1, size);
    this.refreshTicks = Math.max(1, refreshSeconds) * 20L;
  }

  /** Starts the periodic refresh and performs an initial load. */
  public void start() {
    task =
        Bukkit.getScheduler()
            .runTaskTimerAsynchronously(plugin, this::refresh, 20L, refreshTicks);
  }

  /** Cancels the periodic refresh. */
  public void stop() {
    if (task != null) {
      task.cancel();
      task = null;
    }
  }

  /** The number of entries retained per leaderboard. */
  public int size() {
    return size;
  }

  /** Rebuilds every leaderboard snapshot from storage. */
  public void refresh() {
    for (LeaderboardType type : LeaderboardType.values()) {
      plugin
          .voteManager()
          .topStats(type.statKey(), size)
          .thenAccept(
              entries -> {
                List<LeaderboardEntry> built = new ArrayList<>(entries.size());
                int position = 1;
                for (var entry : entries) {
                  built.add(
                      new LeaderboardEntry(
                          position++,
                          entry.uuid(),
                          resolveName(entry.uuid()),
                          type.format(entry.value())));
                }
                cache.put(type, List.copyOf(built));
              });
    }
  }

  /** Returns the cached leaderboard for a type (never {@code null}). */
  public List<LeaderboardEntry> top(LeaderboardType type) {
    return cache.getOrDefault(type, List.of());
  }

  /** Returns the cached entry at a one-based position, or {@code null} when absent. */
  @Nullable
  public LeaderboardEntry entry(LeaderboardType type, int position) {
    List<LeaderboardEntry> entries = top(type);
    return position >= 1 && position <= entries.size() ? entries.get(position - 1) : null;
  }

  private static String resolveName(UUID uuid) {
    OfflinePlayer player = Bukkit.getOfflinePlayer(uuid);
    return player.getName() == null ? "???" : player.getName();
  }
}
