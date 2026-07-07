package gg.gianluca.gianvote.api;

import gg.gianluca.gianvote.action.ActionUtil;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.UUID;

/**
 * Public, stable API for GianVote. Obtain the instance through {@link GianVoteProvider#get()}.
 *
 * <p>All storage-backed lookups are asynchronous; cached accessors are provided for main-thread use
 * with online players.
 */
public interface GianVoteApi {

  /** Looks up a player's stored vote count (loads from storage if necessary). */
  CompletableFuture<Integer> getVotes(UUID uuid);

  /** Returns a cached vote count, or {@code 0} if the player is not currently cached. */
  int getCachedVotes(UUID uuid);

  /** Adds votes to a player and returns their new total. */
  CompletableFuture<Integer> addVotes(UUID uuid, int amount);

  /** The ids of every configured vote party, in definition order. */
  Set<String> getVotePartyIds();

  /** Progress of the given party (0 when the party does not exist). */
  int getVotePartyProgress(String partyId);

  /** Votes required to trigger the given party (0 when it does not exist). */
  int getVotePartyGoal(String partyId);

  /** Votes remaining until the given party (0 when it does not exist). */
  int getVotePartyRemaining(String partyId);

  /** Whether the given party is currently running. */
  boolean isVotePartyRunning(String partyId);

  /**
   * Force-starts the given party.
   *
   * @param partyId the party to start
   * @param resetCounter whether to reset the party's progress counter
   * @return {@code true} if it started, {@code false} otherwise
   */
  boolean startVoteParty(String partyId, boolean resetCounter);

  /** Current progress of the first defined party (legacy convenience). */
  int getVotePartyProgress();

  /** Votes required to trigger the first defined party (legacy convenience). */
  int getVotePartyGoal();

  /** Votes remaining until the first defined party (legacy convenience). */
  int getVotePartyRemaining();

  /** Whether the first defined party is running (legacy convenience). */
  boolean isVotePartyRunning();

  /**
   * Force-starts the first defined party (legacy convenience).
   *
   * @param resetCounter whether to reset the progress counter
   * @return {@code true} if it started, {@code false} otherwise
   */
  boolean startVoteParty(boolean resetCounter);

  /** The bundled ActionUtil instance, for executing custom action strings. */
  ActionUtil getActionUtil();
}
