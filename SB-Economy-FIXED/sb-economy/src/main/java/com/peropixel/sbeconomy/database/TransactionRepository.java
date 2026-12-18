package com.peropixel.sbeconomy.database;

import com.peropixel.sbeconomy.SBEconomy;
import com.peropixel.sbeconomy.api.EconomyAPI.BalanceEntry;
import com.peropixel.sbeconomy.api.Transaction;

import javax.sql.DataSource;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Manages the {@code sb_economy_transactions} table and the baltop query
 * against SB-Core's {@code players} table. Uses a borrowed DataSource from
 * SB-DatabaseCore's HikariCP pool.
 */
public class TransactionRepository {

    // ------------------------------------------------------------------
    // SQL
    // ------------------------------------------------------------------
    private static final String CREATE_TRANSACTIONS = """
            CREATE TABLE IF NOT EXISTS sb_economy_transactions (
                id             BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
                player_uuid    VARCHAR(36)  NOT NULL,
                actor_uuid     VARCHAR(36)  NULL,
                type           VARCHAR(20)  NOT NULL,
                amount         DOUBLE       NOT NULL,
                balance_before DOUBLE       NOT NULL,
                balance_after  DOUBLE       NOT NULL,
                note           VARCHAR(255) NULL,
                created_at     BIGINT       NOT NULL,
                INDEX idx_player (player_uuid),
                INDEX idx_created (created_at)
            ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
            """;

    private static final String INSERT_TX =
            "INSERT INTO sb_economy_transactions " +
            "(player_uuid, actor_uuid, type, amount, balance_before, balance_after, note, created_at) " +
            "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";

    private static final String SELECT_HISTORY =
            "SELECT id, player_uuid, actor_uuid, type, amount, balance_before, balance_after, note, created_at " +
            "FROM sb_economy_transactions WHERE player_uuid = ? " +
            "ORDER BY created_at DESC LIMIT ?";

    private static final String DELETE_OLD =
            "DELETE FROM sb_economy_transactions WHERE player_uuid = ? " +
            "AND id NOT IN (SELECT id FROM (SELECT id FROM sb_economy_transactions " +
            "WHERE player_uuid = ? ORDER BY created_at DESC LIMIT ?) sub)";

    /** Reads top balances directly from SB-Core's players table. */
    private static final String SELECT_TOP_BALANCES =
            "SELECT uuid, coins FROM players ORDER BY coins DESC LIMIT ?";

    // ------------------------------------------------------------------
    // Fields
    // ------------------------------------------------------------------
    private final SBEconomy plugin;
    private final DataSource dataSource;
    private final ExecutorService executor;

    public TransactionRepository(SBEconomy plugin, DataSource dataSource) {
        this.plugin     = plugin;
        this.dataSource = dataSource;

        AtomicInteger counter = new AtomicInteger(1);
        ThreadFactory factory = r -> {
            Thread t = new Thread(r, "SB-Economy-DB-" + counter.getAndIncrement());
            t.setDaemon(true);
            return t;
        };
        this.executor = Executors.newFixedThreadPool(2, factory);
    }

    // ------------------------------------------------------------------
    // Init
    // ------------------------------------------------------------------

    public void createTable() throws SQLException {
        try (Connection c = dataSource.getConnection();
             Statement s  = c.createStatement()) {
            s.execute(CREATE_TRANSACTIONS);
            plugin.getLogger().info("sb_economy_transactions table verified.");
        }
    }

    public void shutdown() {
        executor.shutdown();
    }

    // ------------------------------------------------------------------
    // Insert transaction
    // ------------------------------------------------------------------

    /**
     * Inserts a transaction record asynchronously. Also prunes old entries
     * if {@code max-history-entries} is configured.
     */
    public CompletableFuture<Long> insertTransaction(Transaction tx) {
        return CompletableFuture.supplyAsync(() -> {
            try (Connection c  = dataSource.getConnection();
                 PreparedStatement ps = c.prepareStatement(INSERT_TX, Statement.RETURN_GENERATED_KEYS)) {

                ps.setString(1, tx.getPlayerUuid().toString());
                if (tx.getActorUuid() != null) {
                    ps.setString(2, tx.getActorUuid().toString());
                } else {
                    ps.setNull(2, Types.VARCHAR);
                }
                ps.setString(3, tx.getType().name());
                ps.setDouble(4, tx.getAmount());
                ps.setDouble(5, tx.getBalanceBefore());
                ps.setDouble(6, tx.getBalanceAfter());
                ps.setString(7, tx.getNote());
                ps.setLong(8,   tx.getTimestamp());
                ps.executeUpdate();

                try (ResultSet keys = ps.getGeneratedKeys()) {
                    long id = keys.next() ? keys.getLong(1) : -1L;

                    if (plugin.getConfig().getBoolean("debug", false)) {
                        plugin.getLogger().info("Transaction logged: " + tx.getType()
                                + " | " + tx.getPlayerUuid() + " | Δ" + tx.getAmount()
                                + " → " + tx.getBalanceAfter());
                    }

                    // Prune old entries if max is configured
                    int maxEntries = plugin.getConfig().getInt("economy.max-history-entries", 50);
                    if (maxEntries > 0) {
                        pruneOldEntries(c, tx.getPlayerUuid(), maxEntries);
                    }

                    return id;
                }
            } catch (SQLException ex) {
                plugin.getLogger().severe("Failed to insert transaction: " + ex.getMessage());
                return -1L;
            }
        }, executor);
    }

    private void pruneOldEntries(Connection c, UUID playerUuid, int max) {
        try (PreparedStatement ps = c.prepareStatement(DELETE_OLD)) {
            String uuidStr = playerUuid.toString();
            ps.setString(1, uuidStr);
            ps.setString(2, uuidStr);
            ps.setInt(3,    max);
            ps.executeUpdate();
        } catch (SQLException ex) {
            plugin.getLogger().warning("Failed to prune old transactions: " + ex.getMessage());
        }
    }

    // ------------------------------------------------------------------
    // Query history
    // ------------------------------------------------------------------

    public CompletableFuture<List<Transaction>> getHistory(UUID playerUuid, int limit) {
        return CompletableFuture.supplyAsync(() -> {
            List<Transaction> result = new ArrayList<>();
            try (Connection c  = dataSource.getConnection();
                 PreparedStatement ps = c.prepareStatement(SELECT_HISTORY)) {

                ps.setString(1, playerUuid.toString());
                ps.setInt(2,    Math.min(limit, 100));

                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        String actorStr = rs.getString("actor_uuid");
                        UUID actorUuid  = actorStr != null ? UUID.fromString(actorStr) : null;

                        result.add(new Transaction(
                                rs.getLong("id"),
                                UUID.fromString(rs.getString("player_uuid")),
                                actorUuid,
                                Transaction.Type.valueOf(rs.getString("type")),
                                rs.getDouble("amount"),
                                rs.getDouble("balance_before"),
                                rs.getDouble("balance_after"),
                                rs.getString("note"),
                                rs.getLong("created_at")
                        ));
                    }
                }
            } catch (SQLException ex) {
                plugin.getLogger().severe("Failed to load transaction history for " + playerUuid + ": " + ex.getMessage());
            }
            return result;
        }, executor);
    }

    // ------------------------------------------------------------------
    // Leaderboard (reads from SB-Core's players table)
    // ------------------------------------------------------------------

    public CompletableFuture<List<BalanceEntry>> getTopBalances(int limit) {
        return CompletableFuture.supplyAsync(() -> {
            List<BalanceEntry> result = new ArrayList<>();
            try (Connection c  = dataSource.getConnection();
                 PreparedStatement ps = c.prepareStatement(SELECT_TOP_BALANCES)) {

                ps.setInt(1, Math.min(limit, 100));
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        UUID uuid    = UUID.fromString(rs.getString("uuid"));
                        double coins = rs.getDouble("coins");
                        // Resolve name from Bukkit's offline player cache
                        String name  = org.bukkit.Bukkit.getOfflinePlayer(uuid).getName();
                        if (name == null) name = uuid.toString().substring(0, 8);
                        result.add(new BalanceEntry(uuid, name, coins));
                    }
                }
            } catch (SQLException ex) {
                plugin.getLogger().severe("Failed to load top balances: " + ex.getMessage());
            }
            return result;
        }, executor);
    }
}
