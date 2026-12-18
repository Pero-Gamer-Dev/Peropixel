package com.peropixel.sbeconomy.bank.command;

import com.peropixel.sbcore.api.DatabaseAPI;
import com.peropixel.sbcore.api.SBCoreProvider;
import com.peropixel.sbeconomy.SBEconomy;
import com.peropixel.sbeconomy.bank.manager.BankLang;
import com.peropixel.sbeconomy.bank.manager.BankManager;
import com.peropixel.sbeconomy.bank.model.BankAccount;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.List;

/**
 * {@code /deposit <amount|all>} — transfers coins from wallet into the bank.
 *
 * <p>Supports {@code all} as a shorthand to deposit the player's entire
 * wallet balance (capped at the remaining bank capacity).</p>
 */
public class DepositCommand implements CommandExecutor, TabCompleter {

    private final SBEconomy plugin;

    public DepositCommand(SBEconomy plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(BankLang.PREFIX + "§cPlayers only.");
            return true;
        }

        if (args.length < 1) {
            player.sendMessage(BankLang.DEPOSIT_USAGE);
            return true;
        }

        BankAccount account = plugin.getBankManager().getAccount(player.getUniqueId());
        if (account == null) {
            player.sendMessage(BankLang.ACCOUNT_LOADING);
            plugin.getBankManager().loadAccount(player.getUniqueId())
                    .thenRun(() -> org.bukkit.Bukkit.getScheduler().runTask(plugin,
                            () -> onCommand(sender, command, label, args)));
            return true;
        }

        DatabaseAPI db = SBCoreProvider.get();
        if (db == null || !db.isLoaded(player.getUniqueId())) {
            player.sendMessage(BankLang.PREFIX + "§cDatabase unavailable.");
            return true;
        }

        double amount;
        if (args[0].equalsIgnoreCase("all")) {
            double wallet   = db.getCoins(player.getUniqueId());
            double capacity = account.getRemainingCapacity();
            amount = Math.min(wallet, capacity);
            if (amount <= 0) {
                player.sendMessage(BankLang.PREFIX + "§cYour wallet is empty or your bank is full.");
                return true;
            }
        } else {
            try {
                amount = Double.parseDouble(args[0].replace(",", ""));
            } catch (NumberFormatException e) {
                player.sendMessage(BankLang.INVALID_AMOUNT);
                return true;
            }
        }

        BankManager.BankResult result = plugin.getBankManager().deposit(player, amount);
        player.sendMessage(BankLang.PREFIX + result.message());
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender s, Command c, String a, String[] args) {
        if (args.length == 1) return List.of("all", "1000", "100000", "1000000");
        return List.of();
    }
}
