package com.peropixel.sbprofiles.database;

import com.peropixel.sbprofiles.SBProfiles;
import com.peropixel.sbprofiles.model.Profile;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Owns the {@code sb_profiles} MySQL table and provides async CRUD via a
 * small dedicated worker pool.
 *
 * <p>The {@link DataSource} is supplied by {@link SBCoreDataSourceProxy},
 * which borrows SB-DatabaseCore's HikariCP pool so we never open a second
 * connection pool to the same database.</p>
 */
public class ProfileRepository {

    // ------------------------------------------------------------------
    // SQL
    // ------------------------------------------------------------------
    private static final String CREATE_TABLE = """
            CREATE TABLE IF NOT EXISTS sb_profiles (
                id           INT         NOT NULL AUTO_INCREMENT PRIMARY KEY,
                owner_uuid   VARCHAR(36) NOT NULL,
                slot         INT         NOT NULL,
                name         VARCHAR(32) NOT NULL,
                active       TINYINT(1)  NOT NULL DEFAULT 0,
                created_at   BIGINT      NOT NULL,
                last_used_at BIGINT      NOT NULL,
                saved_world  VARCHAR(64) NULL,
                saved_x      DOUBLE      NOT NULL DEFAULT 0,
                saved_y      DOUBLE      NOT NULL DEFAULT 0,
                saved_z      DOUBLE      NOT NULL DEFAULT 0,
                saved_yaw    FLOAT       NOT NULL DEFAULT 0,
                saved_pitch  FLOAT       NOT NULL DEFAULT 0,
                UNIQUE KEY uq_owner_slot (owner_uuid, slot),
                INDEX idx_owner (owner_uuid)
            ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
            """;

    private static final String SELECT_BY_OWNER =
            "SELECT slot, name, active, created_at, last_used_at, " +
            "saved_world, saved_x, saved_y, saved_z, saved_yaw, saved_pitch " +
            "FROM sb_profiles WHERE owner_uuid = ? ORDER BY slot ASC";

    private static final String SELECT_ACTIVE_SLOT =
            "SELECT slot FROM sb_profiles WHERE owner_uuid = ? AND active = 1 LIMIT 1";

    private static final String INSERT_PROFILE =
            "INSERT INTO sb_profiles " +
            "(owner_uuid, slot, name, active, created_at, last_used_at) " +
            "VALUES (?, ?, ?, 0, ?, ?) " +
            "ON DUPLICATE KEY UPDATE name = VALUES(name)";

    private static final String UPDATE_PROFILE =
            "UPDATE sb_profiles SET name = ?, last_used_at = ?, " +
            "saved_world = ?, saved_x = ?, saved_y = ?, saved_z = ?, " +
            "saved_yaw = ?, saved_pitch = ? " +
            "WHERE owner_uuid = ? AND slot = ?";

    private static final String SET_ACTIVE =
            "UPDATE sb_profiles SET active = (slot = ?) WHERE owner_uuid = ?";

    private static final String DELETE_PROFILE =
            "DELETE FROM sb_profiles WHERE owner_uuid = ? AND slot = ?";

    private static final String DELETE_ALL =
            "DELETE FROM sb_profiles WHERE owner_uuid = ?";

    // ------------------------------------------------------------------
    // Fields
    // ------------------------------------------------------------------
    private final SBProfiles plugin;
    private final DataSource dataSource;
    private final ExecutorService executor;

    public ProfileRepository(SBProfiles plugin, DataSource dataSource) {
        this.plugin     = plugin;
        this.dataSource = dataSource;

        AtomicInteger counter = new AtomicInteger(1);
        ThreadFactory factory = r -> {
            Thread t = new Thread(r, "SB-Profiles-DB-" + counter.getAndIncrement());
            t.setDaemon(true);
            return t;
        };
        this.executor = Executors.newFixedThreadPool(2, factory);
    }

    // ------------------------------------------------------------------
    // Schema
    // ------------------------------------------------------------------
    public void createTable() throws SQLException {
        try (Connection c = dataSource.getConnection();
             Statement s  = c.createStatement()) {
            s.execute(CREATE_TABLE);
            plugin.getLogger().info("sb_profiles table verified.");
        }
    }

    public void shutdown() {
        executor.shutdown();
    }

    // ------------------------------------------------------------------
    // Async CRUD
    // ------------------------------------------------------------------

    public CompletableFuture<List<Profile>> loadProfiles(UUID ownerUuid) {
        return CompletableFuture.supplyAsync(() -> {
            List<Profile> result = new ArrayList<>();
            try (Connection c  = dataSource.getConnection();
                 PreparedStatement ps = c.prepareStatement(SELECT_BY_OWNER)) {

                ps.setString(1, ownerUuid.toString());
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        Profile p = new Profile(
                                ownerUuid,
                                rs.getInt("slot"),
                                rs.getString("name"),
                                rs.getLong("created_at"),
                                rs.getLong("last_used_at")
                        );
                        String w = rs.getString("saved_world");
                        if (w != null) {
                            p.setSavedLocation(w,
                                    rs.getDouble("saved_x"), rs.getDouble("saved_y"),
                                    rs.getDouble("saved_z"), rs.getFloat("saved_yaw"),
                                    rs.getFloat("saved_pitch"));
                        }
                        result.add(p);
                    }
                }
            } catch (SQLException ex) {
                plugin.getLogger().severe("loadProfiles failed for " + ownerUuid + ": " + ex.getMessage());
            }
            return result;
        }, executor);
    }

    public CompletableFuture<Integer> loadActiveSlot(UUID ownerUuid) {
        return CompletableFuture.supplyAsync(() -> {
            try (Connection c  = dataSource.getConnection();
                 PreparedStatement ps = c.prepareStatement(SELECT_ACTIVE_SLOT)) {
                ps.setString(1, ownerUuid.toString());
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) return rs.getInt("slot");
                }
            } catch (SQLException ex) {
                plugin.getLogger().severe("loadActiveSlot failed for " + ownerUuid + ": " + ex.getMessage());
            }
            return 0;
        }, executor);
    }

    public CompletableFuture<Void> insertProfile(Profile profile) {
        return CompletableFuture.runAsync(() -> {
            try (Connection c  = dataSource.getConnection();
                 PreparedStatement ps = c.prepareStatement(INSERT_PROFILE)) {
                ps.setString(1, profile.getOwnerUuid().toString());
                ps.setInt(2,    profile.getSlot());
                ps.setString(3, profile.getName());
                ps.setLong(4,   profile.getCreatedAt());
                ps.setLong(5,   profile.getLastUsedAt());
                ps.executeUpdate();
            } catch (SQLException ex) {
                plugin.getLogger().severe("insertProfile failed for " + profile + ": " + ex.getMessage());
            }
        }, executor);
    }

    public CompletableFuture<Void> updateProfile(Profile profile) {
        return CompletableFuture.runAsync(() -> {
            try (Connection c  = dataSource.getConnection();
                 PreparedStatement ps = c.prepareStatement(UPDATE_PROFILE)) {
                ps.setString(1, profile.getName());
                ps.setLong(2,   profile.getLastUsedAt());
                ps.setString(3, profile.hasSavedLocation() ? profile.getSavedWorld() : null);
                ps.setDouble(4, profile.getSavedX());
                ps.setDouble(5, profile.getSavedY());
                ps.setDouble(6, profile.getSavedZ());
                ps.setFloat(7,  profile.getSavedYaw());
                ps.setFloat(8,  profile.getSavedPitch());
                ps.setString(9, profile.getOwnerUuid().toString());
                ps.setInt(10,   profile.getSlot());
                ps.executeUpdate();
            } catch (SQLException ex) {
                plugin.getLogger().severe("updateProfile failed for " + profile + ": " + ex.getMessage());
            }
        }, executor);
    }

    public CompletableFuture<Void> setActiveSlot(UUID ownerUuid, int slot) {
        return CompletableFuture.runAsync(() -> {
            try (Connection c  = dataSource.getConnection();
                 PreparedStatement ps = c.prepareStatement(SET_ACTIVE)) {
                ps.setInt(1,    slot);
                ps.setString(2, ownerUuid.toString());
                ps.executeUpdate();
            } catch (SQLException ex) {
                plugin.getLogger().severe("setActiveSlot failed for " + ownerUuid + ": " + ex.getMessage());
            }
        }, executor);
    }

    public CompletableFuture<Void> deleteProfile(UUID ownerUuid, int slot) {
        return CompletableFuture.runAsync(() -> {
            try (Connection c  = dataSource.getConnection();
                 PreparedStatement ps = c.prepareStatement(DELETE_PROFILE)) {
                ps.setString(1, ownerUuid.toString());
                ps.setInt(2,    slot);
                ps.executeUpdate();
            } catch (SQLException ex) {
                plugin.getLogger().severe("deleteProfile failed for " + ownerUuid + "/" + slot + ": " + ex.getMessage());
            }
        }, executor);
    }

    public CompletableFuture<Void> deleteAllProfiles(UUID ownerUuid) {
        return CompletableFuture.runAsync(() -> {
            try (Connection c  = dataSource.getConnection();
                 PreparedStatement ps = c.prepareStatement(DELETE_ALL)) {
                ps.setString(1, ownerUuid.toString());
                ps.executeUpdate();
            } catch (SQLException ex) {
                plugin.getLogger().severe("deleteAllProfiles failed for " + ownerUuid + ": " + ex.getMessage());
            }
        }, executor);
    }
}
