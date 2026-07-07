package gg.gianluca.gianvote.config;

/**
 * Vote boss boss-bar configuration.
 *
 * @param enabled whether a boss bar is shown during the fight
 * @param title the boss bar title (supports MiniMessage and all boss placeholders, including the
 *     player-specific {@code %your_damage%} / {@code %your_rank%})
 * @param color the boss bar colour (Adventure {@code BossBar.Color} name)
 * @param overlay the boss bar overlay/style (Adventure {@code BossBar.Overlay} name)
 */
public record BossBarSettings(boolean enabled, String title, String color, String overlay) {}
