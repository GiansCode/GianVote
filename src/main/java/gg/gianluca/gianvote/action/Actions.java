package gg.gianluca.gianvote.action;

import gg.gianluca.gianvote.util.Text;
import com.google.common.io.ByteArrayDataOutput;
import com.google.common.io.ByteStreams;
import java.time.Duration;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

/**
 * Built-in {@link Action} implementations, modernised to use the Adventure API and MiniMessage
 * (see {@link Text}). Each is a small holder with a static {@code execute} method invoked
 * reflectively by {@link ActionExecutor}.
 */
final class Actions {

  private Actions() {}

  /** Sends a MiniMessage message to the acting player. */
  public static final class MessageAction implements Action {
    public static void execute(Player player, Plugin plugin, String message) {
      if (player != null) {
        player.sendMessage(Text.parse(message, player));
      }
    }
  }

  /** Broadcasts a MiniMessage message to every online player and the console. */
  public static final class BroadcastAction implements Action {
    public static void execute(Player player, Plugin plugin, String message) {
      for (Player online : Bukkit.getOnlinePlayers()) {
        online.sendMessage(Text.parse(message, online));
      }
      Bukkit.getConsoleSender().sendMessage(Text.parse(message, player));
    }
  }

  /** Sends a centred message to the acting player. */
  public static final class CenterMessageAction implements Action {
    public static void execute(Player player, Plugin plugin, String message) {
      if (player != null) {
        player.sendMessage(centre(message, player));
      }
    }
  }

  /** Broadcasts a centred message to every online player. */
  public static final class CenterBroadcastAction implements Action {
    public static void execute(Player player, Plugin plugin, String message) {
      for (Player online : Bukkit.getOnlinePlayers()) {
        online.sendMessage(centre(message, online));
      }
    }
  }

  /** Sends an action bar message to the acting player. */
  public static final class ActionbarMessageAction implements Action {
    public static void execute(Player player, Plugin plugin, String message) {
      if (player != null) {
        player.sendActionBar(Text.parse(message, player));
      }
    }
  }

  /** Broadcasts an action bar message to every online player. */
  public static final class ActionbarBroadcastAction implements Action {
    public static void execute(Player player, Plugin plugin, String message) {
      for (Player online : Bukkit.getOnlinePlayers()) {
        online.sendActionBar(Text.parse(message, online));
      }
    }
  }

  /** Shows a title/subtitle to the acting player. */
  public static final class TitleMessageAction implements Action {
    public static void execute(
        Player player, Plugin plugin, String title, String subtitle, Integer in, Integer stay,
        Integer out) {
      if (player != null) {
        player.showTitle(title(player, title, subtitle, in, stay, out));
      }
    }
  }

  /** Shows a title/subtitle to every online player. */
  public static final class TitleBroadcastAction implements Action {
    public static void execute(
        Player player, Plugin plugin, String title, String subtitle, Integer in, Integer stay,
        Integer out) {
      for (Player online : Bukkit.getOnlinePlayers()) {
        online.showTitle(title(online, title, subtitle, in, stay, out));
      }
    }
  }

  /** Makes the acting player run a command. */
  public static final class PlayerCommandAction implements Action {
    public static void execute(Player player, Plugin plugin, String command) {
      if (player != null) {
        player.performCommand(Text.papi(player, strip(command)));
      }
    }
  }

  /** Dispatches a command from the console. */
  public static final class ConsoleCommandAction implements Action {
    public static void execute(Player player, Plugin plugin, String command) {
      Bukkit.dispatchCommand(Bukkit.getConsoleSender(), Text.papi(player, strip(command)));
    }
  }

  /** Plays a sound to the acting player. */
  public static final class SoundAction implements Action {
    public static void execute(
        Player player, Plugin plugin, String sound, Double volume, Double pitch) {
      if (player != null) {
        player.playSound(sound(sound, volume, pitch));
      }
    }
  }

  /** Plays a sound to every online player. */
  public static final class SoundBroadcastAction implements Action {
    public static void execute(
        Player player, Plugin plugin, String sound, Double volume, Double pitch) {
      Sound built = sound(sound, volume, pitch);
      for (Player online : Bukkit.getOnlinePlayers()) {
        online.playSound(built);
      }
    }
  }

  /** Teleports the acting player. */
  public static final class TeleportAction implements Action {
    public static void execute(
        Player player, Plugin plugin, World world, Double x, Double y, Double z) {
      if (player != null && world != null) {
        player.teleport(new Location(world, x, y, z));
      }
    }
  }

  /** Connects the acting player to another server through BungeeCord/Velocity. */
  public static final class BungeeAction implements Action {
    public static void execute(Player player, Plugin plugin, String server) {
      if (player == null) {
        return;
      }
      ByteArrayDataOutput out = ByteStreams.newDataOutput();
      out.writeUTF("Connect");
      out.writeUTF(server);
      player.sendPluginMessage(plugin, "BungeeCord", out.toByteArray());
    }
  }

  private static Component centre(String message, Player player) {
    Component parsed = Text.parse(message, player);
    String spaces = CenterText.leadingSpaces(Text.plain(parsed));
    return Component.text(spaces).append(parsed);
  }

  private static Title title(
      Player player, String title, String subtitle, Integer in, Integer stay, Integer out) {
    Title.Times times =
        Title.Times.times(
            Duration.ofMillis(ticksToMillis(in, 10)),
            Duration.ofMillis(ticksToMillis(stay, 70)),
            Duration.ofMillis(ticksToMillis(out, 20)));
    return Title.title(
        Text.parse(title, player),
        subtitle == null ? Component.empty() : Text.parse(subtitle, player),
        times);
  }

  private static long ticksToMillis(Integer ticks, int fallback) {
    return (ticks == null ? fallback : ticks) * 50L;
  }

  private static Sound sound(String key, Double volume, Double pitch) {
    return Sound.sound(
        parseSoundKey(key),
        Sound.Source.MASTER,
        volume == null ? 1.0f : volume.floatValue(),
        pitch == null ? 1.0f : pitch.floatValue());
  }

  private static Key parseSoundKey(String input) {
    String value = input.trim().toLowerCase();
    if (value.contains(":")) {
      return Key.key(value);
    }
    if (!value.contains(".")) {
      value = value.replace('_', '.');
    }
    return Key.key(Key.MINECRAFT_NAMESPACE, value);
  }

  private static String strip(String command) {
    return command.startsWith("/") ? command.substring(1) : command;
  }
}
