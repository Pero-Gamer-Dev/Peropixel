package com.peropixel.sbeconomy.api;

import java.util.UUID;

/**
 * Represents one economy transaction — a change to a player's coin balance.
 *
 * <p>Every balance-modifying operation (pay, eco add/remove/set, interest, etc.)
 * creates a {@code Transaction} that is persisted to the
 * {@code sb_economy_transactions} table and can be queried via
 * {@link EconomyAPI#getTransactionHistory(UUID, int)}.</p>
 */
public class Transaction {

    /**
     * The category of the transaction.
     *
     * <ul>
     *   <li>{@link #PAY} — player-to-player payment via {@code /pay}</li>
     *   <li>{@link #ADMIN_ADD} — admin added coins via {@code /eco add}</li>
     *   <li>{@link #ADMIN_REMOVE} — admin removed coins via {@code /eco remove}</li>
     *   <li>{@link #ADMIN_SET} — admin set balance via {@code /eco set}</li>
     *   <li>{@link #ADMIN_RESET} — admin reset balance via {@code /eco reset}</li>
     *   <li>{@link #PLUGIN} — automated change from another plugin</li>
     * </ul>
     */
    public enum Type {
        PAY,
        ADMIN_ADD,
        ADMIN_REMOVE,
        ADMIN_SET,
        ADMIN_RESET,
        PLUGIN
    }

    private final long   id;          // auto-increment DB id
    private final UUID   playerUuid;  // whose balance changed
    private final UUID   actorUuid;   // who triggered it (null = plugin/system)
    private final Type   type;
    private final double amount;      // absolute change amount (always positive)
    private final double balanceBefore;
    private final double balanceAfter;
    private final String note;        // optional human-readable description
    private final long   timestamp;

    public Transaction(long id, UUID playerUuid, UUID actorUuid, Type type,
                       double amount, double balanceBefore, double balanceAfter,
                       String note, long timestamp) {
        this.id            = id;
        this.playerUuid    = playerUuid;
        this.actorUuid     = actorUuid;
        this.type          = type;
        this.amount        = amount;
        this.balanceBefore = balanceBefore;
        this.balanceAfter  = balanceAfter;
        this.note          = note;
        this.timestamp     = timestamp;
    }

    public long   getId()            { return id; }
    public UUID   getPlayerUuid()    { return playerUuid; }
    public UUID   getActorUuid()     { return actorUuid; }
    public Type   getType()          { return type; }
    public double getAmount()        { return amount; }
    public double getBalanceBefore() { return balanceBefore; }
    public double getBalanceAfter()  { return balanceAfter; }
    public String getNote()          { return note; }
    public long   getTimestamp()     { return timestamp; }

    /** Whether this was a credit (balance went up). */
    public boolean isCredit() {
        return balanceAfter >= balanceBefore;
    }

    @Override
    public String toString() {
        return "Transaction{id=" + id + ", player=" + playerUuid
                + ", type=" + type + ", amount=" + amount
                + ", before=" + balanceBefore + ", after=" + balanceAfter + '}';
    }
}
