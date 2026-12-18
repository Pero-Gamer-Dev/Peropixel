package com.peropixel.sbeconomy.bank.command;

import com.peropixel.sbeconomy.SBEconomy;
import com.peropixel.sbeconomy.bank.manager.BankLang;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.List;

/**
 * {@code /bank} — opens the main bank GUI.
 * If the player's account is not yet in the cache, it is loaded async
 * and the GUI opens automatically when ready.
 */
public class BankCommand implements CommandExecutor, TabCompleter {

    private final SBEconomy plugin;

    public BankCommand(SBEconomy plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(BankLang.PREFIX + "§cThis command can only be used by players.");
            return true;
        }
        // BankGUI.open handles loading the account async if not cached
        plugin.getBankGUI().open(player);
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender s, Command c, String a, String[] args) {
        return List.of();
    }
}
