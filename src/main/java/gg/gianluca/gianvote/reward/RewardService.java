package gg.gianluca.gianvote.reward;

import gg.gianluca.gianvote.GianVotePlugin;
import gg.gianluca.gianvote.config.BonusSettings;
import gg.gianluca.gianvote.config.RewardTier;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.Nullable;

/**
 * Grants vote and bonus rewards through the bundled ActionUtil.
 *
 * <p>Vote rewards follow a weighted, permission based hierarchy: every default tier (no permission)
 * always runs, and among the permission tiers a player qualifies for either the single highest
 * weight tier runs, or every qualifying tier runs when {@code stack-rewards} is enabled.
 */
public final class RewardService {

  private final GianVotePlugin plugin;

  public RewardService(GianVotePlugin plugin) {
    this.plugin = plugin;
  }

  /**
   * Grants the qualifying vote reward tiers.
   *
   * <p>Default (permissionless) tiers always run. Permission tiers require an online player; when
   * {@code player} is {@code null} (an offline vote) only default tiers are granted.
   */
  public void giveVoteRewards(@Nullable Player player, Map<String, String> placeholders) {
    List<String> actions = new ArrayList<>();
    boolean stack = plugin.config().stackRewards();
    boolean highestPermissionTierTaken = false;

    // Tiers are pre-sorted by weight, highest first.
    for (RewardTier tier : plugin.config().voteRewardTiers()) {
      if (tier.isDefault()) {
        actions.addAll(tier.actions());
      } else if (player != null
          && player.hasPermission(tier.permission())
          && (stack || !highestPermissionTierTaken)) {
        actions.addAll(tier.actions());
        highestPermissionTierTaken = true;
      }
    }
    give(player, actions, placeholders);
  }

  /** Rolls and grants a random selection of bonus reward groups. */
  public void giveBonusRewards(@Nullable Player player, Map<String, String> placeholders) {
    BonusSettings bonus = plugin.config().bonusSettings();
    if (!bonus.enabled() || bonus.rewards().isEmpty()) {
      return;
    }
    List<String> groups = new ArrayList<>(bonus.rewards().keySet());
    Collections.shuffle(groups);

    int max = Math.min(bonus.maxAmount(), groups.size());
    int min = Math.min(bonus.minAmount(), max);
    int amount = min >= max ? min : ThreadLocalRandom.current().nextInt(min, max + 1);

    for (int i = 0; i < amount; i++) {
      give(player, bonus.rewards().get(groups.get(i)), placeholders);
    }
  }

  /** Resolves placeholders in the given actions and executes them for the player. */
  public void give(
      @Nullable Player player, List<String> actions, Map<String, String> placeholders) {
    if (actions == null || actions.isEmpty()) {
      return;
    }
    List<String> resolved = new ArrayList<>(actions.size());
    for (String action : actions) {
      resolved.add(applyPlaceholders(action, placeholders));
    }
    plugin.actionUtil().executeActions(player, resolved);
  }

  private static String applyPlaceholders(String input, Map<String, String> placeholders) {
    String result = input;
    for (Map.Entry<String, String> entry : placeholders.entrySet()) {
      result = result.replace(entry.getKey(), entry.getValue());
    }
    return result;
  }
}
