package gg.gianluca.gianvote.leaderboard;

import java.util.UUID;

/**
 * A single, display-ready leaderboard row.
 *
 * @param position the one-based position on the leaderboard
 * @param uuid the player's UUID
 * @param name the player's resolved name (or a placeholder when unknown)
 * @param value the pre-formatted stat value
 */
public record LeaderboardEntry(int position, UUID uuid, String name, String value) {}
