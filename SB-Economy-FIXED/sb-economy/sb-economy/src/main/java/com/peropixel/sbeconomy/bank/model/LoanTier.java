package com.peropixel.sbeconomy.bank.model;

/**
 * The three loan tiers available from the SkyBlock bank.
 *
 * <pre>
 * BASIC  – always unlocked, up to 100,000 coins, 5% monthly interest
 * SILVER – requires 1 bank upgrade AND 10,000,000 coins wallet balance,
 *           up to 1,000,000 coins, 10% monthly interest
 * GOLD   – requires 3 bank upgrades AND 50,000,000 coins wallet balance,
 *           up to 10,000,000 coins, 15% monthly interest
 * </pre>
 *
 * <p>Interest is charged once per real-time day (configurable) by
 * {@link com.peropixel.sbeconomy.bank.manager.BankManager}'s interest
 * scheduler. If a player does not repay within the grace period, interest
 * compounds daily until paid back or the bank forcibly withdraws it.</p>
 */
public enum LoanTier {

    BASIC(
            "Basic Loan",
            "§aBasic",
            0,            // upgrades required
            0.0,          // wallet balance required
            100_000.0,    // max loan amount
            0.05,         // 5% monthly interest rate
            "No requirements — available to all players."
    ),
    SILVER(
            "Silver Loan",
            "§eSilver",
            1,
            10_000_000.0,
            1_000_000.0,
            0.10,
            "Requires 1 bank upgrade and §e10,000,000 §7coins wallet balance."
    ),
    GOLD(
            "Gold Loan",
            "§6Gold",
            3,
            50_000_000.0,
            10_000_000.0,
            0.15,
            "Requires 3 bank upgrades and §650,000,000 §7coins wallet balance."
    );

    private final String displayName;
    private final String coloredRank;
    private final int    upgradesRequired;
    private final double walletRequired;
    private final double maxAmount;
    private final double monthlyInterestRate;
    private final String requirementDescription;

    LoanTier(String displayName, String coloredRank, int upgradesRequired,
             double walletRequired, double maxAmount,
             double monthlyInterestRate, String requirementDescription) {
        this.displayName           = displayName;
        this.coloredRank           = coloredRank;
        this.upgradesRequired      = upgradesRequired;
        this.walletRequired        = walletRequired;
        this.maxAmount             = maxAmount;
        this.monthlyInterestRate   = monthlyInterestRate;
        this.requirementDescription = requirementDescription;
    }

    public String  getDisplayName()            { return displayName; }
    public String  getColoredRank()            { return coloredRank; }
    public int     getUpgradesRequired()       { return upgradesRequired; }
    public double  getWalletRequired()         { return walletRequired; }
    public double  getMaxAmount()              { return maxAmount; }
    public double  getMonthlyInterestRate()    { return monthlyInterestRate; }
    public String  getRequirementDescription() { return requirementDescription; }

    /**
     * @return monthly interest rate as a display string, e.g. {@code "5%"}
     */
    public String getInterestDisplay() {
        return (int)(monthlyInterestRate * 100) + "%";
    }

    /**
     * Daily interest rate derived from the monthly rate assuming 30 days/month.
     */
    public double getDailyInterestRate() {
        return monthlyInterestRate / 30.0;
    }
}
