package com.peropixel.sbeconomy.command;

import com.peropixel.sbeconomy.SBEconomy;
import com.peropixel.sbeconomy.util.Lang;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Handles {@code /balance [player]} (aliases: bal, coins, money).
 *
 * <ul>
 *   <li>No argument → show own balance (must be online)</li>
 *   <li>One argument → show another player's balance (requires
 *       {@code sbeconomy.balance.others}). If the target is offline and
 *       their data is not cached, load it async then respond.</li>
 * </ul>
 */
public class BalanceCommand implements CommandExecutor, TabCompleter {

    private final SBEconomy plugin;

    public BalanceCommand(SBEconomy plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            // Own balance
            if (!(sender instanceof Player player)) {
                sender.sendMessage(Lang.PLAYER_ONLY);
                return true;
            }
            showBalance(sender, player.getUniqueId(), player.getName(), false);
        } else {
            // Another player's balance
            if (!sender.hasPermission("sbeconomy.balance.others")) {
                sender.sendMessage(Lang.NO_PERMISSION);
                return true;
            }

            String targetName = args[0];
            Player online = Bukkit.getPlayer(targetName);
            if (online != null) {
                showBalance(sender, online.getUniqueId(), online.getName(), false);
                return true;
            }

            // Offline player — look up UUID then load async
            OfflinePlayer offline = Bukkit.getOfflinePlayerIfCached(targetName);
            if (offline == null) {
                sender.sendMessage(Lang.PLAYER_NOT_FOUND.replace("{player}", targetName));
                return true;
            }

            UUID uuid = offline.getUniqueId();
            var db = com.peropixel.sbcore.api.SBCoreProvider.get();
            if (db == null) { sender.sendMessage(Lang.DB_UNAVAILABLE); return true; }

            if (db.isLoaded(uuid)) {
                showBalance(sender, uuid, offline.getName(), true);
            } else {
                sender.sendMessage(Lang.PREFIX + "§7Loading data for §e" + offline.getName() + "§7...");
                db.loadPlayerData(uuid).thenAccept(data ->
                        Bukkit.getScheduler().runTask(plugin, () ->
                                showBalance(sender, uuid, offline.getName(), true)));
            }
        }
        return true;
    }

    private void showBalance(CommandSender viewer, UUID target, String name, boolean offline) {
        double balance = plugin.getEconomyManager().getBalance(target);
        String symbol  = plugin.getEconomyManager().getCurrencySymbol();
        String plural  = plugin.getEconomyManager().getCurrencyNamePlural();
        boolean isSelf = (viewer instanceof Player p) && p.getUniqueId().equals(target);

        String header = isSelf
                ? Lang.PREFIX + "§6Your Balance"
                : Lang.PREFIX + "§6Balance of §e" + name + (offline ? " §7(offline)" : "");

        viewer.sendMessage(header);
        viewer.sendMessage("  " + ChatColor.YELLOW + symbol + " "
                + ChatColor.WHITE + String.format("%,.2f", balance)
                + " " + ChatColor.GOLD + plural);
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1 && sender.hasPermission("sbeconomy.balance.others")) {
            List<String> names = new ArrayList<>();
            String partial = args[0].toLowerCase();
            for (Player p : Bukkit.getOnlinePlayers()) {
                if (p.getName().toLowerCase().startsWith(partial)) names.add(p.getName());
            }
            return names;
        }
        return List.of();
    }
}
