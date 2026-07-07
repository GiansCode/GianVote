package gg.gianluca.gianvote.config;

import java.util.List;
import java.util.Map;

/**
 * Vote party boss reward configuration.
 *
 * @param killer actions granted to the player who lands the killing blow
 * @param mostDamage actions granted by damage rank (1 = most damage dealt)
 * @param everyoneElse chance-based reward groups granted to every other participant (players who
 *     dealt damage but did not receive a killer or most-damage reward)
 */
public record PartyRewards(
    List<String> killer,
    Map<Integer, List<String>> mostDamage,
    Map<String, ChanceRewardGroup> everyoneElse) {}
