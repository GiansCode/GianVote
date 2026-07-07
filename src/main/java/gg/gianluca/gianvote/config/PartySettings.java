package gg.gianluca.gianvote.config;

/**
 * A single named vote party defined in {@code parties.yml}.
 *
 * @param id the party's unique id (its key in {@code parties.yml})
 * @param enabled whether this party is active
 * @param displayName a friendly name used in messages and the {@code %party%} placeholder
 * @param votesNeeded the number of votes required to trigger this party (its "interval")
 * @param countdownSeconds announced countdown length before the party begins
 * @param boss the vote boss configuration for this party
 */
public record PartySettings(
    String id,
    boolean enabled,
    String displayName,
    int votesNeeded,
    int countdownSeconds,
    BossSettings boss) {}
