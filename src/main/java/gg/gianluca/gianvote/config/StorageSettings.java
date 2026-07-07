package gg.gianluca.gianvote.config;

import gg.gianluca.gianvote.storage.StorageType;

/** Immutable storage configuration. */
public record StorageSettings(
    StorageType type, long saveIntervalSeconds, SqlSettings sql) {

  /** MySQL/MariaDB connection settings. */
  public record SqlSettings(
      String host,
      int port,
      String database,
      String username,
      String password,
      boolean useSsl,
      int poolSize,
      String tablePrefix) {

    /** Builds the JDBC URL for these settings. */
    public String jdbcUrl() {
      return "jdbc:mysql://"
          + host
          + ":"
          + port
          + "/"
          + database
          + "?useSSL="
          + useSsl
          + "&allowPublicKeyRetrieval=true&characterEncoding=utf8";
    }
  }
}
