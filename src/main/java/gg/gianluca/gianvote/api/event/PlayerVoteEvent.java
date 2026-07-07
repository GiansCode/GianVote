package gg.gianluca.gianvote.api.event;

import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.Nullable;

/**
 * Fired on the main thread when GianVote processes an incoming vote, before any rewards are granted
 * or the vote party counter is incremented.
 *
 * <p>Cancelling the event prevents reward delivery and vote party progress for this vote (the vote
 * count itself is still recorded).
 */
public final class PlayerVoteEvent extends Event implements Cancellable {

  private static final HandlerList HANDLERS = new HandlerList();

  private final String username;
  private final String serviceName;
  private final String address;
  private final String timestamp;
  private final int newVoteTotal;
  private final Player player;
  private boolean cancelled;

  public PlayerVoteEvent(
      String username,
      String serviceName,
      String address,
      String timestamp,
      int newVoteTotal,
      @Nullable Player player) {
    this.username = username;
    this.serviceName = serviceName;
    this.address = address;
    this.timestamp = timestamp;
    this.newVoteTotal = newVoteTotal;
    this.player = player;
  }

  public String getUsername() {
    return username;
  }

  public String getServiceName() {
    return serviceName;
  }

  public String getAddress() {
    return address;
  }

  public String getTimestamp() {
    return timestamp;
  }

  /** The player's vote total after this vote. */
  public int getNewVoteTotal() {
    return newVoteTotal;
  }

  /** The online player, or {@code null} if they are offline. */
  @Nullable
  public Player getPlayer() {
    return player;
  }

  public boolean isOnline() {
    return player != null;
  }

  @Override
  public boolean isCancelled() {
    return cancelled;
  }

  @Override
  public void setCancelled(boolean cancelled) {
    this.cancelled = cancelled;
  }

  @Override
  public HandlerList getHandlers() {
    return HANDLERS;
  }

  public static HandlerList getHandlerList() {
    return HANDLERS;
  }
}
