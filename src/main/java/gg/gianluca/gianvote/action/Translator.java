package gg.gianluca.gianvote.action;

import org.bukkit.entity.Player;

/**
 * Translates a raw string argument into a typed value for an {@link Action} parameter.
 *
 * @param <T> the resulting type
 */
@FunctionalInterface
public interface Translator<T> {

  /**
   * Translates the given input.
   *
   * @param player the player the action is executed for (may be {@code null})
   * @param input the raw argument
   * @return the translated value
   * @throws TranslationException if the input cannot be translated
   */
  T translate(Player player, String input) throws TranslationException;
}
