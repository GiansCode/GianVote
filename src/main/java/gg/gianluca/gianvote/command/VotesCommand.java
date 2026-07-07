package gg.gianluca.gianvote.command;

import gg.gianluca.gianvote.GianVotePlugin;
import gg.gianluca.gianvote.util.Placeholders;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.command.brigadier.argument.ArgumentTypes;
import io.papermc.paper.command.brigadier.argument.resolvers.selector.PlayerSelectorArgumentResolver;
import java.util.List;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/** {@code /gianvote votes [player]} - shows a player's vote total (supports selectors). */
@SuppressWarnings("UnstableApiUsage")
public final class VotesCommand {

  private final GianVotePlugin plugin;

  public VotesCommand(GianVotePlugin plugin) {
    this.plugin = plugin;
  }

  public LiteralArgumentBuilder<CommandSourceStack> build() {
    return Commands.literal("votes")
        .requires(source -> source.getSender().hasPermission("gianvote.command.votes"))
        .executes(this::showOwn)
        .then(
            Commands.argument("player", ArgumentTypes.player())
                .requires(
                    source -> source.getSender().hasPermission("gianvote.command.votes.others"))
                .executes(this::showOther));
  }

  private int showOwn(CommandContext<CommandSourceStack> ctx) {
    CommandSender sender = ctx.getSource().getSender();
    if (!(sender instanceof Player player)) {
      sender.sendMessage(plugin.messages().get("player-only", java.util.Map.of()));
      return 0;
    }
    plugin
        .voteManager()
        .lookup(player.getUniqueId())
        .thenAccept(
            votes ->
                player.sendMessage(
                    plugin.messages()
                        .get("votes-self", player, Placeholders.create().with("%votes%", votes))));
    return Command.SINGLE_SUCCESS;
  }

  private int showOther(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
    CommandSender sender = ctx.getSource().getSender();
    List<Player> targets =
        ctx.getArgument("player", PlayerSelectorArgumentResolver.class).resolve(ctx.getSource());
    Player target = targets.get(0);
    plugin
        .voteManager()
        .lookup(target.getUniqueId())
        .thenAccept(
            votes ->
                sender.sendMessage(
                    plugin.messages()
                        .get(
                            "votes-other",
                            target,
                            Placeholders.create()
                                .with("%target%", target.getName())
                                .with("%votes%", votes))));
    return Command.SINGLE_SUCCESS;
  }
}
