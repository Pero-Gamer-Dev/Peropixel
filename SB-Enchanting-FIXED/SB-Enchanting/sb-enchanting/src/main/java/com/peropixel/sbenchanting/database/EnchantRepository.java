package com.peropixel.sbenchanting.database;

import com.peropixel.sbcore.database.MySQLManager;
import com.peropixel.sbenchanting.SBEnchanting;
import com.peropixel.sbenchanting.model.ItemEnchantData;

import javax.sql.DataSource;
import java.io.PrintWriter;
import java.lang.reflect.Field;
import java.sql.*;
import java.util.UUID;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.logging.Logger;

/**
 * Owns tables: sb_enchant_definitions, sb_player_enchants.
 * Borrows HikariCP pool from SB-DatabaseCore via reflection.
 */
public class EnchantRepository {

    private final SBEnchanting plugin;
    private final DataSource ds;
    private final ExecutorService exec;

    public EnchantRepository(SBEnchanting plugin, DataSource ds) {
        this.plugin = plugin; this.ds = ds;
        AtomicInteger c = new AtomicInteger(1);
        exec = Executors.newFixedThreadPool(2, r -> {
            Thread t = new Thread(r, "SBEnchanting-DB-" + c.getAndIncrement()); t.setDaemon(true); return t;
        });
    }

    public void createTables() throws SQLException {
        try (Connection c = ds.getConnection(); Statement s = c.createStatement()) {
            s.execute("""
                CREATE TABLE IF NOT EXISTS sb_enchant_definitions (
                  enchant_id   VARCHAR(64)  NOT NULL PRIMARY KEY,
                  type         VARCHAR(20)  NOT NULL,
                  max_level    INT          NOT NULL DEFAULT 10,
                  scaling_data LONGTEXT     NOT NULL DEFAULT '{}',
                  updated_at   BIGINT       NOT NULL
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4
                """);
            s.execute("""
                CREATE TABLE IF NOT EXISTS sb_player_enchants (
                  entry_id     VARCHAR(100) NOT NULL PRIMARY KEY,
                  profile_id   VARCHAR(36)  NOT NULL,
                  item_id      VARCHAR(64)  NOT NULL,
                  enchant_data LONGTEXT     NOT NULL DEFAULT '{}',
                  updated_at   BIGINT       NOT NULL,
                  INDEX idx_profile (profile_id)
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4
                """);
            plugin.getLogger().info("SB-Enchanting tables verified.");
        }
    }

    public CompletableFuture<Void> savePlayerEnchants(UUID profileId, String itemId, ItemEnchantData data) {
        return CompletableFuture.runAsync(() -> {
            String sql = """
                INSERT INTO sb_player_enchants (entry_id, profile_id, item_id, enchant_data, updated_at)
                VALUES (?,?,?,?,?)
                ON DUPLICATE KEY UPDATE enchant_data=?, updated_at=?
                """;
            try (Connection c = ds.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
                String eid = profileId + ":" + itemId;
                long now   = System.currentTimeMillis();
                String json = data.serialize();
                ps.setString(1, eid); ps.setString(2, profileId.toString()); ps.setString(3, itemId);
                ps.setString(4, json); ps.setLong(5, now);
                ps.setString(6, json); ps.setLong(7, now);
                ps.executeUpdate();
            } catch (Exception e) { plugin.getLogger().severe("savePlayerEnchants: " + e.getMessage()); }
        }, exec);
    }

    public CompletableFuture<ItemEnchantData> loadPlayerEnchants(UUID profileId, String itemId) {
        return CompletableFuture.supplyAsync(() -> {
            String sql = "SELECT enchant_data FROM sb_player_enchants WHERE entry_id=? LIMIT 1";
            try (Connection c = ds.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
                ps.setString(1, profileId + ":" + itemId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) return ItemEnchantData.deserialize(rs.getString("enchant_data"));
                }
            } catch (Exception e) { plugin.getLogger().severe("loadPlayerEnchants: " + e.getMessage()); }
            return new ItemEnchantData();
        }, exec);
    }

    public void shutdown() { exec.shutdown(); }

    // --- Pool borrowing (same pattern as all other plugins) ---
    public static DataSource borrowDataSource(SBEnchanting plugin) {
        try {
            Object api = org.bukkit.Bukkit.getServicesManager().load(com.peropixel.sbcore.api.DatabaseAPI.class);
            if (api == null) return null;
            Class<?> cl = api.getClass();
            while (cl != null) {
                try {
                    Field f = cl.getDeclaredField("mySQLManager"); f.setAccessible(true);
                    Object v = f.get(api);
                    if (v instanceof MySQLManager mg) {
                        plugin.getLogger().info("Borrowed MySQL pool from SB-DatabaseCore.");
                        return new ProxyDS(mg);
                    }
                } catch (NoSuchFieldException e) { cl = cl.getSuperclass(); }
            }
        } catch (Exception e) { plugin.getLogger().severe("Pool borrow failed: " + e.getMessage()); }
        return null;
    }

    private record ProxyDS(MySQLManager m) implements DataSource {
        public Connection getConnection() throws SQLException { return m.getConnection(); }
        public Connection getConnection(String u, String p) throws SQLException { return m.getConnection(); }
        public PrintWriter getLogWriter() { return null; }
        public void setLogWriter(PrintWriter o) {}
        public void setLoginTimeout(int s) {}
        public int getLoginTimeout() { return 0; }
        public Logger getParentLogger() throws java.sql.SQLFeatureNotSupportedException { throw new java.sql.SQLFeatureNotSupportedException(); }
        public <T> T unwrap(Class<T> i) throws SQLException { throw new SQLException(); }
        public boolean isWrapperFor(Class<?> i) { return false; }
    }
}
