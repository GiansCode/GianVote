package gg.gianluca.gianvote.vote;

import gg.gianluca.gianvote.GianVotePlugin;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

/** Warms the vote cache on join and flushes/evicts it on quit. Always registered. */
public final class PlayerCacheListener implements Listener {

  private final GianVotePlugin plugin;

  public PlayerCacheListener(GianVotePlugin plugin) {
    this.plugin = plugin;
  }

  @EventHandler
  public void onJoin(PlayerJoinEvent event) {
    plugin.voteManager().load(event.getPlayer().getUniqueId());
  }

  @EventHandler
  public void onQuit(PlayerQuitEvent event) {
    plugin.voteManager().unload(event.getPlayer().getUniqueId());
  }
}
