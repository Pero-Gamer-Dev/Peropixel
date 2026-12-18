package com.peropixel.sbitems.command;

import com.peropixel.sbitems.SBItems;
import com.peropixel.sbitems.model.*;
import com.peropixel.sbitems.util.Lang;
import org.bukkit.*;
import org.bukkit.command.*;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.*;

/**
 * /item — main command.
 *
 * Player:
 *   /item menu         → open item compendium GUI
 *   /item info         → show stats of held item in chat
 *   /item upgrade      → upgrade held item (costs Mutation Essence)
 *   /item roll         → roll RNG modifiers on held item
 *
 * Admin (sbitems.admin):
 *   /item give <player> <itemId> [amount]
 *   /item give <itemId>           → give to self
 *   /item create <itemId>         → placeholder (registry is code-driven)
 *   /item edit <itemId>           → show current definition
 *   /item reload                  → reload all item definitions
 *   /item list [type|rarity]      → list all registered items
 */
public class ItemCommand implements CommandExecutor, TabCompleter {

    private final SBItems plugin;

    public ItemCommand(SBItems plugin) { this.plugin = plugin; }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (args.length == 0) {
            if (!(sender instanceof Player p)) { sender.sendMessage(Lang.PLAYER_ONLY); return true; }
            plugin.getItemMenuGUI().open(p);
            return true;
        }

        switch (args[0].toLowerCase()) {

            // ── menu ──────────────────────────────────────────────────
            case "menu" -> {
                if (!(sender instanceof Player p)) { sender.sendMessage(Lang.PLAYER_ONLY); return true; }
                plugin.getItemMenuGUI().open(p);
            }

            // ── info ──────────────────────────────────────────────────
            case "info" -> {
                if (!(sender instanceof Player p)) { sender.sendMessage(Lang.PLAYER_ONLY); return true; }
                ItemStack hand = p.getInventory().getItemInMainHand();
                Optional<SBItem> def = plugin.getItemRegistry().fromItemStack(hand);
                if (def.isEmpty()) { p.sendMessage(Lang.NOT_SB); return true; }
                SBItem item = def.get();
                int upLevel = plugin.getItemRegistry().getUpgradeLevel(hand);
                int xp      = plugin.getItemRegistry().getItemXp(hand);
                p.sendMessage("");
                p.sendMessage(item.getRarity().getColorCode() + "§l" + item.getDisplayName()
                        + (upLevel > 0 ? " §7[+" + upLevel + "]" : ""));
                p.sendMessage("§7Type: §f" + item.getType().getDisplayName()
                        + " §7| Rarity: " + item.getRarity().getColorCode() + item.getRarity().getName());
                ItemStats eff = item.getEffectiveStats(upLevel);
                eff.asMap().forEach((st, v) -> p.sendMessage("§7 " + eff.formatValue(st, v)));
                if (!item.getAbilities().isEmpty()) {
                    p.sendMessage("§6Abilities:");
                    item.getAbilities().forEach(ab -> p.sendMessage("  §6✦ §f" + ab.getDisplayName() + " §7- " + ab.getDescription()));
                }
                if (item.getMaxUpgradeLevel() > 0)
                    p.sendMessage("§eItem XP: §f" + xp + " §8| §eUpgrade: §f" + upLevel + "/" + item.getMaxUpgradeLevel());
                p.sendMessage("");
            }

            // ── upgrade ───────────────────────────────────────────────
            case "upgrade" -> {
                if (!(sender instanceof Player p)) { sender.sendMessage(Lang.PLAYER_ONLY); return true; }
                plugin.getItemManager().upgradeItem(p, p.getInventory().getItemInMainHand());
            }

            // ── roll ──────────────────────────────────────────────────
            case "roll" -> {
                if (!(sender instanceof Player p)) { sender.sendMessage(Lang.PLAYER_ONLY); return true; }
                plugin.getItemManager().rollRng(p, p.getInventory().getItemInMainHand());
            }

            // ── give ──────────────────────────────────────────────────
            case "give" -> {
                if (!sender.hasPermission("sbitems.admin")) { sender.sendMessage(Lang.NO_PERM); return true; }
                if (args.length < 2) { sender.sendMessage("§cUsage: /item give <itemId> [player] [amount]"); return true; }

                Player target;
                String itemId;
                int amount = 1;

                // Support both argument orders:
                // /item give <itemId>                → give to self
                // /item give <itemId> <player>       → give itemId to player (NEW PRIMARY)
                // /item give <player> <itemId>       → legacy order (still supported)
                if (args.length == 2) {
                    if (!(sender instanceof Player p)) { sender.sendMessage(Lang.PLAYER_ONLY); return true; }
                    target = p; itemId = args[1];
                } else {
                    // Detect order: if args[1] is a known item ID, use new order (itemId player)
                    boolean arg1IsItem = plugin.getItemRegistry().get(args[1]).isPresent();
                    if (arg1IsItem) {
                        // New order: /item give <itemId> <player> [amount]
                        itemId = args[1];
                        target = Bukkit.getPlayer(args[2]);
                        if (target == null) { sender.sendMessage(Lang.PREFIX + "§cPlayer §e" + args[2] + "§c not found."); return true; }
                        if (args.length >= 4) { try { amount = Integer.parseInt(args[3]); } catch (NumberFormatException e) { amount = 1; } }
                    } else {
                        // Legacy order: /item give <player> <itemId> [amount]
                        target = Bukkit.getPlayer(args[1]);
                        if (target == null) { sender.sendMessage(Lang.PREFIX + "§cPlayer §e" + args[1] + "§c not found and §e" + args[1] + "§c is not a valid item ID."); return true; }
                        itemId = args[2];
                        if (args.length >= 4) { try { amount = Integer.parseInt(args[3]); } catch (NumberFormatException e) { amount = 1; } }
                    }
                }

                if (plugin.getItemRegistry().get(itemId).isEmpty()) {
                    sender.sendMessage(Lang.ITEM_NF.replace("{id}", itemId)); return true;
                }
                for (int i = 0; i < Math.max(1, amount); i++) plugin.getItemManager().giveItem(target, itemId);
                sender.sendMessage(Lang.GIVEN.replace("{item}", itemId).replace("{player}", target.getName()));
            }

            // ── list ──────────────────────────────────────────────────
            case "list" -> {
                if (!sender.hasPermission("sbitems.admin")) { sender.sendMessage(Lang.NO_PERM); return true; }
                String filter = args.length >= 2 ? args[1].toUpperCase() : null;
                sender.sendMessage(Lang.PREFIX + "§6--- §eRegistered Items §7(" + plugin.getItemRegistry().size() + ") §6---");
                plugin.getItemRegistry().getAll().stream()
                    .filter(it -> filter == null || it.getType().name().equals(filter) || it.getRarity().name().equals(filter))
                    .sorted(Comparator.comparing(SBItem::getRarity).reversed())
                    .forEach(it -> sender.sendMessage("  " + it.getRarity().getColorCode() + it.getItemId()
                            + " §7- " + it.getDisplayName()
                            + " §8(" + it.getType().getDisplayName() + ")"));
            }

            // ── edit ──────────────────────────────────────────────────
            case "edit" -> {
                if (!sender.hasPermission("sbitems.admin")) { sender.sendMessage(Lang.NO_PERM); return true; }
                if (args.length < 2) { sender.sendMessage("§cUsage: /item edit <itemId>"); return true; }
                Optional<SBItem> def = plugin.getItemRegistry().get(args[1]);
                if (def.isEmpty()) { sender.sendMessage(Lang.ITEM_NF.replace("{id}", args[1])); return true; }
                SBItem item = def.get();
                sender.sendMessage(Lang.PREFIX + "§e" + item.getItemId() + "§7:");
                sender.sendMessage("  §7Name: §f" + item.getDisplayName());
                sender.sendMessage("  §7Type: §f" + item.getType() + " | Rarity: " + item.getRarity().getColorCode() + item.getRarity().name());
                sender.sendMessage("  §7Material: §f" + item.getMaterial());
                sender.sendMessage("  §7Value: §6" + item.getBaseCoinValue());
                sender.sendMessage("  §7Abilities: §f" + item.getAbilities().size());
                sender.sendMessage("  §7Max Upgrade: §f" + item.getMaxUpgradeLevel());
                sender.sendMessage("  §7Stats: §f" + item.getBaseStats().serialize());
            }

            // ── reload ────────────────────────────────────────────────
            case "reload" -> {
                if (!sender.hasPermission("sbitems.admin")) { sender.sendMessage(Lang.NO_PERM); return true; }
                plugin.getItemRegistry().load();
                sender.sendMessage(Lang.RELOADED.replace("{count}", String.valueOf(plugin.getItemRegistry().size())));
            }

            default -> {
                sender.sendMessage(Lang.PREFIX + "§eCommands: §7menu, info, upgrade, roll");
                if (sender.hasPermission("sbitems.admin"))
                    sender.sendMessage(Lang.PREFIX + "§cAdmin: §7give, list, edit, reload");
            }
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command cmd, String alias, String[] args) {
        if (args.length == 1) {
            List<String> subs = new ArrayList<>(List.of("menu","info","upgrade","roll"));
            if (sender.hasPermission("sbitems.admin")) subs.addAll(List.of("give","list","edit","reload"));
            return subs.stream().filter(s -> s.startsWith(args[0].toLowerCase())).toList();
        }
        if (args.length == 2 && List.of("give","edit").contains(args[0].toLowerCase()) && sender.hasPermission("sbitems.admin")) {
            List<String> opts = new ArrayList<>();
            Bukkit.getOnlinePlayers().forEach(pl -> opts.add(pl.getName()));
            plugin.getItemRegistry().getAll().forEach(it -> opts.add(it.getItemId()));
            return opts.stream().filter(s -> s.toLowerCase().startsWith(args[1].toLowerCase())).toList();
        }
        if (args.length == 3 && args[0].equalsIgnoreCase("give") && sender.hasPermission("sbitems.admin")) {
            return plugin.getItemRegistry().getAll().stream().map(SBItem::getItemId)
                    .filter(id -> id.startsWith(args[2].toLowerCase())).toList();
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("list")) {
            List<String> f = new ArrayList<>();
            Arrays.stream(ItemType.values()).forEach(t -> f.add(t.name()));
            Arrays.stream(ItemRarity.values()).forEach(r -> f.add(r.name()));
            return f.stream().filter(s -> s.startsWith(args[1].toUpperCase())).toList();
        }
        return List.of();
    }
}
