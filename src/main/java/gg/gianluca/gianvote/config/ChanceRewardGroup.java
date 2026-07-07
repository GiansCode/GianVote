package gg.gianluca.gianvote.config;

import java.util.List;

/**
 * A chance-based reward group (used by a party's {@code everyone-else} rewards).
 *
 * @param chance the percentage chance (0-100) that this group is granted to each eligible player
 * @param actions the ActionUtil actions granted when the roll succeeds
 */
public record ChanceRewardGroup(double chance, List<String> actions) {}
