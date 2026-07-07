package gg.gianluca.gianvote.action;

/** Thrown when a {@link Translator} cannot convert an input string into its target type. */
public class TranslationException extends Exception {

  public TranslationException(String message) {
    super(message);
  }

  public TranslationException(String message, Throwable cause) {
    super(message, cause);
  }
}
