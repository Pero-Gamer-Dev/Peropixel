package com.peropixel.sbeconomy.bank.model;

import java.util.UUID;

/**
 * Represents one player's bank account.
 *
 * <h2>Deposit limit scaling</h2>
 * <pre>
 * Upgrade level 0 → limit = 10,000,000
 * Upgrade level 1 → limit = 20,000,000   (unlock fee: 5,000,000 coins)
 * Upgrade level 2 → limit = 30,000,000   (unlock fee: 10,000,000 coins)
 * Upgrade level 3 → limit = 40,000,000   (unlock fee: 10,000,000 coins)
 * Upgrade level N → limit = (N+1) * 10,000,000
 * Upgrade fee     = level == 1 ? 5,000,000 : 10,000,000 * level
 * </pre>
 *
 * <p>The account holds a reference to the player's {@link ActiveLoan} (if any).
 * This field is populated by {@code BankManager} after loading and is
 * {@code null} when the player has no outstanding loan.</p>
 */
public class BankAccount {

    // Deposit limit constants
    public static final double BASE_LIMIT          = 10_000_000.0;
    public static final double LIMIT_PER_UPGRADE   = 10_000_000.0;
    public static final double FIRST_UPGRADE_FEE   =  5_000_000.0;
    public static final double UPGRADE_FEE_PER_LVL = 10_000_000.0;
    public static final int    MAX_UPGRADES         = 10;

    private final UUID   playerUuid;
    private double       balance;       // money stored in the bank
    private int          upgradeLevel;  // number of upgrades purchased
    private final long   createdAt;
    private long         updatedAt;
    private ActiveLoan   activeLoan;    // null if no loan outstanding

    public BankAccount(UUID playerUuid, double balance, int upgradeLevel,
                       long createdAt, long updatedAt) {
        this.playerUuid  = playerUuid;
        this.balance     = Math.max(0, balance);
        this.upgradeLevel = Math.max(0, upgradeLevel);
        this.createdAt   = createdAt;
        this.updatedAt   = updatedAt;
    }

    /** Creates a brand-new, empty bank account for a first-time player. */
    public static BankAccount createNew(UUID playerUuid) {
        long now = System.currentTimeMillis();
        return new BankAccount(playerUuid, 0.0, 0, now, now);
    }

    // ------------------------------------------------------------------
    // Balance
    // ------------------------------------------------------------------

    public double getBalance()            { return balance; }
    public void   setBalance(double b)    { this.balance = Math.max(0, b); touch(); }

    public void deposit(double amount)    { this.balance += amount; touch(); }
    public boolean withdraw(double amount) {
        if (balance < amount) return false;
        balance -= amount;
        touch();
        return true;
    }

    // ------------------------------------------------------------------
    // Deposit limit
    // ------------------------------------------------------------------

    /** Maximum coins this account can hold at the current upgrade level. */
    public double getDepositLimit() {
        return BASE_LIMIT + upgradeLevel * LIMIT_PER_UPGRADE;
    }

    /** Coins still available before the deposit cap. */
    public double getRemainingCapacity() {
        return Math.max(0, getDepositLimit() - balance);
    }

    /** Cost in wallet coins to buy the NEXT upgrade level. */
    public double getNextUpgradeFee() {
        int next = upgradeLevel + 1;
        return next == 1 ? FIRST_UPGRADE_FEE : UPGRADE_FEE_PER_LVL * next;
    }

    public boolean canUpgrade()         { return upgradeLevel < MAX_UPGRADES; }
    public int     getUpgradeLevel()    { return upgradeLevel; }
    public void    addUpgrade()         { if (canUpgrade()) { upgradeLevel++; touch(); } }

    // ------------------------------------------------------------------
    // Loan
    // ------------------------------------------------------------------

    public ActiveLoan getActiveLoan()              { return activeLoan; }
    public void       setActiveLoan(ActiveLoan l)  { this.activeLoan = l; }
    public boolean    hasActiveLoan()              { return activeLoan != null; }

    /** Whether this account meets the upgrade requirement for the given tier. */
    public boolean meetsLoanRequirement(LoanTier tier) {
        return upgradeLevel >= tier.getUpgradesRequired();
    }

    // ------------------------------------------------------------------
    // Misc
    // ------------------------------------------------------------------

    public UUID getPlayerUuid() { return playerUuid; }
    public long getCreatedAt()  { return createdAt; }
    public long getUpdatedAt()  { return updatedAt; }

    private void touch() { this.updatedAt = System.currentTimeMillis(); }

    @Override
    public String toString() {
        return "BankAccount{player=" + playerUuid + ", balance=" + balance
                + ", upgrade=" + upgradeLevel + ", limit=" + getDepositLimit() + "}";
    }
}
