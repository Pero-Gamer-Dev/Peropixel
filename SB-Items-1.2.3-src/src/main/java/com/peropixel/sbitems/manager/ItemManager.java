package com.peropixel.sbitems.manager;

import com.peropixel.sbitems.SBItems;
import com.peropixel.sbitems.model.*;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.*;
import java.util.concurrent.*;

/**
 * High-level item operations: create, give, upgrade, evolve, RNG roll, smart-item tracking.
 * Acts as the bridge between the API surface and the engine/registry/database layers.
 */
public class ItemManager {

    private final SBItems plugin;
    // Cache: profileId → itemId → PlayerItemData
    private final Map<UUID, Map<String, PlayerItemData>> cache = new ConcurrentHashMap<>();

    // XP thresholds for item evolution levels (cumulative)
    private static final int[] EVOLUTION_THRESHOLDS = {0, 100, 300, 700, 1500, 3000};

    public ItemManager(SBItems plugin) { this.plugin = plugin; }

    // ------------------------------------------------------------------
    // Create / Give
    // ------------------------------------------------------------------

    /** Create an ItemStack for this item at upgrade level 0, XP 0. */
    public ItemStack createItem(String itemId) {
        Optional<SBItem> def = plugin.getItemRegistry().get(itemId);
        if (def.isEmpty()) return new ItemStack(Material.BARRIER);
        return def.get().buildItemStack(plugin, 0, 0);
    }

    /** Create with specific upgrade level. */
    public ItemStack createItem(String itemId, int upgradeLevel) {
        Optional<SBItem> def = plugin.getItemRegistry().get(itemId);
        if (def.isEmpty()) return new ItemStack(Material.BARRIER);
        PlayerItemData data = getCachedData(null, itemId);
        return def.get().buildItemStack(plugin, Math.min(upgradeLevel, def.get().getMaxUpgradeLevel()), data.getItemXp());
    }

    /** Give a custom item to a player and cache their data. */
    public void giveItem(Player player, String itemId) {
        UUID profileId = resolveProfileId(player);
        plugin.getRepository().loadPlayerItemData(profileId, itemId).thenAccept(data -> {
            setCachedData(profileId, itemId, data);
            ItemStack stack = plugin.getItemRegistry().get(itemId)
                    .map(def -> def.buildItemStack(plugin, data.getUpgradeLevel(), data.getItemXp()))
                    .orElse(new ItemStack(Material.BARRIER));
            Bukkit.getScheduler().runTask(plugin, () -> {
                if (player.getInventory().firstEmpty() == -1) {
                    player.getWorld().dropItemNaturally(player.getLocation(), stack);
                    player.sendMessage("§6[§eSBItems§6] §cInventory full! Item dropped.");
                } else {
                    player.getInventory().addItem(stack);
                    Optional<SBItem> def = plugin.getItemRegistry().get(itemId);
                    def.ifPresent(d -> player.sendMessage("§6[§eSBItems§6] §7You received §r"
                            + d.getRarity().getColorCode() + d.getDisplayName() + "§7!"));
                }
                plugin.getStatEngine().recalculate(player);
            });
        });
    }

    // ------------------------------------------------------------------
    // Upgrades
    // ------------------------------------------------------------------

    public boolean upgradeItem(Player player, ItemStack stack) {
        Optional<SBItem> def = plugin.getItemRegistry().fromItemStack(stack);
        if (def.isEmpty() || !def.get().isUpgradeable()) {
            player.sendMessage("§c✦ This item cannot be upgraded."); return false;
        }
        UUID profileId = resolveProfileId(player);
        int curLevel = plugin.getItemRegistry().getUpgradeLevel(stack);
        if (curLevel >= def.get().getMaxUpgradeLevel()) {
            player.sendMessage("§c✦ Item is already at max upgrade level!"); return false;
        }
        // Cost: Mutation Essence * (level+1)
        int essenceCost = curLevel + 1;
        ItemStack essence = new ItemStack(Material.FERMENTED_SPIDER_EYE, essenceCost);
        if (!player.getInventory().containsAtLeast(essence, essenceCost)) {
            player.sendMessage("§c✦ Need §f" + essenceCost + "x Mutation Essence §cto upgrade!"); return false;
        }
        player.getInventory().removeItem(new ItemStack(Material.FERMENTED_SPIDER_EYE, essenceCost));
        int newLevel = curLevel + 1;
        PlayerItemData data = getCachedOrNew(profileId, def.get().getItemId());
        data.setUpgradeLevel(newLevel);
        // Rebuild stack
        rebuildStack(player, stack, def.get(), data);
        plugin.getRepository().savePlayerItemData(data);
        plugin.getStatEngine().recalculate(player);
        player.sendMessage("§6✦ §e" + def.get().getDisplayName() + " §6upgraded to §e[+" + newLevel + "]§6!");
        player.getWorld().spawnParticle(Particle.HAPPY_VILLAGER, player.getLocation().add(0,1,0), 20, 0.5,1,0.5, 0);
        player.getWorld().playSound(player.getLocation(), Sound.BLOCK_ENCHANTMENT_TABLE_USE, 1.0f, 1.2f);
        return true;
    }

    // ------------------------------------------------------------------
    // Item XP / Evolution
    // ------------------------------------------------------------------

    public void addItemXp(Player player, ItemStack stack, int xp) {
        Optional<SBItem> def = plugin.getItemRegistry().fromItemStack(stack);
        if (def.isEmpty() || def.get().getMaxUpgradeLevel() == 0) return;
        UUID profileId = resolveProfileId(player);
        PlayerItemData data = getCachedOrNew(profileId, def.get().getItemId());
        int oldXp  = data.getItemXp();
        int oldLvl = evolutionLevel(oldXp);
        data.addXp(xp);
        int newLvl = evolutionLevel(data.getItemXp());
        if (newLvl > oldLvl && newLvl < EVOLUTION_THRESHOLDS.length) {
            player.sendMessage("§5✦ §d" + def.get().getDisplayName() + " §5has evolved to level §d" + newLvl + "§5!");
            player.getWorld().spawnParticle(Particle.DRAGON_BREATH, player.getLocation().add(0,1,0), 30, 0.5,1,0.5,0.1);
            player.getWorld().playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1.0f, 0.8f);
            // Upgrade for free on evolution
            if (def.get().getMaxUpgradeLevel() > data.getUpgradeLevel()) {
                data.setUpgradeLevel(data.getUpgradeLevel() + 1);
                rebuildStack(player, stack, def.get(), data);
            }
        }
        plugin.getRepository().savePlayerItemData(data);
    }

    private int evolutionLevel(int xp) {
        int level = 0;
        for (int i = 1; i < EVOLUTION_THRESHOLDS.length; i++) if (xp >= EVOLUTION_THRESHOLDS[i]) level = i;
        return level;
    }

    // ------------------------------------------------------------------
    // Smart Items — track playstyle
    // ------------------------------------------------------------------

    public void trackPlaystyle(Player player, ItemStack stack, String category) {
        Optional<SBItem> def = plugin.getItemRegistry().fromItemStack(stack);
        if (def.isEmpty()) return;
        UUID profileId = resolveProfileId(player);
        PlayerItemData data = getCachedOrNew(profileId, def.get().getItemId());
        data.incrementPlaystyle(category);
        // Recalculate smart boost: dominant playstyle grants +10% in that skill stat
        String dominant = data.getDominantPlaystyle();
        if (dominant != null) {
            ItemStat smartStat = switch (dominant) {
                case "MINING"   -> ItemStat.MINING_POWER;
                case "FARMING"  -> ItemStat.FARMING_FORTUNE;
                case "COMBAT"   -> ItemStat.STRENGTH;
                case "FORAGING" -> ItemStat.MINING_POWER;
                case "FISHING"  -> ItemStat.LUCK;
                default         -> null;
            };
            if (smartStat != null) {
                double base = def.get().getBaseStats().get(smartStat);
                data.setRngMod(smartStat, base * 0.10); // +10% smart boost
                plugin.getStatEngine().recalculate(player);
            }
        }
    }

    // ------------------------------------------------------------------
    // RNG Roll
    // ------------------------------------------------------------------

    public void rollRng(Player player, ItemStack stack) {
        Optional<SBItem> def = plugin.getItemRegistry().fromItemStack(stack);
        if (def.isEmpty()) { player.sendMessage("§c✦ Not an SBItem."); return; }
        UUID profileId = resolveProfileId(player);
        PlayerItemData data = getCachedOrNew(profileId, def.get().getItemId());
        Random rng = new Random();
        // Roll bonus stats: each stat gets 0-20% random bonus
        for (ItemStat stat : ItemStat.values()) {
            if (def.get().getBaseStats().has(stat)) {
                double base = def.get().getBaseStats().get(stat);
                double bonus = base * (rng.nextDouble() * 0.20);
                data.setRngMod(stat, bonus);
            }
        }
        plugin.getRepository().savePlayerItemData(data);
        plugin.getStatEngine().recalculate(player);
        rebuildStack(player, stack, def.get(), data);
        player.sendMessage("§6✦ RNG Roll! Your item got randomized stat bonuses!");
        player.getWorld().spawnParticle(Particle.FIREWORK, player.getLocation().add(0,1,0), 30, 0.5,0.5,0.5, 0.1);
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private void rebuildStack(Player player, ItemStack stack, SBItem def, PlayerItemData data) {
        ItemStack newStack = def.buildItemStack(plugin, data.getUpgradeLevel(), data.getItemXp());
        stack.setItemMeta(newStack.getItemMeta());
    }

    public PlayerItemData getCachedData(UUID profileId, String itemId) {
        if (profileId == null) return new PlayerItemData(UUID.randomUUID(), itemId, 0, 0);
        return cache.computeIfAbsent(profileId, k -> new ConcurrentHashMap<>())
                    .getOrDefault(itemId, new PlayerItemData(profileId, itemId, 0, 0));
    }

    private PlayerItemData getCachedOrNew(UUID pid, String itemId) {
        return cache.computeIfAbsent(pid, k -> new ConcurrentHashMap<>())
                    .computeIfAbsent(itemId, k -> new PlayerItemData(pid, itemId, 0, 0));
    }

    private void setCachedData(UUID pid, String itemId, PlayerItemData data) {
        cache.computeIfAbsent(pid, k -> new ConcurrentHashMap<>()).put(itemId, data);
    }

    public void onPlayerQuit(Player player) {
        UUID profileId = resolveProfileId(player);
        Map<String, PlayerItemData> playerCache = cache.remove(profileId);
        if (playerCache != null) playerCache.values().forEach(d -> plugin.getRepository().savePlayerItemData(d));
    }

    public UUID resolveProfileId(Player player) {
        try {
            var api = Bukkit.getServicesManager().load(com.peropixel.sbprofiles.api.ProfilesAPI.class);
            if (api != null) { UUID v = api.getActiveVirtualUuid(player.getUniqueId()); if (v != null) return v; }
        } catch (Exception ignored) {}
        return player.getUniqueId();
    }
}
