package gg.gianluca.gianvote.api;

import gg.gianluca.gianvote.GianVotePlugin;
import gg.gianluca.gianvote.action.ActionUtil;
import gg.gianluca.gianvote.party.VoteParty;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.UUID;

/** Default {@link GianVoteApi} implementation backed by the plugin's internal services. */
public final class GianVoteApiImpl implements GianVoteApi {

  private final GianVotePlugin plugin;

  public GianVoteApiImpl(GianVotePlugin plugin) {
    this.plugin = plugin;
  }

  @Override
  public CompletableFuture<Integer> getVotes(UUID uuid) {
    return plugin.voteManager().lookup(uuid);
  }

  @Override
  public int getCachedVotes(UUID uuid) {
    return plugin.voteManager().getCached(uuid);
  }

  @Override
  public CompletableFuture<Integer> addVotes(UUID uuid, int amount) {
    return plugin.voteManager().addVotes(uuid, amount);
  }

  @Override
  public Set<String> getVotePartyIds() {
    Set<String> ids = new LinkedHashSet<>();
    for (VoteParty party : plugin.partyManager().parties()) {
      ids.add(party.id());
    }
    return ids;
  }

  @Override
  public int getVotePartyProgress(String partyId) {
    VoteParty party = plugin.partyManager().party(partyId);
    return party == null ? 0 : party.getProgress();
  }

  @Override
  public int getVotePartyGoal(String partyId) {
    VoteParty party = plugin.partyManager().party(partyId);
    return party == null ? 0 : party.getNeeded();
  }

  @Override
  public int getVotePartyRemaining(String partyId) {
    VoteParty party = plugin.partyManager().party(partyId);
    return party == null ? 0 : party.getRemaining();
  }

  @Override
  public boolean isVotePartyRunning(String partyId) {
    VoteParty party = plugin.partyManager().party(partyId);
    return party != null && party.isRunning();
  }

  @Override
  public boolean startVoteParty(String partyId, boolean resetCounter) {
    VoteParty party = plugin.partyManager().party(partyId);
    return party != null && party.start(resetCounter, true);
  }

  @Override
  public int getVotePartyProgress() {
    VoteParty party = plugin.partyManager().first();
    return party == null ? 0 : party.getProgress();
  }

  @Override
  public int getVotePartyGoal() {
    VoteParty party = plugin.partyManager().first();
    return party == null ? 0 : party.getNeeded();
  }

  @Override
  public int getVotePartyRemaining() {
    VoteParty party = plugin.partyManager().first();
    return party == null ? 0 : party.getRemaining();
  }

  @Override
  public boolean isVotePartyRunning() {
    VoteParty party = plugin.partyManager().first();
    return party != null && party.isRunning();
  }

  @Override
  public boolean startVoteParty(boolean resetCounter) {
    VoteParty party = plugin.partyManager().first();
    return party != null && party.start(resetCounter, true);
  }

  @Override
  public ActionUtil getActionUtil() {
    return plugin.actionUtil();
  }
}
