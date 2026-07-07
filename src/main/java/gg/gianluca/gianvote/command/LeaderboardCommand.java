package gg.gianluca.gianvote.command;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import gg.gianluca.gianvote.GianVotePlugin;
import gg.gianluca.gianvote.leaderboard.LeaderboardEntry;
import gg.gianluca.gianvote.leaderboard.LeaderboardType;
import gg.gianluca.gianvote.util.Placeholders;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * {@code /gianvote leaderboard <votes|bosses|damage>} - shows a cached leaderboard, followed by the
 * viewing player's own rank and value (player-specific placeholders).
 */
@SuppressWarnings("UnstableApiUsage")
public final class LeaderboardCommand {

  private final GianVotePlugin plugin;

  public LeaderboardCommand(GianVotePlugin plugin) {
    this.plugin = plugin;
  }

  public LiteralArgumentBuilder<CommandSourceStack> build() {
    LiteralArgumentBuilder<CommandSourceStack> root =
        Commands.literal("leaderboard")
            .requires(source -> source.getSender().hasPermission("gianvote.command.leaderboard"));
    for (LeaderboardType type : LeaderboardType.values()) {
      root.then(Commands.literal(type.token()).executes(ctx -> show(ctx, type)));
    }
    return root;
  }

  private int show(CommandContext<CommandSourceStack> ctx, LeaderboardType type) {
    CommandSender sender = ctx.getSource().getSender();
    List<LeaderboardEntry> entries = plugin.leaderboardService().top(type);

    sender.sendMessage(
        plugin.messages()
            .get("leaderboard.header", Placeholders.create().with("%type%", type.displayName())));

    if (entries.isEmpty()) {
      sender.sendMessage(
          plugin.messages()
              .get("leaderboard.empty", Placeholders.create().with("%type%", type.displayName())));
    } else {
      for (LeaderboardEntry entry : entries) {
        sender.sendMessage(
            plugin.messages()
                .get(
                    "leaderboard.entry",
                    Placeholders.create()
                        .with("%type%", type.displayName())
                        .with("%position%", entry.position())
                        .with("%player%", entry.name())
                        .with("%value%", entry.value())));
      }
    }

    if (sender instanceof Player player) {
      sendFooter(player, type);
    }
    return Command.SINGLE_SUCCESS;
  }

  private void sendFooter(Player player, LeaderboardType type) {
    CompletableFuture<Double> valueFuture =
        type == LeaderboardType.VOTES
            ? CompletableFuture.completedFuture(
                (double) plugin.voteManager().getCached(player.getUniqueId()))
            : plugin.voteManager().getStat(player.getUniqueId(), type.statKey());

    valueFuture
        .thenCombine(
            plugin.voteManager().rank(player.getUniqueId(), type.statKey()),
            (value, rank) ->
                Placeholders.create()
                    .with("%type%", type.displayName())
                    .with("%your_value%", type.format(value))
                    .with("%your_rank%", rank))
        .thenAccept(
            placeholders ->
                Bukkit.getScheduler()
                    .runTask(
                        plugin,
                        () ->
                            player.sendMessage(
                                plugin.messages()
                                    .get("leaderboard.footer", player, placeholders))));
  }
}
