package gg.gianluca.gianvote.party;

import java.util.logging.Logger;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

/**
 * Optional MythicMobs integration, accessed entirely via reflection so GianVote neither depends on
 * nor bundles the MythicMobs API. This keeps the jar small and the build robust.
 */
public final class MythicMobsHook {

  private MythicMobsHook() {}

  /** Whether MythicMobs is installed and enabled. */
  public static boolean isAvailable() {
    return Bukkit.getPluginManager().getPlugin("MythicMobs") != null;
  }

  /**
   * Spawns a MythicMobs mob by id and returns the resulting living entity.
   *
   * @return the spawned living entity, or {@code null} if spawning failed or MythicMobs is absent
   */
  @Nullable
  public static LivingEntity spawn(String mobId, Location location, Logger logger) {
    if (!isAvailable()) {
      return null;
    }
    try {
      Class<?> mythicBukkit = Class.forName("io.lumine.mythic.bukkit.MythicBukkit");
      Object instance = mythicBukkit.getMethod("inst").invoke(null);
      Object apiHelper = instance.getClass().getMethod("getAPIHelper").invoke(instance);
      Object entity =
          apiHelper
              .getClass()
              .getMethod("spawnMythicMob", String.class, Location.class)
              .invoke(apiHelper, mobId, location);
      if (entity instanceof LivingEntity living) {
        return living;
      }
      if (entity instanceof Entity) {
        logger.warning("MythicMobs mob '" + mobId + "' is not a living entity; using vanilla mob.");
      }
      return null;
    } catch (ReflectiveOperationException | RuntimeException ex) {
      logger.warning("Failed to spawn MythicMobs mob '" + mobId + "': " + ex.getMessage());
      return null;
    }
  }
}
