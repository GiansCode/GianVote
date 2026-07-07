package gg.gianluca.gianvote.command;

import gg.gianluca.gianvote.GianVotePlugin;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import java.util.Map;

/** {@code /gianvote reload} - reloads configuration and messages. */
@SuppressWarnings("UnstableApiUsage")
public final class ReloadCommand {

  private final GianVotePlugin plugin;

  public ReloadCommand(GianVotePlugin plugin) {
    this.plugin = plugin;
  }

  public LiteralArgumentBuilder<CommandSourceStack> build() {
    return Commands.literal("reload")
        .requires(source -> source.getSender().hasPermission("gianvote.command.reload"))
        .executes(this::reload);
  }

  private int reload(CommandContext<CommandSourceStack> ctx) {
    plugin.reloadPlugin();
    ctx.getSource().getSender().sendMessage(plugin.messages().get("reloaded", Map.of()));
    return Command.SINGLE_SUCCESS;
  }
}
