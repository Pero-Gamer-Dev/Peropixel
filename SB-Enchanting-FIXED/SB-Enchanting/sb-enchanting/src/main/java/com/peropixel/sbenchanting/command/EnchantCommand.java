package com.peropixel.sbenchanting.command;

import com.peropixel.sbenchanting.SBEnchanting;
import com.peropixel.sbenchanting.model.*;
import org.bukkit.*;
import org.bukkit.command.*;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.*;

/**
 * /enchant — main enchanting command.
 * /enchant               → open enchanting GUI (hold item)
 * /enchant apply <id>    → apply enchant to held item
 * /enchant info [id]     → show enchant info or held item's enchants
 * /enchant give <player> <enchantId>   → admin: force apply enchant level 1
 * /enchant remove <enchantId>          → admin: remove enchant from held item
 * /enchant reload                      → admin: reload registry
 * /enchant list                        → list all enchants
 */
public class EnchantCommand implements CommandExecutor, TabCompleter {

    private final SBEnchanting plugin;

    public EnchantCommand(SBEnchanting plugin) { this.plugin = plugin; }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (args.length == 0) {
            if (!(sender instanceof Player p)) { sender.sendMessage("§cPlayers only."); return true; }
            ItemStack hand = p.getInventory().getItemInMainHand();
            plugin.getEnchantingTableGUI().open(p, hand.getType() == Material.AIR ? null : hand.clone());
            return true;
        }

        switch (args[0].toLowerCase()) {

            case "apply" -> {
                if (!(sender instanceof Player p)) { sender.sendMessage("§cPlayers only."); return true; }
                if (args.length < 2) { p.sendMessage("§cUsage: /enchant apply <enchantId>"); return true; }
                ItemStack hand = p.getInventory().getItemInMainHand();
                if (hand.getType() == Material.AIR) { p.sendMessage("§cHold an item."); return true; }
                plugin.getEnchantingAPI().applyEnchant(p, hand, args[1]);
            }

            case "info" -> {
                if (!(sender instanceof Player p)) { sender.sendMessage("§cPlayers only."); return true; }
                if (args.length >= 2) {
                    plugin.getEnchantRegistry().get(args[1]).ifPresentOrElse(def -> {
                        p.sendMessage("§6✦ " + def.getDisplayName() + " §8— " + def.getType().getDisplayName());
                        p.sendMessage("§7" + def.getDescription());
                        p.sendMessage("§7Max Level: §f" + def.getMaxLevel() + " §8(over: " + def.getOverEnchantMaxLevel() + ")");
                        p.sendMessage("§7Base Success: §a" + String.format("%.0f%%", def.getBaseSuccessRate() * 100));
                        p.sendMessage("§7Materials: §f" + def.getRequiredMaterials());
                        if (!def.getIncompatibleWith().isEmpty()) p.sendMessage("§cIncompatible: §f" + def.getIncompatibleWith());
                        if (!def.getSynergyWith().isEmpty()) p.sendMessage("§5Synergy: §f" + def.getSynergyWith());
                    }, () -> p.sendMessage("§cEnchant '" + args[1] + "' not found."));
                } else {
                    ItemStack hand = p.getInventory().getItemInMainHand();
                    ItemEnchantData data = ItemEnchantData.fromItemStack(hand, plugin);
                    if (data.size() == 0) { p.sendMessage("§7No enchants on held item."); return true; }
                    p.sendMessage("§6Enchants on §e" + hand.getType().name() + "§6:");
                    data.getEnchants().forEach((id, inst) ->
                        plugin.getEnchantRegistry().get(id).ifPresent(def ->
                            p.sendMessage("  " + def.getDisplayName() + " §7Level §f" + inst.getLevel()
                                + (inst.isOverEnchanted() ? " §4✦[OVER]" : ""))));
                }
            }

            case "give" -> {
                if (!sender.hasPermission("sbenchanting.admin")) { sender.sendMessage("§cNo permission."); return true; }
                if (args.length < 3) { sender.sendMessage("§cUsage: /enchant give <player> <enchantId> [level]"); return true; }
                Player target = Bukkit.getPlayer(args[1]);
                if (target == null) { sender.sendMessage("§cPlayer not found."); return true; }
                ItemStack hand = target.getInventory().getItemInMainHand();
                if (hand.getType() == Material.AIR) { sender.sendMessage("§c" + target.getName() + " must hold an item."); return true; }
                int level = args.length >= 4 ? Math.max(1, Integer.parseInt(args[3])) : 1;
                ItemEnchantData data = ItemEnchantData.fromItemStack(hand, plugin);
                data.apply(args[2], level, false);
                ItemEnchantData.saveToItemStack(hand, data, plugin);
                sender.sendMessage("§aApplied §e" + args[2] + " §aLevel §e" + level + " §ato §e" + target.getName() + "§a's item.");
                target.sendMessage("§6✦ Enchant §e" + args[2] + " §6(Level " + level + ") applied by admin!");
            }

            case "remove" -> {
                if (!sender.hasPermission("sbenchanting.admin")) { sender.sendMessage("§cNo permission."); return true; }
                if (args.length < 2) { sender.sendMessage("§cUsage: /enchant remove <enchantId>"); return true; }
                if (!(sender instanceof Player p)) { sender.sendMessage("§cPlayers only."); return true; }
                ItemStack hand = p.getInventory().getItemInMainHand();
                ItemEnchantData data = ItemEnchantData.fromItemStack(hand, plugin);
                data.remove(args[1]);
                ItemEnchantData.saveToItemStack(hand, data, plugin);
                p.sendMessage("§aRemoved enchant §e" + args[1] + "§a from held item.");
            }

            case "list" -> {
                sender.sendMessage("§6--- §eRegistered Enchants §7(" + plugin.getEnchantRegistry().size() + ") §6---");
                plugin.getEnchantRegistry().getAll().stream()
                    .sorted(Comparator.comparing(e -> e.getType().name()))
                    .forEach(def -> sender.sendMessage("  §7" + def.getType().getIcon() + " §f" + def.getEnchantId()
                        + " §7— " + def.getDisplayName() + " §8(max " + def.getMaxLevel() + ")"));
            }

            case "reload" -> {
                if (!sender.hasPermission("sbenchanting.admin")) { sender.sendMessage("§cNo permission."); return true; }
                plugin.getEnchantRegistry().load();
                sender.sendMessage("§a[SB-Enchanting] Registry reloaded. §f" + plugin.getEnchantRegistry().size() + " §aenchants.");
            }

            default -> {
                sender.sendMessage("§6[§eEnchanting§6] §7Commands: apply, info, list");
                if (sender.hasPermission("sbenchanting.admin")) sender.sendMessage("§7Admin: give, remove, reload");
            }
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command cmd, String alias, String[] args) {
        if (args.length == 1) {
            List<String> s = new ArrayList<>(List.of("apply","info","list"));
            if (sender.hasPermission("sbenchanting.admin")) s.addAll(List.of("give","remove","reload"));
            return s.stream().filter(x -> x.startsWith(args[0].toLowerCase())).toList();
        }
        if (args.length == 2 && List.of("apply","info","remove").contains(args[0].toLowerCase()))
            return plugin.getEnchantRegistry().getAll().stream().map(EnchantDefinition::getEnchantId)
                .filter(id -> id.startsWith(args[1].toLowerCase())).toList();
        if (args.length == 2 && args[0].equalsIgnoreCase("give"))
            return Bukkit.getOnlinePlayers().stream().map(Player::getName).filter(n -> n.toLowerCase().startsWith(args[1].toLowerCase())).toList();
        if (args.length == 3 && args[0].equalsIgnoreCase("give"))
            return plugin.getEnchantRegistry().getAll().stream().map(EnchantDefinition::getEnchantId)
                .filter(id -> id.startsWith(args[2].toLowerCase())).toList();
        return List.of();
    }
}
