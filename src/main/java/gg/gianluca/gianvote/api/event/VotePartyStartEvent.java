package gg.gianluca.gianvote.api.event;

import org.bukkit.Location;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

/** Fired when a vote party begins and the vote boss is about to spawn. */
public final class VotePartyStartEvent extends Event {

  private static final HandlerList HANDLERS = new HandlerList();

  private final String partyId;
  private final Location spawn;
  private final boolean manual;

  public VotePartyStartEvent(String partyId, Location spawn, boolean manual) {
    this.partyId = partyId;
    this.spawn = spawn;
    this.manual = manual;
  }

  /** The id of the party that is starting. */
  public String getPartyId() {
    return partyId;
  }

  /** The location where the vote boss will spawn. */
  public Location getSpawn() {
    return spawn;
  }

  /** Whether the party was started manually via command. */
  public boolean isManual() {
    return manual;
  }

  @Override
  public HandlerList getHandlers() {
    return HANDLERS;
  }

  public static HandlerList getHandlerList() {
    return HANDLERS;
  }
}
