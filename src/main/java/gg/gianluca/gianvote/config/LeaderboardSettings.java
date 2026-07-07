package gg.gianluca.gianvote.config;

/**
 * Leaderboard configuration.
 *
 * @param size the number of entries retained per leaderboard
 * @param refreshSeconds how often the cached leaderboards are rebuilt from storage
 */
public record LeaderboardSettings(int size, long refreshSeconds) {}
