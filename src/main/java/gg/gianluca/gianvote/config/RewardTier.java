package gg.gianluca.gianvote.config;

import java.util.List;
import org.bukkit.entity.Player;

/**
 * A single vote reward tier.
 *
 * @param name the config key identifying the tier
 * @param weight ranking weight; higher wins when a player qualifies for multiple tiers
 * @param permission required permission, or empty for a default tier granted to everyone
 * @param actions the ActionUtil action strings to run
 */
public record RewardTier(String name, int weight, String permission, List<String> actions) {

  /** Whether this tier is a default tier (no permission requirement). */
  public boolean isDefault() {
    return permission == null || permission.isBlank();
  }

  /** Whether the given player qualifies for this tier. */
  public boolean qualifies(Player player) {
    return isDefault() || player.hasPermission(permission);
  }
}
