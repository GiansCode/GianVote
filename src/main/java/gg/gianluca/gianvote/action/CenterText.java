package gg.gianluca.gianvote.action;

/**
 * Computes the leading whitespace required to visually centre a chat line, based on Minecraft's
 * default font character widths. Operates on plain (already colour stripped) text.
 */
final class CenterText {

  private static final int CENTER_PX = 154;

  private CenterText() {}

  /** Returns a run of spaces that centres {@code plain} in the chat box. */
  static String leadingSpaces(String plain) {
    int width = 0;
    for (char c : plain.toCharArray()) {
      width += charWidth(c) + 1;
    }
    int toCompensate = CENTER_PX - width / 2;
    int spaceWidth = charWidth(' ') + 1;
    StringBuilder spaces = new StringBuilder();
    for (int compensated = 0; compensated < toCompensate; compensated += spaceWidth) {
      spaces.append(' ');
    }
    return spaces.toString();
  }

  private static int charWidth(char c) {
    return switch (c) {
      case ' ', 'I', '[', ']', 't' -> 3;
      case 'i', '.', ',', ':', ';', '|', '!' -> 1;
      case 'l', '\'' -> 2;
      case 'f', 'k', '(', ')', '{', '}', '<', '>' -> 4;
      case '@', '~' -> 6;
      default -> 5;
    };
  }
}
