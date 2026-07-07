package gg.gianluca.gianvote.action;

import gg.gianluca.gianvote.util.TimeParser;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

/**
 * Parses and dispatches action strings of the form {@code [ACTION] arg;arg;...} with optional {@code
 * [CHANCE=n]} and {@code [DELAY=10s]} modifiers anywhere in the string.
 */
final class ActionExecutor {

  private static final Pattern ACTION_PATTERN =
      Pattern.compile("\\[(?<action>[A-Za-z_]+)]\\s?(?<args>.*)", Pattern.DOTALL);
  private static final Pattern CHANCE_PATTERN =
      Pattern.compile("\\[CHANCE=(?<value>\\d+(?:\\.\\d+)?)]", Pattern.CASE_INSENSITIVE);
  private static final Pattern DELAY_PATTERN =
      Pattern.compile("\\[DELAY=(?<value>\\d+[smhd])]", Pattern.CASE_INSENSITIVE);

  private final Plugin plugin;
  private final Logger logger;
  private final Map<String, ActionData> actions = new HashMap<>();
  private final Map<Class<?>, Translator<?>> translators = new HashMap<>();

  ActionExecutor(Plugin plugin) {
    this.plugin = plugin;
    this.logger = plugin.getLogger();
  }

  void executeActions(Player player, List<String> rawActions) {
    for (String raw : rawActions) {
      try {
        handle(player, raw);
      } catch (RuntimeException ex) {
        logger.warning("Skipping malformed action '" + raw + "': " + ex.getMessage());
      }
    }
  }

  private void handle(Player player, String input) {
    if (!shouldRun(input)) {
      return;
    }

    Matcher matcher = ACTION_PATTERN.matcher(input);
    if (!matcher.find()) {
      throw new IllegalStateException("no [ACTION] tag found");
    }

    String key = matcher.group("action").toUpperCase();
    ActionData data = actions.get(key);
    if (data == null) {
      throw new IllegalStateException("unknown action '" + key + "'");
    }

    Object[] translated = translateArgs(player, matcher.group("args"), data.getParameterTypes());
    long delayTicks = delayTicks(input);
    if (delayTicks <= 0L) {
      data.execute(player, plugin, translated);
    } else {
      Bukkit.getScheduler()
          .runTaskLater(plugin, () -> data.execute(player, plugin, translated), delayTicks);
    }
  }

  private boolean shouldRun(String input) {
    Matcher matcher = CHANCE_PATTERN.matcher(input);
    if (!matcher.find()) {
      return true;
    }
    double chance = Double.parseDouble(matcher.group("value"));
    return ThreadLocalRandom.current().nextDouble(100.0) < chance;
  }

  private long delayTicks(String input) {
    Matcher matcher = DELAY_PATTERN.matcher(input);
    if (!matcher.find()) {
      return 0L;
    }
    return TimeParser.toTicks(matcher.group("value"));
  }

  private Object[] translateArgs(Player player, String rawArgs, Class<?>[] parameterTypes) {
    if (parameterTypes.length == 0) {
      return new Object[0];
    }
    String[] split = rawArgs.split(";", -1);
    if (split.length != parameterTypes.length) {
      throw new IllegalStateException(
          "expected " + parameterTypes.length + " argument(s) but got " + split.length);
    }
    Object[] result = new Object[parameterTypes.length];
    for (int i = 0; i < split.length; i++) {
      String value = split[i].trim();
      if (value.isEmpty()) {
        result[i] = null;
        continue;
      }
      Translator<?> translator = translators.get(parameterTypes[i]);
      if (translator == null) {
        throw new IllegalStateException("no translator for " + parameterTypes[i].getSimpleName());
      }
      try {
        result[i] = translator.translate(player, value);
      } catch (TranslationException ex) {
        throw new IllegalStateException("could not translate '" + value + "': " + ex.getMessage());
      }
    }
    return result;
  }

  void registerTranslator(Translator<?> translator, Class<?>... classes) {
    for (Class<?> clazz : classes) {
      translators.put(clazz, translator);
    }
  }

  void registerActionClass(String key, Class<? extends Action> actionClass, Class<?>... types) {
    try {
      Class<?>[] signature = new Class<?>[types.length + 2];
      signature[0] = Player.class;
      signature[1] = Plugin.class;
      System.arraycopy(types, 0, signature, 2, types.length);
      Method method = actionClass.getMethod("execute", signature);
      actions.put(key.toUpperCase(), new ActionData(key.toUpperCase(), method, types));
    } catch (NoSuchMethodException ex) {
      logger.severe("Unable to register action " + key + ": missing matching execute(...) method");
    }
  }
}
