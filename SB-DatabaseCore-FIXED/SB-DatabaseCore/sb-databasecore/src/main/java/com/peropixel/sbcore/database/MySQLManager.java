package com.peropixel.sbcore.database;

import com.peropixel.sbcore.SBDatabaseCore;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.bukkit.configuration.ConfigurationSection;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Wraps a HikariCP connection pool configured from {@code config.yml} and
 * provides one-time schema creation for the {@code players} and
 * {@code islands} tables.
 */
public class MySQLManager {

    private final SBDatabaseCore plugin;
    private HikariDataSource dataSource;

    public MySQLManager(SBDatabaseCore plugin) {
        this.plugin = plugin;
    }

    /**
     * Reads the {@code mysql} section of {@code config.yml}, builds a
     * HikariCP data source and performs a test connection.
     *
     * @return {@code true} if the connection pool was created and a test
     * connection succeeded.
     */
    public boolean connect() {
        ConfigurationSection mysql = plugin.getConfig().getConfigurationSection("mysql");
        if (mysql == null) {
            plugin.getLogger().severe("Missing 'mysql' section in config.yml!");
            return false;
        }

        String host = mysql.getString("host", "127.0.0.1");
        int port = mysql.getInt("port", 3306);
        String database = mysql.getString("database", "sbcore");
        String username = mysql.getString("username", "root");
        String password = mysql.getString("password", "");
        boolean useSSL = mysql.getBoolean("useSSL", false);
        String parameters = mysql.getString("parameters",
                "useUnicode=true&characterEncoding=utf8&autoReconnect=true&serverTimezone=UTC");

        String jdbcUrl = String.format("jdbc:mysql://%s:%d/%s?useSSL=%s&%s",
                host, port, database, useSSL, parameters);

        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(jdbcUrl);
        config.setUsername(username);
        config.setPassword(password);
        config.setDriverClassName("com.mysql.cj.jdbc.Driver");

        ConfigurationSection pool = mysql.getConfigurationSection("pool");
        config.setMaximumPoolSize(pool != null ? pool.getInt("maximum-pool-size", 10) : 10);
        config.setMinimumIdle(pool != null ? pool.getInt("minimum-idle", 2) : 2);
        config.setConnectionTimeout(pool != null ? pool.getLong("connection-timeout-ms", 30000) : 30000);
        config.setIdleTimeout(pool != null ? pool.getLong("idle-timeout-ms", 600000) : 600000);
        config.setMaxLifetime(pool != null ? pool.getLong("max-lifetime-ms", 1800000) : 1800000);
        config.setPoolName(pool != null ? pool.getString("pool-name", "SBCore-Pool") : "SBCore-Pool");

        // Recommended MySQL performance tweaks for HikariCP
        config.addDataSourceProperty("cachePrepStmts", "true");
        config.addDataSourceProperty("prepStmtCacheSize", "250");
        config.addDataSourceProperty("prepStmtCacheSqlLimit", "2048");
        config.addDataSourceProperty("useServerPrepStmts", "true");

        try {
            this.dataSource = new HikariDataSource(config);

            // Test connection
            try (Connection connection = dataSource.getConnection()) {
                plugin.getLogger().info("Connected to MySQL database '" + database + "' at " + host + ":" + port);
            }
            return true;
        } catch (Exception ex) {
            plugin.getLogger().severe("Could not connect to MySQL database: " + ex.getMessage());
            return false;
        }
    }

    /**
     * @return a pooled connection. Caller is responsible for closing it
     * (use try-with-resources).
     */
    public Connection getConnection() throws SQLException {
        if (dataSource == null) {
            throw new SQLException("MySQL data source is not initialized.");
        }
        return dataSource.getConnection();
    }

    public boolean isConnected() {
        return dataSource != null && !dataSource.isClosed();
    }

    /**
     * Creates the {@code players} and {@code islands} tables if they do
     * not already exist. Safe to call on every startup.
     */
    public void createTables() {
        String playersTable = "CREATE TABLE IF NOT EXISTS players (" +
                "uuid VARCHAR(36) NOT NULL PRIMARY KEY," +
                "coins DOUBLE NOT NULL DEFAULT 0," +
                "island_id INT NULL," +
                "skills_data LONGTEXT NOT NULL DEFAULT '{}'," +
                "inventory_data LONGTEXT NOT NULL DEFAULT '{}'," +
                "updated_at BIGINT NOT NULL DEFAULT 0," +
                "INDEX idx_island_id (island_id)" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;";

        String islandsTable = "CREATE TABLE IF NOT EXISTS islands (" +
                "id INT NOT NULL AUTO_INCREMENT PRIMARY KEY," +
                "owner_uuid VARCHAR(36) NOT NULL," +
                "members LONGTEXT NOT NULL DEFAULT '[]'," +
                "level INT NOT NULL DEFAULT 1," +
                "size INT NOT NULL DEFAULT 100," +
                "island_data LONGTEXT NOT NULL DEFAULT '{}'," +
                "updated_at BIGINT NOT NULL DEFAULT 0," +
                "INDEX idx_owner_uuid (owner_uuid)" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;";

        try (Connection connection = getConnection(); Statement statement = connection.createStatement()) {
            statement.execute(playersTable);
            statement.execute(islandsTable);
            plugin.getLogger().info("Database schema verified.");
        } catch (SQLException ex) {
            plugin.getLogger().severe("Failed to create database tables: " + ex.getMessage());
            return;
        }

        migrateSchema();
    }

    /**
     * Adds columns that were introduced after the initial release to
     * existing {@code islands}/{@code players} tables. {@code CREATE TABLE
     * IF NOT EXISTS} only helps for brand-new installs - servers upgrading
     * from an older SB-DatabaseCore version need these columns added
     * explicitly.
     */
    private void migrateSchema() {
        addColumnIfMissing("islands", "island_data", "LONGTEXT NOT NULL DEFAULT '{}'");
    }

    private void addColumnIfMissing(String table, String column, String definition) {
        try (Connection connection = getConnection()) {
            if (columnExists(connection, table, column)) {
                return;
            }

            String alter = "ALTER TABLE " + table + " ADD COLUMN " + column + " " + definition;
            try (Statement statement = connection.createStatement()) {
                statement.execute(alter);
                plugin.getLogger().info("Migrated schema: added column '" + column + "' to '" + table + "'.");
            }
        } catch (SQLException ex) {
            plugin.getLogger().severe("Failed to migrate column '" + column + "' on table '" + table + "': " + ex.getMessage());
        }
    }

    private boolean columnExists(Connection connection, String table, String column) throws SQLException {
        try (ResultSet rs = connection.getMetaData().getColumns(connection.getCatalog(), null, table, column)) {
            return rs.next();
        }
    }

    /**
     * Shuts down the connection pool. Should be called once on
     * {@code onDisable}.
     */
    public void close() {
        if (dataSource != null && !dataSource.isClosed()) {
            dataSource.close();
        }
    }
}
