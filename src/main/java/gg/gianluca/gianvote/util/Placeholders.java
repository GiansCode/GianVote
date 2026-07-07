package gg.gianluca.gianvote.util;

import java.util.LinkedHashMap;

/** Small fluent {@code %token% -> value} map used when rendering messages and reward actions. */
public final class Placeholders extends LinkedHashMap<String, String> {

  private Placeholders() {}

  /** Creates a new, empty placeholder map. */
  public static Placeholders create() {
    return new Placeholders();
  }

  /** Adds a placeholder mapping and returns this map for chaining. */
  public Placeholders with(String key, Object value) {
    put(key, String.valueOf(value));
    return this;
  }
}
