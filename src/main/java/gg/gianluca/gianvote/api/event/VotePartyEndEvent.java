package gg.gianluca.gianvote.api.event;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.Nullable;

/**
 * Fired when a vote party ends (the vote boss has been defeated), after rewards are calculated.
 *
 * @see #getKiller()
 * @see #getDamageRanking()
 */
public final class VotePartyEndEvent extends Event {

  private static final HandlerList HANDLERS = new HandlerList();

  private final String partyId;
  private final UUID killer;
  private final List<UUID> damageRanking;
  private final Map<UUID, Double> damage;

  public VotePartyEndEvent(
      String partyId, @Nullable UUID killer, List<UUID> damageRanking, Map<UUID, Double> damage) {
    this.partyId = partyId;
    this.killer = killer;
    this.damageRanking = List.copyOf(damageRanking);
    this.damage = Map.copyOf(damage);
  }

  /** The id of the party that ended. */
  public String getPartyId() {
    return partyId;
  }

  /** The player who dealt the killing blow, or {@code null} if unknown. */
  @Nullable
  public UUID getKiller() {
    return killer;
  }

  /** Players ordered by damage dealt, highest first. */
  public List<UUID> getDamageRanking() {
    return damageRanking;
  }

  /** Raw damage dealt per player. */
  public Map<UUID, Double> getDamage() {
    return damage;
  }

  @Override
  public HandlerList getHandlers() {
    return HANDLERS;
  }

  public static HandlerList getHandlerList() {
    return HANDLERS;
  }
}
