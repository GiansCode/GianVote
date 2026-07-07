package gg.gianluca.gianvote.command;

import gg.gianluca.gianvote.GianVotePlugin;
import gg.gianluca.gianvote.util.Placeholders;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.context.CommandContext;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import java.util.List;

/** Root {@code /gianvote} command wiring together the individual sub-command classes. */
@SuppressWarnings("UnstableApiUsage")
public final class GianVoteCommand {

  private final GianVotePlugin plugin;

  public GianVoteCommand(GianVotePlugin plugin) {
    this.plugin = plugin;
  }

  /** Registers the command tree with the given registrar. */
  public void register(Commands commands) {
    commands.register(
        Commands.literal("gianvote")
            .executes(this::usage)
            .then(new VotesCommand(plugin).build())
            .then(new VotePartyCommand(plugin).build())
            .then(new ReloadCommand(plugin).build())
            .then(new TestVoteCommand(plugin).build())
            .then(new LeaderboardCommand(plugin).build())
            .build(),
        "GianVote main command",
        List.of("gv", "gvote"));
  }

  private int usage(CommandContext<CommandSourceStack> ctx) {
    ctx.getSource()
        .getSender()
        .sendMessage(
            plugin.messages()
                .get(
                    "usage",
                    Placeholders.create().with("%version%", plugin.getPluginMeta().getVersion())));
    return Command.SINGLE_SUCCESS;
  }
}
