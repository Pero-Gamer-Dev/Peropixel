package com.peropixel.sbeconomy.api;

/**
 * Returned by every balance-modifying method in {@link EconomyAPI}.
 *
 * <p>Check {@link #isSuccess()} first. If {@code false}, {@link #getReason()}
 * explains why. On success, {@link #getNewBalance()} gives the updated value.</p>
 *
 * <pre>{@code
 * EconomyResponse result = economy.pay(sender, target, 500.0, "shop purchase");
 * if (result.isSuccess()) {
 *     sender.sendMessage("Paid! Your new balance: " + result.getNewBalance());
 * } else {
 *     sender.sendMessage("Payment failed: " + result.getReason());
 * }
 * }</pre>
 */
public class EconomyResponse {

    public enum FailReason {
        /** The player's data is not currently loaded. */
        NOT_LOADED,
        /** The player does not have enough funds. */
        INSUFFICIENT_FUNDS,
        /** The transaction amount is below the configured minimum. */
        AMOUNT_TOO_LOW,
        /** The transaction would exceed the configured maximum balance. */
        WOULD_EXCEED_MAX,
        /** The amount is negative or NaN/infinite (programming error). */
        INVALID_AMOUNT,
        /** Player tried to pay themselves. */
        SELF_PAYMENT,
        /** Generic / unexpected failure. */
        INTERNAL_ERROR
    }

    private final boolean     success;
    private final double      newBalance;
    private final FailReason  reason;
    private final Transaction transaction; // null on failure

    private EconomyResponse(boolean success, double newBalance,
                            FailReason reason, Transaction transaction) {
        this.success     = success;
        this.newBalance  = newBalance;
        this.reason      = reason;
        this.transaction = transaction;
    }

    // ------------------------------------------------------------------
    // Factory helpers
    // ------------------------------------------------------------------

    public static EconomyResponse success(double newBalance, Transaction tx) {
        return new EconomyResponse(true, newBalance, null, tx);
    }

    public static EconomyResponse failure(FailReason reason) {
        return new EconomyResponse(false, 0.0, reason, null);
    }

    // ------------------------------------------------------------------
    // Accessors
    // ------------------------------------------------------------------

    public boolean isSuccess()          { return success; }
    public double  getNewBalance()      { return newBalance; }
    public FailReason getReason()       { return reason; }
    public Transaction getTransaction() { return transaction; }

    /** Human-readable failure description (returns empty string on success). */
    public String getReason(String currencyName) {
        if (success) return "";
        return switch (reason) {
            case NOT_LOADED          -> "Your data is not loaded yet. Please wait a moment.";
            case INSUFFICIENT_FUNDS  -> "You don't have enough " + currencyName + "s.";
            case AMOUNT_TOO_LOW      -> "The amount is too low.";
            case WOULD_EXCEED_MAX    -> "That would exceed the maximum balance.";
            case INVALID_AMOUNT      -> "Invalid amount.";
            case SELF_PAYMENT        -> "You cannot pay yourself.";
            case INTERNAL_ERROR      -> "An internal error occurred. Please try again.";
        };
    }

    @Override
    public String toString() {
        return success ? "EconomyResponse{SUCCESS, balance=" + newBalance + "}"
                       : "EconomyResponse{FAILED, reason=" + reason + "}";
    }
}
