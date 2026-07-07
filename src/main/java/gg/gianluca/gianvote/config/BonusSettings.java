package gg.gianluca.gianvote.config;

import java.util.List;
import java.util.Map;

/**
 * Bonus reward configuration.
 *
 * @param enabled whether bonus rewards roll alongside vote rewards
 * @param minAmount minimum number of bonus groups granted per vote
 * @param maxAmount maximum number of bonus groups granted per vote
 * @param rewards named groups of ActionUtil action strings
 */
public record BonusSettings(
    boolean enabled, int minAmount, int maxAmount, Map<String, List<String>> rewards) {}
