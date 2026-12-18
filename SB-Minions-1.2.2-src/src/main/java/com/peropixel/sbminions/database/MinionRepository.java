package com.peropixel.sbminions.database;

import com.peropixel.sbcore.database.MySQLManager;
import com.peropixel.sbminions.SBMinions;
import com.peropixel.sbminions.model.*;

import javax.sql.DataSource;
import java.lang.reflect.Field;
import java.sql.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

/** Owns the {@code sb_minions} table. Full async CRUD using SB-Core's pool. */
public class MinionRepository {

    private static final String CREATE_TABLE = """
        CREATE TABLE IF NOT EXISTS sb_minions (
            minion_id         VARCHAR(36)  NOT NULL PRIMARY KEY,
            owner_uuid        VARCHAR(36)  NOT NULL,
            island_owner_uuid VARCHAR(36)  NOT NULL,
            type              VARCHAR(40)  NOT NULL,
            tier              INT          NOT NULL DEFAULT 1,
            level             INT          NOT NULL DEFAULT 1,
            intelligence      INT          NOT NULL DEFAULT 0,
            energy            INT          NOT NULL DEFAULT 1000,
            behavior_mode     VARCHAR(20)  NOT NULL DEFAULT 'BALANCED',
            storage_data      LONGTEXT     NOT NULL DEFAULT '{}',
            installed_modules TEXT         NOT NULL DEFAULT '',
            module_slots      INT          NOT NULL DEFAULT 0,
            world_name        VARCHAR(64)  NOT NULL,
            block_x           INT          NOT NULL,
            block_y           INT          NOT NULL,
            block_z           INT          NOT NULL,
            created_at        BIGINT       NOT NULL,
            updated_at        BIGINT       NOT NULL,
            INDEX idx_owner   (owner_uuid),
            INDEX idx_island  (island_owner_uuid)
        ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
        """;

    private static final String UPSERT =
        "INSERT INTO sb_minions (minion_id,owner_uuid,island_owner_uuid,type,tier,level," +
        "intelligence,energy,behavior_mode,storage_data,installed_modules,module_slots," +
        "world_name,block_x,block_y,block_z,created_at,updated_at) " +
        "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?) " +
        "ON DUPLICATE KEY UPDATE tier=?,level=?,intelligence=?,energy=?,behavior_mode=?," +
        "storage_data=?,installed_modules=?,module_slots=?,updated_at=?";

    private static final String SELECT_BY_OWNER  = "SELECT * FROM sb_minions WHERE owner_uuid = ?";
    private static final String SELECT_BY_ISLAND = "SELECT * FROM sb_minions WHERE island_owner_uuid = ?";
    private static final String SELECT_BY_ID     = "SELECT * FROM sb_minions WHERE minion_id = ?";
    private static final String DELETE_ONE       = "DELETE FROM sb_minions WHERE minion_id = ?";
    private static final String DELETE_BY_OWNER  = "DELETE FROM sb_minions WHERE owner_uuid = ?";

    private final SBMinions plugin;
    private final DataSource dataSource;
    private final ExecutorService executor;

    public MinionRepository(SBMinions plugin, DataSource dataSource) {
        this.plugin     = plugin;
        this.dataSource = dataSource;
        AtomicInteger c = new AtomicInteger(1);
        this.executor = Executors.newFixedThreadPool(3,
                r -> { Thread t = new Thread(r, "SB-Minions-DB-" + c.getAndIncrement()); t.setDaemon(true); return t; });
    }

    public void createTable() throws SQLException {
        try (Connection c = dataSource.getConnection(); Statement s = c.createStatement()) {
            s.execute(CREATE_TABLE);
            plugin.getLogger().info("sb_minions table verified.");
        }
    }

    public void shutdown() { executor.shutdown(); }

    public CompletableFuture<Void> save(MinionInstance m) {
        return CompletableFuture.runAsync(() -> {
            try (Connection c = dataSource.getConnection();
                 PreparedStatement ps = c.prepareStatement(UPSERT)) {
                long now = System.currentTimeMillis();
                int defaultCap = plugin.getConfig().getInt("minions.default-storage-capacity", 15);
                String modules = serializeModules(m.getInstalledModules());
                String storageJson = m.getStorage().toJson();

                ps.setString(1,  m.getMinionId());
                ps.setString(2,  m.getOwnerUuid().toString());
                ps.setString(3,  m.getIslandOwnerUuid().toString());
                ps.setString(4,  m.getType().name());
                ps.setInt(5,     m.getTier());
                ps.setInt(6,     m.getLevel());
                ps.setInt(7,     m.getIntelligence());
                ps.setInt(8,     m.getEnergy());
                ps.setString(9,  m.getBehaviorMode().name());
                ps.setString(10, storageJson);
                ps.setString(11, modules);
                ps.setInt(12,    m.getModuleSlots());
                ps.setString(13, m.getWorldName());
                ps.setInt(14,    m.getBlockX());
                ps.setInt(15,    m.getBlockY());
                ps.setInt(16,    m.getBlockZ());
                ps.setLong(17,   now);
                ps.setLong(18,   now);
                // ON DUPLICATE KEY UPDATE
                ps.setInt(19,    m.getTier());
                ps.setInt(20,    m.getLevel());
                ps.setInt(21,    m.getIntelligence());
                ps.setInt(22,    m.getEnergy());
                ps.setString(23, m.getBehaviorMode().name());
                ps.setString(24, storageJson);
                ps.setString(25, modules);
                ps.setInt(26,    m.getModuleSlots());
                ps.setLong(27,   now);
                ps.executeUpdate();
                m.markClean();
            } catch (SQLException ex) {
                plugin.getLogger().severe("Failed to save minion " + m.getMinionId() + ": " + ex.getMessage());
            }
        }, executor);
    }

    public CompletableFuture<List<MinionInstance>> loadByOwner(UUID uuid) {
        return CompletableFuture.supplyAsync(() -> query(SELECT_BY_OWNER, uuid.toString()), executor);
    }

    public CompletableFuture<List<MinionInstance>> loadByIsland(UUID uuid) {
        return CompletableFuture.supplyAsync(() -> query(SELECT_BY_ISLAND, uuid.toString()), executor);
    }

    public CompletableFuture<Optional<MinionInstance>> loadById(String id) {
        return CompletableFuture.supplyAsync(() -> {
            List<MinionInstance> r = query(SELECT_BY_ID, id);
            return r.isEmpty() ? Optional.empty() : Optional.of(r.get(0));
        }, executor);
    }

    public CompletableFuture<Void> delete(String id) {
        return CompletableFuture.runAsync(() -> {
            try (Connection c = dataSource.getConnection();
                 PreparedStatement ps = c.prepareStatement(DELETE_ONE)) {
                ps.setString(1, id); ps.executeUpdate();
            } catch (SQLException ex) {
                plugin.getLogger().severe("Failed to delete minion " + id + ": " + ex.getMessage());
            }
        }, executor);
    }

    public CompletableFuture<Void> deleteByOwner(UUID uuid) {
        return CompletableFuture.runAsync(() -> {
            try (Connection c = dataSource.getConnection();
                 PreparedStatement ps = c.prepareStatement(DELETE_BY_OWNER)) {
                ps.setString(1, uuid.toString()); ps.executeUpdate();
            } catch (SQLException ex) {
                plugin.getLogger().severe("Failed to delete minions for " + uuid + ": " + ex.getMessage());
            }
        }, executor);
    }

    private List<MinionInstance> query(String sql, String param) {
        List<MinionInstance> results = new ArrayList<>();
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, param);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    MinionInstance m = map(rs);
                    if (m != null) results.add(m);
                }
            }
        } catch (SQLException ex) {
            plugin.getLogger().severe("Query failed: " + ex.getMessage());
        }
        return results;
    }

    private MinionInstance map(ResultSet rs) {
        try {
            MinionType type;
            try { type = MinionType.valueOf(rs.getString("type")); }
            catch (IllegalArgumentException ex) { return null; }

            int cap = plugin.getConfig().getInt("minions.default-storage-capacity", 15);
            MinionStorage storage = MinionStorage.fromJson(rs.getString("storage_data"), cap);
            Set<MinionUpgradeModule> modules = deserializeModules(rs.getString("installed_modules"));

            return new MinionInstance(
                rs.getString("minion_id"),
                UUID.fromString(rs.getString("owner_uuid")),
                UUID.fromString(rs.getString("island_owner_uuid")),
                type,
                rs.getInt("tier"), rs.getInt("level"), rs.getInt("intelligence"), rs.getInt("energy"),
                parseBehaviorMode(rs.getString("behavior_mode")),
                storage, modules, rs.getInt("module_slots"),
                rs.getString("world_name"),
                rs.getInt("block_x"), rs.getInt("block_y"), rs.getInt("block_z")
            );
        } catch (Exception ex) {
            plugin.getLogger().severe("Row mapping failed: " + ex.getMessage());
            return null;
        }
    }

    private BehaviorMode parseBehaviorMode(String s) {
        try { return BehaviorMode.valueOf(s); } catch (Exception e) { return BehaviorMode.BALANCED; }
    }

    private String serializeModules(Set<MinionUpgradeModule> modules) {
        if (modules == null || modules.isEmpty()) return "";
        StringBuilder sb = new StringBuilder();
        for (MinionUpgradeModule m : modules) { if (sb.length() > 0) sb.append(","); sb.append(m.name()); }
        return sb.toString();
    }

    private Set<MinionUpgradeModule> deserializeModules(String raw) {
        Set<MinionUpgradeModule> set = EnumSet.noneOf(MinionUpgradeModule.class);
        if (raw == null || raw.isBlank()) return set;
        for (String n : raw.split(",")) { try { set.add(MinionUpgradeModule.valueOf(n.trim())); } catch (IllegalArgumentException ignored) {} }
        return set;
    }

    public static DataSource borrowDataSource(SBMinions plugin) {
        try {
            Object api = org.bukkit.Bukkit.getServicesManager()
                    .load(com.peropixel.sbcore.api.DatabaseAPI.class);
            if (api == null) return null;
            Class<?> clazz = api.getClass();
            while (clazz != null) {
                try {
                    Field f = clazz.getDeclaredField("mySQLManager");
                    f.setAccessible(true);
                    Object v = f.get(api);
                    if (v instanceof MySQLManager mgr) {
                        plugin.getLogger().info("Borrowed MySQL pool from SB-DatabaseCore.");
                        return new SBCoreDataSourceProxy(mgr);
                    }
                } catch (NoSuchFieldException ignored) { clazz = clazz.getSuperclass(); }
            }
        } catch (Exception ex) { plugin.getLogger().severe("Pool borrow failed: " + ex.getMessage()); }
        return null;
    }
}
