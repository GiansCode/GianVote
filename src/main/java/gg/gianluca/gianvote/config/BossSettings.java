package gg.gianluca.gianvote.config;

import java.util.List;

/**
 * Vote boss configuration.
 *
 * @param nameLines hologram lines shown under the boss name tag
 * @param vanillaType the vanilla entity type used when MythicMobs is unavailable
 * @param mythicMob the MythicMobs mob id, or {@code null} when unset ("null" in config)
 * @param health the boss max health
 * @param bossBar the boss bar configuration
 * @param rewards the party reward configuration
 */
public record BossSettings(
    List<String> nameLines,
    String vanillaType,
    String mythicMob,
    double health,
    BossBarSettings bossBar,
    PartyRewards rewards) {

  /** Whether a MythicMobs mob has been configured. */
  public boolean hasMythicMob() {
    return mythicMob != null && !mythicMob.isBlank() && !mythicMob.equalsIgnoreCase("null");
  }
}
