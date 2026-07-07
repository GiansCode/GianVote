package gg.gianluca.gianvote.storage;

/** Supported vote storage backends. */
public enum StorageType {
  FLATFILE,
  SQL;

  /** Parses a storage type from config, defaulting to {@link #FLATFILE} on unknown input. */
  public static StorageType fromString(String value) {
    if (value == null) {
      return FLATFILE;
    }
    try {
      return valueOf(value.trim().toUpperCase());
    } catch (IllegalArgumentException ex) {
      return FLATFILE;
    }
  }
}
