package gg.gianluca.gianvote.storage;

import java.util.UUID;

/**
 * A single (player, value) pair returned by leaderboard queries.
 *
 * @param uuid the player's UUID
 * @param value the stat value
 */
public record StatEntry(UUID uuid, double value) {}
