package com.peropixel.sbitems.database;

import com.peropixel.sbcore.database.MySQLManager;
import com.peropixel.sbitems.SBItems;
import com.peropixel.sbitems.model.*;

import javax.sql.DataSource;
import java.io.PrintWriter;
import java.lang.reflect.Field;
import java.sql.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.logging.Logger;

/**
 * Owns tables: sb_items (item definitions), sb_player_items (per-profile data).
 * Borrows HikariCP pool from SB-DatabaseCore via reflection — same pattern as all other plugins.
 */
public class ItemRepository {

    private final SBItems plugin;
    private final DataSource ds;
    private final ExecutorService exec;

    public ItemRepository(SBItems plugin, DataSource ds) {
        this.plugin = plugin; this.ds = ds;
        AtomicInteger c = new AtomicInteger(1);
        exec = Executors.newFixedThreadPool(2, r -> {
            Thread t = new Thread(r, "SBItems-DB-" + c.getAndIncrement()); t.setDaemon(true); return t;
        });
    }

    public void createTables() throws SQLException {
        try (Connection c = ds.getConnection(); Statement s = c.createStatement()) {
            s.execute("""
                CREATE TABLE IF NOT EXISTS sb_items (
                  item_id       VARCHAR(64)  NOT NULL PRIMARY KEY,
                  display_name  VARCHAR(128) NOT NULL,
                  type          VARCHAR(30)  NOT NULL,
                  rarity        VARCHAR(20)  NOT NULL,
                  material      VARCHAR(64)  NOT NULL,
                  base_stats    LONGTEXT     NOT NULL DEFAULT '{}',
                  abilities     LONGTEXT     NOT NULL DEFAULT '[]',
                  set_id        VARCHAR(64)  NULL,
                  is_artifact   TINYINT(1)   NOT NULL DEFAULT 0,
                  max_upgrade   INT          NOT NULL DEFAULT 0,
                  description   TEXT         NULL,
                  coin_value    DOUBLE       NOT NULL DEFAULT 0,
                  skill_req     VARCHAR(32)  NULL,
                  skill_level   INT          NOT NULL DEFAULT 0,
                  updated_at    BIGINT       NOT NULL
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4
                """);
            s.execute("""
                CREATE TABLE IF NOT EXISTS sb_player_items (
                  entry_id      VARCHAR(191) NOT NULL PRIMARY KEY,
                  profile_id    VARCHAR(36)  NOT NULL,
                  item_id       VARCHAR(64)  NOT NULL,
                  upgrade_level INT          NOT NULL DEFAULT 0,
                  item_xp       INT          NOT NULL DEFAULT 0,
                  rng_modifiers LONGTEXT     NOT NULL DEFAULT '{}',
                  smart_playstyle LONGTEXT   NOT NULL DEFAULT '{}',
                  updated_at    BIGINT       NOT NULL,
                  INDEX idx_profile (profile_id),
                  INDEX idx_item    (item_id)
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4
                """);
            // Existing installs created entry_id as VARCHAR(36), which truncates
            // "uuid:item_id". Widen it if the table already existed.
            try {
                s.execute("ALTER TABLE sb_player_items MODIFY COLUMN entry_id VARCHAR(191) NOT NULL");
            } catch (SQLException ignored) {
                // Column already wide enough, or engine doesn't allow MODIFY — safe to ignore
            }
            plugin.getLogger().info("SB-Items tables verified.");
        }
    }

    public void shutdown() { exec.shutdown(); }

    // --- Player item data ---

    public CompletableFuture<PlayerItemData> loadPlayerItemData(UUID profileId, String itemId) {
        return CompletableFuture.supplyAsync(() -> {
            String sql = "SELECT * FROM sb_player_items WHERE profile_id=? AND item_id=? LIMIT 1";
            try (Connection c = ds.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
                ps.setString(1, profileId.toString()); ps.setString(2, itemId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        PlayerItemData d = new PlayerItemData(profileId, itemId, rs.getInt("upgrade_level"), rs.getInt("item_xp"));
                        d.deserializeRng(rs.getString("rng_modifiers"));
                        d.deserializePlaystyle(rs.getString("smart_playstyle"));
                        return d;
                    }
                }
            } catch (Exception e) { plugin.getLogger().severe("loadPlayerItemData: " + e.getMessage()); }
            return new PlayerItemData(profileId, itemId, 0, 0);
        }, exec);
    }

    public CompletableFuture<Void> savePlayerItemData(PlayerItemData d) {
        return CompletableFuture.runAsync(() -> {
            String sql = """
                INSERT INTO sb_player_items (entry_id,profile_id,item_id,upgrade_level,item_xp,rng_modifiers,smart_playstyle,updated_at)
                VALUES (?,?,?,?,?,?,?,?)
                ON DUPLICATE KEY UPDATE upgrade_level=?,item_xp=?,rng_modifiers=?,smart_playstyle=?,updated_at=?
                """;
            try (Connection c = ds.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
                // Must stay under VARCHAR(191). UUID (36) + ':' + item_id (<=64) = ~101.
                String eid = d.getProfileId() + ":" + d.getItemId();
                if (eid.length() > 191) {
                    eid = java.util.UUID.nameUUIDFromBytes(eid.getBytes(java.nio.charset.StandardCharsets.UTF_8)).toString();
                }
                long now   = System.currentTimeMillis();
                String rng = d.serializeRng(); String pst = d.serializePlaystyle();
                ps.setString(1,eid); ps.setString(2,d.getProfileId().toString()); ps.setString(3,d.getItemId());
                ps.setInt(4,d.getUpgradeLevel()); ps.setInt(5,d.getItemXp()); ps.setString(6,rng); ps.setString(7,pst); ps.setLong(8,now);
                ps.setInt(9,d.getUpgradeLevel()); ps.setInt(10,d.getItemXp()); ps.setString(11,rng); ps.setString(12,pst); ps.setLong(13,now);
                ps.executeUpdate();
            } catch (Exception e) { plugin.getLogger().severe("savePlayerItemData: " + e.getMessage()); }
        }, exec);
    }

    // --- Pool borrowing ---

    public static DataSource borrowDataSource(SBItems plugin) {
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
