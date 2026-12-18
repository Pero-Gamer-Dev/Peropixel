package com.peropixel.sbvips.lootbox;

import com.peropixel.sbvips.SBVIPs;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Lootbox system with "key" currency.
 * Players buy keys, then buy lootboxes (or bundles). Opening gives random rewards.
 */
public final class LootboxManager {

    private final SBVIPs plugin;
    private final Map<UUID, Integer> keys = new ConcurrentHashMap<>();
    private final Map<UUID, Integer> lootboxes = new ConcurrentHashMap<>();

    // Bundle discounts
    private static final double BUNDLE_10_DISCOUNT = 0.90;  // 10% off
    private static final double BUNDLE_50_DISCOUNT = 0.85;  // 15% off
    private static final double BUNDLE_100_DISCOUNT = 0.80; // 20% off

    private static final long KEY_PRICE_GEMS = 50;
    private static final long LOOTBOX_PRICE_GEMS = 100;

    public LootboxManager(SBVIPs plugin) {
        this.plugin = plugin;
    }

    public int getKeys(UUID uuid) { return keys.getOrDefault(uuid, 0); }
    public int getLootboxes(UUID uuid) { return lootboxes.getOrDefault(uuid, 0); }

    public boolean buyKey(Player player, int amount) {
        long cost = KEY_PRICE_GEMS * amount;
        if (!plugin.gems().removeGems(player.getUniqueId(), cost, "purchase", "lootbox", null, "keys")) {
            player.sendMessage("§cNot enough gems! Need " + cost + " gems.");
            return false;
        }
        keys.merge(player.getUniqueId(), amount, Integer::sum);
        player.sendMessage("§a✦ Bought §e" + amount + " §akey(s). You now have §e" + getKeys(player.getUniqueId()) + " §akeys.");
        return true;
    }

    public boolean buyLootbox(Player player, int amount, boolean isBundle) {
        int keysNeeded = amount;
        if (getKeys(player.getUniqueId()) < keysNeeded) {
            player.sendMessage("§cYou need §e" + keysNeeded + " §ckeys to buy this!");
            return false;
        }
        long baseCost = LOOTBOX_PRICE_GEMS * amount;
        double multiplier = isBundle ? (amount >= 100 ? BUNDLE_100_DISCOUNT : amount >= 50 ? BUNDLE_50_DISCOUNT : BUNDLE_10_DISCOUNT) : 1.0;
        long cost = (long) (baseCost * multiplier);
        if (!plugin.gems().removeGems(player.getUniqueId(), cost, "purchase", "lootbox", null, "lootboxes")) {
            player.sendMessage("§cNot enough gems!");
            return false;
        }
        keys.merge(player.getUniqueId(), -keysNeeded, Integer::sum);
        lootboxes.merge(player.getUniqueId(), amount, Integer::sum);
        player.sendMessage("§a✦ Bought §e" + amount + " §alootbox(es) for §6" + cost + " gems§a. You now have §e" + getLootboxes(player.getUniqueId()) + "§a.");
        return true;
    }

    public boolean openOne(Player player) {
        if (getLootboxes(player.getUniqueId()) <= 0) {
            player.sendMessage("§cYou have no lootboxes!");
            return false;
        }
        lootboxes.merge(player.getUniqueId(), -1, Integer::sum);
        giveRandomReward(player);
        player.sendMessage("§a✦ Opened a lootbox! Remaining: §e" + getLootboxes(player.getUniqueId()));
        return true;
    }

    public int openAll(Player player) {
        int count = getLootboxes(player.getUniqueId());
        if (count <= 0) {
            player.sendMessage("§cYou have no lootboxes!");
            return 0;
        }
        lootboxes.put(player.getUniqueId(), 0);
        for (int i = 0; i < count; i++) giveRandomReward(player);
        player.sendMessage("§a✦ Opened §e" + count + " §alootboxes at once!");
        return count;
    }

    private void giveRandomReward(Player player) {
        // Simple reward table – expand as needed
        double roll = Math.random();
        if (roll < 0.40) {
            player.getInventory().addItem(new ItemStack(Material.DIAMOND, 1 + new Random().nextInt(3)));
            player.sendMessage("§7You got some Diamonds!");
        } else if (roll < 0.70) {
            player.getInventory().addItem(new ItemStack(Material.EMERALD, 2 + new Random().nextInt(4)));
            player.sendMessage("§7You got some Emeralds!");
        } else if (roll < 0.90) {
            player.getInventory().addItem(new ItemStack(Material.GOLD_INGOT, 5 + new Random().nextInt(6)));
            player.sendMessage("§7You got some Gold!");
        } else {
            player.getInventory().addItem(new ItemStack(Material.NETHER_STAR));
            player.sendMessage("§6§lRare! §eYou got a Nether Star!");
        }
    }
}
