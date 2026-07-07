package gg.gianluca.gianvote.api;

import org.jetbrains.annotations.Nullable;

/** Static access point for the {@link GianVoteApi}. */
public final class GianVoteProvider {

  private static GianVoteApi api;

  private GianVoteProvider() {}

  /**
   * Returns the registered API instance.
   *
   * @throws IllegalStateException if GianVote has not finished enabling
   */
  public static GianVoteApi get() {
    if (api == null) {
      throw new IllegalStateException("GianVote API is not available yet.");
    }
    return api;
  }

  /** Whether the API is available. */
  public static boolean isAvailable() {
    return api != null;
  }

  /** Registers the API instance (called internally by GianVote). */
  public static void register(@Nullable GianVoteApi instance) {
    api = instance;
  }
}
