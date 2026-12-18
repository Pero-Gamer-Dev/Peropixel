package com.peropixel.sbcollections.database;

import com.peropixel.sbcore.database.MySQLManager;
import com.peropixel.sbcollections.SBCollections;
import com.peropixel.sbcollections.model.*;

import javax.sql.DataSource;
import java.io.PrintWriter;
import java.lang.reflect.Field;
import java.sql.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.logging.Logger;

public class CollectionRepository {

    private final SBCollections plugin;
    private final DataSource ds;
    private final ExecutorService exec;

    public CollectionRepository(SBCollections plugin, DataSource ds) {
        this.plugin = plugin; this.ds = ds;
        AtomicInteger c = new AtomicInteger(1);
        exec = Executors.newFixedThreadPool(2, r -> {
            Thread t = new Thread(r, "SBCollections-DB-" + c.getAndIncrement());
            t.setDaemon(true); return t;
        });
    }

    public void createTables() throws SQLException {
        try (Connection c = ds.getConnection(); Statement s = c.createStatement()) {
            s.execute("""
                CREATE TABLE IF NOT EXISTS sb_collection_progress (
                  profile_id       VARCHAR(36) NOT NULL,
                  category         VARCHAR(30) NOT NULL,
                  xp               BIGINT      NOT NULL DEFAULT 0,
                  tier             INT         NOT NULL DEFAULT 0,
                  claimed_rewards  LONGTEXT    NOT NULL DEFAULT '[]',
                  discovered_nodes LONGTEXT    NOT NULL DEFAULT '[]',
                  selected_choices LONGTEXT    NOT NULL DEFAULT '{}',
                  updated_at       BIGINT      NOT NULL,
                  PRIMARY KEY (profile_id, category),
                  INDEX idx_profile (profile_id)
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4""");
            plugin.getLogger().info("SB-Collections tables verified.");
        }
    }

    public CompletableFuture<Map<CollectionCategory, CollectionProgress>> loadAll(UUID pid) {
        return CompletableFuture.supplyAsync(() -> {
            Map<CollectionCategory, CollectionProgress> out = new EnumMap<>(CollectionCategory.class);
            try (Connection c = ds.getConnection();
                 PreparedStatement ps = c.prepareStatement("SELECT * FROM sb_collection_progress WHERE profile_id=?")) {
                ps.setString(1, pid.toString());
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        try {
                            CollectionCategory cat = CollectionCategory.valueOf(rs.getString("category"));
                            CollectionProgress p = new CollectionProgress(pid, cat, rs.getLong("xp"), rs.getInt("tier"));
                            p.deserializeClaimed(rs.getString("claimed_rewards"));
                            p.deserializeNodes(rs.getString("discovered_nodes"));
                            p.deserializeChoices(rs.getString("selected_choices"));
                            out.put(cat, p);
                        } catch (Exception ignored) {}
                    }
                }
            } catch (Exception e) { plugin.getLogger().severe("loadAll: " + e.getMessage()); }
            for (CollectionCategory cat : CollectionCategory.values())
                out.putIfAbsent(cat, new CollectionProgress(pid, cat, 0, 0));
            return out;
        }, exec);
    }

    public CompletableFuture<Void> save(CollectionProgress p) {
        return CompletableFuture.runAsync(() -> {
            String sql = """
                INSERT INTO sb_collection_progress
                  (profile_id,category,xp,tier,claimed_rewards,discovered_nodes,selected_choices,updated_at)
                VALUES(?,?,?,?,?,?,?,?)
                ON DUPLICATE KEY UPDATE xp=?,tier=?,claimed_rewards=?,discovered_nodes=?,selected_choices=?,updated_at=?""";
            try (Connection c = ds.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
                long now = System.currentTimeMillis();
                String cr=p.serializeClaimed(), dn=p.serializeNodes(), sc=p.serializeChoices();
                ps.setString(1,p.getProfileId().toString()); ps.setString(2,p.getCategory().name());
                ps.setLong(3,p.getXp()); ps.setInt(4,p.getTier());
                ps.setString(5,cr); ps.setString(6,dn); ps.setString(7,sc); ps.setLong(8,now);
                ps.setLong(9,p.getXp()); ps.setInt(10,p.getTier());
                ps.setString(11,cr); ps.setString(12,dn); ps.setString(13,sc); ps.setLong(14,now);
                ps.executeUpdate();
            } catch (Exception e) { plugin.getLogger().severe("save: " + e.getMessage()); }
        }, exec);
    }

    public void shutdown() { exec.shutdown(); }

    public static DataSource borrowDataSource(SBCollections plugin) {
        try {
            Object api = org.bukkit.Bukkit.getServicesManager().load(com.peropixel.sbcore.api.DatabaseAPI.class);
            if (api == null) return null;
            Class<?> cl = api.getClass();
            while (cl != null) {
                try { Field f = cl.getDeclaredField("mySQLManager"); f.setAccessible(true); Object v = f.get(api);
                    if (v instanceof MySQLManager mg) { plugin.getLogger().info("Borrowed MySQL pool."); return new P(mg); }
                } catch (NoSuchFieldException e) { cl = cl.getSuperclass(); }
            }
        } catch (Exception e) { plugin.getLogger().severe("Pool borrow: " + e.getMessage()); }
        return null;
    }

    private record P(MySQLManager m) implements DataSource {
        public Connection getConnection() throws SQLException { return m.getConnection(); }
        public Connection getConnection(String u,String pw) throws SQLException { return m.getConnection(); }
        public PrintWriter getLogWriter(){return null;} public void setLogWriter(PrintWriter o){}
        public void setLoginTimeout(int s){} public int getLoginTimeout(){return 0;}
        public Logger getParentLogger() throws java.sql.SQLFeatureNotSupportedException{throw new java.sql.SQLFeatureNotSupportedException();}
        public <T> T unwrap(Class<T> i) throws SQLException{throw new SQLException();}
        public boolean isWrapperFor(Class<?> i){return false;}
    }
}
