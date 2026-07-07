package gg.gianluca.gianvote;

import gg.gianluca.gianvote.action.ActionUtil;
import gg.gianluca.gianvote.api.GianVoteApiImpl;
import gg.gianluca.gianvote.api.GianVoteProvider;
import gg.gianluca.gianvote.command.GianVoteCommand;
import gg.gianluca.gianvote.command.VoteCommand;
import gg.gianluca.gianvote.config.GianVoteConfig;
import gg.gianluca.gianvote.config.Messages;
import gg.gianluca.gianvote.config.PartiesConfig;
import gg.gianluca.gianvote.leaderboard.LeaderboardService;
import gg.gianluca.gianvote.party.PartyListener;
import gg.gianluca.gianvote.party.VotePartyManager;
import gg.gianluca.gianvote.placeholder.GianVotePlaceholders;
import gg.gianluca.gianvote.reward.RewardService;
import gg.gianluca.gianvote.storage.FlatFileStorage;
import gg.gianluca.gianvote.storage.SqlStorage;
import gg.gianluca.gianvote.storage.VoteManager;
import gg.gianluca.gianvote.storage.VoteStorage;
import gg.gianluca.gianvote.vote.PlayerCacheListener;
import gg.gianluca.gianvote.vote.VoteListener;
import gg.gianluca.gianvote.vote.VoteService;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import java.io.File;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

/** GianVote main class: bootstraps every subsystem and exposes them to the internal services. */
public final class GianVotePlugin extends JavaPlugin {

  private ActionUtil actionUtil;
  private GianVoteConfig config;
  private PartiesConfig parties;
  private Messages messages;
  private VoteStorage storage;
  private VoteManager voteManager;
  private RewardService rewardService;
  private VotePartyManager partyManager;
  private VoteService voteService;
  private LeaderboardService leaderboardService;

  @Override
  public void onEnable() {
    saveDefaultConfig();
    saveResource("messages.yml", false);
    saveResource("parties.yml", false);
    loadConfiguration();

    this.actionUtil = ActionUtil.init(this);

    if (!setupStorage()) {
      getServer().getPluginManager().disablePlugin(this);
      return;
    }

    this.voteManager = new VoteManager(getLogger(), storage, config.storage().saveIntervalSeconds());
    this.voteManager.start();

    this.rewardService = new RewardService(this);
    this.partyManager = new VotePartyManager(this);
    this.partyManager.load();
    this.partyManager.cleanupOrphans();
    this.voteService = new VoteService(this);
    this.leaderboardService =
        new LeaderboardService(
            this,
            config.leaderboardSettings().size(),
            config.leaderboardSettings().refreshSeconds());
    this.leaderboardService.start();

    registerListeners();
    registerCommands();
    registerPlaceholders();

    GianVoteProvider.register(new GianVoteApiImpl(this));
    getLogger().info("GianVote enabled (" + config.storage().type() + " storage).");
  }

  @Override
  public void onDisable() {
    GianVoteProvider.register(null);
    if (leaderboardService != null) {
      leaderboardService.stop();
    }
    if (partyManager != null) {
      partyManager.shutdown();
    }
    if (voteManager != null) {
      voteManager.shutdown();
    }
  }

  private boolean setupStorage() {
    this.storage =
        switch (config.storage().type()) {
          case SQL -> new SqlStorage(config.storage().sql());
          case FLATFILE -> new FlatFileStorage(getDataFolder());
        };
    try {
      storage.init();
      return true;
    } catch (Exception ex) {
      getLogger().severe("Failed to initialise " + config.storage().type() + " storage: " + ex.getMessage());
      return false;
    }
  }

  private void loadConfiguration() {
    reloadConfig();
    this.config = GianVoteConfig.load(getConfig());
    File messagesFile = new File(getDataFolder(), "messages.yml");
    FileConfiguration messagesConfig = YamlConfiguration.loadConfiguration(messagesFile);
    this.messages = new Messages(messagesConfig);
    File partiesFile = new File(getDataFolder(), "parties.yml");
    this.parties = PartiesConfig.load(YamlConfiguration.loadConfiguration(partiesFile));
  }

  private void registerListeners() {
    getServer().getPluginManager().registerEvents(new PlayerCacheListener(this), this);
    getServer().getPluginManager().registerEvents(new PartyListener(partyManager), this);
    if (isNuVotifierPresent()) {
      getServer().getPluginManager().registerEvents(new VoteListener(voteService), this);
    } else {
      getLogger()
          .warning("NuVotifier was not found; incoming votes will not be received until it is installed.");
    }
  }

  @SuppressWarnings("UnstableApiUsage")
  private void registerCommands() {
    getLifecycleManager()
        .registerEventHandler(
            LifecycleEvents.COMMANDS,
            event -> {
              new GianVoteCommand(this).register(event.registrar());
              if (config.voteCommandSettings().register()) {
                new VoteCommand(this).register(event.registrar());
              }
            });
  }

  private void registerPlaceholders() {
    if (getServer().getPluginManager().getPlugin("PlaceholderAPI") != null) {
      new GianVotePlaceholders(this).register();
    }
  }

  private boolean isNuVotifierPresent() {
    return getServer().getPluginManager().getPlugin("Votifier") != null
        || getServer().getPluginManager().getPlugin("NuVotifier") != null;
  }

  /** Reloads {@code config.yml}, {@code messages.yml} and {@code parties.yml} without a restart. */
  public void reloadPlugin() {
    loadConfiguration();
    if (partyManager != null) {
      partyManager.reload();
    }
  }

  public ActionUtil actionUtil() {
    return actionUtil;
  }

  public GianVoteConfig config() {
    return config;
  }

  public PartiesConfig parties() {
    return parties;
  }

  public Messages messages() {
    return messages;
  }

  public VoteManager voteManager() {
    return voteManager;
  }

  public RewardService rewardService() {
    return rewardService;
  }

  public VotePartyManager partyManager() {
    return partyManager;
  }

  public VoteService voteService() {
    return voteService;
  }

  public LeaderboardService leaderboardService() {
    return leaderboardService;
  }
}
