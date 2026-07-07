package gg.gianluca.gianvote.action;

/**
 * Marker interface for actions.
 *
 * <p>Implementations expose a {@code public static void execute(Player, Plugin, ...)} method whose
 * trailing parameters are resolved by registered {@link Translator}s.
 *
 * <p>Originally from GiansCode/ActionUtil (io.samdev.actionutil); relocated into GianVote and
 * modernised to use the Adventure API and MiniMessage.
 */
public interface Action {}
