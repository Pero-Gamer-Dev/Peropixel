package com.peropixel.sbeconomy.bank.manager;

import com.peropixel.sbcore.api.DatabaseAPI;
import com.peropixel.sbcore.api.SBCoreProvider;
import com.peropixel.sbeconomy.SBEconomy;
import com.peropixel.sbeconomy.bank.database.BankRepository;
import com.peropixel.sbeconomy.bank.model.ActiveLoan;
import com.peropixel.sbeconomy.bank.model.BankAccount;
import com.peropixel.sbeconomy.bank.model.LoanTier;
import com.peropixel.sbeconomy.util.Lang;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Central manager for all bank operations.
 *
 * <h2>Cache</h2>
 * {@link BankAccount} objects are kept in memory for every player whose
 * account has been loaded (online players are loaded on join; others on demand).
 * The cache is NOT bounded — accounts are evicted on player quit.
 *
 * <h2>Interest scheduler</h2>
 * A repeating task runs every {@code bank.interest-check-interval-hours} (default 24h)
 * and charges daily interest on all outstanding loans. If the borrower is
 * online and cannot pay (insufficient wallet balance), a warning is sent.
 * The interest is added to the loan's {@code accruedInterest} and persisted.
 */
public class BankManager {

    private final SBEconomy      plugin;
    private final BankRepository repo;

    /** uuid → in-memory bank account (online players + recently queried) */
    private final Map<UUID, BankAccount> cache = new ConcurrentHashMap<>();

    private BukkitTask interestTask;

    public BankManager(SBEconomy plugin, BankRepository repo) {
        this.plugin = plugin;
        this.repo   = repo;
    }

    // ------------------------------------------------------------------
    // Startup / shutdown
    // ------------------------------------------------------------------

    public void start() {
        long intervalHours = plugin.getConfig().getLong("bank.interest-check-interval-hours", 24);
        long ticks         = intervalHours * 3600 * 20L;
        interestTask = Bukkit.getScheduler().runTaskTimerAsynchronously(
                plugin, this::applyDailyInterest, ticks, ticks);
        plugin.getLogger().info("Bank interest scheduler started (every " + intervalHours + "h).");
    }

    public void stop() {
        if (interestTask != null) interestTask.cancel();
    }

    // ------------------------------------------------------------------
    // Account loading
    // ------------------------------------------------------------------

    /**
     * Loads the account for a player from the DB (or returns the cached
     * version). If no account exists, a fresh one is created and persisted.
     */
    public CompletableFuture<BankAccount> loadAccount(UUID uuid) {
        BankAccount cached = cache.get(uuid);
        if (cached != null) return CompletableFuture.completedFuture(cached);

        return repo.loadAccount(uuid).thenCompose(opt -> {
            if (opt.isPresent()) {
                BankAccount account = opt.get();
                // Load loan if any
                return repo.loadLoan(uuid).thenApply(loanOpt -> {
                    loanOpt.ifPresent(account::setActiveLoan);
                    cache.put(uuid, account);
                    return account;
                });
            } else {
                // First time — create new account
                BankAccount fresh = BankAccount.createNew(uuid);
                cache.put(uuid, fresh);
                return repo.saveAccount(fresh).thenApply(v -> fresh);
            }
        });
    }

    /** @return cached account, or {@code null} if not loaded. */
    public BankAccount getAccount(UUID uuid) {
        return cache.get(uuid);
    }

    public void unloadAccount(UUID uuid) {
        BankAccount account = cache.remove(uuid);
        if (account != null) {
            repo.saveAccount(account); // async flush on logout
        }
    }

    public void saveAll() {
        for (BankAccount account : cache.values()) {
            repo.saveAccount(account).join();
        }
    }

    // ------------------------------------------------------------------
    // Deposit
    // ------------------------------------------------------------------

    /**
     * Transfers {@code amount} coins from the player's wallet (SB-Core)
     * into their bank account.
     */
    public BankResult deposit(Player player, double amount) {
        UUID uuid = player.getUniqueId();
        DatabaseAPI db = SBCoreProvider.get();
        BankAccount account = cache.get(uuid);

        if (db == null || !db.isLoaded(uuid)) return BankResult.fail("§cDatabase unavailable.");
        if (account == null)                  return BankResult.fail("§cYour bank account is not loaded.");
        if (amount <= 0)                      return BankResult.fail("§cAmount must be positive.");

        double walletBalance = db.getCoins(uuid);
        if (walletBalance < amount)           return BankResult.fail("§cInsufficient wallet balance.");

        double remaining = account.getRemainingCapacity();
        if (amount > remaining)               return BankResult.fail(
                "§cYou can only deposit §e" + formatCoins(remaining)
                + " §cmore. Upgrade your bank to increase the limit.");

        // Deduct from wallet, add to bank
        db.removeCoins(uuid, amount);
        account.deposit(amount);
        repo.saveAccount(account);

        return BankResult.success(
                "§aDeposited §e" + formatCoins(amount) + " §ainto your bank. "
                + "Bank balance: §e" + formatCoins(account.getBalance()));
    }

    // ------------------------------------------------------------------
    // Withdraw
    // ------------------------------------------------------------------

    public BankResult withdraw(Player player, double amount) {
        UUID uuid = player.getUniqueId();
        DatabaseAPI db = SBCoreProvider.get();
        BankAccount account = cache.get(uuid);

        if (db == null || !db.isLoaded(uuid)) return BankResult.fail("§cDatabase unavailable.");
        if (account == null)                  return BankResult.fail("§cYour bank account is not loaded.");
        if (amount <= 0)                      return BankResult.fail("§cAmount must be positive.");
        if (account.getBalance() < amount)    return BankResult.fail("§cInsufficient bank balance.");

        account.withdraw(amount);
        db.addCoins(uuid, amount);
        repo.saveAccount(account);

        return BankResult.success(
                "§aWithdrew §e" + formatCoins(amount) + " §afrom your bank. "
                + "Bank balance: §e" + formatCoins(account.getBalance()));
    }

    // ------------------------------------------------------------------
    // Upgrade
    // ------------------------------------------------------------------

    public BankResult upgrade(Player player) {
        UUID uuid = player.getUniqueId();
        DatabaseAPI db = SBCoreProvider.get();
        BankAccount account = cache.get(uuid);

        if (db == null || !db.isLoaded(uuid)) return BankResult.fail("§cDatabase unavailable.");
        if (account == null)                  return BankResult.fail("§cYour bank account is not loaded.");
        if (!account.canUpgrade())            return BankResult.fail("§cYour bank is already at maximum level.");

        double fee = account.getNextUpgradeFee();
        if (db.getCoins(uuid) < fee) return BankResult.fail(
                "§cYou need §e" + formatCoins(fee)
                + " §cin your wallet to upgrade. You have §e"
                + formatCoins(db.getCoins(uuid)) + "§c.");

        db.removeCoins(uuid, fee);
        account.addUpgrade();
        repo.saveAccount(account);

        return BankResult.success(
                "§a✦ Bank upgraded to level §e" + account.getUpgradeLevel()
                + "§a! New deposit limit: §e" + formatCoins(account.getDepositLimit()));
    }

    // ------------------------------------------------------------------
    // Loans
    // ------------------------------------------------------------------

    public BankResult takeLoan(Player player, LoanTier tier) {
        UUID uuid = player.getUniqueId();
        DatabaseAPI db = SBCoreProvider.get();
        BankAccount account = cache.get(uuid);

        if (db == null || !db.isLoaded(uuid)) return BankResult.fail("§cDatabase unavailable.");
        if (account == null)                  return BankResult.fail("§cYour bank account is not loaded.");
        if (account.hasActiveLoan())          return BankResult.fail(
                "§cYou already have an active loan. Repay it before taking another.");

        // Check upgrade requirement
        if (!account.meetsLoanRequirement(tier)) return BankResult.fail(
                "§cThis loan requires §e" + tier.getUpgradesRequired()
                + " §cbank upgrade(s). You have §e" + account.getUpgradeLevel() + "§c.");

        // Check wallet balance requirement
        if (tier.getWalletRequired() > 0 && db.getCoins(uuid) < tier.getWalletRequired()) {
            return BankResult.fail("§cThis loan requires a wallet balance of §e"
                    + formatCoins(tier.getWalletRequired())
                    + "§c. You have §e" + formatCoins(db.getCoins(uuid)) + "§c.");
        }

        long now = System.currentTimeMillis();
        double amount = tier.getMaxAmount();

        // Credit loan amount to wallet
        db.addCoins(uuid, amount);

        // Create loan record
        ActiveLoan loan = new ActiveLoan(-1, uuid, tier, amount, 0.0, now, now);
        account.setActiveLoan(loan);

        repo.insertLoan(uuid, tier, amount, now);

        return BankResult.success(
                "§a✦ Loan approved! §e" + formatCoins(amount)
                + " §ahas been deposited into your wallet.\n"
                + "§7Tier: §f" + tier.getDisplayName()
                + " §7| Interest: §c" + tier.getInterestDisplay() + " §7monthly"
                + " §7| Total owed: §e" + formatCoins(amount));
    }

    public BankResult repayLoan(Player player, double amount) {
        UUID uuid = player.getUniqueId();
        DatabaseAPI db = SBCoreProvider.get();
        BankAccount account = cache.get(uuid);

        if (db == null || !db.isLoaded(uuid)) return BankResult.fail("§cDatabase unavailable.");
        if (account == null)                  return BankResult.fail("§cYour bank account is not loaded.");
        if (!account.hasActiveLoan())         return BankResult.fail("§cYou have no active loan to repay.");

        ActiveLoan loan = account.getActiveLoan();
        double owed     = loan.getTotalOwed();
        double toPay    = Math.min(amount, owed);

        if (db.getCoins(uuid) < toPay) return BankResult.fail(
                "§cInsufficient wallet balance. You need §e" + formatCoins(toPay)
                + " §cbut have §e" + formatCoins(db.getCoins(uuid)) + "§c.");

        db.removeCoins(uuid, toPay);
        loan.repay(toPay);

        if (loan.isFullyRepaid()) {
            account.setActiveLoan(null);
            repo.deleteLoan(uuid);
            repo.saveAccount(account);
            return BankResult.success("§a✦ Loan fully repaid! Your bank account is now clear.");
        } else {
            repo.updateLoanInterest(uuid, loan.getAccruedInterest(), loan.getLastInterestAt());
            return BankResult.success(
                    "§aPaid §e" + formatCoins(toPay) + " §atoward your loan. "
                    + "Remaining: §e" + formatCoins(loan.getTotalOwed()));
        }
    }

    // ------------------------------------------------------------------
    // Daily interest scheduler
    // ------------------------------------------------------------------

    private void applyDailyInterest() {
        repo.loadAllLoans().thenAccept(loans -> {
            for (ActiveLoan loan : loans) {
                double charge = loan.applyDailyInterest();
                repo.updateLoanInterest(
                        loan.getPlayerUuid(),
                        loan.getAccruedInterest(),
                        loan.getLastInterestAt());

                // Update in-memory cache if player is online
                BankAccount account = cache.get(loan.getPlayerUuid());
                if (account != null && account.getActiveLoan() != null) {
                    account.getActiveLoan().applyDailyInterest();
                }

                // Notify online player
                Player online = Bukkit.getPlayer(loan.getPlayerUuid());
                if (online != null) {
                    online.sendMessage(BankLang.PREFIX
                            + "§cInterest charged: §e" + formatCoins(charge)
                            + " §c(" + loan.getTier().getInterestDisplay() + "/month) "
                            + "| Total owed: §e" + formatCoins(loan.getTotalOwed()));
                }

                if (plugin.getConfig().getBoolean("debug", false)) {
                    plugin.getLogger().info("Interest applied to " + loan.getPlayerUuid()
                            + ": " + charge + " | total owed: " + loan.getTotalOwed());
                }
            }
        });
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    public static String formatCoins(double amount) {
        if (amount >= 1_000_000_000) return String.format("%.2fB", amount / 1_000_000_000);
        if (amount >= 1_000_000)     return String.format("%.2fM", amount / 1_000_000);
        if (amount >= 1_000)         return String.format("%.2fK", amount / 1_000);
        return String.format("%,.2f", amount);
    }

    /** Simple result container. */
    public record BankResult(boolean success, String message) {
        public static BankResult success(String msg) { return new BankResult(true,  msg); }
        public static BankResult fail(String msg)    { return new BankResult(false, msg); }
    }
}
