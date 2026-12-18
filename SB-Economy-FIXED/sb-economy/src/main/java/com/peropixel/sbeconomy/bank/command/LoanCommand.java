package com.peropixel.sbeconomy.bank.command;

import com.peropixel.sbeconomy.SBEconomy;
import com.peropixel.sbeconomy.bank.manager.BankLang;
import com.peropixel.sbeconomy.bank.manager.BankManager;
import com.peropixel.sbeconomy.bank.model.ActiveLoan;
import com.peropixel.sbeconomy.bank.model.BankAccount;
import com.peropixel.sbeconomy.bank.model.LoanTier;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

/**
 * {@code /loan <take|repay|info>} — command-line loan management.
 *
 * <pre>
 * /loan                      → open loan GUI (alias for /bank → loans)
 * /loan take <basic|silver|gold> → take a loan of the given tier
 * /loan repay <amount|all>   → repay part or all of the active loan
 * /loan info                 → show active loan details in chat
 * </pre>
 */
public class LoanCommand implements CommandExecutor, TabCompleter {

    private final SBEconomy plugin;

    public LoanCommand(SBEconomy plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(BankLang.PREFIX + "§cPlayers only.");
            return true;
        }

        // No args → open GUI
        if (args.length == 0) {
            plugin.getBankLoanGUI().open(player);
            return true;
        }

        String sub = args[0].toLowerCase();

        switch (sub) {
            case "take"  -> handleTake(player, args);
            case "repay" -> handleRepay(player, args);
            case "info"  -> handleInfo(player);
            default      -> sendHelp(player);
        }
        return true;
    }

    // ------------------------------------------------------------------
    // /loan take <tier>
    // ------------------------------------------------------------------

    private void handleTake(Player player, String[] args) {
        if (args.length < 2) {
            player.sendMessage(BankLang.PREFIX + "§cUsage: §e/loan take <basic|silver|gold>");
            return;
        }

        LoanTier tier;
        try {
            tier = LoanTier.valueOf(args[1].toUpperCase());
        } catch (IllegalArgumentException e) {
            player.sendMessage(BankLang.PREFIX + "§cUnknown tier. Use: §ebasic§c, §esilver§c, §egold");
            return;
        }

        BankAccount account = plugin.getBankManager().getAccount(player.getUniqueId());
        if (account == null) {
            player.sendMessage(BankLang.ACCOUNT_LOADING);
            plugin.getBankManager().loadAccount(player.getUniqueId())
                    .thenRun(() -> org.bukkit.Bukkit.getScheduler().runTask(plugin,
                            () -> handleTake(player, args)));
            return;
        }

        BankManager.BankResult result = plugin.getBankManager().takeLoan(player, tier);
        player.sendMessage(BankLang.PREFIX + result.message());
    }

    // ------------------------------------------------------------------
    // /loan repay <amount|all>
    // ------------------------------------------------------------------

    private void handleRepay(Player player, String[] args) {
        if (args.length < 2) {
            player.sendMessage(BankLang.LOAN_REPAY_USAGE);
            return;
        }

        BankAccount account = plugin.getBankManager().getAccount(player.getUniqueId());
        if (account == null) {
            player.sendMessage(BankLang.NO_ACCOUNT);
            return;
        }
        if (!account.hasActiveLoan()) {
            player.sendMessage(BankLang.PREFIX + "§cYou have no active loan.");
            return;
        }

        double amount;
        if (args[1].equalsIgnoreCase("all")) {
            amount = account.getActiveLoan().getTotalOwed();
        } else {
            try {
                amount = Double.parseDouble(args[1].replace(",", ""));
            } catch (NumberFormatException e) {
                player.sendMessage(BankLang.INVALID_AMOUNT);
                return;
            }
        }

        BankManager.BankResult result = plugin.getBankManager().repayLoan(player, amount);
        player.sendMessage(BankLang.PREFIX + result.message());
    }

    // ------------------------------------------------------------------
    // /loan info
    // ------------------------------------------------------------------

    private void handleInfo(Player player) {
        BankAccount account = plugin.getBankManager().getAccount(player.getUniqueId());
        if (account == null) { player.sendMessage(BankLang.NO_ACCOUNT); return; }

        if (!account.hasActiveLoan()) {
            player.sendMessage(BankLang.PREFIX + "§aYou have no active loans. "
                    + "Use §e/loan take <basic|silver|gold> §ato borrow coins.");
            return;
        }

        ActiveLoan loan = account.getActiveLoan();
        player.sendMessage(BankLang.PREFIX + "§6--- §eActive Loan §6---");
        player.sendMessage("  §7Tier:        " + loan.getTier().getColoredRank()
                + " " + loan.getTier().getDisplayName());
        player.sendMessage("  §7Principal:   §f" + BankManager.formatCoins(loan.getPrincipal()));
        player.sendMessage("  §7Interest:    §c" + BankManager.formatCoins(loan.getAccruedInterest()));
        player.sendMessage("  §7Total owed:  §e" + BankManager.formatCoins(loan.getTotalOwed()));
        player.sendMessage("  §7Rate:        §c" + loan.getTier().getInterestDisplay() + " monthly");
        player.sendMessage("  §7Days active: §f" + loan.getDaysActive());
        player.sendMessage("  §7To repay:    §e/loan repay all");
    }

    // ------------------------------------------------------------------
    // Help
    // ------------------------------------------------------------------

    private void sendHelp(Player player) {
        player.sendMessage(BankLang.PREFIX + "§6--- §eLoan Commands §6---");
        player.sendMessage("§e/loan §7— Open loan GUI");
        player.sendMessage("§e/loan take <basic|silver|gold> §7— Take a loan");
        player.sendMessage("§e/loan repay <amount|all> §7— Repay your loan");
        player.sendMessage("§e/loan info §7— View current loan details");
        player.sendMessage("");
        for (LoanTier tier : LoanTier.values()) {
            player.sendMessage(tier.getColoredRank() + " " + tier.getDisplayName()
                    + " §7— Max: §f" + BankManager.formatCoins(tier.getMaxAmount())
                    + " §7| Interest: §c" + tier.getInterestDisplay() + "/month"
                    + " §7| Req: §f" + tier.getRequirementDescription());
        }
    }

    // ------------------------------------------------------------------
    // Tab complete
    // ------------------------------------------------------------------

    @Override
    public List<String> onTabComplete(CommandSender s, Command c, String a, String[] args) {
        if (args.length == 1) {
            return List.of("take", "repay", "info").stream()
                    .filter(sub -> sub.startsWith(args[0].toLowerCase()))
                    .toList();
        }
        if (args.length == 2) {
            if (args[0].equalsIgnoreCase("take")) {
                return List.of("basic", "silver", "gold").stream()
                        .filter(t -> t.startsWith(args[1].toLowerCase()))
                        .toList();
            }
            if (args[0].equalsIgnoreCase("repay")) {
                return List.of("all", "100000", "500000", "1000000");
            }
        }
        return List.of();
    }
}
