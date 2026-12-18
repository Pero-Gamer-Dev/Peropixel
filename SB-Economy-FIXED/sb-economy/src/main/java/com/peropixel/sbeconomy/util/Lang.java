package com.peropixel.sbeconomy.util;

/**
 * Central store for all player-facing messages used by SB-Economy.
 * Placeholders use {key} syntax, substituted with String#replace at the call site.
 */
public final class Lang {

    private Lang() {}

    public static final String PREFIX = "§6[§eSB-Economy§6] §r";

    // ------------------------------------------------------------------
    // Generic
    // ------------------------------------------------------------------
    public static final String NO_PERMISSION  = PREFIX + "§cYou don't have permission to do that.";
    public static final String PLAYER_ONLY    = PREFIX + "§cThis command can only be used by players.";
    public static final String PLAYER_NOT_FOUND = PREFIX + "§cPlayer §e{player} §cwas not found.";
    public static final String DB_UNAVAILABLE = PREFIX + "§cDatabase is temporarily unavailable. Try again shortly.";
    public static final String INVALID_AMOUNT = PREFIX + "§cInvalid amount. Please enter a positive number.";

    // ------------------------------------------------------------------
    // /balance
    // ------------------------------------------------------------------
    public static final String BALANCE_SELF   = PREFIX + "§6Your balance: §e{symbol} §f{balance} §6{currency}";
    public static final String BALANCE_OTHER  = PREFIX + "§e{player}§6's balance: §e{symbol} §f{balance} §6{currency}";

    // ------------------------------------------------------------------
    // /pay
    // ------------------------------------------------------------------
    public static final String PAY_SENT     = PREFIX + "§aYou sent §e{amount} §ato §e{player}§a. "
                                             + "Your new balance: §e{balance}";
    public static final String PAY_RECEIVED = PREFIX + "§aYou received §e{amount} §afrom §e{player}§a. "
                                             + "Your new balance: §e{balance}";
    public static final String PAY_COOLDOWN = PREFIX + "§cPlease wait §e{seconds}s §cbefore paying again.";

    // ------------------------------------------------------------------
    // /eco admin
    // ------------------------------------------------------------------
    public static final String ECO_ADD_SUCCESS    = PREFIX + "§aAdded §e{amount} §ato §e{player}§a. "
                                                   + "New balance: §e{balance}";
    public static final String ECO_REMOVE_SUCCESS = PREFIX + "§aRemoved §e{amount} §afrom §e{player}§a. "
                                                   + "New balance: §e{balance}";
    public static final String ECO_SET_SUCCESS    = PREFIX + "§aSet §e{player}§a's balance to §e{amount}§a.";
    public static final String ECO_RESET_SUCCESS  = PREFIX + "§aReset §e{player}§a's balance to §e{balance}§a.";
    public static final String ECO_FAIL           = PREFIX + "§cOperation failed: §e{reason}";

    // ------------------------------------------------------------------
    // Player notifications from admin actions
    // ------------------------------------------------------------------
    public static final String ECO_RECEIVED    = PREFIX + "§aAn admin added §e{amount} §ato your balance. "
                                                + "New balance: §e{balance}";
    public static final String ECO_DEDUCTED    = PREFIX + "§cAn admin removed §e{amount} §cfrom your balance. "
                                                + "New balance: §e{balance}";
    public static final String ECO_SET_NOTIFY  = PREFIX + "§aAn admin set your balance to §e{balance}§a.";
    public static final String ECO_RESET_NOTIFY = PREFIX + "§aYour balance has been reset to §e{balance}§a.";

    // ------------------------------------------------------------------
    // Events
    // ------------------------------------------------------------------
    public static final String FIRST_JOIN_BONUS = PREFIX + "§aWelcome! You've received §e{amount} §ato get started!";
}
