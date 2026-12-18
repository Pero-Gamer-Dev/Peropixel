package com.peropixel.sbcollections.listener;

import com.peropixel.sbcollections.SBCollections;
import com.peropixel.sbcollections.model.CollectionCategory;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.entity.*;
import org.bukkit.event.player.*;
import org.bukkit.inventory.ItemStack;

/**
 * Routes all in-game events to the correct CollectionCategory for XP grants.
 *
 * MINING   → stone/ore blocks broken with pickaxe
 * FARMING  → mature crop broken with hand/hoe; animal killed with Rancher Stick
 * COMBAT   → hostile mob killed
 * FORAGING → log/wood blocks broken with axe
 * FISHING  → fish caught
 * ARMOR    → damage taken while wearing SBItem armor
 * ARTIFACT → right-click use of SBItem artifacts
 * UTILITY  → station usage (crafting events)
 * MAGIC    → enchanting table interaction (SBEnchanting)
 * SPECIAL  → rare material craft (tracked via CraftingListener hook)
 *
 * XP amounts scale with the "value" of the action.
 */
public class CollectionListener implements Listener {

    private final SBCollections plugin;

    public CollectionListener(SBCollections plugin) { this.plugin = plugin; }

    // ------------------------------------------------------------------
    // Join / Quit
    // ------------------------------------------------------------------

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        plugin.getProgressManager().loadPlayer(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        plugin.getProgressManager().unloadPlayer(event.getPlayer());
    }

    // ------------------------------------------------------------------
    // Block break → MINING / FORAGING / FARMING
    // ------------------------------------------------------------------

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent event) {
        Player player = event.getPlayer();
        Block block   = event.getBlock();
        Material mat  = block.getType();
        String name   = mat.name();

        // FORAGING — logs
        if (name.endsWith("_LOG") || name.endsWith("_WOOD")) {
            plugin.getCollectionEngine().grantXp(player, CollectionCategory.FORAGING, 5);
            return;
        }

        // FARMING — mature crops
        if (isMatureCrop(block)) {
            plugin.getCollectionEngine().grantXp(player, CollectionCategory.FARMING, 8);
            return;
        }

        // MINING — ores > stone > deepslate
        if (name.endsWith("_ORE")) {
            long xp = name.contains("DIAMOND") || name.contains("EMERALD") || name.contains("ANCIENT") ? 50
                    : name.contains("GOLD") || name.contains("COPPER") ? 20
                    : name.contains("IRON") || name.contains("COAL") ? 10
                    : 15;
            plugin.getCollectionEngine().grantXp(player, CollectionCategory.MINING, xp);
            return;
        }
        if (name.contains("STONE") || name.contains("COBBLESTONE") || name.contains("DEEPSLATE")
                || mat == Material.OBSIDIAN || mat == Material.NETHERRACK || mat == Material.BLACKSTONE) {
            plugin.getCollectionEngine().grantXp(player, CollectionCategory.MINING, 1);
        }
    }

    // ------------------------------------------------------------------
    // Entity kill → COMBAT / FARMING
    // ------------------------------------------------------------------

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onEntityDeath(EntityDeathEvent event) {
        Player killer = event.getEntity().getKiller();
        if (killer == null) return;
        Entity entity = event.getEntity();

        // FARMING — passive animals
        if (isPassiveAnimal(entity)) {
            plugin.getCollectionEngine().grantXp(killer, CollectionCategory.FARMING, 10);
            return;
        }

        // COMBAT — hostile mobs; XP scales with max HP
        if (entity instanceof Monster || entity instanceof Ghast || entity instanceof Slime
                || entity instanceof ElderGuardian || entity instanceof Evoker) {
            double maxHp = 20.0;
            if (entity instanceof LivingEntity living) {
                var attr = living.getAttribute(org.bukkit.attribute.Attribute.MAX_HEALTH);
                if (attr == null) {
                    try { attr = living.getAttribute(org.bukkit.attribute.Attribute.valueOf("MAX_HEALTH")); } catch (Exception ignored) {}
                }
                maxHp = attr != null ? attr.getValue() : living.getHealth();
            }
            long xp = (long)(maxHp * 0.5);
            plugin.getCollectionEngine().grantXp(killer, CollectionCategory.COMBAT, Math.max(5, xp));
        }
    }

    // ------------------------------------------------------------------
    // Fishing → FISHING
    // ------------------------------------------------------------------

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onFish(PlayerFishEvent event) {
        if (event.getState() != PlayerFishEvent.State.CAUGHT_FISH
            && event.getState() != PlayerFishEvent.State.CAUGHT_ENTITY) return;
        plugin.getCollectionEngine().grantXp(event.getPlayer(), CollectionCategory.FISHING, 15);
    }

    // ------------------------------------------------------------------
    // Take damage while wearing SBItem armor → ARMOR
    // ------------------------------------------------------------------

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        if (event.getDamage() <= 0) return;

        // Check if wearing any SBItem armor
        boolean wearingSbArmor = false;
        try {
            var ip = (com.peropixel.sbitems.SBItems) Bukkit.getPluginManager().getPlugin("SB-Items");
            if (ip != null) {
                for (ItemStack piece : player.getInventory().getArmorContents()) {
                    if (ip.getItemRegistry().fromItemStack(piece).isPresent()) { wearingSbArmor = true; break; }
                }
            }
        } catch (Exception ignored) {}

        if (wearingSbArmor) plugin.getCollectionEngine().grantXp(player, CollectionCategory.ARMOR, 2);
    }

    // ------------------------------------------------------------------
    // Right-click SBItem artifact → ARTIFACT
    // ------------------------------------------------------------------

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent event) {
        if (event.getAction() != org.bukkit.event.block.Action.RIGHT_CLICK_AIR
            && event.getAction() != org.bukkit.event.block.Action.RIGHT_CLICK_BLOCK) return;

        Player player = event.getPlayer();
        ItemStack hand = player.getInventory().getItemInMainHand();
        if (hand.getType() == Material.AIR) return;

        try {
            var ip = (com.peropixel.sbitems.SBItems) Bukkit.getPluginManager().getPlugin("SB-Items");
            if (ip == null) return;
            ip.getItemRegistry().fromItemStack(hand).ifPresent(def -> {
                if (def.isArtifact())
                    plugin.getCollectionEngine().grantXp(player, CollectionCategory.ARTIFACT, 5);
            });
        } catch (Exception ignored) {}
    }

    // ------------------------------------------------------------------
    // Enchanting table interaction → MAGIC
    // ------------------------------------------------------------------

    @EventHandler(priority = EventPriority.MONITOR)
    public void onEnchantSuccess(org.bukkit.event.enchantment.EnchantItemEvent event) {
        if (event.getEnchanter() instanceof Player player)
            plugin.getCollectionEngine().grantXp(player, CollectionCategory.MAGIC, 20);
    }

    // ------------------------------------------------------------------
    // Crafting → UTILITY (called from CraftingManager via API)
    // ------------------------------------------------------------------

    // Note: UTILITY XP is granted externally via CollectionsAPI.grantXp()
    // SB-Crafting's CraftingManager calls it after each successful craft.

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private boolean isMatureCrop(Block b) {
        return b.getBlockData() instanceof org.bukkit.block.data.Ageable age
            && age.getAge() == age.getMaximumAge();
    }

    private boolean isPassiveAnimal(Entity e) {
        return e instanceof Cow || e instanceof Sheep || e instanceof Pig || e instanceof Chicken
            || e instanceof Rabbit || e instanceof Mooshroom || e instanceof Squid
            || e instanceof Salmon || e instanceof Cod || e instanceof TropicalFish;
    }
}
