package com.peropixel.sbeconomy.api;

import org.bukkit.OfflinePlayer;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Public economy API for Peropixel SkyBlock.
 *
 * <p>Registered in Bukkit's {@code ServicesManager} by SB-Economy on startup.
 * Any plugin can obtain it without a hard compile-time dependency:</p>
 *
 * <pre>{@code
 * EconomyAPI economy = Bukkit.getServicesManager().load(EconomyAPI.class);
 * if (economy == null) {
 *     // SB-Economy not installed
 * }
 * }</pre>
 *
 * <h2>Threading model</h2>
 * <ul>
 *   <li>All synchronous methods ({@link #getBalance}, {@link #deposit},
 *       {@link #withdraw}, {@link #pay}) operate on the in-memory cache and
 *       must be called from the <b>main server thread</b>. They are fast
 *       (no I/O) because SB-DatabaseCore keeps online players cached.</li>
 *   <li>Async variants ({@link #depositAsync}, {@link #withdrawAsync},
 *       {@link #payAsync}) are safe to call from any thread and return
 *       {@link CompletableFuture}. They still update the cache synchronously
 *       via a {@code Bukkit.getScheduler().callSyncMethod} bridge and then
 *       log the transaction asynchronously.</li>
 *   <li>History queries ({@link #getTransactionHistory}) are always async.</li>
 * </ul>
 */
public interface EconomyAPI {

    // ------------------------------------------------------------------
    // Currency metadata
    // ------------------------------------------------------------------

    /** @return singular currency name, e.g. {@code "Coin"} */
    String getCurrencyName();

    /** @return plural currency name, e.g. {@code "Coins"} */
    String getCurrencyNamePlural();

    /** @return currency symbol, e.g. {@code "🪙"} */
    String getCurrencySymbol();

    /**
     * Formats an amount for display, e.g. {@code "🪙 1,250.00 Coins"}.
     */
    String format(double amount);

    // ------------------------------------------------------------------
    // Balance queries (sync, cache-only, main thread)
    // ------------------------------------------------------------------

    /**
     * @return the player's current balance, or {@code 0.0} if their data
     * is not loaded.
     */
    double getBalance(UUID uuid);

    /** Convenience overload accepting {@link OfflinePlayer}. */
    default double getBalance(OfflinePlayer player) {
        return getBalance(player.getUniqueId());
    }

    /**
     * @return {@code true} if the player's balance is at least {@code amount}.
     */
    boolean has(UUID uuid, double amount);

    default boolean has(OfflinePlayer player, double amount) {
        return has(player.getUniqueId(), amount);
    }

    /**
     * @return {@code true} if the player's data is currently loaded in the
     * cache (i.e. they are online and their SB-Core data has been loaded).
     */
    boolean isLoaded(UUID uuid);

    // ------------------------------------------------------------------
    // Balance modification (sync, main thread only)
    // ------------------------------------------------------------------

    /**
     * Adds {@code amount} coins to the player's balance.
     *
     * @param uuid   the player
     * @param amount must be positive
     * @param note   optional description stored in the transaction log
     * @param actor  UUID of the player or system that triggered this
     *               ({@code null} = automated/plugin)
     * @return an {@link EconomyResponse} with the result
     */
    EconomyResponse deposit(UUID uuid, double amount, String note, UUID actor);

    default EconomyResponse deposit(UUID uuid, double amount, String note) {
        return deposit(uuid, amount, note, null);
    }

    /**
     * Removes {@code amount} coins from the player's balance.
     *
     * @return {@link EconomyResponse.FailReason#INSUFFICIENT_FUNDS} if the
     * player doesn't have enough
     */
    EconomyResponse withdraw(UUID uuid, double amount, String note, UUID actor);

    default EconomyResponse withdraw(UUID uuid, double amount, String note) {
        return withdraw(uuid, amount, note, null);
    }

    /**
     * Sets the player's balance to exactly {@code amount}.
     */
    EconomyResponse setBalance(UUID uuid, double amount, String note, UUID actor);

    default EconomyResponse setBalance(UUID uuid, double amount, String note) {
        return setBalance(uuid, amount, note, null);
    }

    /**
     * Transfers {@code amount} coins from {@code senderUuid} to
     * {@code receiverUuid} atomically. Both players must be loaded.
     *
     * @return the response for the <b>sender</b>. On success, both
     * players' balances have been updated and both transactions logged.
     */
    EconomyResponse pay(UUID senderUuid, UUID receiverUuid,
                        double amount, String note);

    // ------------------------------------------------------------------
    // Async variants (safe to call from any thread)
    // ------------------------------------------------------------------

    CompletableFuture<EconomyResponse> depositAsync(UUID uuid, double amount, String note, UUID actor);

    CompletableFuture<EconomyResponse> withdrawAsync(UUID uuid, double amount, String note, UUID actor);

    CompletableFuture<EconomyResponse> payAsync(UUID senderUuid, UUID receiverUuid, double amount, String note);

    // ------------------------------------------------------------------
    // Transaction history
    // ------------------------------------------------------------------

    /**
     * Loads the most recent {@code limit} transaction records for the
     * given player from the database (most recent first).
     */
    CompletableFuture<List<Transaction>> getTransactionHistory(UUID uuid, int limit);

    // ------------------------------------------------------------------
    // Leaderboard
    // ------------------------------------------------------------------

    /**
     * Returns the top {@code limit} players by balance, fetched from the
     * database. Results are sorted descending by balance.
     */
    CompletableFuture<List<BalanceEntry>> getTopBalances(int limit);

    /**
     * A leaderboard entry pairing a player UUID + name with their balance.
     */
    record BalanceEntry(UUID uuid, String playerName, double balance) {}
}
