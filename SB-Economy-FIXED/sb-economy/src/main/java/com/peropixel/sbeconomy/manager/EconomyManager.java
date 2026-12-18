package com.peropixel.sbeconomy.manager;

import com.peropixel.sbcore.api.DatabaseAPI;
import com.peropixel.sbcore.api.SBCoreProvider;
import com.peropixel.sbeconomy.SBEconomy;
import com.peropixel.sbeconomy.api.EconomyAPI;
import com.peropixel.sbeconomy.api.EconomyResponse;
import com.peropixel.sbeconomy.api.EconomyResponse.FailReason;
import com.peropixel.sbeconomy.api.Transaction;
import com.peropixel.sbeconomy.api.Transaction.Type;
import com.peropixel.sbeconomy.database.TransactionRepository;
import org.bukkit.Bukkit;

import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Core implementation of {@link EconomyAPI}.
 *
 * <h2>Design</h2>
 * All balance reads and writes go through SB-DatabaseCore's cached
 * convenience methods ({@code getCoins}, {@code addCoins}, {@code removeCoins},
 * {@code setCoins}). SB-Economy adds on top:
 * <ul>
 *   <li>Input validation (positive amount, max balance, min transaction)</li>
 *   <li>Atomic pay (withdraw sender → deposit receiver in one lock-step)</li>
 *   <li>Async transaction logging via {@link TransactionRepository}</li>
 *   <li>A public {@link EconomyAPI} interface registered in the ServicesManager</li>
 * </ul>
 *
 * <h2>Threading</h2>
 * Sync methods call SB-Core on the main thread (required by SB-Core's
 * convenience API). Async variants schedule the sync call back on the main
 * thread via {@code Bukkit.getScheduler().callSyncMethod} and complete the
 * future off-thread.
 */
public class EconomyManager implements EconomyAPI {

    private final SBEconomy plugin;
    private final TransactionRepository txRepo;
    private final NumberFormat numFmt = NumberFormat.getNumberInstance(Locale.US);

    public EconomyManager(SBEconomy plugin, TransactionRepository txRepo) {
        this.plugin = plugin;
        this.txRepo = txRepo;
        numFmt.setMinimumFractionDigits(2);
        numFmt.setMaximumFractionDigits(2);
    }

    // ------------------------------------------------------------------
    // Currency metadata
    // ------------------------------------------------------------------

    @Override
    public String getCurrencyName() {
        return plugin.getConfig().getString("economy.currency-name", "Coin");
    }

    @Override
    public String getCurrencyNamePlural() {
        return plugin.getConfig().getString("economy.currency-name-plural", "Coins");
    }

    @Override
    public String getCurrencySymbol() {
        return plugin.getConfig().getString("economy.currency-symbol", "🪙");
    }

    @Override
    public String format(double amount) {
        String symbol = getCurrencySymbol();
        String name   = amount == 1.0 ? getCurrencyName() : getCurrencyNamePlural();
        return (symbol.isEmpty() ? "" : symbol + " ") + numFmt.format(amount) + " " + name;
    }

    // ------------------------------------------------------------------
    // Balance queries
    // ------------------------------------------------------------------

    @Override
    public double getBalance(UUID uuid) {
        DatabaseAPI db = db();
        if (db == null) return 0.0;
        return db.getCoins(uuid);
    }

    @Override
    public boolean has(UUID uuid, double amount) {
        return getBalance(uuid) >= amount;
    }

    @Override
    public boolean isLoaded(UUID uuid) {
        DatabaseAPI db = db();
        return db != null && db.isLoaded(uuid);
    }

    // ------------------------------------------------------------------
    // Sync balance modification (main thread only)
    // ------------------------------------------------------------------

    @Override
    public EconomyResponse deposit(UUID uuid, double amount, String note, UUID actor) {
        DatabaseAPI db = db();
        if (db == null) return EconomyResponse.failure(FailReason.INTERNAL_ERROR);
        if (!db.isLoaded(uuid)) return EconomyResponse.failure(FailReason.NOT_LOADED);

        EconomyResponse validation = validateAmount(amount);
        if (!validation.isSuccess()) return validation;

        double maxBal = plugin.getConfig().getDouble("economy.max-balance", 0.0);
        if (maxBal > 0 && (db.getCoins(uuid) + amount) > maxBal) {
            return EconomyResponse.failure(FailReason.WOULD_EXCEED_MAX);
        }

        double before = db.getCoins(uuid);
        double after  = db.addCoins(uuid, amount);

        Transaction tx = buildTx(uuid, actor, Type.PLUGIN, amount, before, after, note);
        txRepo.insertTransaction(tx);

        return EconomyResponse.success(after, tx);
    }

    @Override
    public EconomyResponse withdraw(UUID uuid, double amount, String note, UUID actor) {
        DatabaseAPI db = db();
        if (db == null) return EconomyResponse.failure(FailReason.INTERNAL_ERROR);
        if (!db.isLoaded(uuid)) return EconomyResponse.failure(FailReason.NOT_LOADED);

        EconomyResponse validation = validateAmount(amount);
        if (!validation.isSuccess()) return validation;

        double before = db.getCoins(uuid);
        if (before < amount) return EconomyResponse.failure(FailReason.INSUFFICIENT_FUNDS);

        boolean ok    = db.removeCoins(uuid, amount);
        if (!ok) return EconomyResponse.failure(FailReason.INSUFFICIENT_FUNDS);

        double after  = db.getCoins(uuid);
        Transaction tx = buildTx(uuid, actor, Type.PLUGIN, amount, before, after, note);
        txRepo.insertTransaction(tx);

        return EconomyResponse.success(after, tx);
    }

    @Override
    public EconomyResponse setBalance(UUID uuid, double amount, String note, UUID actor) {
        DatabaseAPI db = db();
        if (db == null) return EconomyResponse.failure(FailReason.INTERNAL_ERROR);
        if (!db.isLoaded(uuid)) return EconomyResponse.failure(FailReason.NOT_LOADED);
        if (amount < 0 || Double.isNaN(amount) || Double.isInfinite(amount)) {
            return EconomyResponse.failure(FailReason.INVALID_AMOUNT);
        }

        double before = db.getCoins(uuid);
        db.setCoins(uuid, amount);
        double after  = db.getCoins(uuid);

        Transaction tx = buildTx(uuid, actor, Type.ADMIN_SET, Math.abs(after - before), before, after, note);
        txRepo.insertTransaction(tx);

        return EconomyResponse.success(after, tx);
    }

    @Override
    public EconomyResponse pay(UUID senderUuid, UUID receiverUuid, double amount, String note) {
        if (senderUuid.equals(receiverUuid)) return EconomyResponse.failure(FailReason.SELF_PAYMENT);

        DatabaseAPI db = db();
        if (db == null) return EconomyResponse.failure(FailReason.INTERNAL_ERROR);
        if (!db.isLoaded(senderUuid))   return EconomyResponse.failure(FailReason.NOT_LOADED);
        if (!db.isLoaded(receiverUuid)) return EconomyResponse.failure(FailReason.NOT_LOADED);

        EconomyResponse validation = validateAmount(amount);
        if (!validation.isSuccess()) return validation;

        double maxPay = plugin.getConfig().getDouble("economy.max-pay", 0.0);
        if (maxPay > 0 && amount > maxPay) return EconomyResponse.failure(FailReason.AMOUNT_TOO_LOW);

        double senderBefore = db.getCoins(senderUuid);
        if (senderBefore < amount) return EconomyResponse.failure(FailReason.INSUFFICIENT_FUNDS);

        // Atomic: withdraw sender, deposit receiver
        boolean withdrawn = db.removeCoins(senderUuid, amount);
        if (!withdrawn) return EconomyResponse.failure(FailReason.INSUFFICIENT_FUNDS);

        double maxBal = plugin.getConfig().getDouble("economy.max-balance", 0.0);
        if (maxBal > 0 && (db.getCoins(receiverUuid) + amount) > maxBal) {
            // Refund sender
            db.addCoins(senderUuid, amount);
            return EconomyResponse.failure(FailReason.WOULD_EXCEED_MAX);
        }

        db.addCoins(receiverUuid, amount);

        double senderAfter   = db.getCoins(senderUuid);
        double receiverAfter = db.getCoins(receiverUuid);

        String payNote = note != null ? note : "Payment";

        // Log both sides of the transaction
        txRepo.insertTransaction(buildTx(senderUuid,   receiverUuid, Type.PAY, amount,
                senderBefore, senderAfter, "Paid → " + receiverUuid + ": " + payNote));
        txRepo.insertTransaction(buildTx(receiverUuid, senderUuid, Type.PAY, amount,
                receiverAfter - amount, receiverAfter, "Received ← " + senderUuid + ": " + payNote));

        return EconomyResponse.success(senderAfter, null);
    }

    // ------------------------------------------------------------------
    // Async variants
    // ------------------------------------------------------------------

    @Override
    public CompletableFuture<EconomyResponse> depositAsync(UUID uuid, double amount, String note, UUID actor) {
        return callSync(() -> deposit(uuid, amount, note, actor));
    }

    @Override
    public CompletableFuture<EconomyResponse> withdrawAsync(UUID uuid, double amount, String note, UUID actor) {
        return callSync(() -> withdraw(uuid, amount, note, actor));
    }

    @Override
    public CompletableFuture<EconomyResponse> payAsync(UUID sender, UUID receiver, double amount, String note) {
        return callSync(() -> pay(sender, receiver, amount, note));
    }

    // ------------------------------------------------------------------
    // History & leaderboard
    // ------------------------------------------------------------------

    @Override
    public CompletableFuture<List<Transaction>> getTransactionHistory(UUID uuid, int limit) {
        return txRepo.getHistory(uuid, limit);
    }

    @Override
    public CompletableFuture<List<BalanceEntry>> getTopBalances(int limit) {
        return txRepo.getTopBalances(limit);
    }

    // ------------------------------------------------------------------
    // Admin operations (called from EcoCommand)
    // ------------------------------------------------------------------

    public EconomyResponse adminAdd(UUID target, double amount, UUID admin) {
        DatabaseAPI db = db();
        if (db == null) return EconomyResponse.failure(FailReason.INTERNAL_ERROR);
        if (!db.isLoaded(target)) return EconomyResponse.failure(FailReason.NOT_LOADED);
        if (amount <= 0) return EconomyResponse.failure(FailReason.INVALID_AMOUNT);

        double before = db.getCoins(target);
        double after  = db.addCoins(target, amount);
        Transaction tx = buildTx(target, admin, Type.ADMIN_ADD, amount, before, after,
                "Admin add by " + (admin != null ? admin : "console"));
        txRepo.insertTransaction(tx);
        return EconomyResponse.success(after, tx);
    }

    public EconomyResponse adminRemove(UUID target, double amount, UUID admin) {
        DatabaseAPI db = db();
        if (db == null) return EconomyResponse.failure(FailReason.INTERNAL_ERROR);
        if (!db.isLoaded(target)) return EconomyResponse.failure(FailReason.NOT_LOADED);
        if (amount <= 0) return EconomyResponse.failure(FailReason.INVALID_AMOUNT);

        double before = db.getCoins(target);
        boolean ok    = db.removeCoins(target, amount);
        if (!ok) return EconomyResponse.failure(FailReason.INSUFFICIENT_FUNDS);

        double after  = db.getCoins(target);
        Transaction tx = buildTx(target, admin, Type.ADMIN_REMOVE, amount, before, after,
                "Admin remove by " + (admin != null ? admin : "console"));
        txRepo.insertTransaction(tx);
        return EconomyResponse.success(after, tx);
    }

    public EconomyResponse adminSet(UUID target, double amount, UUID admin) {
        DatabaseAPI db = db();
        if (db == null) return EconomyResponse.failure(FailReason.INTERNAL_ERROR);
        if (!db.isLoaded(target)) return EconomyResponse.failure(FailReason.NOT_LOADED);
        if (amount < 0) return EconomyResponse.failure(FailReason.INVALID_AMOUNT);

        double before = db.getCoins(target);
        db.setCoins(target, amount);
        double after  = db.getCoins(target);

        Transaction tx = buildTx(target, admin, Type.ADMIN_SET, Math.abs(after - before), before, after,
                "Admin set by " + (admin != null ? admin : "console"));
        txRepo.insertTransaction(tx);
        return EconomyResponse.success(after, tx);
    }

    public EconomyResponse adminReset(UUID target, UUID admin) {
        double startingBalance = plugin.getConfig().getDouble("economy.starting-balance", 500.0);
        DatabaseAPI db = db();
        if (db == null) return EconomyResponse.failure(FailReason.INTERNAL_ERROR);
        if (!db.isLoaded(target)) return EconomyResponse.failure(FailReason.NOT_LOADED);

        double before = db.getCoins(target);
        db.setCoins(target, startingBalance);
        double after  = db.getCoins(target);

        Transaction tx = buildTx(target, admin, Type.ADMIN_RESET, 0, before, after,
                "Admin reset by " + (admin != null ? admin : "console"));
        txRepo.insertTransaction(tx);
        return EconomyResponse.success(after, tx);
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private DatabaseAPI db() {
        return SBCoreProvider.get();
    }

    private EconomyResponse validateAmount(double amount) {
        if (Double.isNaN(amount) || Double.isInfinite(amount) || amount < 0) {
            return EconomyResponse.failure(FailReason.INVALID_AMOUNT);
        }
        double min = plugin.getConfig().getDouble("economy.min-transaction", 0.01);
        if (amount < min) {
            return EconomyResponse.failure(FailReason.AMOUNT_TOO_LOW);
        }
        return EconomyResponse.success(0, null); // sentinel
    }

    private Transaction buildTx(UUID player, UUID actor, Type type,
                                  double amount, double before, double after,
                                  String note) {
        return new Transaction(-1, player, actor, type, amount, before, after,
                note, System.currentTimeMillis());
    }

    /** Runs a sync callable on the main thread, returns a CompletableFuture. */
    private <T> CompletableFuture<T> callSync(java.util.concurrent.Callable<T> callable) {
        CompletableFuture<T> future = new CompletableFuture<>();
        if (Bukkit.isPrimaryThread()) {
            try {
                future.complete(callable.call());
            } catch (Exception ex) {
                future.completeExceptionally(ex);
            }
        } else {
            Bukkit.getScheduler().runTask(plugin, () -> {
                try {
                    future.complete(callable.call());
                } catch (Exception ex) {
                    future.completeExceptionally(ex);
                }
            });
        }
        return future;
    }
}
