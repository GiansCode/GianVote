package gg.gianluca.gianvote.api.event;

import org.bukkit.entity.LivingEntity;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

/** Fired immediately after the vote boss entity has spawned. */
public final class VoteBossSpawnEvent extends Event {

  private static final HandlerList HANDLERS = new HandlerList();

  private final String partyId;
  private final LivingEntity boss;

  public VoteBossSpawnEvent(String partyId, LivingEntity boss) {
    this.partyId = partyId;
    this.boss = boss;
  }

  /** The id of the party this boss belongs to. */
  public String getPartyId() {
    return partyId;
  }

  /** The spawned boss entity. */
  public LivingEntity getBoss() {
    return boss;
  }

  @Override
  public HandlerList getHandlers() {
    return HANDLERS;
  }

  public static HandlerList getHandlerList() {
    return HANDLERS;
  }
}
