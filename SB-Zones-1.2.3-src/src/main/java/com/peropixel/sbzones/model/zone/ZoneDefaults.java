package com.peropixel.sbzones.model.zone;

import com.peropixel.sbzones.model.flag.ZoneFlag;
import org.bukkit.Material;
import java.util.*;

/**
 * Applies sensible defaults per ZoneType after creation.
 * Admin can override any flag/block afterwards.
 */
public final class ZoneDefaults {

    private ZoneDefaults() {}

    public static void apply(Zone zone) {
        switch (zone.getType()) {
            case MINING   -> applyMining(zone);
            case FARMING  -> applyFarming(zone);
            case FORAGING -> applyForaging(zone);
            case FISHING  -> applyFishing(zone);
            case COMBAT   -> applyCombat(zone);
            case SPAWN    -> applySpawn(zone);
            case CUSTOM   -> applyCustom(zone);
        }
        // Always enabled on creation
        zone.setFlag(ZoneFlag.ENABLED, true);
    }

    // ── MINING ────────────────────────────────────────────────────────
    private static void applyMining(Zone z) {
        z.setFlag(ZoneFlag.BLOCK_BREAK,   true);
        z.setFlag(ZoneFlag.BLOCK_PLACE,   false);
        z.setFlag(ZoneFlag.PVP,           false);
        z.setFlag(ZoneFlag.PVE,           true);
        z.setFlag(ZoneFlag.MOB_SPAWN,     false);
        z.setFlag(ZoneFlag.EXPLOSION,     false);
        z.setFlag(ZoneFlag.PISTON,        false);
        z.setFlag(ZoneFlag.FLUID_FLOW,    false);
        z.setFlag(ZoneFlag.FIRE_SPREAD,   false);
        z.setFlag(ZoneFlag.CONTAINER_ACCESS, false);
        z.setFlag(ZoneFlag.FISHING,       false);
        z.setFlag(ZoneFlag.REGEN_ENABLED, true);
        z.setFlag(ZoneFlag.REGEN_DELAY_TICKS, 6000);   // 5 minutes
        z.setFlag(ZoneFlag.REGEN_SPEED_TICKS, 10);
        z.setFlag(ZoneFlag.REGEN_RANDOM,  true);
        z.setFlag(ZoneFlag.TREE_REGEN,    false);
        z.setFlag(ZoneFlag.ACTION_BAR,    true);
        z.setFlag(ZoneFlag.DENY_MESSAGE,  "&cOnly mining blocks can be broken here.");
        z.setFlag(ZoneFlag.ENTRY_MESSAGE, "&7⛏ Entered &f{zone} &7— Mine carefully!");
        z.setFlag(ZoneFlag.SHOW_ENTRY_TITLE, true);
        z.setFlag(ZoneFlag.PRIORITY,      10);
        z.setFlag(ZoneFlag.TIER,          "COMMON");

        // Default allowed mining blocks
        for (Material m : List.of(
            Material.STONE, Material.COBBLESTONE, Material.DEEPSLATE,
            Material.COBBLED_DEEPSLATE, Material.BLACKSTONE, Material.NETHERRACK,
            Material.COAL_ORE, Material.IRON_ORE, Material.GOLD_ORE,
            Material.COPPER_ORE, Material.LAPIS_ORE, Material.REDSTONE_ORE,
            Material.DEEPSLATE_COAL_ORE, Material.DEEPSLATE_IRON_ORE,
            Material.DEEPSLATE_GOLD_ORE, Material.DEEPSLATE_COPPER_ORE,
            Material.DEEPSLATE_LAPIS_ORE, Material.DEEPSLATE_REDSTONE_ORE,
            Material.GRAVEL, Material.DIRT, Material.SAND))
            z.addAllowedBreak(m);
    }

    // ── FARMING ───────────────────────────────────────────────────────
    private static void applyFarming(Zone z) {
        z.setFlag(ZoneFlag.BLOCK_BREAK,      true);
        z.setFlag(ZoneFlag.BLOCK_PLACE,      false);
        z.setFlag(ZoneFlag.CROP_ONLY_MATURE, true);
        z.setFlag(ZoneFlag.PVP,              false);
        z.setFlag(ZoneFlag.PVE,              false);
        z.setFlag(ZoneFlag.MOB_SPAWN,        false);
        z.setFlag(ZoneFlag.EXPLOSION,        false);
        z.setFlag(ZoneFlag.FIRE_SPREAD,      false);
        z.setFlag(ZoneFlag.FLUID_FLOW,       false);
        z.setFlag(ZoneFlag.CONTAINER_ACCESS, false);
        z.setFlag(ZoneFlag.FISHING,          false);
        z.setFlag(ZoneFlag.REGEN_ENABLED,    true);
        z.setFlag(ZoneFlag.REGEN_DELAY_TICKS, 600);  // 30 seconds (crops grow back)
        z.setFlag(ZoneFlag.REGEN_SPEED_TICKS, 5);
        z.setFlag(ZoneFlag.REGEN_RANDOM,     false); // crops regen in order
        z.setFlag(ZoneFlag.TREE_REGEN,       false);
        z.setFlag(ZoneFlag.ACTION_BAR,       true);
        z.setFlag(ZoneFlag.DENY_MESSAGE,     "&cOnly mature crops can be harvested here.");
        z.setFlag(ZoneFlag.ENTRY_MESSAGE,    "&a🌾 Entered &f{zone} &a— Harvest mature crops!");
        z.setFlag(ZoneFlag.SHOW_ENTRY_TITLE, true);
        z.setFlag(ZoneFlag.PRIORITY,         10);

        for (Material m : List.of(
            Material.WHEAT, Material.CARROTS, Material.POTATOES,
            Material.BEETROOTS, Material.PUMPKIN, Material.MELON,
            Material.SUGAR_CANE, Material.COCOA, Material.NETHER_WART,
            Material.SWEET_BERRY_BUSH, Material.CAVE_VINES,
            Material.MELON_STEM, Material.PUMPKIN_STEM))
            z.addAllowedBreak(m);
    }

    // ── FORAGING ──────────────────────────────────────────────────────
    private static void applyForaging(Zone z) {
        z.setFlag(ZoneFlag.BLOCK_BREAK,   true);
        z.setFlag(ZoneFlag.BLOCK_PLACE,   false);
        z.setFlag(ZoneFlag.PVP,           false);
        z.setFlag(ZoneFlag.PVE,           true);
        z.setFlag(ZoneFlag.MOB_SPAWN,     true);
        z.setFlag(ZoneFlag.EXPLOSION,     false);
        z.setFlag(ZoneFlag.FIRE_SPREAD,   false);
        z.setFlag(ZoneFlag.FLUID_FLOW,    false);
        z.setFlag(ZoneFlag.CONTAINER_ACCESS, false);
        z.setFlag(ZoneFlag.FISHING,       false);
        z.setFlag(ZoneFlag.REGEN_ENABLED, true);
        z.setFlag(ZoneFlag.REGEN_DELAY_TICKS, 12000); // 10 minutes for trees
        z.setFlag(ZoneFlag.REGEN_SPEED_TICKS, 20);
        z.setFlag(ZoneFlag.REGEN_RANDOM,  false);
        z.setFlag(ZoneFlag.TREE_REGEN,    true);
        z.setFlag(ZoneFlag.ACTION_BAR,    true);
        z.setFlag(ZoneFlag.DENY_MESSAGE,  "&cOnly logs and leaves can be broken here.");
        z.setFlag(ZoneFlag.ENTRY_MESSAGE, "&6🌲 Entered &f{zone} &6— Chop carefully, trees regenerate!");
        z.setFlag(ZoneFlag.SHOW_ENTRY_TITLE, true);
        z.setFlag(ZoneFlag.PRIORITY,      10);

        for (Material m : List.of(
            Material.OAK_LOG,    Material.OAK_LEAVES,
            Material.BIRCH_LOG,  Material.BIRCH_LEAVES,
            Material.SPRUCE_LOG, Material.SPRUCE_LEAVES,
            Material.JUNGLE_LOG, Material.JUNGLE_LEAVES,
            Material.ACACIA_LOG, Material.ACACIA_LEAVES,
            Material.DARK_OAK_LOG, Material.DARK_OAK_LEAVES,
            Material.MANGROVE_LOG, Material.MANGROVE_LEAVES,
            Material.CHERRY_LOG,   Material.CHERRY_LEAVES,
            Material.BAMBOO,       Material.BAMBOO_BLOCK))
            z.addAllowedBreak(m);
    }

    // ── FISHING ───────────────────────────────────────────────────────
    private static void applyFishing(Zone z) {
        z.setFlag(ZoneFlag.BLOCK_BREAK,   false);
        z.setFlag(ZoneFlag.BLOCK_PLACE,   false);
        z.setFlag(ZoneFlag.PVP,           false);
        z.setFlag(ZoneFlag.PVE,           false);
        z.setFlag(ZoneFlag.MOB_SPAWN,     false);
        z.setFlag(ZoneFlag.EXPLOSION,     false);
        z.setFlag(ZoneFlag.FIRE_SPREAD,   false);
        z.setFlag(ZoneFlag.FLUID_FLOW,    false);
        z.setFlag(ZoneFlag.CONTAINER_ACCESS, false);
        z.setFlag(ZoneFlag.FISHING,       true);
        z.setFlag(ZoneFlag.REGEN_ENABLED, false);
        z.setFlag(ZoneFlag.TREE_REGEN,    false);
        z.setFlag(ZoneFlag.ACTION_BAR,    true);
        z.setFlag(ZoneFlag.DENY_MESSAGE,  "&cYou can only fish here.");
        z.setFlag(ZoneFlag.ENTRY_MESSAGE, "&3🎣 Entered &f{zone} &3— Cast your line!");
        z.setFlag(ZoneFlag.SHOW_ENTRY_TITLE, true);
        z.setFlag(ZoneFlag.PRIORITY,      10);
    }

    // ── COMBAT ────────────────────────────────────────────────────────
    private static void applyCombat(Zone z) {
        z.setFlag(ZoneFlag.BLOCK_BREAK,   false);
        z.setFlag(ZoneFlag.BLOCK_PLACE,   false);
        z.setFlag(ZoneFlag.PVP,           false);   // admin can enable per-zone
        z.setFlag(ZoneFlag.PVE,           true);
        z.setFlag(ZoneFlag.MOB_SPAWN,     true);
        z.setFlag(ZoneFlag.MOB_DAMAGE,    true);
        z.setFlag(ZoneFlag.EXPLOSION,     false);
        z.setFlag(ZoneFlag.FIRE_SPREAD,   false);
        z.setFlag(ZoneFlag.FLUID_FLOW,    false);
        z.setFlag(ZoneFlag.CONTAINER_ACCESS, false);
        z.setFlag(ZoneFlag.FISHING,       false);
        z.setFlag(ZoneFlag.ITEM_DROP,     true);
        z.setFlag(ZoneFlag.ITEM_PICKUP,   true);
        z.setFlag(ZoneFlag.REGEN_ENABLED, false);
        z.setFlag(ZoneFlag.TREE_REGEN,    false);
        z.setFlag(ZoneFlag.ACTION_BAR,    true);
        z.setFlag(ZoneFlag.DENY_MESSAGE,  "&cYou cannot do that in a combat zone.");
        z.setFlag(ZoneFlag.ENTRY_MESSAGE, "&c⚔ Entered &f{zone} &c— Danger! PvE enabled.");
        z.setFlag(ZoneFlag.SHOW_ENTRY_TITLE, true);
        z.setFlag(ZoneFlag.PRIORITY,      10);
    }

    // ── SPAWN (safe zone) ─────────────────────────────────────────────
    private static void applySpawn(Zone z) {
        // Full protection — nothing allowed by default
        z.setFlag(ZoneFlag.BLOCK_BREAK,      false);
        z.setFlag(ZoneFlag.BLOCK_PLACE,      false);
        z.setFlag(ZoneFlag.PVP,              false);  // no PvP
        z.setFlag(ZoneFlag.PVE,              false);  // mobs can't damage players
        z.setFlag(ZoneFlag.MOB_SPAWN,        false);  // no mob spawning
        z.setFlag(ZoneFlag.MOB_DAMAGE,       false);  // extra safety — mobs can't hurt
        z.setFlag(ZoneFlag.EXPLOSION,        false);
        z.setFlag(ZoneFlag.FIRE_SPREAD,      false);
        z.setFlag(ZoneFlag.FLUID_FLOW,       false);
        z.setFlag(ZoneFlag.PISTON,           false);
        z.setFlag(ZoneFlag.CONTAINER_ACCESS, false);
        z.setFlag(ZoneFlag.FISHING,          false);
        z.setFlag(ZoneFlag.ITEM_DROP,        false);  // no dropping items
        z.setFlag(ZoneFlag.ITEM_PICKUP,      true);
        z.setFlag(ZoneFlag.REGEN_ENABLED,    false);
        z.setFlag(ZoneFlag.TREE_REGEN,       false);
        z.setFlag(ZoneFlag.CROP_ONLY_MATURE, false);
        z.setFlag(ZoneFlag.ACTION_BAR,       true);
        z.setFlag(ZoneFlag.DENY_MESSAGE,     "&cThis is a safe zone — no actions allowed here.");
        z.setFlag(ZoneFlag.ENTRY_MESSAGE,    "&b🏠 Entered &f{zone} &b— Safe zone. PvP disabled.");
        z.setFlag(ZoneFlag.EXIT_MESSAGE,     "&7Left safe zone.");
        z.setFlag(ZoneFlag.SHOW_ENTRY_TITLE, true);
        z.setFlag(ZoneFlag.PRIORITY,         100);  // spawn always wins overlap
        z.setFlag(ZoneFlag.LOCKED,           false);
    }

    // ── CUSTOM ────────────────────────────────────────────────────────
    private static void applyCustom(Zone z) {
        // Minimal defaults — admin configures everything
        z.setFlag(ZoneFlag.BLOCK_BREAK,   false);
        z.setFlag(ZoneFlag.BLOCK_PLACE,   false);
        z.setFlag(ZoneFlag.PVP,           false);
        z.setFlag(ZoneFlag.PVE,           false);
        z.setFlag(ZoneFlag.EXPLOSION,     false);
        z.setFlag(ZoneFlag.FIRE_SPREAD,   false);
        z.setFlag(ZoneFlag.FLUID_FLOW,    false);
        z.setFlag(ZoneFlag.CONTAINER_ACCESS, false);
        z.setFlag(ZoneFlag.FISHING,       false);
        z.setFlag(ZoneFlag.REGEN_ENABLED, false);
        z.setFlag(ZoneFlag.ACTION_BAR,    true);
        z.setFlag(ZoneFlag.DENY_MESSAGE,  "&cAction not allowed in this zone.");
        z.setFlag(ZoneFlag.ENTRY_MESSAGE, "&d✨ Entered &f{zone}");
        z.setFlag(ZoneFlag.SHOW_ENTRY_TITLE, true);
        z.setFlag(ZoneFlag.PRIORITY,      5);
    }
}
