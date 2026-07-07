package gg.gianluca.gianvote.party;

import com.destroystokyo.paper.entity.ai.GoalType;
import gg.gianluca.gianvote.GianVotePlugin;
import gg.gianluca.gianvote.api.event.VoteBossSpawnEvent;
import gg.gianluca.gianvote.api.event.VotePartyEndEvent;
import gg.gianluca.gianvote.api.event.VotePartyStartEvent;
import gg.gianluca.gianvote.config.BossSettings;
import gg.gianluca.gianvote.config.ChanceRewardGroup;
import gg.gianluca.gianvote.config.PartyRewards;
import gg.gianluca.gianvote.config.PartySettings;
import gg.gianluca.gianvote.leaderboard.LeaderboardType;
import gg.gianluca.gianvote.util.Placeholders;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicInteger;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.OfflinePlayer;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;
import org.jetbrains.annotations.Nullable;

/**
 * A single, independently running vote party: its own persisted progress counter and threshold
 * ("interval"), its own boss spawn location, and its own boss/countdown lifecycle. Every enabled
 * party advances on each vote and fires (resetting its own counter) when it reaches its threshold.
 */
public final class VoteParty {

  private static final Set<Integer> COUNTDOWN_MARKS = Set.of(60, 30, 15, 10, 5, 4, 3, 2, 1);

  private final GianVotePlugin plugin;
  private final String id;
  private volatile PartySettings settings;

  private final AtomicInteger progress = new AtomicInteger();
  private volatile Location spawn;
  private volatile boolean running;
  private VoteBoss activeBoss;
  private BukkitTask countdownTask;

  public VoteParty(GianVotePlugin plugin, PartySettings settings) {
    this.plugin = plugin;
    this.id = settings.id();
    this.settings = settings;
  }

  /** Loads this party's persisted progress and spawn location from storage. */
  public void load() {
    plugin
        .voteManager()
        .getMeta(progressKey())
        .thenAccept(
            value -> {
              if (value != null) {
                try {
                  progress.set(Integer.parseInt(value));
                } catch (NumberFormatException ignored) {
                  // Leave progress at 0.
                }
              }
            });
    plugin
        .voteManager()
        .getMeta(spawnKey())
        .thenAccept(
            value -> {
              if (value != null) {
                Bukkit.getScheduler().runTask(plugin, () -> spawn = deserialize(value));
              }
            });
  }

  public String id() {
    return id;
  }

  public String displayName() {
    return settings.displayName();
  }

  public PartySettings settings() {
    return settings;
  }

  /** Replaces the backing configuration (called on reload). */
  public void updateSettings(PartySettings settings) {
    this.settings = settings;
  }

  public boolean isEnabled() {
    return settings.enabled();
  }

  public int getProgress() {
    return progress.get();
  }

  public int getNeeded() {
    return settings.votesNeeded();
  }

  public int getRemaining() {
    return Math.max(0, getNeeded() - getProgress());
  }

  public boolean isRunning() {
    return running;
  }

  @Nullable
  public Location getSpawn() {
    return spawn;
  }

  /** Sets and persists this party's boss spawn location. */
  public void setSpawn(Location location) {
    this.spawn = location;
    plugin.voteManager().setMeta(spawnKey(), serialize(location));
  }

  /** Advances progress, triggering the party when its threshold is reached. */
  public void addProgress(int amount) {
    if (!settings.enabled()) {
      return;
    }
    int value = progress.addAndGet(amount);
    plugin.voteManager().setMeta(progressKey(), String.valueOf(value));
    if (!running && value >= settings.votesNeeded()) {
      start(true, false);
    }
  }

  /** Sets progress to an exact value, triggering the party when its threshold is reached. */
  public void setProgress(int amount) {
    int value = Math.max(0, amount);
    progress.set(value);
    plugin.voteManager().setMeta(progressKey(), String.valueOf(value));
    if (settings.enabled() && !running && value >= settings.votesNeeded()) {
      start(true, false);
    }
  }

  /**
   * Starts this party.
   *
   * @param resetCounter whether to reset the progress counter to zero
   * @param manual whether this was triggered manually via command (bypasses the enabled check)
   * @return {@code true} if the party started, {@code false} otherwise
   */
  public boolean start(boolean resetCounter, boolean manual) {
    if (running || spawn == null || (!manual && !settings.enabled())) {
      return false;
    }
    running = true;
    if (resetCounter) {
      progress.set(0);
      plugin.voteManager().setMeta(progressKey(), "0");
    }
    beginCountdown(manual);
    return true;
  }

  private void beginCountdown(boolean manual) {
    int seconds = settings.countdownSeconds();
    if (seconds <= 0) {
      begin(manual);
      return;
    }
    announceCountdown(seconds);
    int[] remaining = {seconds};
    countdownTask =
        Bukkit.getScheduler()
            .runTaskTimer(
                plugin,
                () -> {
                  remaining[0]--;
                  if (remaining[0] <= 0) {
                    countdownTask.cancel();
                    countdownTask = null;
                    begin(manual);
                  } else if (COUNTDOWN_MARKS.contains(remaining[0])) {
                    announceCountdown(remaining[0]);
                  }
                },
                20L,
                20L);
  }

  private void announceCountdown(int seconds) {
    Map<String, String> placeholders =
        Placeholders.create().with("%seconds%", seconds).with("%party%", displayName());
    Bukkit.getServer().sendMessage(plugin.messages().get("vote-party.countdown", placeholders));
  }

  private void begin(boolean manual) {
    Location location = spawn;
    if (location == null || location.getWorld() == null) {
      running = false;
      return;
    }
    Bukkit.getPluginManager().callEvent(new VotePartyStartEvent(id, location, manual));
    Bukkit.getServer()
        .sendMessage(
            plugin.messages()
                .get("vote-party.begun", Placeholders.create().with("%party%", displayName())));
    spawnBoss(location);
  }

  private void spawnBoss(Location location) {
    BossSettings boss = settings.boss();
    LivingEntity entity = null;
    boolean fromMythic = false;
    if (boss.hasMythicMob()) {
      entity = MythicMobsHook.spawn(boss.mythicMob(), location, plugin.getLogger());
      fromMythic = entity != null;
    }
    if (entity == null) {
      entity = spawnVanilla(boss, location);
    }
    if (entity == null) {
      plugin.getLogger().warning("Could not spawn a vote boss for party '" + id + "'; aborting.");
      running = false;
      return;
    }
    configureBoss(entity, boss);
    // MythicMobs mobs keep their own AI/animation; only vanilla mobs have their combat AI stripped
    // so they wander naturally without ever attacking.
    if (!fromMythic) {
      disableCombat(entity);
    }
    activeBoss = new VoteBoss(plugin, entity, boss, new DamageTracker());
    activeBoss.start();
    Bukkit.getPluginManager().callEvent(new VoteBossSpawnEvent(id, entity));
  }

  @Nullable
  private LivingEntity spawnVanilla(BossSettings boss, Location location) {
    World world = location.getWorld();
    if (world == null) {
      return null;
    }
    EntityType type;
    try {
      type = EntityType.valueOf(boss.vanillaType().toUpperCase());
    } catch (IllegalArgumentException ex) {
      plugin.getLogger().warning("Unknown vanilla mob '" + boss.vanillaType() + "', using RAVAGER.");
      type = EntityType.RAVAGER;
    }
    Entity entity = world.spawnEntity(location, type);
    if (entity instanceof LivingEntity living) {
      return living;
    }
    entity.remove();
    return null;
  }

  private void configureBoss(LivingEntity entity, BossSettings boss) {
    AttributeInstance maxHealth = entity.getAttribute(Attribute.MAX_HEALTH);
    if (maxHealth != null) {
      maxHealth.setBaseValue(boss.health());
      entity.setHealth(boss.health());
    }
    entity.customName(null);
    entity.setCustomNameVisible(false);
    entity.setRemoveWhenFarAway(false);
    entity.setPersistent(true);
    entity.setGlowing(true);
    entity.addScoreboardTag(VotePartyManager.BOSS_TAG);
  }

  /**
   * Strips only the mob's targeting goals, leaving its genuine vanilla movement/look goals intact so
   * it keeps wandering and animating but never acquires a target and therefore never attacks.
   */
  private void disableCombat(LivingEntity entity) {
    if (!(entity instanceof Mob mob)) {
      return;
    }
    Bukkit.getMobGoals().removeAllGoals(mob, GoalType.TARGET);
    mob.setTarget(null);
    mob.setAware(true);
  }

  /** Whether the given entity is this party's active boss. */
  public boolean isBossEntity(Entity entity) {
    return activeBoss != null && activeBoss.getEntity().equals(entity);
  }

  /** Records damage dealt to this party's boss. */
  public void recordDamage(UUID uuid, double amount) {
    if (activeBoss != null) {
      activeBoss.getDamageTracker().add(uuid, amount);
    }
  }

  /** Handles this party's boss being defeated. */
  public void onBossDeath(@Nullable UUID killer) {
    if (!running || activeBoss == null) {
      return;
    }
    running = false;
    VoteBoss boss = activeBoss;
    activeBoss = null;

    DamageTracker tracker = boss.getDamageTracker();
    List<UUID> ranking = tracker.ranking();

    persistStats(killer, tracker);
    giveDeathRewards(killer, tracker, ranking);
    broadcastEnd(killer, tracker);
    Bukkit.getPluginManager()
        .callEvent(new VotePartyEndEvent(id, killer, ranking, tracker.snapshot()));
    boss.despawn();
  }

  private void persistStats(@Nullable UUID killer, DamageTracker tracker) {
    if (killer != null) {
      plugin.voteManager().addStat(killer, LeaderboardType.BOSSES.statKey(), 1);
    }
    Map<UUID, Double> damage = tracker.snapshot();
    if (!damage.isEmpty()) {
      plugin.voteManager().addStats(LeaderboardType.DAMAGE.statKey(), damage);
    }
  }

  private void giveDeathRewards(@Nullable UUID killer, DamageTracker tracker, List<UUID> ranking) {
    PartyRewards rewards = settings.boss().rewards();
    Set<UUID> rewarded = new HashSet<>();

    if (killer != null && !rewards.killer().isEmpty()) {
      rewarded.add(killer);
      Player killerPlayer = Bukkit.getPlayer(killer);
      if (killerPlayer != null) {
        plugin
            .rewardService()
            .give(killerPlayer, rewards.killer(), deathPlaceholders(killerPlayer, killer, tracker));
      }
    }

    for (Map.Entry<Integer, List<String>> entry : rewards.mostDamage().entrySet()) {
      int rank = entry.getKey();
      if (rank < 1 || rank > ranking.size()) {
        continue;
      }
      UUID uuid = ranking.get(rank - 1);
      rewarded.add(uuid);
      Player player = Bukkit.getPlayer(uuid);
      if (player != null) {
        plugin
            .rewardService()
            .give(player, entry.getValue(), deathPlaceholders(player, killer, tracker));
      }
    }

    giveEveryoneElseRewards(killer, tracker, ranking, rewarded);
  }

  /**
   * Grants the chance-based {@code everyone-else} reward groups to every participant (a player who
   * dealt damage) who did not already receive a killer or most-damage reward.
   */
  private void giveEveryoneElseRewards(
      @Nullable UUID killer, DamageTracker tracker, List<UUID> ranking, Set<UUID> rewarded) {
    Map<String, ChanceRewardGroup> everyoneElse = settings.boss().rewards().everyoneElse();
    if (everyoneElse.isEmpty()) {
      return;
    }
    for (UUID uuid : ranking) {
      if (rewarded.contains(uuid)) {
        continue;
      }
      Player player = Bukkit.getPlayer(uuid);
      if (player == null) {
        continue;
      }
      for (ChanceRewardGroup group : everyoneElse.values()) {
        if (group.actions().isEmpty()) {
          continue;
        }
        if (ThreadLocalRandom.current().nextDouble(100.0) < group.chance()) {
          plugin
              .rewardService()
              .give(player, group.actions(), deathPlaceholders(player, killer, tracker));
        }
      }
    }
  }

  private void broadcastEnd(@Nullable UUID killer, DamageTracker tracker) {
    for (Player online : Bukkit.getOnlinePlayers()) {
      for (Component line :
          plugin
              .messages()
              .getList("vote-party.ended", online, deathPlaceholders(online, killer, tracker))) {
        online.sendMessage(line);
      }
    }
  }

  private Map<String, String> deathPlaceholders(
      Player player, @Nullable UUID killer, DamageTracker tracker) {
    return Placeholders.create()
        .with("%party%", displayName())
        .with("%player%", player.getName())
        .with("%killer%", nameOf(killer))
        .with("%top_damager%", nameOf(tracker.topDamager()))
        .with("%max_damage%", String.format("%.1f", tracker.max()))
        .with("%your_damage%", String.format("%.1f", tracker.get(player.getUniqueId())))
        .with("%your_rank%", rankText(tracker.rankOf(player.getUniqueId())));
  }

  /** Cancels any countdown and despawns any active boss (called on shutdown/reload). */
  public void shutdown() {
    if (countdownTask != null) {
      countdownTask.cancel();
      countdownTask = null;
    }
    if (activeBoss != null) {
      activeBoss.despawn();
      activeBoss = null;
    }
    running = false;
    plugin.voteManager().setMeta(progressKey(), String.valueOf(progress.get()));
  }

  private String progressKey() {
    return "party_" + id + "_progress";
  }

  private String spawnKey() {
    return "party_" + id + "_spawn";
  }

  private static String rankText(int rank) {
    return rank < 0 ? "-" : String.valueOf(rank);
  }

  private static String nameOf(@Nullable UUID uuid) {
    if (uuid == null) {
      return "Unknown";
    }
    OfflinePlayer player = Bukkit.getOfflinePlayer(uuid);
    return player.getName() == null ? "Unknown" : player.getName();
  }

  private static String serialize(Location location) {
    return location.getWorld().getName()
        + ";"
        + location.getX()
        + ";"
        + location.getY()
        + ";"
        + location.getZ()
        + ";"
        + location.getYaw()
        + ";"
        + location.getPitch();
  }

  @Nullable
  private static Location deserialize(String value) {
    String[] parts = value.split(";");
    if (parts.length != 6) {
      return null;
    }
    World world = Bukkit.getWorld(parts[0]);
    if (world == null) {
      return null;
    }
    return new Location(
        world,
        Double.parseDouble(parts[1]),
        Double.parseDouble(parts[2]),
        Double.parseDouble(parts[3]),
        Float.parseFloat(parts[4]),
        Float.parseFloat(parts[5]));
  }
}
