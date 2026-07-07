package gg.gianluca.gianvote.command;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import gg.gianluca.gianvote.GianVotePlugin;
import gg.gianluca.gianvote.party.VoteParty;
import gg.gianluca.gianvote.util.Placeholders;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import java.util.Map;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/** {@code /gianvote voteparty <list|start|setspawn|set>} across all configured parties. */
@SuppressWarnings("UnstableApiUsage")
public final class VotePartyCommand {

  private final GianVotePlugin plugin;

  public VotePartyCommand(GianVotePlugin plugin) {
    this.plugin = plugin;
  }

  private SuggestionProvider<CommandSourceStack> partySuggestions() {
    return (ctx, builder) -> {
      for (VoteParty party : plugin.partyManager().parties()) {
        if (party.id().toLowerCase().startsWith(builder.getRemaining().toLowerCase())) {
          builder.suggest(party.id());
        }
      }
      return builder.buildFuture();
    };
  }

  public LiteralArgumentBuilder<CommandSourceStack> build() {
    return Commands.literal("voteparty")
        .requires(source -> source.getSender().hasPermission("gianvote.command.voteparty"))
        .executes(this::list)
        .then(Commands.literal("list").executes(this::list))
        .then(
            Commands.literal("start")
                .then(
                    Commands.argument("party", StringArgumentType.word())
                        .suggests(partySuggestions())
                        .executes(ctx -> start(ctx, false))
                        .then(
                            Commands.argument("reset", BoolArgumentType.bool())
                                .executes(ctx -> start(ctx, BoolArgumentType.getBool(ctx, "reset"))))))
        .then(
            Commands.literal("setspawn")
                .then(
                    Commands.argument("party", StringArgumentType.word())
                        .suggests(partySuggestions())
                        .executes(this::setSpawn)))
        .then(
            Commands.literal("set")
                .then(
                    Commands.argument("party", StringArgumentType.word())
                        .suggests(partySuggestions())
                        .then(
                            Commands.argument("count", IntegerArgumentType.integer(0))
                                .executes(this::setProgress))));
  }

  private int list(CommandContext<CommandSourceStack> ctx) {
    CommandSender sender = ctx.getSource().getSender();
    if (plugin.partyManager().parties().isEmpty()) {
      sender.sendMessage(plugin.messages().get("vote-party.none", Map.of()));
      return Command.SINGLE_SUCCESS;
    }
    sender.sendMessage(plugin.messages().get("vote-party.list-header", Map.of()));
    for (VoteParty party : plugin.partyManager().parties()) {
      sender.sendMessage(plugin.messages().get("vote-party.list-entry", partyPlaceholders(party)));
    }
    return Command.SINGLE_SUCCESS;
  }

  private int start(CommandContext<CommandSourceStack> ctx, boolean resetCounter) {
    CommandSender sender = ctx.getSource().getSender();
    VoteParty party = resolve(ctx, sender);
    if (party == null) {
      return 0;
    }
    if (party.isRunning()) {
      sender.sendMessage(plugin.messages().get("vote-party.already-running", partyPlaceholders(party)));
      return 0;
    }
    if (party.getSpawn() == null) {
      sender.sendMessage(plugin.messages().get("vote-party.spawn-missing", partyPlaceholders(party)));
      return 0;
    }
    party.start(resetCounter, true);
    sender.sendMessage(plugin.messages().get("vote-party.started", partyPlaceholders(party)));
    return Command.SINGLE_SUCCESS;
  }

  private int setSpawn(CommandContext<CommandSourceStack> ctx) {
    CommandSender sender = ctx.getSource().getSender();
    if (!(sender instanceof Player player)) {
      sender.sendMessage(plugin.messages().get("player-only", Map.of()));
      return 0;
    }
    VoteParty party = resolve(ctx, sender);
    if (party == null) {
      return 0;
    }
    party.setSpawn(player.getLocation());
    sender.sendMessage(plugin.messages().get("vote-party.spawn-set", partyPlaceholders(party)));
    return Command.SINGLE_SUCCESS;
  }

  private int setProgress(CommandContext<CommandSourceStack> ctx) {
    CommandSender sender = ctx.getSource().getSender();
    VoteParty party = resolve(ctx, sender);
    if (party == null) {
      return 0;
    }
    party.setProgress(IntegerArgumentType.getInteger(ctx, "count"));
    sender.sendMessage(plugin.messages().get("vote-party.progress-set", partyPlaceholders(party)));
    return Command.SINGLE_SUCCESS;
  }

  private VoteParty resolve(CommandContext<CommandSourceStack> ctx, CommandSender sender) {
    String id = StringArgumentType.getString(ctx, "party");
    VoteParty party = plugin.partyManager().party(id);
    if (party == null) {
      sender.sendMessage(
          plugin.messages().get("vote-party.unknown", Placeholders.create().with("%party%", id)));
    }
    return party;
  }

  private Map<String, String> partyPlaceholders(VoteParty party) {
    return Placeholders.create()
        .with("%party%", party.displayName())
        .with("%party_id%", party.id())
        .with("%vote_party_current%", party.getProgress())
        .with("%vote_party_needed%", party.getNeeded())
        .with("%vote_party_remaining%", party.getRemaining())
        .with("%running%", party.isRunning());
  }
}
