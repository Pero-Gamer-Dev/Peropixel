package com.peropixel.sbeconomy.bank.model;

import java.util.UUID;

/**
 * Represents a currently active bank loan for one player.
 *
 * <p>Each player may hold at most <b>one active loan at a time</b> across all
 * tiers. To take a higher-tier loan the existing one must be repaid first.</p>
 *
 * <p>Interest is applied externally by
 * {@link com.peropixel.sbeconomy.bank.manager.BankManager#applyDailyInterest()}
 * once per day, which calls {@link #applyDailyInterest()} and then
 * persists the updated {@code accruedInterest} via the repository.</p>
 */
public class ActiveLoan {

    private final long   id;            // DB primary key (-1 before first save)
    private final UUID   playerUuid;
    private final LoanTier tier;
    private final double  principal;    // original loan amount
    private double        accruedInterest;
    private final long    takenAt;      // epoch ms when the loan was taken
    private long          lastInterestAt; // epoch ms of last interest application

    public ActiveLoan(long id, UUID playerUuid, LoanTier tier, double principal,
                      double accruedInterest, long takenAt, long lastInterestAt) {
        this.id               = id;
        this.playerUuid       = playerUuid;
        this.tier             = tier;
        this.principal        = principal;
        this.accruedInterest  = accruedInterest;
        this.takenAt          = takenAt;
        this.lastInterestAt   = lastInterestAt;
    }

    // ------------------------------------------------------------------
    // Getters
    // ------------------------------------------------------------------

    public long     getId()               { return id; }
    public UUID     getPlayerUuid()       { return playerUuid; }
    public LoanTier getTier()             { return tier; }
    public double   getPrincipal()        { return principal; }
    public double   getAccruedInterest()  { return accruedInterest; }
    public long     getTakenAt()          { return takenAt; }
    public long     getLastInterestAt()   { return lastInterestAt; }

    /**
     * @return the total amount the player must pay back right now
     * (principal + all accrued interest so far).
     */
    public double getTotalOwed() {
        return principal + accruedInterest;
    }

    // ------------------------------------------------------------------
    // Interest application
    // ------------------------------------------------------------------

    /**
     * Applies one day's worth of interest to this loan.
     * Called by the daily interest scheduler.
     *
     * @return the amount of interest charged this cycle
     */
    public double applyDailyInterest() {
        double dailyRate = tier.getDailyInterestRate();
        double charge    = principal * dailyRate;
        accruedInterest += charge;
        lastInterestAt   = System.currentTimeMillis();
        return charge;
    }

    /**
     * Attempts a partial or full repayment.
     *
     * @param payment the amount the player is paying
     * @return the actual amount consumed (may be less than payment if fully paid)
     */
    public double repay(double payment) {
        double owed    = getTotalOwed();
        double applied = Math.min(payment, owed);
        // Payments clear interest first, then principal
        double interestCleared = Math.min(applied, accruedInterest);
        accruedInterest -= interestCleared;
        // Remaining applied amount goes to principal (tracked outside)
        return applied;
    }

    /** @return true if both principal and interest are fully paid off. */
    public boolean isFullyRepaid() {
        return getTotalOwed() <= 0.0;
    }

    /** Days since the loan was taken. */
    public long getDaysActive() {
        return (System.currentTimeMillis() - takenAt) / 86_400_000L;
    }
}
