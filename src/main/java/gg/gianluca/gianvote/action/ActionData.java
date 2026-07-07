package gg.gianluca.gianvote.action;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

/** Holds the reflective metadata required to invoke a registered {@link Action}. */
public final class ActionData {

  private final String key;
  private final Method executionMethod;
  private final Class<?>[] parameterTypes;

  ActionData(String key, Method executionMethod, Class<?>[] parameterTypes) {
    this.key = key;
    this.executionMethod = executionMethod;
    this.parameterTypes = parameterTypes;
  }

  public String getKey() {
    return key;
  }

  public Class<?>[] getParameterTypes() {
    return parameterTypes;
  }

  /**
   * Invokes the action. The invocation signature is always {@code execute(player, plugin,
   * translatedArgs...)}.
   *
   * @param player the acting player (may be {@code null})
   * @param plugin the owning plugin
   * @param translatedArgs the already translated trailing arguments
   */
  void execute(Player player, Plugin plugin, Object[] translatedArgs) {
    Object[] parameters = new Object[translatedArgs.length + 2];
    parameters[0] = player;
    parameters[1] = plugin;
    System.arraycopy(translatedArgs, 0, parameters, 2, translatedArgs.length);
    try {
      executionMethod.invoke(null, parameters);
    } catch (IllegalAccessException | InvocationTargetException ex) {
      plugin.getLogger().severe("Failed to execute action " + key + ": " + ex.getMessage());
    }
  }
}
