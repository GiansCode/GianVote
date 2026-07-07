package gg.gianluca.gianvote.util;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Tiny duration parser supporting suffixes {@code s} (seconds), {@code m} (minutes), {@code h}
 * (hours) and {@code d} (days). Replaces the third party TimeAPI that the original ActionUtil
 * bundled, keeping the shipped jar smaller.
 */
public final class TimeParser {

  private static final Pattern TOKEN = Pattern.compile("(\\d+)([smhd])", Pattern.CASE_INSENSITIVE);

  private TimeParser() {}

  /**
   * Parses a duration expression such as {@code "10s"}, {@code "5m30s"} or {@code "1h"}.
   *
   * @param input the duration expression
   * @return the total number of seconds, or {@code 0} when nothing could be parsed
   */
  public static long toSeconds(String input) {
    if (input == null || input.isBlank()) {
      return 0L;
    }
    Matcher matcher = TOKEN.matcher(input);
    long seconds = 0L;
    boolean matched = false;
    while (matcher.find()) {
      matched = true;
      long value = Long.parseLong(matcher.group(1));
      seconds +=
          switch (Character.toLowerCase(matcher.group(2).charAt(0))) {
            case 's' -> value;
            case 'm' -> value * 60L;
            case 'h' -> value * 3600L;
            case 'd' -> value * 86_400L;
            default -> 0L;
          };
    }
    if (!matched) {
      try {
        return Long.parseLong(input.trim());
      } catch (NumberFormatException ignored) {
        return 0L;
      }
    }
    return seconds;
  }

  /** Converts a duration expression to server ticks (20 ticks per second). */
  public static long toTicks(String input) {
    return toSeconds(input) * 20L;
  }
}
