package com.peropixel.sbcore.database;

import com.google.gson.Gson;
import com.peropixel.sbcore.SBDatabaseCore;
import com.peropixel.sbcore.api.IslandData;
import com.peropixel.sbcore.api.PlayerData;
import com.peropixel.sbcore.failsafe.FailSafeStorage;
import com.peropixel.sbcore.util.DataValidator;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Executes all SQL statements for {@code players} and {@code islands} on a
 * dedicated worker thread pool, never on the main server thread.
 *
 * <h2>Fail-safe behaviour</h2>
 * Every operation is retried up to {@code retry.max-attempts} times (with a
 * {@code retry.delay-ms} pause between attempts) before being considered a
 * failure - this absorbs brief MySQL hiccups (restarts, network blips)
 * transparently.
 *
 * <p>If all retries for a <b>save</b> fail and {@link FailSafeStorage} is
 * enabled, the record is written to local disk instead and left marked
 * dirty so it is retried automatically (by the next auto-save cycle, or by
 * {@code FailSafeRecoveryTask} for offline players). If fail-safe storage is
 * disabled, the failure is logged at SEVERE and the change is lost.</p>
 *
 * <p>If all retries for a player <b>load</b> fail, fail-safe storage is
 * checked for a recent copy of that player's data; if found, it is returned
 * (marked dirty so it resyncs later). Otherwise, fresh defaults are
 * returned and a SEVERE warning is logged, since this could mean a returning
 * player temporarily appears to have no progress.</p>
 *
 * <h2>Validation</h2>
 * Every row read from the database is passed through
 * {@link DataValidator} to repair out-of-range or malformed values before
 * they reach the cache.
 */
public class QueryExecutor {

    @FunctionalInterface
    private interface SqlSupplier<T> {
        T get() throws SQLException;
    }

    private final SBDatabaseCore plugin;
    private final MySQLManager mysql;
    private final ExecutorService executor;
    private final FailSafeStorage failSafe; // nullable if failsafe.enabled = false
    private final Gson gson = new Gson();

    private final int maxAttempts;
    private final long retryDelayMs;

    public QueryExecutor(SBDatabaseCore plugin, MySQLManager mysql, FailSafeStorage failSafe) {
        this.plugin = plugin;
        this.mysql = mysql;
        this.failSafe = failSafe;

        this.maxAttempts = Math.max(1, plugin.getConfig().getInt("retry.max-attempts", 3));
        this.retryDelayMs = Math.max(0, plugin.getConfig().getLong("retry.delay-ms", 1000));

        int poolSize = Math.max(1, plugin.getConfig().getInt("async-pool-size", 4));
        AtomicInteger threadCount = new AtomicInteger(1);
        ThreadFactory factory = runnable -> {
            Thread thread = new Thread(runnable, "SB-DatabaseCore-Worker-" + threadCount.getAndIncrement());
            thread.setDaemon(true);
            return thread;
        };
        this.executor = Executors.newFixedThreadPool(poolSize, factory);
    }

    /**
     * Shuts down the worker pool. Should be called once on
     * {@code onDisable}, after all pending work has completed.
     */
    public void shutdown() {
        executor.shutdown();
    }

    // ------------------------------------------------------------------
    // Retry helper
    // ------------------------------------------------------------------

    /**
     * Runs {@code supplier}, retrying on {@link SQLException} up to
     * {@code maxAttempts} times with {@code retryDelayMs} between attempts.
     *
     * @throws DatabaseUnavailableException if every attempt fails
     */
    private <T> T withRetry(String operation, Object context, SqlSupplier<T> supplier) {
        SQLException last = null;

        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            try {
                return supplier.get();
            } catch (SQLException ex) {
                last = ex;
                String ctx = context != null ? " (" + context + ")" : "";
                plugin.getLogger().warning("[" + operation + "]" + ctx + " attempt " + attempt + "/" + maxAttempts +
                        " failed: " + ex.getMessage());

                if (attempt < maxAttempts) {
                    try {
                        Thread.sleep(retryDelayMs);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        break;
                    }
                }
            }
        }

        throw new DatabaseUnavailableException(operation, last);
    }

    private String rootMessage(DatabaseUnavailableException ex) {
        Throwable cause = ex.getCause();
        return cause != null ? cause.getMessage() : ex.getMessage();
    }

    // ------------------------------------------------------------------
    // Player data
    // ------------------------------------------------------------------

    /**
     * Loads a player's row, or creates a default row if none exists.
     * Falls back to fail-safe storage (or empty defaults) if the database
     * is unreachable after all retries.
     */
    public CompletableFuture<PlayerData> fetchPlayerData(UUID uuid) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                return withRetry("load player", uuid, () -> doFetchPlayer(uuid));
            } catch (DatabaseUnavailableException ex) {
                plugin.getLogger().severe("Database unreachable while loading " + uuid + " after " +
                        maxAttempts + " attempt(s): " + rootMessage(ex));

                if (failSafe != null) {
                    PlayerData cached = failSafe.loadPlayer(uuid);
                    if (cached != null) {
                        plugin.getLogger().warning("Loaded " + uuid + " from local fail-safe storage. " +
                                "Will resync with the database automatically once it's back online.");
                        cached.markDirty();
                        return cached;
                    }
                }

                plugin.getLogger().severe("No fail-safe data available for " + uuid + " - using empty defaults. " +
                        "Consider restricting this player's progress until the database connection is restored!");
                PlayerData fresh = PlayerData.createDefault(uuid);
                fresh.markDirty();
                return fresh;
            }
        }, executor);
    }

    private PlayerData doFetchPlayer(UUID uuid) throws SQLException {
        String select = "SELECT uuid, coins, island_id, skills_data, inventory_data FROM players WHERE uuid = ?";

        try (Connection connection = mysql.getConnection();
             PreparedStatement statement = connection.prepareStatement(select)) {

            statement.setString(1, uuid.toString());

            try (ResultSet rs = statement.executeQuery()) {
                if (rs.next()) {
                    double coins = DataValidator.sanitizeCoins(rs.getDouble("coins"), uuid, plugin.getLogger());
                    Integer islandId = DataValidator.sanitizeIslandId(
                            rs.getObject("island_id") != null ? rs.getInt("island_id") : null,
                            uuid, plugin.getLogger());
                    String skills = DataValidator.sanitizeJsonObject(
                            rs.getString("skills_data"), "skills_data", uuid, plugin.getLogger());
                    String inventory = DataValidator.sanitizeJsonObject(
                            rs.getString("inventory_data"), "inventory_data", uuid, plugin.getLogger());

                    return new PlayerData(uuid, coins, islandId, skills, inventory);
                }
            }

            // No existing record - create and insert a default one
            PlayerData fresh = PlayerData.createDefault(uuid);
            insertDefaultPlayer(connection, fresh);
            return fresh;
        }
    }

    /**
     * Inserts or updates a player's row (upsert) based on the current
     * in-memory values of {@code data}.
     *
     * <p>On success, marks {@code data} clean and deletes any pending
     * fail-safe file. On failure (database unreachable after retries), the
     * record is written to fail-safe storage (if enabled) and left dirty so
     * it is retried automatically.</p>
     */
    public CompletableFuture<Void> savePlayerData(PlayerData data) {
        return CompletableFuture.runAsync(() -> {
            try {
                withRetry("save player", data.getUuid(), () -> {
                    doSavePlayer(data);
                    return null;
                });

                data.markClean();
                data.updateLastSaved();

                if (failSafe != null) {
                    failSafe.deletePlayer(data.getUuid());
                }
            } catch (DatabaseUnavailableException ex) {
                if (failSafe != null) {
                    plugin.getLogger().severe("Database unreachable while saving " + data.getUuid() + " after " +
                            maxAttempts + " attempt(s): " + rootMessage(ex) + " - writing to fail-safe storage.");
                    failSafe.savePlayer(data);
                } else {
                    plugin.getLogger().severe("Database unreachable while saving " + data.getUuid() + " after " +
                            maxAttempts + " attempt(s): " + rootMessage(ex) +
                            " - FAIL-SAFE STORAGE IS DISABLED, THIS CHANGE MAY BE LOST.");
                }
                // Leave dirty=true so the next auto-save cycle retries automatically.
            }
        }, executor);
    }

    private void doSavePlayer(PlayerData data) throws SQLException {
        String upsert = "INSERT INTO players (uuid, coins, island_id, skills_data, inventory_data, updated_at) " +
                "VALUES (?, ?, ?, ?, ?, ?) " +
                "ON DUPLICATE KEY UPDATE coins = ?, island_id = ?, skills_data = ?, inventory_data = ?, updated_at = ?";

        try (Connection connection = mysql.getConnection();
             PreparedStatement statement = connection.prepareStatement(upsert)) {

            long now = System.currentTimeMillis();

            statement.setString(1, data.getUuid().toString());
            statement.setDouble(2, data.getCoins());
            setNullableInt(statement, 3, data.getIslandId());
            statement.setString(4, data.getSkillsData());
            statement.setString(5, data.getInventoryData());
            statement.setLong(6, now);

            statement.setDouble(7, data.getCoins());
            setNullableInt(statement, 8, data.getIslandId());
            statement.setString(9, data.getSkillsData());
            statement.setString(10, data.getInventoryData());
            statement.setLong(11, now);

            statement.executeUpdate();
        }
    }

    private void insertDefaultPlayer(Connection connection, PlayerData data) throws SQLException {
        String insert = "INSERT IGNORE INTO players (uuid, coins, island_id, skills_data, inventory_data, updated_at) " +
                "VALUES (?, ?, ?, ?, ?, ?)";

        try (PreparedStatement statement = connection.prepareStatement(insert)) {
            statement.setString(1, data.getUuid().toString());
            statement.setDouble(2, data.getCoins());
            setNullableInt(statement, 3, data.getIslandId());
            statement.setString(4, data.getSkillsData());
            statement.setString(5, data.getInventoryData());
            statement.setLong(6, System.currentTimeMillis());
            statement.executeUpdate();
        }
    }

    // ------------------------------------------------------------------
    // Island data
    // ------------------------------------------------------------------

    public CompletableFuture<Optional<IslandData>> fetchIslandById(int islandId) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                return withRetry("load island", islandId, () -> doFetchIslandById(islandId));
            } catch (DatabaseUnavailableException ex) {
                plugin.getLogger().severe("Database unreachable while loading island " + islandId + ": " + rootMessage(ex));
                return Optional.<IslandData>empty();
            }
        }, executor);
    }

    private Optional<IslandData> doFetchIslandById(int islandId) throws SQLException {
        String select = "SELECT id, owner_uuid, members, level, size, island_data FROM islands WHERE id = ?";

        try (Connection connection = mysql.getConnection();
             PreparedStatement statement = connection.prepareStatement(select)) {

            statement.setInt(1, islandId);

            try (ResultSet rs = statement.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapIsland(rs));
                }
            }
            return Optional.empty();
        }
    }

    public CompletableFuture<Optional<IslandData>> fetchIslandByOwner(UUID ownerUuid) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                return withRetry("load island by owner", ownerUuid, () -> doFetchIslandByOwner(ownerUuid));
            } catch (DatabaseUnavailableException ex) {
                plugin.getLogger().severe("Database unreachable while loading island for owner " + ownerUuid + ": " + rootMessage(ex));
                return Optional.<IslandData>empty();
            }
        }, executor);
    }

    private Optional<IslandData> doFetchIslandByOwner(UUID ownerUuid) throws SQLException {
        String select = "SELECT id, owner_uuid, members, level, size, island_data FROM islands WHERE owner_uuid = ? LIMIT 1";

        try (Connection connection = mysql.getConnection();
             PreparedStatement statement = connection.prepareStatement(select)) {

            statement.setString(1, ownerUuid.toString());

            try (ResultSet rs = statement.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapIsland(rs));
                }
            }
            return Optional.empty();
        }
    }

    /**
     * Inserts a brand-new island row and returns the resulting
     * {@link IslandData} populated with its generated ID.
     * Returns {@code null} if the database is unreachable after retries -
     * island creation has no fail-safe fallback since a new auto-increment
     * ID cannot be reserved offline.
     */
    public CompletableFuture<IslandData> insertIsland(UUID ownerUuid, int level, int size) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                return withRetry("create island", ownerUuid, () -> doInsertIsland(ownerUuid, level, size));
            } catch (DatabaseUnavailableException ex) {
                plugin.getLogger().severe("Database unreachable while creating island for " + ownerUuid + " after " +
                        maxAttempts + " attempt(s): " + rootMessage(ex));
                return null;
            }
        }, executor);
    }

    private IslandData doInsertIsland(UUID ownerUuid, int level, int size) throws SQLException {
        String insert = "INSERT INTO islands (owner_uuid, members, level, size, island_data, updated_at) VALUES (?, '[]', ?, ?, '{}', ?)";

        try (Connection connection = mysql.getConnection();
             PreparedStatement statement = connection.prepareStatement(insert, Statement.RETURN_GENERATED_KEYS)) {

            statement.setString(1, ownerUuid.toString());
            statement.setInt(2, level);
            statement.setInt(3, size);
            statement.setLong(4, System.currentTimeMillis());
            statement.executeUpdate();

            int id = -1;
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    id = keys.getInt(1);
                }
            }
            if (id <= 0) {
                try (Statement lookup = connection.createStatement();
                     ResultSet rs = lookup.executeQuery("SELECT LAST_INSERT_ID()")) {
                    if (rs.next()) id = rs.getInt(1);
                }
            }
            if (id <= 0) {
                throw new SQLException("Island insert succeeded but no generated id was returned.");
            }
            return new IslandData(id, ownerUuid, new ArrayList<>(), level, size, "{}");
        }
    }

    /**
     * Persists changes to an existing island. On failure (database
     * unreachable after retries), the record is written to fail-safe
     * storage (if enabled) and left dirty so it is retried automatically by
     * {@code FailSafeRecoveryTask}.
     */
    public CompletableFuture<Void> saveIsland(IslandData island) {
        return CompletableFuture.runAsync(() -> {
            try {
                withRetry("save island", island.getId(), () -> {
                    doSaveIsland(island);
                    return null;
                });

                island.markClean();

                if (failSafe != null) {
                    failSafe.deleteIsland(island.getId());
                }
            } catch (DatabaseUnavailableException ex) {
                if (failSafe != null) {
                    plugin.getLogger().severe("Database unreachable while saving island " + island.getId() + " after " +
                            maxAttempts + " attempt(s): " + rootMessage(ex) + " - writing to fail-safe storage.");
                    failSafe.saveIsland(island);
                } else {
                    plugin.getLogger().severe("Database unreachable while saving island " + island.getId() + " after " +
                            maxAttempts + " attempt(s): " + rootMessage(ex) +
                            " - FAIL-SAFE STORAGE IS DISABLED, THIS CHANGE MAY BE LOST.");
                }
            }
        }, executor);
    }

    private void doSaveIsland(IslandData island) throws SQLException {
        String update = "UPDATE islands SET owner_uuid = ?, members = ?, level = ?, size = ?, island_data = ?, updated_at = ? WHERE id = ?";

        try (Connection connection = mysql.getConnection();
             PreparedStatement statement = connection.prepareStatement(update)) {

            statement.setString(1, island.getOwnerUuid().toString());
            statement.setString(2, membersToJson(island.getMembers()));
            statement.setInt(3, island.getLevel());
            statement.setInt(4, island.getSize());
            statement.setString(5, island.getExtraData());
            statement.setLong(6, System.currentTimeMillis());
            statement.setInt(7, island.getId());
            statement.executeUpdate();
        }
    }

    public CompletableFuture<Boolean> deleteIsland(int islandId) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                return withRetry("delete island", islandId, () -> doDeleteIsland(islandId));
            } catch (DatabaseUnavailableException ex) {
                plugin.getLogger().severe("Database unreachable while deleting island " + islandId + " after " +
                        maxAttempts + " attempt(s): " + rootMessage(ex));
                return false;
            }
        }, executor);
    }

    private boolean doDeleteIsland(int islandId) throws SQLException {
        String delete = "DELETE FROM islands WHERE id = ?";

        try (Connection connection = mysql.getConnection();
             PreparedStatement statement = connection.prepareStatement(delete)) {

            statement.setInt(1, islandId);
            return statement.executeUpdate() > 0;
        }
    }

    /**
     * Loads the top islands ordered by level (descending), then size
     * (descending) as a tie-breaker. Used for leaderboard-style features
     * (e.g. SB-Islands' {@code /is top}).
     *
     * @param limit maximum number of islands to return (capped at 100)
     * @return a future completing with the results, or an empty list if the
     * database is unreachable after retries
     */
    public CompletableFuture<List<IslandData>> fetchTopIslands(int limit) {
        int cappedLimit = Math.max(1, Math.min(limit, 100));

        return CompletableFuture.supplyAsync(() -> {
            try {
                return withRetry("load top islands", cappedLimit, () -> doFetchTopIslands(cappedLimit));
            } catch (DatabaseUnavailableException ex) {
                plugin.getLogger().severe("Database unreachable while loading top islands: " + rootMessage(ex));
                return List.<IslandData>of();
            }
        }, executor);
    }

    private List<IslandData> doFetchTopIslands(int limit) throws SQLException {
        String select = "SELECT id, owner_uuid, members, level, size, island_data FROM islands " +
                "ORDER BY level DESC, size DESC LIMIT ?";

        List<IslandData> results = new ArrayList<>();

        try (Connection connection = mysql.getConnection();
             PreparedStatement statement = connection.prepareStatement(select)) {

            statement.setInt(1, limit);

            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    results.add(mapIsland(rs));
                }
            }
        }

        return results;
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private IslandData mapIsland(ResultSet rs) throws SQLException {
        int id = rs.getInt("id");
        UUID owner = UUID.fromString(rs.getString("owner_uuid"));
        List<UUID> members = jsonToMembers(rs.getString("members"));
        int level = DataValidator.sanitizeLevel(rs.getInt("level"), id, plugin.getLogger());
        int size = DataValidator.sanitizeSize(rs.getInt("size"), id, plugin.getLogger());
        String extraData = DataValidator.sanitizeJsonObject(rs.getString("island_data"), "island_data", id, plugin.getLogger());
        return new IslandData(id, owner, members, level, size, extraData);
    }

    private void setNullableInt(PreparedStatement statement, int index, Integer value) throws SQLException {
        if (value != null) {
            statement.setInt(index, value);
        } else {
            statement.setNull(index, Types.INTEGER);
        }
    }

    private String membersToJson(List<UUID> members) {
        List<String> raw = new ArrayList<>(members.size());
        for (UUID uuid : members) {
            raw.add(uuid.toString());
        }
        return gson.toJson(raw);
    }

    private List<UUID> jsonToMembers(String json) {
        List<UUID> result = new ArrayList<>();
        if (json == null || json.isBlank()) {
            return result;
        }
        try {
            String[] raw = gson.fromJson(json, String[].class);
            if (raw != null) {
                for (String s : raw) {
                    try {
                        result.add(UUID.fromString(s));
                    } catch (IllegalArgumentException ex) {
                        plugin.getLogger().warning("Skipping invalid member UUID '" + s + "' in island data: " + ex.getMessage());
                    }
                }
            }
        } catch (Exception ex) {
            plugin.getLogger().warning("Failed to parse island members JSON '" + json + "': " + ex.getMessage());
        }
        return result;
    }
}
