package com.peropixel.sbzones.database;

import com.peropixel.sbcore.database.MySQLManager;
import com.peropixel.sbzones.SBZones;
import com.peropixel.sbzones.model.zone.*;

import javax.sql.DataSource;
import java.io.PrintWriter;
import java.lang.reflect.Field;
import java.sql.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.logging.Logger;

/**
 * Owns sb_zones table.
 * Borrows HikariCP pool from SB-DatabaseCore.
 */
public class ZoneRepository {

    private final SBZones plugin;
    private final DataSource ds;
    private final ExecutorService exec;

    public ZoneRepository(SBZones plugin, DataSource ds) {
        this.plugin = plugin; this.ds = ds;
        AtomicInteger c = new AtomicInteger(1);
        exec = Executors.newFixedThreadPool(2, r -> {
            Thread t = new Thread(r, "SBZones-DB-" + c.getAndIncrement());
            t.setDaemon(true); return t;
        });
    }

    public void createTables() throws SQLException {
        try (Connection c = ds.getConnection(); Statement s = c.createStatement()) {
            s.execute("""
                CREATE TABLE IF NOT EXISTS sb_zones (
                  zone_id          VARCHAR(64)   NOT NULL PRIMARY KEY,
                  display_name     VARCHAR(128)  NOT NULL,
                  type             VARCHAR(20)   NOT NULL,
                  world_name       VARCHAR(64)   NOT NULL,
                  min_x            INT           NOT NULL,
                  min_y            INT           NOT NULL,
                  min_z            INT           NOT NULL,
                  max_x            INT           NOT NULL,
                  max_y            INT           NOT NULL,
                  max_z            INT           NOT NULL,
                  flags_json       LONGTEXT      NOT NULL DEFAULT '{}',
                  allowed_break    LONGTEXT      NOT NULL DEFAULT '[]',
                  allowed_place    LONGTEXT      NOT NULL DEFAULT '[]',
                  created_by       VARCHAR(64)   NOT NULL DEFAULT 'CONSOLE',
                  created_at       BIGINT        NOT NULL,
                  updated_at       BIGINT        NOT NULL,
                  INDEX idx_world (world_name)
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4""");
            // Districts: older databases do not have the parent column yet.
            try { s.execute("ALTER TABLE sb_zones ADD COLUMN parent_zone_id VARCHAR(64) NULL"); }
            catch (SQLException ignored) { /* column already exists */ }
            plugin.getLogger().info("SB-Zones tables verified.");
        }
    }

    public List<Zone> loadAll() {
        List<Zone> out = new ArrayList<>();
        try (Connection c = ds.getConnection();
             Statement s = c.createStatement();
             ResultSet rs = s.executeQuery("SELECT * FROM sb_zones")) {
            while (rs.next()) {
                try {
                    ZoneType type = ZoneType.valueOf(rs.getString("type"));
                    ZoneRegion region = new ZoneRegion(
                        rs.getString("world_name"),
                        rs.getInt("min_x"), rs.getInt("min_y"), rs.getInt("min_z"),
                        rs.getInt("max_x"), rs.getInt("max_y"), rs.getInt("max_z"));
                    Zone zone = new Zone(rs.getString("zone_id"), rs.getString("display_name"),
                        type, region, rs.getString("created_by"));
                    try { zone.setParentZoneId(rs.getString("parent_zone_id")); } catch (SQLException ignored) { }
                    zone.deserializeFlags(rs.getString("flags_json"));
                    zone.deserializeAllowedBreak(rs.getString("allowed_break"));
                    zone.deserializeAllowedPlace(rs.getString("allowed_place"));
                    out.add(zone);
                } catch (Exception e) {
                    plugin.getLogger().warning("Failed to load zone row: " + e.getMessage());
                }
            }
        } catch (Exception e) { plugin.getLogger().severe("loadAll zones: " + e.getMessage()); }
        return out;
    }

    /** Synchronous save used on shutdown so we don't race the pool close. */
    public void saveSync(Zone zone) {
        String sql = """
            INSERT INTO sb_zones
              (zone_id,display_name,type,world_name,min_x,min_y,min_z,max_x,max_y,max_z,
               flags_json,allowed_break,allowed_place,created_by,created_at,updated_at,parent_zone_id)
            VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)
            ON DUPLICATE KEY UPDATE
              display_name=?,type=?,world_name=?,min_x=?,min_y=?,min_z=?,max_x=?,max_y=?,max_z=?,
              flags_json=?,allowed_break=?,allowed_place=?,updated_at=?,parent_zone_id=?""";
        try (Connection c = ds.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ZoneRegion r = zone.getRegion();
            long now = System.currentTimeMillis();
            String flags = zone.serializeFlags();
            String ab = zone.serializeAllowedBreak();
            String ap = zone.serializeAllowedPlace();
            ps.setString(1,zone.getZoneId()); ps.setString(2,zone.getDisplayName());
            ps.setString(3,zone.getType().name()); ps.setString(4,r.getWorldName());
            ps.setInt(5,r.getMinX()); ps.setInt(6,r.getMinY()); ps.setInt(7,r.getMinZ());
            ps.setInt(8,r.getMaxX()); ps.setInt(9,r.getMaxY()); ps.setInt(10,r.getMaxZ());
            ps.setString(11,flags); ps.setString(12,ab); ps.setString(13,ap);
            ps.setString(14,zone.getCreatedBy()); ps.setLong(15,zone.getCreatedAt()); ps.setLong(16,now);
            ps.setString(17,zone.getParentZoneId());
            ps.setString(18,zone.getDisplayName()); ps.setString(19,zone.getType().name());
            ps.setString(20,r.getWorldName());
            ps.setInt(21,r.getMinX()); ps.setInt(22,r.getMinY()); ps.setInt(23,r.getMinZ());
            ps.setInt(24,r.getMaxX()); ps.setInt(25,r.getMaxY()); ps.setInt(26,r.getMaxZ());
            ps.setString(27,flags); ps.setString(28,ab); ps.setString(29,ap); ps.setLong(30,now);
            ps.setString(31,zone.getParentZoneId());
            ps.executeUpdate();
        } catch (Exception e) {
            if (!isClosed(e)) plugin.getLogger().warning("save zone (sync): " + e.getMessage());
        }
    }

    private static boolean isClosed(Throwable t) {
        while (t != null) {
            String m = t.getMessage();
            if (m != null && (m.contains("connection closed") || m.contains("Communications link failure") || m.contains("No operations allowed"))) return true;
            t = t.getCause();
        }
        return false;
    }

    public CompletableFuture<Void> save(Zone zone) {
        return CompletableFuture.runAsync(() -> saveSync(zone), exec);
    }

    public CompletableFuture<Void> delete(String zoneId) {
        return CompletableFuture.runAsync(() -> {
            try (Connection c = ds.getConnection();
                 PreparedStatement ps = c.prepareStatement("DELETE FROM sb_zones WHERE zone_id=?")) {
                ps.setString(1, zoneId); ps.executeUpdate();
            } catch (Exception e) { plugin.getLogger().severe("delete zone: " + e.getMessage()); }
        }, exec);
    }

    public void shutdown() { exec.shutdown(); }

    public static DataSource borrowDataSource(SBZones plugin) {
        try {
            Object api = org.bukkit.Bukkit.getServicesManager().load(com.peropixel.sbcore.api.DatabaseAPI.class);
            if (api == null) return null;
            Class<?> cl = api.getClass();
            while (cl != null) {
                try { Field f = cl.getDeclaredField("mySQLManager"); f.setAccessible(true); Object v = f.get(api);
                    if (v instanceof MySQLManager mg) { plugin.getLogger().info("Borrowed MySQL pool."); return new PDS(mg); }
                } catch (NoSuchFieldException e) { cl = cl.getSuperclass(); }
            }
        } catch (Exception e) { plugin.getLogger().severe("Pool borrow: " + e.getMessage()); }
        return null;
    }

    private record PDS(MySQLManager m) implements DataSource {
        public Connection getConnection() throws SQLException { return m.getConnection(); }
        public Connection getConnection(String u,String p) throws SQLException { return m.getConnection(); }
        public PrintWriter getLogWriter(){return null;} public void setLogWriter(PrintWriter o){}
        public void setLoginTimeout(int s){} public int getLoginTimeout(){return 0;}
        public Logger getParentLogger() throws java.sql.SQLFeatureNotSupportedException{throw new java.sql.SQLFeatureNotSupportedException();}
        public <T> T unwrap(Class<T> i) throws SQLException{throw new SQLException();}
        public boolean isWrapperFor(Class<?> i){return false;}
    }
}
