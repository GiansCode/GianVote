package gg.gianluca.gianvote.party;

import gg.gianluca.gianvote.GianVotePlugin;
import gg.gianluca.gianvote.config.PartySettings;
import gg.gianluca.gianvote.util.Placeholders;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.jetbrains.annotations.Nullable;

/**
 * Coordinates every configured vote party. Each {@link VoteParty} tracks its own persisted progress
 * and threshold, so different parties fire at different "intervals". This manager fans votes out to
 * all parties, routes boss damage/death to the owning party and exposes lookups for commands, the
 * API and placeholders.
 */
public final class VotePartyManager {

  /** Scoreboard tag applied to every vote boss so orphans can be cleaned up after a crash. */
  public static final String BOSS_TAG = "gianvote_vote_boss";

  private final GianVotePlugin plugin;
  private final Map<String, VoteParty> parties = new LinkedHashMap<>();

  public VotePartyManager(GianVotePlugin plugin) {
    this.plugin = plugin;
  }

  /** Builds the party instances from configuration and loads their persisted state. */
  public void load() {
    rebuild();
  }

  /**
   * Rebuilds the party set after a configuration reload. Any in-flight party is stopped (its boss
   * despawned) and progress is re-read from storage.
   */
  public void reload() {
    for (VoteParty party : parties.values()) {
      party.shutdown();
    }
    rebuild();
  }

  private void rebuild() {
    parties.clear();
    for (PartySettings settings : plugin.parties().parties().values()) {
      VoteParty party = new VoteParty(plugin, settings);
      party.load();
      parties.put(settings.id(), party);
    }
  }

  /** All configured parties, in definition order. */
  public Collection<VoteParty> parties() {
    return parties.values();
  }

  /** Looks up a party by id, or {@code null} when it does not exist. */
  @Nullable
  public VoteParty party(String id) {
    return parties.get(id);
  }

  /** The first defined party (used for legacy, id-less API/placeholders), or {@code null}. */
  @Nullable
  public VoteParty first() {
    return parties.isEmpty() ? null : parties.values().iterator().next();
  }

  /** Advances every enabled party by the given amount (called once per vote). */
  public void addProgress(int amount) {
    for (VoteParty party : parties.values()) {
      party.addProgress(amount);
    }
  }

  /** Returns the party whose active boss is the given entity, or {@code null}. */
  @Nullable
  public VoteParty partyFor(Entity entity) {
    for (VoteParty party : parties.values()) {
      if (party.isBossEntity(entity)) {
        return party;
      }
    }
    return null;
  }

  /**
   * Builds the vote-party placeholders exposed to reward actions: {@code %vote_party_<id>_current%}
   * (and {@code _needed}/{@code _remaining}/{@code _name}) for every party, plus legacy id-less
   * aliases resolving to the first defined party.
   */
  public Map<String, String> votePlaceholders() {
    Placeholders placeholders = Placeholders.create();
    for (VoteParty party : parties.values()) {
      String prefix = "%vote_party_" + party.id() + "_";
      placeholders.with(prefix + "current%", party.getProgress());
      placeholders.with(prefix + "needed%", party.getNeeded());
      placeholders.with(prefix + "remaining%", party.getRemaining());
      placeholders.with(prefix + "name%", party.displayName());
    }
    VoteParty first = first();
    if (first != null) {
      placeholders.with("%vote_party_current%", first.getProgress());
      placeholders.with("%vote_party_needed%", first.getNeeded());
      placeholders.with("%vote_party_remaining%", first.getRemaining());
      placeholders.with("%vote_party_name%", first.displayName());
    }
    return placeholders;
  }

  /** Removes any orphaned vote bosses left over from a previous unclean shutdown. */
  public void cleanupOrphans() {
    for (World world : Bukkit.getWorlds()) {
      for (Entity entity : world.getEntities()) {
        if (entity.getScoreboardTags().contains(BOSS_TAG)) {
          entity.remove();
        }
      }
    }
  }

  /** Stops all parties and persists their progress on shutdown. */
  public void shutdown() {
    for (VoteParty party : parties.values()) {
      party.shutdown();
    }
  }
}
