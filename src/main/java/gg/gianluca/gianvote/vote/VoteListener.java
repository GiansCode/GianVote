package gg.gianluca.gianvote.vote;

import com.vexsoftware.votifier.model.Vote;
import com.vexsoftware.votifier.model.VotifierEvent;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

/**
 * Hooks into NuVotifier's {@link VotifierEvent} and hands each vote to the {@link VoteService}. Only
 * registered when NuVotifier is present, so the {@link VotifierEvent} class is always loadable.
 */
public final class VoteListener implements Listener {

  private final VoteService voteService;

  public VoteListener(VoteService voteService) {
    this.voteService = voteService;
  }

  @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
  public void onVote(VotifierEvent event) {
    Vote vote = event.getVote();
    voteService.processVote(
        vote.getUsername(), vote.getServiceName(), vote.getAddress(), vote.getTimeStamp());
  }
}
