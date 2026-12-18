package com.peropixel.sbeconomy.command;

import com.peropixel.sbeconomy.SBEconomy;
import com.peropixel.sbeconomy.api.EconomyResponse;
import com.peropixel.sbeconomy.api.Transaction;
import com.peropixel.sbeconomy.util.Lang;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.UUID;

/**
 * Handles {@code /eco <add|remove|set|reset|history> <player> [amount]}.
 *
 * <p>All subcommands require {@code sbeconomy.admin}. Changes broadcast
 * to all admins with {@code sbeconomy.admin.notify} if configured.</p>
 *
 * <pre>
 * /eco add     <player> <amount>   – add coins
 * /eco remove  <player> <amount>   – remove coins
 * /eco set     <player> <amount>   – set exact balance
 * /eco reset   <player>            – reset to starting balance
 * /eco history <player> [entries]  – show transaction history
 * </pre>
 */
public class EcoCommand implements CommandExecutor, TabCompleter {

    private static final SimpleDateFormat DATE_FMT = new SimpleDateFormat("dd/MM HH:mm:ss");
    private static final List<String> SUBCOMMANDS  = List.of("add", "remove", "set", "reset", "history");

    private final SBEconomy plugin;

    public EcoCommand(SBEconomy plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("sbeconomy.admin")) {
            sender.sendMessage(Lang.NO_PERMISSION);
            return true;
        }
        if (args.length < 2) {
            sendHelp(sender);
            return true;
        }

        String sub        = args[0].toLowerCase();
        String targetName = args[1];

        Player online     = Bukkit.getPlayer(targetName);
        UUID adminUuid    = sender instanceof Player p ? p.getUniqueId() : null;

        // History doesn't require the player to be online
        if (sub.equals("history")) {
            handleHistory(sender, targetName, args);
            return true;
        }

        // All other subcommands require the player to be online + loaded
        if (online == null) {
            sender.sendMessage(Lang.PLAYER_NOT_FOUND.replace("{player}", targetName));
            return true;
        }

        var db = com.peropixel.sbcore.api.SBCoreProvider.get();
        if (db == null || !db.isLoaded(online.getUniqueId())) {
            sender.sendMessage(Lang.DB_UNAVAILABLE);
            return true;
        }

        switch (sub) {
            case "add"    -> handleAdd(sender, online, args, adminUuid);
            case "remove" -> handleRemove(sender, online, args, adminUuid);
            case "set"    -> handleSet(sender, online, args, adminUuid);
            case "reset"  -> handleReset(sender, online, adminUuid);
            default       -> sendHelp(sender);
        }
        return true;
    }

    // ------------------------------------------------------------------
    // Subcommand handlers
    // ------------------------------------------------------------------

    private void handleAdd(CommandSender sender, Player target, String[] args, UUID admin) {
        double amount = parseAmount(sender, args, 2);
        if (amount < 0) return;

        EconomyResponse result = plugin.getEconomyManager().adminAdd(target.getUniqueId(), amount, admin);
        if (result.isSuccess()) {
            String formatted = plugin.getEconomyManager().format(amount);
            sender.sendMessage(Lang.ECO_ADD_SUCCESS
                    .replace("{amount}", formatted)
                    .replace("{player}", target.getName())
                    .replace("{balance}", plugin.getEconomyManager().format(result.getNewBalance())));
            target.sendMessage(Lang.ECO_RECEIVED
                    .replace("{amount}", formatted)
                    .replace("{balance}", plugin.getEconomyManager().format(result.getNewBalance())));
            broadcastAdmin(sender, "§e" + sender.getName() + " §7added §6" + formatted
                    + " §7to §e" + target.getName() + "§7. New balance: §6"
                    + plugin.getEconomyManager().format(result.getNewBalance()));
        } else {
            sender.sendMessage(Lang.ECO_FAIL.replace("{reason}", result.getReason(
                    plugin.getEconomyManager().getCurrencyNamePlural())));
        }
    }

    private void handleRemove(CommandSender sender, Player target, String[] args, UUID admin) {
        double amount = parseAmount(sender, args, 2);
        if (amount < 0) return;

        EconomyResponse result = plugin.getEconomyManager().adminRemove(target.getUniqueId(), amount, admin);
        if (result.isSuccess()) {
            String formatted = plugin.getEconomyManager().format(amount);
            sender.sendMessage(Lang.ECO_REMOVE_SUCCESS
                    .replace("{amount}", formatted)
                    .replace("{player}", target.getName())
                    .replace("{balance}", plugin.getEconomyManager().format(result.getNewBalance())));
            target.sendMessage(Lang.ECO_DEDUCTED
                    .replace("{amount}", formatted)
                    .replace("{balance}", plugin.getEconomyManager().format(result.getNewBalance())));
            broadcastAdmin(sender, "§e" + sender.getName() + " §7removed §6" + formatted
                    + " §7from §e" + target.getName() + "§7. New balance: §6"
                    + plugin.getEconomyManager().format(result.getNewBalance()));
        } else {
            sender.sendMessage(Lang.ECO_FAIL.replace("{reason}", result.getReason(
                    plugin.getEconomyManager().getCurrencyNamePlural())));
        }
    }

    private void handleSet(CommandSender sender, Player target, String[] args, UUID admin) {
        double amount = parseAmount(sender, args, 2);
        if (amount < 0) return;

        EconomyResponse result = plugin.getEconomyManager().adminSet(target.getUniqueId(), amount, admin);
        if (result.isSuccess()) {
            String formatted = plugin.getEconomyManager().format(amount);
            sender.sendMessage(Lang.ECO_SET_SUCCESS
                    .replace("{amount}", formatted)
                    .replace("{player}", target.getName()));
            target.sendMessage(Lang.ECO_SET_NOTIFY
                    .replace("{balance}", formatted));
            broadcastAdmin(sender, "§e" + sender.getName() + " §7set §e" + target.getName()
                    + "§7's balance to §6" + formatted);
        } else {
            sender.sendMessage(Lang.ECO_FAIL.replace("{reason}", result.getReason(
                    plugin.getEconomyManager().getCurrencyNamePlural())));
        }
    }

    private void handleReset(CommandSender sender, Player target, UUID admin) {
        EconomyResponse result = plugin.getEconomyManager().adminReset(target.getUniqueId(), admin);
        if (result.isSuccess()) {
            String formatted = plugin.getEconomyManager().format(result.getNewBalance());
            sender.sendMessage(Lang.ECO_RESET_SUCCESS
                    .replace("{player}", target.getName())
                    .replace("{balance}", formatted));
            target.sendMessage(Lang.ECO_RESET_NOTIFY.replace("{balance}", formatted));
            broadcastAdmin(sender, "§e" + sender.getName() + " §7reset §e" + target.getName()
                    + "§7's balance to §6" + formatted);
        } else {
            sender.sendMessage(Lang.ECO_FAIL.replace("{reason}", result.getReason(
                    plugin.getEconomyManager().getCurrencyNamePlural())));
        }
    }

    private void handleHistory(CommandSender sender, String targetName, String[] args) {
        OfflinePlayer offline = Bukkit.getOfflinePlayerIfCached(targetName);
        Player online         = Bukkit.getPlayer(targetName);
        UUID uuid             = online != null ? online.getUniqueId()
                              : offline != null ? offline.getUniqueId() : null;

        if (uuid == null) {
            sender.sendMessage(Lang.PLAYER_NOT_FOUND.replace("{player}", targetName));
            return;
        }

        int limit = 10;
        if (args.length >= 3) {
            try { limit = Math.min(50, Integer.parseInt(args[2])); }
            catch (NumberFormatException ignored) {}
        }

        String displayName = online != null ? online.getName()
                : offline != null ? offline.getName() : targetName;
        final int finalLimit = limit;

        // Load player data if not cached, then fetch history
        var db = com.peropixel.sbcore.api.SBCoreProvider.get();
        Runnable fetchHistory = () ->
            plugin.getEconomyManager().getTransactionHistory(uuid, finalLimit)
                    .thenAccept(txList -> Bukkit.getScheduler().runTask(plugin, () -> {
                        sender.sendMessage(Lang.PREFIX + "§6--- §eTransaction History: §f" + displayName
                                + " §7(last " + txList.size() + ") §6---");
                        if (txList.isEmpty()) {
                            sender.sendMessage("  §7No transactions found.");
                            return;
                        }
                        for (Transaction tx : txList) {
                            String sign   = tx.isCredit() ? ChatColor.GREEN + "+" : ChatColor.RED + "-";
                            String date   = DATE_FMT.format(new Date(tx.getTimestamp()));
                            String typeStr = tx.getType().name().replace("_", " ");
                            sender.sendMessage(
                                    "  §8[" + date + "] "
                                    + sign + plugin.getEconomyManager().format(tx.getAmount())
                                    + " §7| §f" + typeStr
                                    + " §7| bal: §f" + String.format("%,.2f", tx.getBalanceAfter())
                                    + (tx.getNote() != null ? " §8(" + tx.getNote() + ")" : "")
                            );
                        }
                    }));

        if (db != null && !db.isLoaded(uuid)) {
            db.loadPlayerData(uuid).thenRun(fetchHistory);
        } else {
            fetchHistory.run();
        }
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private double parseAmount(CommandSender sender, String[] args, int index) {
        if (args.length <= index) {
            sender.sendMessage(Lang.PREFIX + "§cPlease specify an amount.");
            return -1;
        }
        try {
            double val = Double.parseDouble(args[index].replace(",", ""));
            if (val < 0) throw new NumberFormatException();
            return val;
        } catch (NumberFormatException e) {
            sender.sendMessage(Lang.INVALID_AMOUNT);
            return -1;
        }
    }

    private void broadcastAdmin(CommandSender initiator, String message) {
        if (!plugin.getConfig().getBoolean("broadcast-admin-changes", true)) return;
        String full = Lang.PREFIX + message;
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (p.hasPermission("sbeconomy.admin.notify")
                    && !(initiator instanceof Player init && init.equals(p))) {
                p.sendMessage(full);
            }
        }
    }

    private void sendHelp(CommandSender sender) {
        sender.sendMessage(Lang.PREFIX + "§6--- §eEco Commands §6---");
        sender.sendMessage("§e/eco add <player> <amount> §7— Add coins");
        sender.sendMessage("§e/eco remove <player> <amount> §7— Remove coins");
        sender.sendMessage("§e/eco set <player> <amount> §7— Set balance");
        sender.sendMessage("§e/eco reset <player> §7— Reset to starting balance");
        sender.sendMessage("§e/eco history <player> [limit] §7— View transaction history");
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!sender.hasPermission("sbeconomy.admin")) return List.of();
        if (args.length == 1) {
            return SUBCOMMANDS.stream().filter(s -> s.startsWith(args[0].toLowerCase())).toList();
        }
        if (args.length == 2) {
            List<String> names = new ArrayList<>();
            String partial = args[1].toLowerCase();
            for (Player p : Bukkit.getOnlinePlayers()) {
                if (p.getName().toLowerCase().startsWith(partial)) names.add(p.getName());
            }
            return names;
        }
        return List.of();
    }
}
