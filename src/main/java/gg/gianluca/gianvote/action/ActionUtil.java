package gg.gianluca.gianvote.action;

import java.util.Arrays;
import java.util.List;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.Nullable;

/**
 * Entry point for the bundled, relocated and modernised ActionUtil.
 *
 * <p>Based on GiansCode/ActionUtil, relocated from {@code io.samdev.actionutil} into GianVote and
 * upgraded to use Adventure/MiniMessage instead of the legacy NMS/BungeeChat implementations. The
 * extensible translator + action registry design is preserved, so integrators can register their
 * own actions and argument translators.
 */
public final class ActionUtil {

  private final Plugin plugin;
  private final ActionExecutor executor;

  private ActionUtil(Plugin plugin) {
    this.plugin = plugin;
    this.executor = new ActionExecutor(plugin);
    registerDefaultTranslators();
    registerDefaultActions();
    Bukkit.getMessenger().registerOutgoingPluginChannel(plugin, "BungeeCord");
  }

  /** Creates and initialises an ActionUtil instance for the given plugin. */
  public static ActionUtil init(Plugin plugin) {
    return new ActionUtil(plugin);
  }

  /** Executes the given actions for the (optional) player. */
  public void executeActions(@Nullable Player player, String... actions) {
    executor.executeActions(player, Arrays.asList(actions));
  }

  /** Executes the given actions for the (optional) player. */
  public void executeActions(@Nullable Player player, List<String> actions) {
    executor.executeActions(player, actions);
  }

  /** Registers a custom translator for one or more argument types. */
  public void registerTranslator(Translator<?> translator, Class<?>... classes) {
    executor.registerTranslator(translator, classes);
  }

  /** Registers a custom action class. */
  public void registerActionClass(
      String key, Class<? extends Action> actionClass, Class<?>... parameterTypes) {
    executor.registerActionClass(key, actionClass, parameterTypes);
  }

  private void registerDefaultTranslators() {
    executor.registerTranslator(new Translators.StringTranslator(), String.class);
    executor.registerTranslator(new Translators.IntTranslator(), int.class, Integer.class);
    executor.registerTranslator(new Translators.DoubleTranslator(), double.class, Double.class);
    executor.registerTranslator(new Translators.BooleanTranslator(), boolean.class, Boolean.class);
    executor.registerTranslator(new Translators.WorldTranslator(), World.class);
  }

  private void registerDefaultActions() {
    executor.registerActionClass("MESSAGE", Actions.MessageAction.class, String.class);
    executor.registerActionClass("MSG", Actions.MessageAction.class, String.class);
    executor.registerActionClass("BROADCAST", Actions.BroadcastAction.class, String.class);

    executor.registerActionClass("CENTERMESSAGE", Actions.CenterMessageAction.class, String.class);
    executor.registerActionClass("CENTER", Actions.CenterMessageAction.class, String.class);
    executor.registerActionClass(
        "CENTERBROADCAST", Actions.CenterBroadcastAction.class, String.class);

    executor.registerActionClass("ACTIONBAR", Actions.ActionbarMessageAction.class, String.class);
    executor.registerActionClass(
        "ACTIONBARMESSAGE", Actions.ActionbarMessageAction.class, String.class);
    executor.registerActionClass(
        "ACTIONBARBROADCAST", Actions.ActionbarBroadcastAction.class, String.class);

    executor.registerActionClass(
        "TITLE", Actions.TitleMessageAction.class,
        String.class, String.class, Integer.class, Integer.class, Integer.class);
    executor.registerActionClass(
        "TITLEMESSAGE", Actions.TitleMessageAction.class,
        String.class, String.class, Integer.class, Integer.class, Integer.class);
    executor.registerActionClass(
        "TITLEBROADCAST", Actions.TitleBroadcastAction.class,
        String.class, String.class, Integer.class, Integer.class, Integer.class);

    executor.registerActionClass("PLAYER", Actions.PlayerCommandAction.class, String.class);
    executor.registerActionClass("PLAYERCOMMAND", Actions.PlayerCommandAction.class, String.class);
    executor.registerActionClass("CONSOLE", Actions.ConsoleCommandAction.class, String.class);
    executor.registerActionClass(
        "CONSOLECOMMAND", Actions.ConsoleCommandAction.class, String.class);

    executor.registerActionClass(
        "SOUND", Actions.SoundAction.class, String.class, Double.class, Double.class);
    executor.registerActionClass(
        "SOUNDBROADCAST", Actions.SoundBroadcastAction.class,
        String.class, Double.class, Double.class);

    executor.registerActionClass(
        "TELEPORT", Actions.TeleportAction.class,
        World.class, Double.class, Double.class, Double.class);

    executor.registerActionClass("BUNGEE", Actions.BungeeAction.class, String.class);
    executor.registerActionClass("SERVER", Actions.BungeeAction.class, String.class);
  }
}
