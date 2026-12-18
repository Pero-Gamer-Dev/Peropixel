package com.peropixel.sbeconomy.bank.manager;

/**
 * Messages specific to the bank system.
 */
public final class BankLang {

    private BankLang() {}

    public static final String PREFIX = "§6[§e🏦 Bank§6] §r";

    public static final String ACCOUNT_LOADING  = PREFIX + "§7Loading your bank account...";
    public static final String NO_ACCOUNT        = PREFIX + "§cYour bank account is not loaded yet. Please wait.";
    public static final String INVALID_AMOUNT    = PREFIX + "§cInvalid amount. Enter a positive number.";
    public static final String DEPOSIT_USAGE     = PREFIX + "§cUsage: §e/deposit <amount>";
    public static final String WITHDRAW_USAGE    = PREFIX + "§cUsage: §e/withdraw <amount>";
    public static final String LOAN_REPAY_USAGE  = PREFIX + "§cUsage: §e/loan repay <amount>";
}
