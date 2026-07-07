package gg.gianluca.gianvote.action;

import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.entity.Player;

/** Built-in {@link Translator} implementations for the common argument types. */
final class Translators {

  private Translators() {}

  static final class StringTranslator implements Translator<String> {
    @Override
    public String translate(Player player, String input) {
      return input;
    }
  }

  static final class IntTranslator implements Translator<Integer> {
    @Override
    public Integer translate(Player player, String input) throws TranslationException {
      try {
        return Integer.parseInt(input.trim());
      } catch (NumberFormatException ex) {
        throw new TranslationException(input + " is not an integer");
      }
    }
  }

  static final class DoubleTranslator implements Translator<Double> {
    @Override
    public Double translate(Player player, String input) throws TranslationException {
      try {
        return Double.parseDouble(input.trim());
      } catch (NumberFormatException ex) {
        throw new TranslationException(input + " is not a number");
      }
    }
  }

  static final class BooleanTranslator implements Translator<Boolean> {
    @Override
    public Boolean translate(Player player, String input) {
      return Boolean.parseBoolean(input.trim());
    }
  }

  static final class WorldTranslator implements Translator<World> {
    @Override
    public World translate(Player player, String input) throws TranslationException {
      World world = Bukkit.getWorld(input.trim());
      if (world == null) {
        throw new TranslationException("unknown world " + input);
      }
      return world;
    }
  }
}
