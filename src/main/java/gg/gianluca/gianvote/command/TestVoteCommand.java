package gg.gianluca.gianvote.command;

import gg.gianluca.gianvote.GianVotePlugin;
import gg.gianluca.gianvote.util.Placeholders;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.command.brigadier.argument.ArgumentTypes;
import io.papermc.paper.command.brigadier.argument.resolvers.selector.PlayerSelectorArgumentResolver;
import java.util.List;
import org.bukkit.entity.Player;

/** {@code /gianvote testvote <player> [service]} - simulates an incoming vote. */
@SuppressWarnings("UnstableApiUsage")
public final class TestVoteCommand {

  private static final String DEFAULT_SERVICE = "GianVote";

  private final GianVotePlugin plugin;

  public TestVoteCommand(GianVotePlugin plugin) {
    this.plugin = plugin;
  }

  public LiteralArgumentBuilder<CommandSourceStack> build() {
    return Commands.literal("testvote")
        .requires(source -> source.getSender().hasPermission("gianvote.command.testvote"))
        .then(
            Commands.argument("player", ArgumentTypes.player())
                .executes(ctx -> test(ctx, DEFAULT_SERVICE))
                .then(
                    Commands.argument("service", StringArgumentType.word())
                        .executes(ctx -> test(ctx, StringArgumentType.getString(ctx, "service")))));
  }

  private int test(CommandContext<CommandSourceStack> ctx, String service)
      throws CommandSyntaxException {
    List<Player> targets =
        ctx.getArgument("player", PlayerSelectorArgumentResolver.class).resolve(ctx.getSource());
    Player target = targets.get(0);
    plugin
        .voteService()
        .processVote(target.getName(), service, "127.0.0.1", String.valueOf(System.currentTimeMillis()));
    ctx.getSource()
        .getSender()
        .sendMessage(
            plugin.messages()
                .get(
                    "test-vote",
                    Placeholders.create()
                        .with("%player%", target.getName())
                        .with("%service%", service)));
    return Command.SINGLE_SUCCESS;
  }
}
