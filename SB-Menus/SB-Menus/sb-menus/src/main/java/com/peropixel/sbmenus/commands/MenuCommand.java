package com.peropixel.sbmenus.commands;

import com.peropixel.sbmenus.SBMenus;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

public final class MenuCommand implements CommandExecutor, TabCompleter {

    private final SBMenus plugin;
    public MenuCommand(SBMenus plugin) { this.plugin = plugin; }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        String name = cmd.getName().toLowerCase(Locale.ROOT);

        if (name.equals("sbmenu") || name.equals("menu")) {
            if (!(sender instanceof Player p)) { sender.sendMessage("Players only."); return true; }
            if (!p.hasPermission("sbmenus.use")) { p.sendMessage("§cNo permission."); return true; }
            plugin.getMenuManager().open(p, "main");
            return true;
        }
        if (name.equals("time") || name.equals("sbtime")) {
            if (!(sender instanceof Player p)) { sender.sendMessage("Players only."); return true; }
            if (!p.hasPermission("sbmenus.time")) { p.sendMessage("§cNo permission."); return true; }
            plugin.getMenuManager().open(p, "time");
            return true;
        }
        if (name.equals("waldrop") || name.equals("armorvault") || name.equals("av") || name.equals("vault")) {
            if (!(sender instanceof Player p)) { sender.sendMessage("Players only."); return true; }
            if (!p.hasPermission("sbmenus.armorvault")) { p.sendMessage("§cNo permission."); return true; }
            plugin.getMenuManager().open(p, "vault");
            return true;
        }

        if (!sender.hasPermission("sbmenus.admin")) { sender.sendMessage("§cNo permission."); return true; }
        if (args.length == 0) {
            sender.sendMessage("§e/sbmenus reload|give|remove|debug|vault");
            return true;
        }
        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "reload" -> {
                plugin.reloadConfig();
                sender.sendMessage("§aSB-Menus reloaded.");
            }
            case "give" -> {
                Player t = target(sender, args, 1);
                if (t == null) return true;
                plugin.getStarManager().give(t);
                sender.sendMessage("§aGave menu item to " + t.getName());
            }
            case "remove" -> {
                Player t = target(sender, args, 1);
                if (t == null) return true;
                plugin.getStarManager().remove(t);
                sender.sendMessage("§aRemoved menu item from " + t.getName());
            }
            case "debug" -> {
                Player t = target(sender, args, 1);
                if (t == null) return true;
                sender.sendMessage("§6── SB-Menus debug: §f" + t.getName());
                sender.sendMessage("§7Has star: §f" + plugin.getStarManager().hasMenuItem(t));
                sender.sendMessage("§7Menu: §f" + plugin.getMenuManager().session(t).getCurrentMenu());
                sender.sendMessage("§7Collection level: §f" + plugin.getIntegrations().getCollectionLevel(t));
                sender.sendMessage("§7Vault slots: §f" + plugin.getVaultManager().unlockedSlots(t)
                    + "/" + plugin.getVaultManager().maxSlots());
                sender.sendMessage("§7Coins: §f" + plugin.getIntegrations().formatCoins(t));
            }
            case "vault" -> {
                Player t = target(sender, args, 1);
                if (t == null) return true;
                if (!(sender instanceof Player admin)) { sender.sendMessage("Players only."); return true; }
                plugin.getMenuManager().open(t, "vault");
                admin.sendMessage("§aOpened vault for " + t.getName());
            }
            default -> sender.sendMessage("§e/sbmenus reload|give|remove|debug|vault");
        }
        return true;
    }

    private Player target(CommandSender sender, String[] args, int idx) {
        if (args.length <= idx) {
            if (sender instanceof Player p) return p;
            sender.sendMessage("§cSpecify a player.");
            return null;
        }
        Player t = Bukkit.getPlayerExact(args[idx]);
        if (t == null) sender.sendMessage("§cPlayer not found.");
        return t;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command cmd, String alias, String[] args) {
        if (!cmd.getName().equalsIgnoreCase("sbmenus")) return List.of();
        if (args.length == 1) {
            return Stream.of("reload", "give", "remove", "debug", "vault")
                .filter(s -> s.startsWith(args[0].toLowerCase(Locale.ROOT))).toList();
        }
        if (args.length == 2) {
            return Bukkit.getOnlinePlayers().stream()
                .map(Player::getName)
                .filter(n -> n.toLowerCase(Locale.ROOT).startsWith(args[1].toLowerCase(Locale.ROOT)))
                .toList();
        }
        return List.of();
    }
}
