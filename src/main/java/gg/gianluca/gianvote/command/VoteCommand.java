package gg.gianluca.gianvote.command;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.context.CommandContext;
import gg.gianluca.gianvote.GianVotePlugin;
import gg.gianluca.gianvote.util.Placeholders;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import java.util.List;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * The optional top-level {@code /vote} command. When enabled in {@code config.yml} under {@code
 * vote-command}, it runs the configured ActionUtil actions for the sender (for example a {@code
 * [MESSAGE]} listing the server's voting links).
 */
@SuppressWarnings("UnstableApiUsage")
public final class VoteCommand {

  public static final String PERMISSION = "gianvote.command.vote";

  private final GianVotePlugin plugin;

  public VoteCommand(GianVotePlugin plugin) {
    this.plugin = plugin;
  }

  /** Registers {@code /vote} with the given registrar. */
  public void register(Commands commands) {
    commands.register(
        Commands.literal("vote")
            .requires(
                source ->
                    !plugin.config().voteCommandSettings().needsPermission()
                        || source.getSender().hasPermission(PERMISSION))
            .executes(this::run)
            .build(),
        "Show voting information");
  }

  private int run(CommandContext<CommandSourceStack> ctx) {
    CommandSender sender = ctx.getSource().getSender();
    Player player = sender instanceof Player p ? p : null;

    List<String> actions = plugin.config().voteCommandSettings().actions();
    if (actions.isEmpty()) {
      return Command.SINGLE_SUCCESS;
    }

    Placeholders placeholders = Placeholders.create().with("%player%", sender.getName());
    if (player != null) {
      placeholders
          .with("%uuid%", player.getUniqueId())
          .with("%votes%", plugin.voteManager().getCached(player.getUniqueId()));
    }
    placeholders.putAll(plugin.partyManager().votePlaceholders());

    plugin.rewardService().give(player, actions, placeholders);
    return Command.SINGLE_SUCCESS;
  }
}
