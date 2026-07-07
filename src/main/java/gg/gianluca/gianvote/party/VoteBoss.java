package gg.gianluca.gianvote.party;

import gg.gianluca.gianvote.config.BossBarSettings;
import gg.gianluca.gianvote.config.BossSettings;
import gg.gianluca.gianvote.util.Placeholders;
import gg.gianluca.gianvote.util.Text;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;

/**
 * Represents the live vote boss: the underlying entity, its floating hologram, an optional per-player
 * boss bar, damage tracking and the per-tick update task that animates everything and keeps the
 * hologram positioned.
 */
public final class VoteBoss {

  private final Plugin plugin;
  private final LivingEntity entity;
  private final BossSettings settings;
  private final DamageTracker damageTracker;
  private final BossHologram hologram;
  private final Map<UUID, BossBar> bossBars = new HashMap<>();
  private BukkitTask task;
  private int phase;

  public VoteBoss(
      Plugin plugin, LivingEntity entity, BossSettings settings, DamageTracker damageTracker) {
    this.plugin = plugin;
    this.entity = entity;
    this.settings = settings;
    this.damageTracker = damageTracker;
    this.hologram = new BossHologram(settings.nameLines());
  }

  /** Spawns the hologram and starts the animation/follow task. */
  public void start() {
    hologram.spawn(entity);
    task =
        Bukkit.getScheduler()
            .runTaskTimer(
                plugin,
                () -> {
                  if (!entity.isValid()) {
                    return;
                  }
                  phase += 3;
                  Map<String, String> common = commonPlaceholders();
                  hologram.update(phase, common);
                  hologram.follow(entity);
                  updateBossBars(common);
                },
                1L,
                1L);
  }

  public LivingEntity getEntity() {
    return entity;
  }

  public DamageTracker getDamageTracker() {
    return damageTracker;
  }

  /** Cancels the task, hides boss bars and removes the hologram and boss entity. */
  public void despawn() {
    if (task != null) {
      task.cancel();
      task = null;
    }
    for (Map.Entry<UUID, BossBar> entry : bossBars.entrySet()) {
      Player viewer = Bukkit.getPlayer(entry.getKey());
      if (viewer != null) {
        viewer.hideBossBar(entry.getValue());
      }
    }
    bossBars.clear();
    hologram.remove();
    if (entity.isValid()) {
      entity.remove();
    }
  }

  private void updateBossBars(Map<String, String> common) {
    BossBarSettings config = settings.bossBar();
    if (config == null || !config.enabled()) {
      return;
    }
    float progress = healthProgress();
    BossBar.Color color = parseColor(config.color());
    BossBar.Overlay overlay = parseOverlay(config.overlay());

    Set<UUID> online = new HashSet<>();
    for (Player player : Bukkit.getOnlinePlayers()) {
      UUID uuid = player.getUniqueId();
      online.add(uuid);

      BossBar bar = bossBars.get(uuid);
      if (bar == null) {
        bar = BossBar.bossBar(Component.empty(), progress, color, overlay);
        bossBars.put(uuid, bar);
        player.showBossBar(bar);
      }

      Map<String, String> placeholders = new LinkedHashMap<>(common);
      placeholders.put("%your_damage%", String.format("%.1f", damageTracker.get(uuid)));
      placeholders.put("%your_rank%", rankText(damageTracker.rankOf(uuid)));

      bar.name(Text.parse(config.title(), player, placeholders));
      bar.progress(progress);
      bar.color(color);
      bar.overlay(overlay);
    }

    // Drop bars for players who are no longer online (Adventure removes the viewer on quit).
    bossBars.keySet().removeIf(uuid -> !online.contains(uuid));
  }

  private float healthProgress() {
    double max = maxHealth();
    if (max <= 0) {
      return 0f;
    }
    double ratio = entity.getHealth() / max;
    return (float) Math.max(0.0, Math.min(1.0, ratio));
  }

  private Map<String, String> commonPlaceholders() {
    UUID top = damageTracker.topDamager();
    String topName = "None";
    if (top != null) {
      OfflinePlayer player = Bukkit.getOfflinePlayer(top);
      topName = player.getName() == null ? "Unknown" : player.getName();
    }
    return Placeholders.create()
        .with("%current_health%", (int) Math.ceil(entity.getHealth()))
        .with("%max_health%", (int) Math.round(maxHealth()))
        .with("%max_damage%", String.format("%.1f", damageTracker.max()))
        .with("%top_damager%", topName);
  }

  private double maxHealth() {
    AttributeInstance attribute = entity.getAttribute(Attribute.MAX_HEALTH);
    return attribute == null ? settings.health() : attribute.getValue();
  }

  private static String rankText(int rank) {
    return rank < 0 ? "-" : String.valueOf(rank);
  }

  private static BossBar.Color parseColor(String value) {
    try {
      return BossBar.Color.valueOf(value.trim().toUpperCase());
    } catch (IllegalArgumentException ex) {
      return BossBar.Color.RED;
    }
  }

  private static BossBar.Overlay parseOverlay(String value) {
    try {
      return BossBar.Overlay.valueOf(value.trim().toUpperCase());
    } catch (IllegalArgumentException ex) {
      return BossBar.Overlay.PROGRESS;
    }
  }
}
