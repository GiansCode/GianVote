package gg.gianluca.gianvote.vote;

import gg.gianluca.gianvote.GianVotePlugin;
import gg.gianluca.gianvote.api.event.PlayerVoteEvent;
import gg.gianluca.gianvote.util.Placeholders;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

/**
 * Central vote pipeline: records the vote, fires {@link PlayerVoteEvent}, grants vote and bonus
 * rewards and advances the vote party counter. Shared by the NuVotifier listener and the {@code
 * /gianvote testvote} command.
 */
public final class VoteService {

  private final GianVotePlugin plugin;

  public VoteService(GianVotePlugin plugin) {
    this.plugin = plugin;
  }

  /**
   * Processes a vote. Safe to call from any thread; storage work happens asynchronously and reward
   * delivery is scheduled back onto the main thread.
   */
  public void processVote(String username, String service, String address, String timestamp) {
    OfflinePlayer offline = Bukkit.getOfflinePlayer(username);
    UUID uuid = offline.getUniqueId();
    plugin
        .voteManager()
        .addVotes(uuid, 1)
        .thenAccept(
            total ->
                Bukkit.getScheduler()
                    .runTask(
                        plugin,
                        () -> handleVote(username, service, address, timestamp, uuid, total)));
  }

  private void handleVote(
      String username, String service, String address, String timestamp, UUID uuid, int total) {
    Player player = Bukkit.getPlayer(uuid);

    PlayerVoteEvent event =
        new PlayerVoteEvent(username, service, address, timestamp, total, player);
    Bukkit.getPluginManager().callEvent(event);
    if (event.isCancelled()) {
      return;
    }

    plugin.partyManager().addProgress(1);

    Placeholders placeholders =
        Placeholders.create()
            .with("%player%", username)
            .with("%uuid%", uuid)
            .with("%service%", service)
            .with("%address%", address)
            .with("%timestamp%", timestamp)
            .with("%votes%", total);
    placeholders.putAll(plugin.partyManager().votePlaceholders());

    plugin.rewardService().giveVoteRewards(player, placeholders);
    plugin.rewardService().giveBonusRewards(player, placeholders);
  }
}
