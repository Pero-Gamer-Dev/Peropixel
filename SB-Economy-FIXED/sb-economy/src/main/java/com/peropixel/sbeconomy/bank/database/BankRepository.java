package com.peropixel.sbeconomy.bank.database;

import com.peropixel.sbeconomy.SBEconomy;
import com.peropixel.sbeconomy.bank.model.ActiveLoan;
import com.peropixel.sbeconomy.bank.model.BankAccount;
import com.peropixel.sbeconomy.bank.model.LoanTier;

import javax.sql.DataSource;
import java.sql.*;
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
 * Async data access for bank accounts and loans.
 * Borrows SB-Core's HikariCP pool via the same {@link DataSource} proxy.
 */
public class BankRepository {

    // ------------------------------------------------------------------
    // DDL
    // ------------------------------------------------------------------
    private static final String CREATE_ACCOUNTS = """
            CREATE TABLE IF NOT EXISTS sb_bank_accounts (
                player_uuid    VARCHAR(36) NOT NULL PRIMARY KEY,
                balance        DOUBLE      NOT NULL DEFAULT 0,
                upgrade_level  INT         NOT NULL DEFAULT 0,
                created_at     BIGINT      NOT NULL,
                updated_at     BIGINT      NOT NULL
            ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
            """;

    private static final String CREATE_LOANS = """
            CREATE TABLE IF NOT EXISTS sb_bank_loans (
                id               BIGINT      NOT NULL AUTO_INCREMENT PRIMARY KEY,
                player_uuid      VARCHAR(36) NOT NULL UNIQUE,
                tier             VARCHAR(20) NOT NULL,
                principal        DOUBLE      NOT NULL,
                accrued_interest DOUBLE      NOT NULL DEFAULT 0,
                taken_at         BIGINT      NOT NULL,
                last_interest_at BIGINT      NOT NULL,
                INDEX idx_loan_player (player_uuid)
            ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
            """;

    // ------------------------------------------------------------------
    // Accounts
    // ------------------------------------------------------------------
    private static final String SELECT_ACCOUNT =
            "SELECT balance, upgrade_level, created_at, updated_at " +
            "FROM sb_bank_accounts WHERE player_uuid = ?";

    private static final String UPSERT_ACCOUNT =
            "INSERT INTO sb_bank_accounts (player_uuid, balance, upgrade_level, created_at, updated_at) " +
            "VALUES (?, ?, ?, ?, ?) " +
            "ON DUPLICATE KEY UPDATE balance = ?, upgrade_level = ?, updated_at = ?";

    // ------------------------------------------------------------------
    // Loans
    // ------------------------------------------------------------------
    private static final String SELECT_LOAN =
            "SELECT id, tier, principal, accrued_interest, taken_at, last_interest_at " +
            "FROM sb_bank_loans WHERE player_uuid = ?";

    private static final String INSERT_LOAN =
            "INSERT INTO sb_bank_loans " +
            "(player_uuid, tier, principal, accrued_interest, taken_at, last_interest_at) " +
            "VALUES (?, ?, ?, 0, ?, ?)";

    private static final String UPDATE_LOAN_INTEREST =
            "UPDATE sb_bank_loans SET accrued_interest = ?, last_interest_at = ? " +
            "WHERE player_uuid = ?";

    private static final String DELETE_LOAN =
            "DELETE FROM sb_bank_loans WHERE player_uuid = ?";

    private static final String SELECT_ALL_LOANS =
            "SELECT player_uuid, id, tier, principal, accrued_interest, taken_at, last_interest_at " +
            "FROM sb_bank_loans";

    // ------------------------------------------------------------------
    // Fields
    // ------------------------------------------------------------------
    private final SBEconomy      plugin;
    private final DataSource     dataSource;
    private final ExecutorService executor;

    public BankRepository(SBEconomy plugin, DataSource dataSource) {
        this.plugin     = plugin;
        this.dataSource = dataSource;

        AtomicInteger counter = new AtomicInteger(1);
        ThreadFactory factory = r -> {
            Thread t = new Thread(r, "SB-Bank-DB-" + counter.getAndIncrement());
            t.setDaemon(true);
            return t;
        };
        this.executor = Executors.newFixedThreadPool(2, factory);
    }

    // ------------------------------------------------------------------
    // Init
    // ------------------------------------------------------------------

    public void createTables() throws SQLException {
        try (Connection c = dataSource.getConnection();
             Statement s  = c.createStatement()) {
            s.execute(CREATE_ACCOUNTS);
            s.execute(CREATE_LOANS);
            plugin.getLogger().info("Bank tables verified.");
        }
    }

    public void shutdown() { executor.shutdown(); }

    // ------------------------------------------------------------------
    // Account CRUD
    // ------------------------------------------------------------------

    public CompletableFuture<Optional<BankAccount>> loadAccount(UUID uuid) {
        return CompletableFuture.supplyAsync(() -> {
            try (Connection c  = dataSource.getConnection();
                 PreparedStatement ps = c.prepareStatement(SELECT_ACCOUNT)) {
                ps.setString(1, uuid.toString());
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        return Optional.of(new BankAccount(
                                uuid,
                                rs.getDouble("balance"),
                                rs.getInt("upgrade_level"),
                                rs.getLong("created_at"),
                                rs.getLong("updated_at")
                        ));
                    }
                }
            } catch (SQLException ex) {
                plugin.getLogger().severe("loadAccount failed for " + uuid + ": " + ex.getMessage());
            }
            return Optional.<BankAccount>empty();
        }, executor);
    }

    public CompletableFuture<Void> saveAccount(BankAccount account) {
        return CompletableFuture.runAsync(() -> {
            try (Connection c  = dataSource.getConnection();
                 PreparedStatement ps = c.prepareStatement(UPSERT_ACCOUNT)) {
                ps.setString(1, account.getPlayerUuid().toString());
                ps.setDouble(2, account.getBalance());
                ps.setInt(3,    account.getUpgradeLevel());
                ps.setLong(4,   account.getCreatedAt());
                ps.setLong(5,   account.getUpdatedAt());
                // ON DUPLICATE KEY UPDATE
                ps.setDouble(6, account.getBalance());
                ps.setInt(7,    account.getUpgradeLevel());
                ps.setLong(8,   account.getUpdatedAt());
                ps.executeUpdate();
            } catch (SQLException ex) {
                plugin.getLogger().severe("saveAccount failed for " + account.getPlayerUuid() + ": " + ex.getMessage());
            }
        }, executor);
    }

    // ------------------------------------------------------------------
    // Loan CRUD
    // ------------------------------------------------------------------

    public CompletableFuture<Optional<ActiveLoan>> loadLoan(UUID uuid) {
        return CompletableFuture.supplyAsync(() -> {
            try (Connection c  = dataSource.getConnection();
                 PreparedStatement ps = c.prepareStatement(SELECT_LOAN)) {
                ps.setString(1, uuid.toString());
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        return Optional.of(new ActiveLoan(
                                rs.getLong("id"),
                                uuid,
                                LoanTier.valueOf(rs.getString("tier")),
                                rs.getDouble("principal"),
                                rs.getDouble("accrued_interest"),
                                rs.getLong("taken_at"),
                                rs.getLong("last_interest_at")
                        ));
                    }
                }
            } catch (SQLException ex) {
                plugin.getLogger().severe("loadLoan failed for " + uuid + ": " + ex.getMessage());
            }
            return Optional.<ActiveLoan>empty();
        }, executor);
    }

    public CompletableFuture<Void> insertLoan(UUID uuid, LoanTier tier,
                                               double principal, long takenAt) {
        return CompletableFuture.runAsync(() -> {
            try (Connection c  = dataSource.getConnection();
                 PreparedStatement ps = c.prepareStatement(INSERT_LOAN)) {
                ps.setString(1, uuid.toString());
                ps.setString(2, tier.name());
                ps.setDouble(3, principal);
                ps.setLong(4,   takenAt);
                ps.setLong(5,   takenAt);
                ps.executeUpdate();
            } catch (SQLException ex) {
                plugin.getLogger().severe("insertLoan failed for " + uuid + ": " + ex.getMessage());
            }
        }, executor);
    }

    public CompletableFuture<Void> updateLoanInterest(UUID uuid,
                                                       double accruedInterest,
                                                       long lastInterestAt) {
        return CompletableFuture.runAsync(() -> {
            try (Connection c  = dataSource.getConnection();
                 PreparedStatement ps = c.prepareStatement(UPDATE_LOAN_INTEREST)) {
                ps.setDouble(1, accruedInterest);
                ps.setLong(2,   lastInterestAt);
                ps.setString(3, uuid.toString());
                ps.executeUpdate();
            } catch (SQLException ex) {
                plugin.getLogger().severe("updateLoanInterest failed for " + uuid + ": " + ex.getMessage());
            }
        }, executor);
    }

    public CompletableFuture<Void> deleteLoan(UUID uuid) {
        return CompletableFuture.runAsync(() -> {
            try (Connection c  = dataSource.getConnection();
                 PreparedStatement ps = c.prepareStatement(DELETE_LOAN)) {
                ps.setString(1, uuid.toString());
                ps.executeUpdate();
            } catch (SQLException ex) {
                plugin.getLogger().severe("deleteLoan failed for " + uuid + ": " + ex.getMessage());
            }
        }, executor);
    }

    /** Loads all active loans — used by the daily interest scheduler. */
    public CompletableFuture<List<ActiveLoan>> loadAllLoans() {
        return CompletableFuture.supplyAsync(() -> {
            List<ActiveLoan> result = new ArrayList<>();
            try (Connection c = dataSource.getConnection();
                 PreparedStatement ps = c.prepareStatement(SELECT_ALL_LOANS);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.add(new ActiveLoan(
                            rs.getLong("id"),
                            UUID.fromString(rs.getString("player_uuid")),
                            LoanTier.valueOf(rs.getString("tier")),
                            rs.getDouble("principal"),
                            rs.getDouble("accrued_interest"),
                            rs.getLong("taken_at"),
                            rs.getLong("last_interest_at")
                    ));
                }
            } catch (SQLException ex) {
                plugin.getLogger().severe("loadAllLoans failed: " + ex.getMessage());
            }
            return result;
        }, executor);
    }
}
