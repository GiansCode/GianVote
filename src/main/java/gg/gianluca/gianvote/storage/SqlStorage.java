package gg.gianluca.gianvote.storage;

import gg.gianluca.gianvote.config.StorageSettings.SqlSettings;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.jetbrains.annotations.Nullable;

/**
 * MySQL/MariaDB vote storage using a HikariCP connection pool. The HikariCP and JDBC driver
 * libraries are downloaded at runtime by the plugin loader only when SQL storage is selected.
 */
public final class SqlStorage implements VoteStorage {

  private final SqlSettings settings;
  private final String votesTable;
  private final String metaTable;
  private final String statsTable;
  private HikariDataSource dataSource;

  public SqlStorage(SqlSettings settings) {
    this.settings = settings;
    this.votesTable = settings.tablePrefix() + "votes";
    this.metaTable = settings.tablePrefix() + "meta";
    this.statsTable = settings.tablePrefix() + "stats";
  }

  @Override
  public void init() throws SQLException {
    HikariConfig config = new HikariConfig();
    config.setPoolName("GianVote-Hikari");
    config.setJdbcUrl(settings.jdbcUrl());
    config.setUsername(settings.username());
    config.setPassword(settings.password());
    config.setMaximumPoolSize(settings.poolSize());
    config.addDataSourceProperty("cachePrepStmts", "true");
    config.addDataSourceProperty("prepStmtCacheSize", "250");
    dataSource = new HikariDataSource(config);

    try (Connection connection = dataSource.getConnection();
        PreparedStatement votes =
            connection.prepareStatement(
                "CREATE TABLE IF NOT EXISTS "
                    + votesTable
                    + " (uuid VARCHAR(36) PRIMARY KEY, votes INT NOT NULL DEFAULT 0)");
        PreparedStatement meta =
            connection.prepareStatement(
                "CREATE TABLE IF NOT EXISTS "
                    + metaTable
                    + " (k VARCHAR(64) PRIMARY KEY, v TEXT)");
        PreparedStatement stats =
            connection.prepareStatement(
                "CREATE TABLE IF NOT EXISTS "
                    + statsTable
                    + " (uuid VARCHAR(36) NOT NULL, stat VARCHAR(32) NOT NULL,"
                    + " value DOUBLE NOT NULL DEFAULT 0, PRIMARY KEY (uuid, stat))")) {
      votes.executeUpdate();
      meta.executeUpdate();
      stats.executeUpdate();
    }
  }

  @Override
  public double getStat(UUID uuid, String stat) {
    if (stat.equals("votes")) {
      return loadVotes(uuid);
    }
    try (Connection connection = dataSource.getConnection();
        PreparedStatement statement =
            connection.prepareStatement(
                "SELECT value FROM " + statsTable + " WHERE uuid = ? AND stat = ?")) {
      statement.setString(1, uuid.toString());
      statement.setString(2, stat);
      try (ResultSet result = statement.executeQuery()) {
        return result.next() ? result.getDouble("value") : 0.0;
      }
    } catch (SQLException ex) {
      throw new RuntimeException("Failed to load stat " + stat + " for " + uuid, ex);
    }
  }

  @Override
  public void addStat(UUID uuid, String stat, double amount) {
    addStats(stat, Map.of(uuid, amount));
  }

  @Override
  public void addStats(String stat, Map<UUID, Double> amounts) {
    if (amounts.isEmpty()) {
      return;
    }
    try (Connection connection = dataSource.getConnection();
        PreparedStatement statement =
            connection.prepareStatement(
                "INSERT INTO "
                    + statsTable
                    + " (uuid, stat, value) VALUES (?, ?, ?)"
                    + " ON DUPLICATE KEY UPDATE value = value + VALUES(value)")) {
      for (Map.Entry<UUID, Double> entry : amounts.entrySet()) {
        statement.setString(1, entry.getKey().toString());
        statement.setString(2, stat);
        statement.setDouble(3, entry.getValue());
        statement.addBatch();
      }
      statement.executeBatch();
    } catch (SQLException ex) {
      throw new RuntimeException("Failed to add stat " + stat, ex);
    }
  }

  @Override
  public List<StatEntry> topStats(String stat, int limit) {
    String sql =
        stat.equals("votes")
            ? "SELECT uuid, votes AS value FROM " + votesTable + " ORDER BY value DESC LIMIT ?"
            : "SELECT uuid, value FROM " + statsTable + " WHERE stat = ? ORDER BY value DESC LIMIT ?";
    try (Connection connection = dataSource.getConnection();
        PreparedStatement statement = connection.prepareStatement(sql)) {
      int index = 1;
      if (!stat.equals("votes")) {
        statement.setString(index++, stat);
      }
      statement.setInt(index, limit);
      try (ResultSet result = statement.executeQuery()) {
        List<StatEntry> entries = new ArrayList<>();
        while (result.next()) {
          entries.add(new StatEntry(UUID.fromString(result.getString("uuid")), result.getDouble("value")));
        }
        return entries;
      }
    } catch (SQLException ex) {
      throw new RuntimeException("Failed to load leaderboard for " + stat, ex);
    }
  }

  @Override
  public int rank(UUID uuid, String stat) {
    double value = getStat(uuid, stat);
    String sql =
        stat.equals("votes")
            ? "SELECT COUNT(*) FROM " + votesTable + " WHERE votes > ?"
            : "SELECT COUNT(*) FROM " + statsTable + " WHERE stat = ? AND value > ?";
    try (Connection connection = dataSource.getConnection();
        PreparedStatement statement = connection.prepareStatement(sql)) {
      int index = 1;
      if (!stat.equals("votes")) {
        statement.setString(index++, stat);
      }
      statement.setDouble(index, value);
      try (ResultSet result = statement.executeQuery()) {
        return result.next() ? result.getInt(1) + 1 : 1;
      }
    } catch (SQLException ex) {
      throw new RuntimeException("Failed to load rank for " + stat, ex);
    }
  }

  @Override
  public int loadVotes(UUID uuid) {
    try (Connection connection = dataSource.getConnection();
        PreparedStatement statement =
            connection.prepareStatement("SELECT votes FROM " + votesTable + " WHERE uuid = ?")) {
      statement.setString(1, uuid.toString());
      try (ResultSet result = statement.executeQuery()) {
        return result.next() ? result.getInt("votes") : 0;
      }
    } catch (SQLException ex) {
      throw new RuntimeException("Failed to load votes for " + uuid, ex);
    }
  }

  @Override
  public void saveVotes(Map<UUID, Integer> entries) {
    if (entries.isEmpty()) {
      return;
    }
    try (Connection connection = dataSource.getConnection();
        PreparedStatement statement =
            connection.prepareStatement(
                "INSERT INTO "
                    + votesTable
                    + " (uuid, votes) VALUES (?, ?)"
                    + " ON DUPLICATE KEY UPDATE votes = VALUES(votes)")) {
      for (Map.Entry<UUID, Integer> entry : entries.entrySet()) {
        statement.setString(1, entry.getKey().toString());
        statement.setInt(2, entry.getValue());
        statement.addBatch();
      }
      statement.executeBatch();
    } catch (SQLException ex) {
      throw new RuntimeException("Failed to save votes", ex);
    }
  }

  @Override
  @Nullable
  public String getMeta(String key) {
    try (Connection connection = dataSource.getConnection();
        PreparedStatement statement =
            connection.prepareStatement("SELECT v FROM " + metaTable + " WHERE k = ?")) {
      statement.setString(1, key);
      try (ResultSet result = statement.executeQuery()) {
        return result.next() ? result.getString("v") : null;
      }
    } catch (SQLException ex) {
      throw new RuntimeException("Failed to load meta " + key, ex);
    }
  }

  @Override
  public void setMeta(String key, String value) {
    try (Connection connection = dataSource.getConnection();
        PreparedStatement statement =
            connection.prepareStatement(
                "INSERT INTO "
                    + metaTable
                    + " (k, v) VALUES (?, ?) ON DUPLICATE KEY UPDATE v = VALUES(v)")) {
      statement.setString(1, key);
      statement.setString(2, value);
      statement.executeUpdate();
    } catch (SQLException ex) {
      throw new RuntimeException("Failed to save meta " + key, ex);
    }
  }

  @Override
  public void close() {
    if (dataSource != null && !dataSource.isClosed()) {
      dataSource.close();
    }
  }
}
