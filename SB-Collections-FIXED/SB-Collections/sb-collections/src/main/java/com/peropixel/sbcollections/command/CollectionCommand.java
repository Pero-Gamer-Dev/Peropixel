package com.peropixel.sbcollections.command;

import com.peropixel.sbcollections.SBCollections;
import com.peropixel.sbcollections.model.*;
import org.bukkit.*;
import org.bukkit.command.*;
import org.bukkit.entity.Player;

import java.util.*;

/**
 * /collection — main player command.
 *
 * /collection                    → open collection menu GUI
 * /collection <category>         → open category detail GUI
 * /collection info <category>    → show text summary in chat
 * /collection top <category>     → top 10 players in category by XP
 *
 * Admin:
 * /collection give <player> <category> <xp>  → force-grant XP
 * /collection reset <player> <category>       → reset progress
 * /collection reload                          → reload registry
 */
public class CollectionCommand implements CommandExecutor, TabCompleter {

    private final SBCollections plugin;

    public CollectionCommand(SBCollections plugin) { this.plugin = plugin; }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (args.length == 0) {
            if (!(sender instanceof Player p)) { sender.sendMessage("§cPlayers only."); return true; }
            plugin.getCollectionMenuGUI().open(p); return true;
        }

        String sub = args[0].toLowerCase();

        // Open category by name
        CollectionCategory directCat = parseCategory(sub);
        if (directCat != null && sender instanceof Player p) {
            plugin.getCollectionDetailGUI().open(p, directCat); return true;
        }

        switch (sub) {
            case "info" -> {
                if (!(sender instanceof Player p)) { sender.sendMessage("§cPlayers only."); return true; }
                CollectionCategory cat = args.length >= 2 ? parseCategory(args[1]) : null;
                UUID pid = plugin.getCollectionEngine().resolveProfileIdPublic(p);
                if (cat != null) {
                    CollectionProgress prog = plugin.getProgressManager().getProgress(pid, cat);
                    p.sendMessage("§6─── §e" + cat.getIcon() + " " + cat.getDisplayName() + " §6───");
                    p.sendMessage("§7Tier: §f" + roman(prog.getTier()) + " §7| XP: §f" + prog.getXp());
                    p.sendMessage("§7Crafting Speed Bonus: §a+" + String.format("%.0f", plugin.getCollectionEngine().getCraftingSpeedBonus(pid)*100) + "%");
                    p.sendMessage("§7Minion Bonus: §a+" + String.format("%.0f", plugin.getCollectionEngine().getMinionBonus(pid)*100) + "%");
                } else {
                    p.sendMessage("§6─── §eYour Collections §6───");
                    for (CollectionCategory c : CollectionCategory.values()) {
                        CollectionProgress prog = plugin.getProgressManager().getProgress(pid, c);
                        p.sendMessage("  " + c.getIcon() + " §e" + c.getDisplayName() + " §7T" + prog.getTier() + " §8(" + prog.getXp() + " XP)");
                    }
                    p.sendMessage("§7Crafting Speed: §a+" + String.format("%.0f", plugin.getCollectionEngine().getCraftingSpeedBonus(pid)*100) + "%");
                    p.sendMessage("§7Minion Output: §a+" + String.format("%.0f", plugin.getCollectionEngine().getMinionBonus(pid)*100) + "%");
                }
            }

            case "give" -> {
                if (!sender.hasPermission("sbcollections.admin")) { sender.sendMessage("§cNo permission."); return true; }
                if (args.length < 4) { sender.sendMessage("§cUsage: /collection give <player> <category> <xp>"); return true; }
                Player target = Bukkit.getPlayer(args[1]);
                if (target == null) { sender.sendMessage("§cPlayer not found."); return true; }
                CollectionCategory cat = parseCategory(args[2]);
                if (cat == null) { sender.sendMessage("§cUnknown category: " + args[2]); return true; }
                long xp;
                try { xp = Long.parseLong(args[3]); } catch (NumberFormatException e) { sender.sendMessage("§cInvalid XP amount."); return true; }
                plugin.getCollectionEngine().grantXp(target, cat, xp);
                sender.sendMessage("§a[Collections] Granted §e" + xp + "§a XP in §e" + cat.getDisplayName() + "§a to §e" + target.getName() + "§a.");
            }

            case "reset" -> {
                if (!sender.hasPermission("sbcollections.admin")) { sender.sendMessage("§cNo permission."); return true; }
                if (args.length < 3) { sender.sendMessage("§cUsage: /collection reset <player> <category>"); return true; }
                Player target = Bukkit.getPlayer(args[1]);
                if (target == null) { sender.sendMessage("§cPlayer not found (must be online)."); return true; }
                CollectionCategory cat = parseCategory(args[2]);
                if (cat == null) { sender.sendMessage("§cUnknown category."); return true; }
                UUID pid = plugin.getCollectionEngine().resolveProfileIdPublic(target);
                CollectionProgress fresh = new CollectionProgress(pid, cat, 0, 0);
                plugin.getProgressManager().getAllProgress(pid).put(cat, fresh);
                plugin.getRepository().save(fresh);
                sender.sendMessage("§a[Collections] Reset §e" + target.getName() + "§a's " + cat.getDisplayName() + " collection.");
            }

            case "reload" -> {
                if (!sender.hasPermission("sbcollections.admin")) { sender.sendMessage("§cNo permission."); return true; }
                plugin.getCollectionRegistry().load();
                sender.sendMessage("§a[Collections] Registry reloaded.");
            }

            default -> {
                sender.sendMessage("§6/collection §7— open menu");
                sender.sendMessage("§6/collection <category> §7— open category");
                sender.sendMessage("§6/collection info [category] §7— text summary");
                if (sender.hasPermission("sbcollections.admin")) {
                    sender.sendMessage("§c/collection give <player> <category> <xp>");
                    sender.sendMessage("§c/collection reset <player> <category>");
                    sender.sendMessage("§c/collection reload");
                }
            }
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command cmd, String alias, String[] args) {
        if (args.length == 1) {
            List<String> opts = new ArrayList<>(List.of("info","give","reset","reload"));
            for (CollectionCategory c : CollectionCategory.values()) opts.add(c.name().toLowerCase());
            return opts.stream().filter(s -> s.startsWith(args[0].toLowerCase())).toList();
        }
        if (args.length == 2 && List.of("give","reset").contains(args[0].toLowerCase()))
            return Bukkit.getOnlinePlayers().stream().map(Player::getName)
                .filter(n -> n.toLowerCase().startsWith(args[1].toLowerCase())).toList();
        if (args.length == 3 && List.of("give","reset","info").contains(args[0].toLowerCase()))
            return Arrays.stream(CollectionCategory.values()).map(c -> c.name().toLowerCase())
                .filter(c -> c.startsWith(args[2].toLowerCase())).toList();
        return List.of();
    }

    private CollectionCategory parseCategory(String s) {
        for (CollectionCategory c : CollectionCategory.values())
            if (c.name().equalsIgnoreCase(s) || c.getDisplayName().equalsIgnoreCase(s)) return c;
        return null;
    }

    private String roman(int n) {
        String[] r = {"0","I","II","III","IV","V"};
        return n < r.length ? r[n] : String.valueOf(n);
    }
}
