package gg.gianluca.gianvote.util;

import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.jetbrains.annotations.Nullable;

/**
 * Central text pipeline for GianVote.
 *
 * <p>Every user facing string flows through {@link #parse}, which resolves (in order) GianVote's own
 * {@code %placeholder%} tokens, PlaceholderAPI placeholders (when installed), legacy {@code &}/{@code
 * §} colour codes and finally MiniMessage. This gives full MiniMessage/Adventure support while
 * remaining backwards compatible with legacy colour codes.
 */
public final class Text {

  private static final MiniMessage MINI_MESSAGE = MiniMessage.miniMessage();
  private static final Pattern HEX_PATTERN = Pattern.compile("[&§]#([0-9a-fA-F]{6})");
  private static final Pattern LEGACY_PATTERN = Pattern.compile("[&§]([0-9a-fk-orA-FK-OR])");

  private static Boolean placeholderApiPresent;

  private Text() {}

  /** Returns the shared MiniMessage instance. */
  public static MiniMessage miniMessage() {
    return MINI_MESSAGE;
  }

  /** Parses a raw string into a component with no player context or extra placeholders. */
  public static Component parse(@Nullable String input) {
    return parse(input, null, Map.of());
  }

  /** Parses a raw string into a component, resolving PlaceholderAPI against the given player. */
  public static Component parse(@Nullable String input, @Nullable OfflinePlayer player) {
    return parse(input, player, Map.of());
  }

  /**
   * Parses a raw string into a component.
   *
   * @param input the raw configuration string (may be {@code null})
   * @param player the player used for PlaceholderAPI resolution, or {@code null}
   * @param placeholders GianVote placeholders (e.g. {@code %service%}) applied before everything else
   * @return the resulting Adventure component (never {@code null})
   */
  public static Component parse(
      @Nullable String input, @Nullable OfflinePlayer player, Map<String, String> placeholders) {
    if (input == null || input.isEmpty()) {
      return Component.empty();
    }
    String resolved = applyPlaceholders(input, placeholders);
    resolved = applyPlaceholderApi(player, resolved);
    resolved = legacyToMiniMessage(resolved);
    return MINI_MESSAGE.deserialize(resolved);
  }

  /** Serialises a component to plain text (colours and formatting stripped). */
  public static String plain(Component component) {
    return PlainTextComponentSerializer.plainText().serialize(component);
  }

  /**
   * Resolves PlaceholderAPI placeholders in a raw string without any MiniMessage/colour processing.
   * Intended for command strings that should stay as plain text.
   */
  public static String papi(@Nullable OfflinePlayer player, String input) {
    return applyPlaceholderApi(player, input);
  }

  private static String applyPlaceholders(String input, Map<String, String> placeholders) {
    String result = input;
    for (Map.Entry<String, String> entry : placeholders.entrySet()) {
      result = result.replace(entry.getKey(), entry.getValue());
    }
    return result;
  }

  private static String applyPlaceholderApi(@Nullable OfflinePlayer player, String input) {
    if (player == null || !input.contains("%")) {
      return input;
    }
    if (placeholderApiPresent == null) {
      placeholderApiPresent = Bukkit.getPluginManager().getPlugin("PlaceholderAPI") != null;
    }
    if (!placeholderApiPresent) {
      return input;
    }
    return me.clip.placeholderapi.PlaceholderAPI.setPlaceholders(player, input);
  }

  /**
   * Converts legacy {@code &}/{@code §} colour codes (including {@code &#RRGGBB} hex) and {@code <nl>}
   * markers into MiniMessage tags so both syntaxes can be mixed freely.
   */
  public static String legacyToMiniMessage(String input) {
    String result = input.replace("<nl>", "<newline>").replace("\\n", "<newline>");

    Matcher hexMatcher = HEX_PATTERN.matcher(result);
    StringBuilder hexBuffer = new StringBuilder();
    while (hexMatcher.find()) {
      hexMatcher.appendReplacement(hexBuffer, "<#" + hexMatcher.group(1) + ">");
    }
    hexMatcher.appendTail(hexBuffer);
    result = hexBuffer.toString();

    Matcher legacyMatcher = LEGACY_PATTERN.matcher(result);
    StringBuilder legacyBuffer = new StringBuilder();
    while (legacyMatcher.find()) {
      String tag = legacyTag(Character.toLowerCase(legacyMatcher.group(1).charAt(0)));
      legacyMatcher.appendReplacement(legacyBuffer, Matcher.quoteReplacement(tag));
    }
    legacyMatcher.appendTail(legacyBuffer);
    return legacyBuffer.toString();
  }

  private static String legacyTag(char code) {
    return switch (code) {
      case '0' -> "<black>";
      case '1' -> "<dark_blue>";
      case '2' -> "<dark_green>";
      case '3' -> "<dark_aqua>";
      case '4' -> "<dark_red>";
      case '5' -> "<dark_purple>";
      case '6' -> "<gold>";
      case '7' -> "<gray>";
      case '8' -> "<dark_gray>";
      case '9' -> "<blue>";
      case 'a' -> "<green>";
      case 'b' -> "<aqua>";
      case 'c' -> "<red>";
      case 'd' -> "<light_purple>";
      case 'e' -> "<yellow>";
      case 'f' -> "<white>";
      case 'k' -> "<obfuscated>";
      case 'l' -> "<bold>";
      case 'm' -> "<strikethrough>";
      case 'n' -> "<underlined>";
      case 'o' -> "<italic>";
      case 'r' -> "<reset>";
      default -> "";
    };
  }
}
