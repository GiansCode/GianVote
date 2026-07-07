package gg.gianluca.gianvote.config;

import java.util.List;

/**
 * Configuration for the optional top-level {@code /vote} command.
 *
 * @param register whether the {@code /vote} command is registered at all
 * @param needsPermission whether {@code gianvote.command.vote} is required to run it
 * @param actions the ActionUtil actions run when a player executes {@code /vote}
 */
public record VoteCommandSettings(boolean register, boolean needsPermission, List<String> actions) {}
