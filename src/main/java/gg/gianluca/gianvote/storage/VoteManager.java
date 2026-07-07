package gg.gianluca.gianvote.storage;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * In-memory vote cache backed by a {@link VoteStorage}.
 *
 * <p>All storage access runs on a single dedicated IO thread, which both serialises reads/writes
 * (removing the need for locking) and keeps disk/database work off the main server thread. Vote
 * counts for online players live in the cache, dirty entries are flushed on a fixed schedule and on
 * quit, and lookups never hit storage twice for a cached player.
 */
public final class VoteManager {

  private final Logger logger;
  private final VoteStorage storage;
  private final long saveIntervalSeconds;

  private final Map<UUID, Integer> cache = new ConcurrentHashMap<>();
  private final Set<UUID> dirty = ConcurrentHashMap.newKeySet();
  private final ScheduledExecutorService io =
      Executors.newSingleThreadScheduledExecutor(
          runnable -> {
            Thread thread = new Thread(runnable, "GianVote-IO");
            thread.setDaemon(true);
            return thread;
          });

  public VoteManager(Logger logger, VoteStorage storage, long saveIntervalSeconds) {
    this.logger = logger;
    this.storage = storage;
    this.saveIntervalSeconds = saveIntervalSeconds;
  }

  /** Starts the periodic flush task. */
  public void start() {
    io.scheduleAtFixedRate(
        this::flush, saveIntervalSeconds, saveIntervalSeconds, TimeUnit.SECONDS);
  }

  /** Loads a player's votes into the cache (called on join). */
  public CompletableFuture<Integer> load(UUID uuid) {
    return CompletableFuture.supplyAsync(
        () -> cache.computeIfAbsent(uuid, storage::loadVotes), io);
  }

  /** Returns the cached vote count, or {@code 0} if not currently cached. */
  public int getCached(UUID uuid) {
    return cache.getOrDefault(uuid, 0);
  }

  /** Looks up a player's votes, loading from storage if not cached. */
  public CompletableFuture<Integer> lookup(UUID uuid) {
    Integer cached = cache.get(uuid);
    if (cached != null) {
      return CompletableFuture.completedFuture(cached);
    }
    return CompletableFuture.supplyAsync(() -> storage.loadVotes(uuid), io);
  }

  /** Adds votes to a player, loading their current total first if required. */
  public CompletableFuture<Integer> addVotes(UUID uuid, int amount) {
    return CompletableFuture.supplyAsync(
        () -> {
          int current = cache.computeIfAbsent(uuid, storage::loadVotes);
          int updated = current + amount;
          cache.put(uuid, updated);
          dirty.add(uuid);
          return updated;
        },
        io);
  }

  /** Overwrites a player's vote total. */
  public CompletableFuture<Integer> setVotes(UUID uuid, int amount) {
    return CompletableFuture.supplyAsync(
        () -> {
          cache.put(uuid, amount);
          dirty.add(uuid);
          return amount;
        },
        io);
  }

  /** Flushes and evicts a player from the cache (called on quit). */
  public void unload(UUID uuid) {
    io.execute(
        () -> {
          if (dirty.remove(uuid)) {
            Integer value = cache.get(uuid);
            if (value != null) {
              storage.saveVotes(Map.of(uuid, value));
            }
          }
          cache.remove(uuid);
        });
  }

  /** Reads a secondary stat asynchronously. */
  public CompletableFuture<Double> getStat(UUID uuid, String stat) {
    return CompletableFuture.supplyAsync(() -> storage.getStat(uuid, stat), io);
  }

  /** Increments a secondary stat asynchronously. */
  public void addStat(UUID uuid, String stat, double amount) {
    io.execute(() -> storage.addStat(uuid, stat, amount));
  }

  /** Increments a secondary stat for many players asynchronously. */
  public void addStats(String stat, Map<UUID, Double> amounts) {
    io.execute(() -> storage.addStats(stat, amounts));
  }

  /** Loads a leaderboard asynchronously. */
  public CompletableFuture<List<StatEntry>> topStats(String stat, int limit) {
    return CompletableFuture.supplyAsync(
        () -> {
          if (stat.equals("votes")) {
            flush();
          }
          return storage.topStats(stat, limit);
        },
        io);
  }

  /** Loads a player's rank for a stat asynchronously. */
  public CompletableFuture<Integer> rank(UUID uuid, String stat) {
    return CompletableFuture.supplyAsync(
        () -> {
          if (stat.equals("votes")) {
            flush();
          }
          return storage.rank(uuid, stat);
        },
        io);
  }

  /** Reads a metadata value asynchronously. */
  public CompletableFuture<String> getMeta(String key) {
    return CompletableFuture.supplyAsync(() -> storage.getMeta(key), io);
  }

  /** Writes a metadata value asynchronously. */
  public void setMeta(String key, String value) {
    io.execute(() -> storage.setMeta(key, value));
  }

  private void flush() {
    if (dirty.isEmpty()) {
      return;
    }
    Map<UUID, Integer> batch = new HashMap<>();
    for (UUID uuid : Set.copyOf(dirty)) {
      dirty.remove(uuid);
      Integer value = cache.get(uuid);
      if (value != null) {
        batch.put(uuid, value);
      }
    }
    try {
      storage.saveVotes(batch);
    } catch (RuntimeException ex) {
      logger.log(Level.SEVERE, "Failed to flush votes; entries will be retried", ex);
      dirty.addAll(batch.keySet());
    }
  }

  /** Synchronously flushes remaining data and shuts down the IO thread and storage. */
  public void shutdown() {
    io.execute(this::flush);
    io.shutdown();
    try {
      if (!io.awaitTermination(15, TimeUnit.SECONDS)) {
        logger.warning("Timed out waiting for vote data to flush.");
      }
    } catch (InterruptedException ex) {
      Thread.currentThread().interrupt();
    }
    storage.close();
  }
}
