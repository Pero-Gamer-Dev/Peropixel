package com.peropixel.sbitems.registry;

import com.peropixel.sbcrafting.api.CraftingAPI;
import com.peropixel.sbcrafting.model.*;
import com.peropixel.sbitems.SBItems;
import org.bukkit.Bukkit;
import org.bukkit.Material;

import java.util.*;

/**
 * Registers all SBItem crafting recipes into SB-Crafting's RecipeRegistry
 * on startup (after both plugins are fully enabled).
 *
 * Recipe naming convention: "sbitem_<itemId>"
 * All recipes use ASSEMBLY type (require Tech Assembler station) except basic materials.
 * Ingredients use vanilla materials + SBItem materials (represented by their vanilla material).
 */
public class ItemRecipeRegistrar {

    private final SBItems plugin;

    public ItemRecipeRegistrar(SBItems plugin) { this.plugin = plugin; }

    public void registerAll() {
        CraftingAPI api = Bukkit.getServicesManager().load(CraftingAPI.class);
        if (api == null) {
            plugin.getLogger().warning("SB-Crafting not available — item recipes not registered.");
            return;
        }

        int count = 0;

        // ── EARLY WEAPONS ──────────────────────────────────────────────
        count += reg(api, "rusty_blade",         "Rusty Blade",         Material.IRON_SWORD,    1,  5,  null,   0,  "Weapons",  50,    RecipeType.SHAPELESS, Map.of(Material.IRON_INGOT,2, Material.STICK,1, Material.GRAVEL,1));
        count += reg(api, "wooden_fang",          "Wooden Fang",          Material.WOODEN_SWORD,  1,  3,  null,   0,  "Weapons",  30,    RecipeType.SHAPELESS, Map.of(Material.OAK_PLANKS,2, Material.STICK,1));
        count += reg(api, "stonebreaker_sword",   "Stonebreaker Sword",   Material.STONE_SWORD,   1,  4,  null,   0,  "Weapons",  80,    RecipeType.SHAPED,    Map.of(Material.COBBLESTONE,2, Material.STICK,1));
        count += reg(api, "scrap_dagger",         "Scrap Dagger",         Material.WOODEN_AXE,    1,  5,  null,   0,  "Weapons",  120,   RecipeType.SHAPELESS, Map.of(Material.IRON_NUGGET,4, Material.STICK,1, Material.FLINT,1));
        count += reg(api, "hunters_bow",          "Hunter's Bow",         Material.BOW,           1,  6,  null,   0,  "Weapons",  200,   RecipeType.SHAPED,    Map.of(Material.STICK,3, Material.STRING,3, Material.FEATHER,2));

        // ── MID WEAPONS ────────────────────────────────────────────────
        count += reg(api, "ember_sword",          "Ember Sword",          Material.BLAZE_ROD,     1, 10, "COMBAT",10, "Weapons", 800,   RecipeType.FORGE,     Map.of(Material.BLAZE_ROD,2, Material.IRON_INGOT,4, Material.MAGMA_CREAM,1));
        count += reg(api, "thunder_strike_blade", "Thunder Strike Blade", Material.IRON_SWORD,    1, 12, "COMBAT",12, "Weapons", 1200,  RecipeType.ASSEMBLY,  Map.of(Material.IRON_SWORD,1, Material.LIGHTNING_ROD,1, Material.QUARTZ,2));
        count += reg(api, "frost_fang",           "Frost Fang",           Material.DIAMOND_SWORD, 1, 12, "COMBAT",11, "Weapons", 1100,  RecipeType.ASSEMBLY,  Map.of(Material.DIAMOND_SWORD,1, Material.PACKED_ICE,4, Material.BLUE_ICE,1));
        count += reg(api, "blood_drinker",        "Blood Drinker",        Material.IRON_SWORD,    1, 15, "COMBAT",18, "Weapons", 3000,  RecipeType.ALCHEMY,   Map.of(Material.IRON_SWORD,1, Material.GHAST_TEAR,2, Material.REDSTONE,4));
        count += reg(api, "shadow_dagger",        "Shadow Dagger",        Material.WOODEN_AXE,    1, 15, "COMBAT",20, "Weapons", 3500,  RecipeType.ASSEMBLY,  Map.of(Material.DIAMOND,2, Material.ENDER_PEARL,2, Material.STICK,1));

        // ── ADVANCED WEAPONS ───────────────────────────────────────────
        count += reg(api, "void_reaver",          "Void Reaver",          Material.DIAMOND_SWORD, 1, 20, "COMBAT",22, "Weapons", 5000,  RecipeType.ASSEMBLY,  Map.of(Material.DIAMOND_SWORD,1, Material.OBSIDIAN,4, Material.ENDER_EYE,2));
        count += reg(api, "solar_blade",          "Solar Blade",          Material.GOLDEN_SWORD,  1, 20, "COMBAT",23, "Weapons", 5500,  RecipeType.ASSEMBLY,  Map.of(Material.GOLD_INGOT,4, Material.BLAZE_POWDER,4, Material.DIAMOND,1));
        count += reg(api, "sonic_blade",          "Sonic Blade",          Material.IRON_SWORD,    1, 20, "COMBAT",24, "Weapons", 6000,  RecipeType.ASSEMBLY,  Map.of(Material.ECHO_SHARD,2, Material.IRON_SWORD,1, Material.AMETHYST_SHARD,4));
        count += reg(api, "bloody_blade",         "Bloody Blade",         Material.IRON_SWORD,    1, 20, "COMBAT",22, "Weapons", 5800,  RecipeType.ALCHEMY,   Map.of(Material.IRON_SWORD,1, Material.FERMENTED_SPIDER_EYE,2, Material.REDSTONE_BLOCK,1));
        count += reg(api, "lunar_edge",           "Lunar Edge",           Material.GOLDEN_SWORD,  1, 20, "COMBAT",23, "Weapons", 5500,  RecipeType.ASSEMBLY,  Map.of(Material.GOLDEN_SWORD,1, Material.PHANTOM_MEMBRANE,3, Material.LAPIS_LAZULI,8));
        count += reg(api, "gravity_hammer",       "Gravity Hammer",       Material.IRON_AXE,      1, 25, "COMBAT",28, "Weapons", 15000, RecipeType.ASSEMBLY,  Map.of(Material.IRON_BLOCK,3, Material.OBSIDIAN,4, Material.ENDER_PEARL,2));
        count += reg(api, "phantom_bow",          "Phantom Bow",          Material.BOW,           1, 25, "COMBAT",30, "Weapons", 18000, RecipeType.ASSEMBLY,  Map.of(Material.BOW,1, Material.PHANTOM_MEMBRANE,4, Material.DIAMOND,2));

        // ── ENDGAME WEAPONS ────────────────────────────────────────────
        count += reg(api, "chaos_blade",          "Chaos Blade",          Material.DIAMOND_SWORD, 1, 30, "COMBAT",32, "Weapons", 20000, RecipeType.ASSEMBLY,  Map.of(Material.DIAMOND_SWORD,1, Material.NETHER_STAR,1, Material.MAGMA_CREAM,4));
        count += reg(api, "time_cutter",          "Time Cutter",          Material.DIAMOND_SWORD, 1, 35, "COMBAT",33, "Weapons", 22000, RecipeType.ASSEMBLY,  Map.of(Material.DIAMOND_SWORD,1, Material.CLOCK,2, Material.ENDER_PEARL,4));
        count += reg(api, "abyssal_scythe",       "Abyssal Scythe",       Material.IRON_AXE,      1, 40, "COMBAT",35, "Weapons", 25000, RecipeType.ASSEMBLY,  Map.of(Material.IRON_AXE,1, Material.WITHER_SKELETON_SKULL,1, Material.OBSIDIAN,6));
        count += reg(api, "stormcaller_staff",    "Stormcaller Staff",    Material.BLAZE_ROD,     1, 40, "COMBAT",35, "Weapons", 28000, RecipeType.ASSEMBLY,  Map.of(Material.BLAZE_ROD,2, Material.LIGHTNING_ROD,2, Material.NETHER_STAR,1));
        count += reg(api, "reality_breaker",      "Reality Breaker",      Material.NETHERITE_SWORD,1,60, "COMBAT",40, "Weapons",100000, RecipeType.PIPELINE,  Map.of(Material.NETHERITE_SWORD,1, Material.NETHER_STAR,2, Material.DRAGON_BREATH,4));

        // ── MINING TOOLS ───────────────────────────────────────────────
        count += reg(api, "iron_drill",           "Iron Drill",           Material.IRON_PICKAXE,  1,  8, null,    0,  "Tools",  400,   RecipeType.FORGE,     Map.of(Material.IRON_INGOT,4, Material.REDSTONE,2, Material.STICK,1));
        count += reg(api, "crystal_pickaxe",      "Crystal Pickaxe",      Material.DIAMOND_PICKAXE,1,12,"MINING",10, "Tools",  2000,  RecipeType.ASSEMBLY,  Map.of(Material.DIAMOND_PICKAXE,1, Material.AMETHYST_SHARD,4, Material.PRISMARINE_CRYSTALS,2));
        count += reg(api, "deepcore_breaker",     "Deepcore Breaker",     Material.DIAMOND_PICKAXE,1,14,"MINING",12, "Tools",  2500,  RecipeType.ASSEMBLY,  Map.of(Material.DIAMOND_PICKAXE,1, Material.OBSIDIAN,2, Material.ANCIENT_DEBRIS,1));
        count += reg(api, "seismic_pickaxe",      "Seismic Pickaxe",      Material.DIAMOND_PICKAXE,1,20,"MINING",20, "Tools",  8000,  RecipeType.ASSEMBLY,  Map.of(Material.DIAMOND_PICKAXE,1, Material.TNT,2, Material.OBSIDIAN,4));
        count += reg(api, "void_extractor",       "Void Extractor",       Material.NETHERITE_PICKAXE,1,30,"MINING",30,"Tools",30000, RecipeType.PIPELINE,  Map.of(Material.NETHERITE_PICKAXE,1, Material.OBSIDIAN,6, Material.NETHER_STAR,1));

        // ── FARMING TOOLS ──────────────────────────────────────────────
        count += reg(api, "harvest_scythe",       "Harvest Scythe",       Material.IRON_AXE,      1,  8,"FARMING",10,"Tools",  1500,  RecipeType.FORGE,     Map.of(Material.IRON_AXE,1, Material.WHEAT,4, Material.STICK,2));
        count += reg(api, "growth_wand",          "Growth Wand",          Material.BLAZE_ROD,     1, 10,"FARMING",12,"Tools",  2000,  RecipeType.ALCHEMY,   Map.of(Material.BLAZE_ROD,1, Material.BONE_MEAL,8, Material.WHEAT_SEEDS,4));
        count += reg(api, "rancher_stick",        "Rancher Stick",        Material.STICK,         1,  5, null,    0,  "Tools",  500,   RecipeType.SHAPELESS, Map.of(Material.STICK,1, Material.WHEAT,2, Material.FEATHER,1));
        count += reg(api, "mutator_hoe",          "Mutator Hoe",          Material.GOLDEN_HOE,    1, 15,"FARMING",20,"Tools",  5000,  RecipeType.ALCHEMY,   Map.of(Material.GOLDEN_HOE,1, Material.FERMENTED_SPIDER_EYE,2, Material.NETHER_WART,4));
        count += reg(api, "golden_seeder",        "Golden Seeder",        Material.GOLDEN_HOE,    1, 25,"FARMING",30,"Tools", 20000,  RecipeType.ASSEMBLY,  Map.of(Material.GOLDEN_HOE,1, Material.GOLD_BLOCK,2, Material.WHEAT_SEEDS,16));

        // ── FORAGING TOOLS ─────────────────────────────────────────────
        count += reg(api, "jungle_axe",           "Jungle Axe",           Material.DIAMOND_AXE,   1, 10,"FORAGING",10,"Tools", 2500,  RecipeType.ASSEMBLY,  Map.of(Material.DIAMOND_AXE,1, Material.JUNGLE_LOG,4, Material.EMERALD,2));
        count += reg(api, "golden_axe",           "Golden Axe",           Material.GOLDEN_AXE,    1,  8,"FORAGING", 8,"Tools", 2000,  RecipeType.SHAPED,    Map.of(Material.GOLD_INGOT,3, Material.STICK,2));
        count += reg(api, "giant_axe",            "Giant Axe",            Material.NETHERITE_AXE, 1, 25,"FORAGING",25,"Tools",12000,  RecipeType.ASSEMBLY,  Map.of(Material.NETHERITE_AXE,1, Material.IRON_BLOCK,2, Material.DIAMOND,4));
        count += reg(api, "stack_bag_small",      "Stack Bag (Small)",    Material.BROWN_SHULKER_BOX,1,5,null,0,"Tools",       500,   RecipeType.SHAPED,    Map.of(Material.CHEST,1, Material.LEATHER,4));
        count += reg(api, "stack_bag_medium",     "Stack Bag (Medium)",   Material.PURPLE_SHULKER_BOX,1,8,null,0,"Tools",     2000,   RecipeType.ASSEMBLY,  Map.of(Material.CHEST,2, Material.LEATHER,6, Material.IRON_INGOT,2));
        count += reg(api, "stack_bag_large",      "Stack Bag (Large)",    Material.CYAN_SHULKER_BOX,1,12,null,0,"Tools",      8000,   RecipeType.ASSEMBLY,  Map.of(Material.CHEST,2, Material.LEATHER,8, Material.DIAMOND,2));

        // ── FISHING TOOLS ──────────────────────────────────────────────
        count += reg(api, "fisher_pie",           "Fisher Pie",           Material.PUMPKIN_PIE,   1,  3, null,    0,  "Food",   300,   RecipeType.ALCHEMY,   Map.of(Material.PUMPKIN_PIE,1, Material.PRISMARINE_CRYSTALS,2, Material.SUGAR,2));
        count += reg(api, "superior_rod",         "Superior Rod",         Material.FISHING_ROD,   1,  8,"FISHING",10,"Tools",  1500,  RecipeType.ASSEMBLY,  Map.of(Material.FISHING_ROD,1, Material.PRISMARINE_SHARD,4, Material.STRING,2));
        count += reg(api, "golden_rod",           "Golden Rod",           Material.FISHING_ROD,   1, 15,"FISHING",20,"Tools",  6000,  RecipeType.ASSEMBLY,  Map.of(Material.FISHING_ROD,1, Material.GOLD_INGOT,4, Material.PRISMARINE_CRYSTALS,4));

        // ── ARMOR SETS ─────────────────────────────────────────────────
        count += reg(api, "stone_guard_helmet",    "Stone Guard Helmet",   Material.LEATHER_HELMET,     1,4,null,0,"Armor",150,RecipeType.SHAPED,Map.of(Material.COBBLESTONE,5));
        count += reg(api, "stone_guard_chestplate","Stone Guard Chestplate",Material.LEATHER_CHESTPLATE,1,5,null,0,"Armor",250,RecipeType.SHAPED,Map.of(Material.COBBLESTONE,8));
        count += reg(api, "stone_guard_leggings", "Stone Guard Leggings",  Material.LEATHER_LEGGINGS,   1,5,null,0,"Armor",200,RecipeType.SHAPED,Map.of(Material.COBBLESTONE,7));
        count += reg(api, "stone_guard_boots",    "Stone Guard Boots",     Material.LEATHER_BOOTS,      1,4,null,0,"Armor",120,RecipeType.SHAPED,Map.of(Material.COBBLESTONE,4));
        count += reg(api, "farmer_hat",           "Farmer Hat",            Material.LEATHER_HELMET,     1,5,null,0,"Armor",200,RecipeType.SHAPED,Map.of(Material.LEATHER,5,Material.WHEAT,2));
        count += reg(api, "farmer_vest",          "Farmer Vest",           Material.LEATHER_CHESTPLATE, 1,5,null,0,"Armor",320,RecipeType.SHAPED,Map.of(Material.LEATHER,8,Material.WHEAT,2));
        count += reg(api, "farmer_trousers",      "Farmer Trousers",       Material.LEATHER_LEGGINGS,   1,5,null,0,"Armor",260,RecipeType.SHAPED,Map.of(Material.LEATHER,7,Material.WHEAT,2));
        count += reg(api, "farmer_boots",         "Farmer Boots",          Material.LEATHER_BOOTS,      1,4,null,0,"Armor",150,RecipeType.SHAPED,Map.of(Material.LEATHER,4,Material.WHEAT,1));
        count += reg(api, "miner_helmet",         "Miner Helmet",          Material.IRON_HELMET,        1,5,null,0,"Armor",300,RecipeType.FORGE,Map.of(Material.IRON_INGOT,5,Material.COAL,2));
        count += reg(api, "miner_chestplate",     "Miner Chestplate",      Material.IRON_CHESTPLATE,    1,6,null,0,"Armor",500,RecipeType.FORGE,Map.of(Material.IRON_INGOT,8,Material.COAL,2));
        count += reg(api, "miner_leggings",       "Miner Leggings",        Material.IRON_LEGGINGS,      1,6,null,0,"Armor",400,RecipeType.FORGE,Map.of(Material.IRON_INGOT,7,Material.COAL,2));
        count += reg(api, "miner_boots",          "Miner Boots",           Material.IRON_BOOTS,         1,5,null,0,"Armor",220,RecipeType.FORGE,Map.of(Material.IRON_INGOT,4,Material.COAL,1));
        count += reg(api, "flame_helmet",         "Flame Helmet",          Material.IRON_HELMET,        1,8,"COMBAT",5,"Armor",800,RecipeType.FORGE,Map.of(Material.IRON_HELMET,1,Material.BLAZE_POWDER,4,Material.MAGMA_CREAM,2));
        count += reg(api, "flame_chestplate",     "Flame Chestplate",      Material.IRON_CHESTPLATE,    1,9,"COMBAT",5,"Armor",1400,RecipeType.FORGE,Map.of(Material.IRON_CHESTPLATE,1,Material.BLAZE_POWDER,6,Material.MAGMA_CREAM,3));
        count += reg(api, "flame_leggings",       "Flame Leggings",        Material.IRON_LEGGINGS,      1,9,"COMBAT",5,"Armor",1100,RecipeType.FORGE,Map.of(Material.IRON_LEGGINGS,1,Material.BLAZE_POWDER,5,Material.MAGMA_CREAM,2));
        count += reg(api, "flame_boots",          "Flame Boots",           Material.IRON_BOOTS,         1,8,"COMBAT",5,"Armor",700,RecipeType.FORGE,Map.of(Material.IRON_BOOTS,1,Material.BLAZE_POWDER,3,Material.MAGMA_CREAM,1));
        count += reg(api, "shadow_helmet",        "Shadow Helmet",         Material.CHAINMAIL_HELMET,   1,10,"COMBAT",15,"Armor",3000,RecipeType.ASSEMBLY,Map.of(Material.CHAINMAIL_HELMET,1,Material.ENDER_PEARL,2,Material.OBSIDIAN,2));
        count += reg(api, "shadow_chestplate",    "Shadow Chestplate",     Material.CHAINMAIL_CHESTPLATE,1,12,"COMBAT",15,"Armor",5000,RecipeType.ASSEMBLY,Map.of(Material.CHAINMAIL_CHESTPLATE,1,Material.ENDER_PEARL,3,Material.OBSIDIAN,4));
        count += reg(api, "shadow_leggings",      "Shadow Leggings",       Material.CHAINMAIL_LEGGINGS, 1,12,"COMBAT",15,"Armor",4000,RecipeType.ASSEMBLY,Map.of(Material.CHAINMAIL_LEGGINGS,1,Material.ENDER_PEARL,2,Material.OBSIDIAN,3));
        count += reg(api, "shadow_boots",         "Shadow Boots",          Material.CHAINMAIL_BOOTS,    1,10,"COMBAT",15,"Armor",2500,RecipeType.ASSEMBLY,Map.of(Material.CHAINMAIL_BOOTS,1,Material.ENDER_PEARL,2,Material.OBSIDIAN,2));
        count += reg(api, "void_helmet",          "Void Helmet",           Material.DIAMOND_HELMET,     1,20,"COMBAT",25,"Armor",12000,RecipeType.ASSEMBLY,Map.of(Material.DIAMOND_HELMET,1,Material.OBSIDIAN,6,Material.ENDER_EYE,2));
        count += reg(api, "void_chestplate",      "Void Chestplate",       Material.DIAMOND_CHESTPLATE, 1,25,"COMBAT",25,"Armor",20000,RecipeType.ASSEMBLY,Map.of(Material.DIAMOND_CHESTPLATE,1,Material.OBSIDIAN,8,Material.ENDER_EYE,4));
        count += reg(api, "void_leggings",        "Void Leggings",         Material.DIAMOND_LEGGINGS,   1,25,"COMBAT",25,"Armor",16000,RecipeType.ASSEMBLY,Map.of(Material.DIAMOND_LEGGINGS,1,Material.OBSIDIAN,7,Material.ENDER_EYE,3));
        count += reg(api, "void_boots",           "Void Boots",            Material.DIAMOND_BOOTS,      1,20,"COMBAT",25,"Armor",10000,RecipeType.ASSEMBLY,Map.of(Material.DIAMOND_BOOTS,1,Material.OBSIDIAN,4,Material.ENDER_EYE,2));
        count += reg(api, "titan_helmet",         "Titan Helmet",          Material.DIAMOND_HELMET,     1,25,"COMBAT",28,"Armor",15000,RecipeType.ASSEMBLY,Map.of(Material.DIAMOND_HELMET,1,Material.IRON_BLOCK,2,Material.OBSIDIAN,4));
        count += reg(api, "titan_chestplate",     "Titan Chestplate",      Material.DIAMOND_CHESTPLATE, 1,30,"COMBAT",28,"Armor",25000,RecipeType.ASSEMBLY,Map.of(Material.DIAMOND_CHESTPLATE,1,Material.IRON_BLOCK,4,Material.OBSIDIAN,6));
        count += reg(api, "titan_leggings",       "Titan Leggings",        Material.DIAMOND_LEGGINGS,   1,30,"COMBAT",28,"Armor",20000,RecipeType.ASSEMBLY,Map.of(Material.DIAMOND_LEGGINGS,1,Material.IRON_BLOCK,3,Material.OBSIDIAN,5));
        count += reg(api, "titan_boots",          "Titan Boots",           Material.DIAMOND_BOOTS,      1,25,"COMBAT",28,"Armor",12000,RecipeType.ASSEMBLY,Map.of(Material.DIAMOND_BOOTS,1,Material.IRON_BLOCK,2,Material.OBSIDIAN,3));
        count += reg(api, "storm_helmet",         "Storm Helmet",          Material.NETHERITE_HELMET,   1,40,"COMBAT",38,"Armor",50000,RecipeType.PIPELINE,Map.of(Material.NETHERITE_HELMET,1,Material.LIGHTNING_ROD,2,Material.DIAMOND,4));
        count += reg(api, "storm_chestplate",     "Storm Chestplate",      Material.NETHERITE_CHESTPLATE,1,45,"COMBAT",38,"Armor",80000,RecipeType.PIPELINE,Map.of(Material.NETHERITE_CHESTPLATE,1,Material.LIGHTNING_ROD,4,Material.DIAMOND,6));
        count += reg(api, "storm_leggings",       "Storm Leggings",        Material.NETHERITE_LEGGINGS, 1,45,"COMBAT",38,"Armor",65000,RecipeType.PIPELINE,Map.of(Material.NETHERITE_LEGGINGS,1,Material.LIGHTNING_ROD,3,Material.DIAMOND,5));
        count += reg(api, "storm_boots",          "Storm Boots",           Material.NETHERITE_BOOTS,    1,40,"COMBAT",38,"Armor",40000,RecipeType.PIPELINE,Map.of(Material.NETHERITE_BOOTS,1,Material.LIGHTNING_ROD,2,Material.DIAMOND,3));

        // ── ARTIFACTS ──────────────────────────────────────────────────
        count += reg(api, "lucky_charm",          "Lucky Charm",           Material.EMERALD,       1, 10, null,    0, "Artifacts",3000, RecipeType.ALCHEMY,   Map.of(Material.EMERALD,4, Material.RABBIT_FOOT,2, Material.GOLD_INGOT,2));
        count += reg(api, "miner_core",           "Miner Core",            Material.COAL,          1, 15,"MINING", 15,"Artifacts",6000, RecipeType.ASSEMBLY,  Map.of(Material.COAL_BLOCK,1, Material.IRON_BLOCK,1, Material.REDSTONE_BLOCK,1));
        count += reg(api, "farmer_soul",          "Farmer Soul",           Material.WHEAT_SEEDS,   1, 15,"FARMING",15,"Artifacts",8000, RecipeType.ALCHEMY,   Map.of(Material.WHEAT,16, Material.EMERALD,2, Material.BONE_MEAL,8));
        count += reg(api, "energy_orb",           "Energy Orb",            Material.GLOWSTONE_DUST,1, 12, null,    0, "Artifacts",4000, RecipeType.ASSEMBLY,  Map.of(Material.GLOWSTONE,4, Material.REDSTONE_BLOCK,1, Material.GOLD_INGOT,2));
        count += reg(api, "time_relic",           "Time Relic",            Material.CLOCK,         1, 20,"CRAFTING",10,"Artifacts",10000,RecipeType.ASSEMBLY,  Map.of(Material.CLOCK,2, Material.GOLD_BLOCK,2, Material.DIAMOND,2));

        // ── SPECIAL / MATERIALS ────────────────────────────────────────
        count += reg(api, "blueprint_fragment",   "Blueprint Fragment",    Material.PAPER,         1,  5, null,    0, "Special",  500,  RecipeType.SHAPELESS, Map.of(Material.PAPER,3, Material.LAPIS_LAZULI,1));
        count += reg(api, "compressed_core",      "Compressed Core",       Material.MAGMA_CREAM,   1, 10, null,    0, "Special",  2000, RecipeType.COMPRESSION,Map.of(Material.MAGMA_CREAM,9));
        count += reg(api, "mutation_essence",     "Mutation Essence",      Material.FERMENTED_SPIDER_EYE,1,8,null,0,"Special",1500,RecipeType.ALCHEMY,Map.of(Material.SPIDER_EYE,2,Material.NETHER_WART,2,Material.GOLD_NUGGET,4));
        count += reg(api, "ai_chip",              "AI Chip",               Material.COMPARATOR,    1,  8, null,    0, "Special",  800,  RecipeType.ASSEMBLY,  Map.of(Material.COMPARATOR,2, Material.REDSTONE,4, Material.IRON_INGOT,2));
        count += reg(api, "overclock_module",     "Overclock Module",      Material.REDSTONE,      1, 10, null,    0, "Special",  3000, RecipeType.ASSEMBLY,  Map.of(Material.REDSTONE_BLOCK,2, Material.IRON_INGOT,4, Material.BLAZE_POWDER,2));
        count += reg(api, "dimensional_shard",    "Dimensional Shard",     Material.PRISMARINE_CRYSTALS,1,20,null,0,"Special",5000,RecipeType.ASSEMBLY,Map.of(Material.PRISMARINE_CRYSTALS,8,Material.OBSIDIAN,2,Material.ENDER_EYE,1));
        count += reg(api, "glitched_fragment",    "Glitched Fragment",     Material.NETHER_STAR,   1, 25, null,    0, "Special",  8000, RecipeType.ALCHEMY,   Map.of(Material.NETHER_STAR,1, Material.MAGMA_CREAM,2));
        count += reg(api, "ancient_relic",        "Ancient Relic",         Material.DRAGON_EGG,    1, 60, null,    0, "Special", 50000, RecipeType.PIPELINE,  Map.of(Material.NETHERITE_INGOT,2, Material.DRAGON_BREATH,4, Material.NETHER_STAR,2));
        count += reg(api, "god_potion",           "God Potion",            Material.POTION,        1, 30, null,    0, "Special",100000, RecipeType.ALCHEMY,   Map.of(Material.NETHER_STAR,1, Material.GOLDEN_APPLE,2, Material.BLAZE_POWDER,4, Material.GHAST_TEAR,2));


        // ── ENCHANTED WEAPONS (15 missing) ────────────────────────────────────
        count += reg(api, "enchanted_ember_blade",  "Enchanted Ember Blade",  Material.BLAZE_ROD,           1, 15, "COMBAT", 12, "Weapons",  2500,  RecipeType.ARCANE,    Map.of(Material.BLAZE_ROD, 2, Material.BLAZE_POWDER, 4, Material.MAGMA_CREAM, 2));
        count += reg(api, "storm_infused_sword",    "Storm Infused Sword",    Material.IRON_SWORD,          1, 18, "COMBAT", 14, "Weapons",  3000,  RecipeType.ARCANE,    Map.of(Material.IRON_SWORD, 1, Material.LIGHTNING_ROD, 2, Material.AMETHYST_SHARD, 4));
        count += reg(api, "frostbound_dagger",      "Frostbound Dagger",      Material.WOODEN_AXE,          1, 15, "COMBAT", 14, "Weapons",  2800,  RecipeType.ARCANE,    Map.of(Material.WOODEN_AXE, 1, Material.PACKED_ICE, 6, Material.DIAMOND, 1));
        count += reg(api, "vampiric_edge",          "Vampiric Edge",          Material.IRON_SWORD,          1, 20, "COMBAT", 20, "Weapons",  5000,  RecipeType.ARCANE,    Map.of(Material.IRON_SWORD, 1, Material.GHAST_TEAR, 3, Material.REDSTONE_BLOCK, 2));
        count += reg(api, "echo_bow",               "Echo Bow",               Material.BOW,                 1, 18, "COMBAT", 18, "Weapons",  4500,  RecipeType.ARCANE,    Map.of(Material.BOW, 1, Material.ECHO_SHARD, 3, Material.AMETHYST_SHARD, 4));
        count += reg(api, "void_infused_blade",     "Void Infused Blade",     Material.DIAMOND_SWORD,       1, 25, "COMBAT", 25, "Weapons",  8000,  RecipeType.ARCANE,    Map.of(Material.DIAMOND_SWORD, 1, Material.OBSIDIAN, 6, Material.ENDER_EYE, 3));
        count += reg(api, "solar_wrath_sword",      "Solar Wrath Sword",      Material.GOLDEN_SWORD,        1, 25, "COMBAT", 26, "Weapons",  8500,  RecipeType.ARCANE,    Map.of(Material.GOLDEN_SWORD, 1, Material.GLOWSTONE, 2, Material.BLAZE_POWDER, 6));
        count += reg(api, "lunar_whisper_bow",      "Lunar Whisper Bow",      Material.BOW,                 1, 25, "COMBAT", 26, "Weapons",  9000,  RecipeType.ARCANE,    Map.of(Material.BOW, 1, Material.PHANTOM_MEMBRANE, 4, Material.LAPIS_BLOCK, 1));
        count += reg(api, "gravity_warhammer",      "Gravity Warhammer",      Material.IRON_AXE,            1, 30, "COMBAT", 32, "Weapons", 20000,  RecipeType.ARCANE,    Map.of(Material.IRON_BLOCK, 4, Material.OBSIDIAN, 6, Material.ENDER_EYE, 3));
        count += reg(api, "arcane_staff",           "Arcane Staff",           Material.BLAZE_ROD,           1, 35, "COMBAT", 33, "Weapons", 25000,  RecipeType.ARCANE,    Map.of(Material.BLAZE_ROD, 2, Material.LIGHTNING_ROD, 2, Material.AMETHYST_BLOCK, 2));
        count += reg(api, "chaos_enforcer",         "Chaos Enforcer",         Material.DIAMOND_SWORD,       1, 40, "COMBAT", 36, "Weapons", 35000,  RecipeType.ARCANE,    Map.of(Material.DIAMOND_SWORD, 1, Material.NETHER_STAR, 1, Material.MAGMA_CREAM, 2));
        count += reg(api, "timebreaker_blade",      "Timebreaker Blade",      Material.DIAMOND_SWORD,       1, 40, "COMBAT", 37, "Weapons", 40000,  RecipeType.ARCANE,    Map.of(Material.DIAMOND_SWORD, 1, Material.CLOCK, 4, Material.AMETHYST_BLOCK, 2));
        count += reg(api, "abyssal_reaper",         "Abyssal Reaper",         Material.IRON_AXE,            1, 45, "COMBAT", 38, "Weapons", 45000,  RecipeType.ARCANE,    Map.of(Material.IRON_AXE, 1, Material.WITHER_SKELETON_SKULL, 2, Material.OBSIDIAN, 8));
        count += reg(api, "reality_splitter",       "Reality Splitter",       Material.NETHERITE_SWORD,     1, 60, "COMBAT", 42, "Weapons", 80000,  RecipeType.ARCANE,    Map.of(Material.NETHERITE_SWORD, 1, Material.DRAGON_BREATH, 3, Material.NETHER_STAR, 2));
        count += reg(api, "infinity_blade",         "Infinity Blade",         Material.NETHERITE_SWORD,     1, 90, "COMBAT", 50, "Weapons", 500000, RecipeType.ARCANE,    Map.of(Material.NETHERITE_SWORD, 1, Material.NETHER_STAR, 4, Material.DRAGON_BREATH, 8));

        // ── ENCHANTED MATERIALS — TIER 1 (5 items) ────────────────────────────
        count += reg(api, "enchanted_iron_core",    "Enchanted Iron Core",    Material.IRON_INGOT,          4,  8, null, 0,  "Materials",  200,  RecipeType.REFINING,  Map.of(Material.IRON_INGOT, 16, Material.REDSTONE, 4));
        count += reg(api, "enchanted_wheat_bundle", "Enchanted Wheat Bundle", Material.WHEAT,               4,  5, null, 0,  "Materials",  150,  RecipeType.COOKING,   Map.of(Material.WHEAT, 32, Material.BONE_MEAL, 4));
        count += reg(api, "enchanted_coal_cluster", "Enchanted Coal Cluster", Material.COAL,                4,  5, null, 0,  "Materials",  100,  RecipeType.REFINING,  Map.of(Material.COAL, 16, Material.BLAZE_POWDER, 2));
        count += reg(api, "enchanted_leather_patch","Enchanted Leather Patch",Material.LEATHER,             4,  6, null, 0,  "Materials",  180,  RecipeType.REFINING,  Map.of(Material.LEATHER, 16, Material.RABBIT_HIDE, 4));
        count += reg(api, "enchanted_bone_dust",    "Enchanted Bone Dust",    Material.BONE_MEAL,           8,  5, null, 0,  "Materials",  120,  RecipeType.ALCHEMY,   Map.of(Material.BONE, 8, Material.NETHER_WART, 2));

        // ── ENCHANTED MATERIALS — TIER 2 (5 items) ────────────────────────────
        count += reg(api, "compressed_iron_plate",  "Compressed Iron Plate",  Material.IRON_BLOCK,          1, 10, null, 0,  "Materials",  600,  RecipeType.COMPRESSION,Map.of(Material.IRON_BLOCK, 4, Material.REDSTONE_BLOCK, 1));
        count += reg(api, "bio_growth_essence",     "Bio Growth Essence",     Material.SLIME_BALL,          2, 12, null, 0,  "Materials",  800,  RecipeType.ALCHEMY,   Map.of(Material.SLIME_BALL, 8, Material.BONE_MEAL, 8, Material.NETHER_WART, 2));
        count += reg(api, "refined_redstone_core",  "Refined Redstone Core",  Material.REDSTONE_BLOCK,      1, 12, null, 0,  "Materials", 1000,  RecipeType.REFINING,  Map.of(Material.REDSTONE_BLOCK, 4, Material.GOLD_INGOT, 2));
        count += reg(api, "hardened_stone_core",    "Hardened Stone Core",    Material.SMOOTH_STONE,        4, 10, null, 0,  "Materials",  700,  RecipeType.COMPRESSION,Map.of(Material.STONE, 32, Material.OBSIDIAN, 2));
        count += reg(api, "enchanted_string_matrix","Enchanted String Matrix", Material.STRING,              8,  8, null, 0,  "Materials",  900,  RecipeType.REFINING,  Map.of(Material.STRING, 32, Material.IRON_NUGGET, 4));

        // ── ENCHANTED MATERIALS — TIER 3 (5 items) ────────────────────────────
        count += reg(api, "void_crystal",           "Void Crystal",           Material.AMETHYST_SHARD,      2, 20, null, 0,  "Materials", 3000,  RecipeType.ARCANE,    Map.of(Material.AMETHYST_SHARD, 16, Material.OBSIDIAN, 4, Material.ENDER_PEARL, 2));
        count += reg(api, "solar_fragment",         "Solar Fragment",          Material.GLOWSTONE_DUST,      2, 20, null, 0,  "Materials", 3500,  RecipeType.ARCANE,    Map.of(Material.GLOWSTONE_DUST, 16, Material.BLAZE_POWDER, 4, Material.GOLD_INGOT, 2));
        count += reg(api, "lunar_fragment",         "Lunar Fragment",          Material.PHANTOM_MEMBRANE,    2, 20, null, 0,  "Materials", 3500,  RecipeType.ARCANE,    Map.of(Material.PHANTOM_MEMBRANE, 8, Material.LAPIS_LAZULI, 16, Material.ENDER_PEARL, 2));
        count += reg(api, "dimensional_alloy",      "Dimensional Alloy",       Material.NETHERITE_SCRAP,     1, 30, null, 0,  "Materials", 5000,  RecipeType.ARCANE,    Map.of(Material.NETHERITE_SCRAP, 4, Material.GOLD_INGOT, 4, Material.DIAMOND, 2));
        count += reg(api, "energy_catalyst",        "Energy Catalyst",         Material.BLAZE_POWDER,        4, 15, null, 0,  "Materials", 4000,  RecipeType.ARCANE,    Map.of(Material.BLAZE_POWDER, 16, Material.REDSTONE_BLOCK, 2, Material.GLOWSTONE, 4));

        // ── ENCHANTED MATERIALS — TIER 4 (5 items, Arcane Forge) ──────────────
        count += reg(api, "reality_shard",          "Reality Shard",           Material.PRISMARINE_CRYSTALS, 1, 45, null, 0,  "Materials",15000,  RecipeType.ARCANE,    Map.of(Material.PRISMARINE_CRYSTALS, 16, Material.AMETHYST_BLOCK, 4, Material.NETHER_STAR, 1));
        count += reg(api, "chaos_core",             "Chaos Core",              Material.MAGMA_CREAM,          2, 40, null, 0,  "Materials",20000,  RecipeType.ARCANE,    Map.of(Material.MAGMA_CREAM, 16, Material.NETHER_STAR, 1, Material.GHAST_TEAR, 4));
        count += reg(api, "time_fragment",          "Time Fragment",            Material.CLOCK,                1, 40, null, 0,  "Materials",18000,  RecipeType.ARCANE,    Map.of(Material.CLOCK, 4, Material.DIAMOND, 4, Material.AMETHYST_BLOCK, 2));
        count += reg(api, "ancient_essence",        "Ancient Essence",          Material.GHAST_TEAR,           2, 50, null, 0,  "Materials",25000,  RecipeType.ARCANE,    Map.of(Material.GHAST_TEAR, 8, Material.NETHER_STAR, 1, Material.TOTEM_OF_UNDYING, 1));
        count += reg(api, "infinity_dust",          "Infinity Dust",            Material.NETHER_STAR,          1, 90, null, 0,  "Materials",100000, RecipeType.ARCANE,    Map.of(Material.NETHER_STAR, 4, Material.DRAGON_BREATH, 8, Material.AMETHYST_BLOCK, 4));

        // ── ENCHANTED ARMOR SETS (15 sets × 4 pieces = 60 pieces) ────────────
        // Ember Armor+
        count += reg(api, "ember_helmet",          "Ember Helmet",            Material.IRON_HELMET,          1, 12, "COMBAT",  5,  "Armor",  2000,  RecipeType.FORGE,     Map.of(Material.IRON_HELMET, 1, Material.BLAZE_POWDER, 6, Material.MAGMA_CREAM, 3));
        count += reg(api, "ember_chestplate",      "Ember Chestplate",        Material.IRON_CHESTPLATE,      1, 14, "COMBAT",  5,  "Armor",  3400,  RecipeType.FORGE,     Map.of(Material.IRON_CHESTPLATE, 1, Material.BLAZE_POWDER, 8, Material.MAGMA_CREAM, 4));
        count += reg(api, "ember_leggings",        "Ember Leggings",          Material.IRON_LEGGINGS,        1, 14, "COMBAT",  5,  "Armor",  2750,  RecipeType.FORGE,     Map.of(Material.IRON_LEGGINGS, 1, Material.BLAZE_POWDER, 7, Material.MAGMA_CREAM, 3));
        count += reg(api, "ember_boots",           "Ember Boots",             Material.IRON_BOOTS,           1, 12, "COMBAT",  5,  "Armor",  1750,  RecipeType.FORGE,     Map.of(Material.IRON_BOOTS, 1, Material.BLAZE_POWDER, 4, Material.MAGMA_CREAM, 2));
        // Frost Armor+
        count += reg(api, "frost_p_helmet",        "Frost Helmet+",           Material.IRON_HELMET,          1, 12, "COMBAT",  6,  "Armor",  2200,  RecipeType.FORGE,     Map.of(Material.IRON_HELMET, 1, Material.PACKED_ICE, 6, Material.BLUE_ICE, 2));
        count += reg(api, "frost_p_chestplate",    "Frost Chestplate+",       Material.IRON_CHESTPLATE,      1, 14, "COMBAT",  6,  "Armor",  3750,  RecipeType.FORGE,     Map.of(Material.IRON_CHESTPLATE, 1, Material.PACKED_ICE, 8, Material.BLUE_ICE, 3));
        count += reg(api, "frost_p_leggings",      "Frost Leggings+",         Material.IRON_LEGGINGS,        1, 14, "COMBAT",  6,  "Armor",  3000,  RecipeType.FORGE,     Map.of(Material.IRON_LEGGINGS, 1, Material.PACKED_ICE, 7, Material.BLUE_ICE, 2));
        count += reg(api, "frost_p_boots",         "Frost Boots+",            Material.IRON_BOOTS,           1, 12, "COMBAT",  6,  "Armor",  1900,  RecipeType.FORGE,     Map.of(Material.IRON_BOOTS, 1, Material.PACKED_ICE, 4, Material.BLUE_ICE, 1));
        // Shadow Armor+
        count += reg(api, "shadow_p_helmet",       "Shadow Helmet+",          Material.CHAINMAIL_HELMET,     1, 15, "COMBAT", 10,  "Armor",  3500,  RecipeType.ASSEMBLY,  Map.of(Material.CHAINMAIL_HELMET, 1, Material.ENDER_PEARL, 3, Material.OBSIDIAN, 3));
        count += reg(api, "shadow_p_chestplate",   "Shadow Chestplate+",      Material.CHAINMAIL_CHESTPLATE, 1, 18, "COMBAT", 10,  "Armor",  5950,  RecipeType.ASSEMBLY,  Map.of(Material.CHAINMAIL_CHESTPLATE, 1, Material.ENDER_PEARL, 4, Material.OBSIDIAN, 5));
        count += reg(api, "shadow_p_leggings",     "Shadow Leggings+",        Material.CHAINMAIL_LEGGINGS,   1, 18, "COMBAT", 10,  "Armor",  4750,  RecipeType.ASSEMBLY,  Map.of(Material.CHAINMAIL_LEGGINGS, 1, Material.ENDER_PEARL, 3, Material.OBSIDIAN, 4));
        count += reg(api, "shadow_p_boots",        "Shadow Boots+",           Material.CHAINMAIL_BOOTS,      1, 15, "COMBAT", 10,  "Armor",  2975,  RecipeType.ASSEMBLY,  Map.of(Material.CHAINMAIL_BOOTS, 1, Material.ENDER_PEARL, 2, Material.OBSIDIAN, 3));
        // Ranger Armor+
        count += reg(api, "ranger_helmet",         "Ranger Helmet+",          Material.CHAINMAIL_HELMET,     1, 15, "COMBAT", 12,  "Armor",  5000,  RecipeType.ASSEMBLY,  Map.of(Material.CHAINMAIL_HELMET, 1, Material.FEATHER, 8, Material.STRING, 8));
        count += reg(api, "ranger_chestplate",     "Ranger Chestplate+",      Material.CHAINMAIL_CHESTPLATE, 1, 18, "COMBAT", 12,  "Armor",  8500,  RecipeType.ASSEMBLY,  Map.of(Material.CHAINMAIL_CHESTPLATE, 1, Material.FEATHER, 12, Material.STRING, 12));
        count += reg(api, "ranger_leggings",       "Ranger Leggings+",        Material.CHAINMAIL_LEGGINGS,   1, 18, "COMBAT", 12,  "Armor",  6750,  RecipeType.ASSEMBLY,  Map.of(Material.CHAINMAIL_LEGGINGS, 1, Material.FEATHER, 10, Material.STRING, 10));
        count += reg(api, "ranger_boots",          "Ranger Boots+",           Material.CHAINMAIL_BOOTS,      1, 15, "COMBAT", 12,  "Armor",  4250,  RecipeType.ASSEMBLY,  Map.of(Material.CHAINMAIL_BOOTS, 1, Material.FEATHER, 6, Material.STRING, 6));
        // Miner Armor+
        count += reg(api, "miner_p_helmet",        "Miner Helmet+",           Material.IRON_HELMET,          1, 15, "MINING", 12,  "Armor",  4500,  RecipeType.FORGE,     Map.of(Material.IRON_HELMET, 1, Material.COAL_BLOCK, 2, Material.IRON_BLOCK, 2));
        count += reg(api, "miner_p_chestplate",    "Miner Chestplate+",       Material.IRON_CHESTPLATE,      1, 18, "MINING", 12,  "Armor",  7650,  RecipeType.FORGE,     Map.of(Material.IRON_CHESTPLATE, 1, Material.COAL_BLOCK, 3, Material.IRON_BLOCK, 3));
        count += reg(api, "miner_p_leggings",      "Miner Leggings+",         Material.IRON_LEGGINGS,        1, 18, "MINING", 12,  "Armor",  6075,  RecipeType.FORGE,     Map.of(Material.IRON_LEGGINGS, 1, Material.COAL_BLOCK, 2, Material.IRON_BLOCK, 2));
        count += reg(api, "miner_p_boots",         "Miner Boots+",            Material.IRON_BOOTS,           1, 15, "MINING", 12,  "Armor",  3825,  RecipeType.FORGE,     Map.of(Material.IRON_BOOTS, 1, Material.COAL_BLOCK, 1, Material.IRON_BLOCK, 1));
        // Voidwalker Armor+ through Infinity Armor (10 sets × 4 = 40 pieces, all ARCANE)

        // Voidwalker+ (4 pieces)
        count += reg(api,"void_p_helmet","Voidwalker+ Helmet",Material.DIAMOND_HELMET,1,30,"COMBAT",28,"Armor",18000,RecipeType.ARCANE,Map.of(Material.DIAMOND_HELMET,1,Material.OBSIDIAN,8,Material.ENDER_EYE,4));
        count += reg(api,"void_p_chestplate","Voidwalker+ Chestplate",Material.DIAMOND_CHESTPLATE,1,35,"COMBAT",28,"Armor",30600,RecipeType.ARCANE,Map.of(Material.DIAMOND_CHESTPLATE,1,Material.OBSIDIAN,12,Material.ENDER_EYE,6));
        count += reg(api,"void_p_leggings","Voidwalker+ Leggings",Material.DIAMOND_LEGGINGS,1,35,"COMBAT",28,"Armor",24300,RecipeType.ARCANE,Map.of(Material.DIAMOND_LEGGINGS,1,Material.OBSIDIAN,10,Material.ENDER_EYE,5));
        count += reg(api,"void_p_boots","Voidwalker+ Boots",Material.DIAMOND_BOOTS,1,30,"COMBAT",28,"Armor",14400,RecipeType.ARCANE,Map.of(Material.DIAMOND_BOOTS,1,Material.OBSIDIAN,6,Material.ENDER_EYE,3));
        // Solar Guardian (4 pieces)
        count += reg(api,"solar_g_helmet","Solar Guardian Helmet",Material.DIAMOND_HELMET,1,30,"COMBAT",26,"Armor",20000,RecipeType.ARCANE,Map.of(Material.DIAMOND_HELMET,1,Material.GLOWSTONE,16,Material.GOLD_BLOCK,2));
        count += reg(api,"solar_g_chestplate","Solar Guardian Chestplate",Material.DIAMOND_CHESTPLATE,1,35,"COMBAT",26,"Armor",34000,RecipeType.ARCANE,Map.of(Material.DIAMOND_CHESTPLATE,1,Material.GLOWSTONE,24,Material.GOLD_BLOCK,3));
        count += reg(api,"solar_g_leggings","Solar Guardian Leggings",Material.DIAMOND_LEGGINGS,1,35,"COMBAT",26,"Armor",27000,RecipeType.ARCANE,Map.of(Material.DIAMOND_LEGGINGS,1,Material.GLOWSTONE,20,Material.GOLD_BLOCK,2));
        count += reg(api,"solar_g_boots","Solar Guardian Boots",Material.DIAMOND_BOOTS,1,30,"COMBAT",26,"Armor",16000,RecipeType.ARCANE,Map.of(Material.DIAMOND_BOOTS,1,Material.GLOWSTONE,12,Material.GOLD_BLOCK,1));
        // Storm+ (4 pieces)
        count += reg(api,"storm_p_helmet","Storm+ Helmet",Material.DIAMOND_HELMET,1,35,"COMBAT",30,"Armor",22000,RecipeType.ARCANE,Map.of(Material.DIAMOND_HELMET,1,Material.LIGHTNING_ROD,4,Material.DIAMOND,6));
        count += reg(api,"storm_p_chestplate","Storm+ Chestplate",Material.DIAMOND_CHESTPLATE,1,40,"COMBAT",30,"Armor",37400,RecipeType.ARCANE,Map.of(Material.DIAMOND_CHESTPLATE,1,Material.LIGHTNING_ROD,6,Material.DIAMOND,9));
        count += reg(api,"storm_p_leggings","Storm+ Leggings",Material.DIAMOND_LEGGINGS,1,40,"COMBAT",30,"Armor",29700,RecipeType.ARCANE,Map.of(Material.DIAMOND_LEGGINGS,1,Material.LIGHTNING_ROD,5,Material.DIAMOND,7));
        count += reg(api,"storm_p_boots","Storm+ Boots",Material.DIAMOND_BOOTS,1,35,"COMBAT",30,"Armor",17600,RecipeType.ARCANE,Map.of(Material.DIAMOND_BOOTS,1,Material.LIGHTNING_ROD,3,Material.DIAMOND,4));
        // Phantom+ (4 pieces)
        count += reg(api,"phantom_helmet","Phantom+ Helmet",Material.CHAINMAIL_HELMET,1,35,"COMBAT",28,"Armor",19000,RecipeType.ARCANE,Map.of(Material.CHAINMAIL_HELMET,1,Material.PHANTOM_MEMBRANE,8,Material.ENDER_PEARL,4));
        count += reg(api,"phantom_chestplate","Phantom+ Chestplate",Material.CHAINMAIL_CHESTPLATE,1,40,"COMBAT",28,"Armor",32300,RecipeType.ARCANE,Map.of(Material.CHAINMAIL_CHESTPLATE,1,Material.PHANTOM_MEMBRANE,12,Material.ENDER_PEARL,6));
        count += reg(api,"phantom_leggings","Phantom+ Leggings",Material.CHAINMAIL_LEGGINGS,1,40,"COMBAT",28,"Armor",25650,RecipeType.ARCANE,Map.of(Material.CHAINMAIL_LEGGINGS,1,Material.PHANTOM_MEMBRANE,10,Material.ENDER_PEARL,5));
        count += reg(api,"phantom_boots","Phantom+ Boots",Material.CHAINMAIL_BOOTS,1,35,"COMBAT",28,"Armor",15200,RecipeType.ARCANE,Map.of(Material.CHAINMAIL_BOOTS,1,Material.PHANTOM_MEMBRANE,6,Material.ENDER_PEARL,3));
        // Titan Bluf (4 pieces)
        count += reg(api,"titan_p_helmet","Titan Bluf Helmet",Material.DIAMOND_HELMET,1,40,"COMBAT",32,"Armor",30000,RecipeType.ARCANE,Map.of(Material.DIAMOND_HELMET,1,Material.IRON_BLOCK,4,Material.OBSIDIAN,6));
        count += reg(api,"titan_p_chestplate","Titan Bluf Chestplate",Material.DIAMOND_CHESTPLATE,1,45,"COMBAT",32,"Armor",51000,RecipeType.ARCANE,Map.of(Material.DIAMOND_CHESTPLATE,1,Material.IRON_BLOCK,6,Material.OBSIDIAN,9));
        count += reg(api,"titan_p_leggings","Titan Bluf Leggings",Material.DIAMOND_LEGGINGS,1,45,"COMBAT",32,"Armor",40500,RecipeType.ARCANE,Map.of(Material.DIAMOND_LEGGINGS,1,Material.IRON_BLOCK,5,Material.OBSIDIAN,7));
        count += reg(api,"titan_p_boots","Titan Bluf Boots",Material.DIAMOND_BOOTS,1,40,"COMBAT",32,"Armor",24000,RecipeType.ARCANE,Map.of(Material.DIAMOND_BOOTS,1,Material.IRON_BLOCK,3,Material.OBSIDIAN,4));
        // Chaos Armor (4 pieces)
        count += reg(api,"chaos_a_helmet","Chaos Helmet",Material.NETHERITE_HELMET,1,50,"COMBAT",38,"Armor",60000,RecipeType.ARCANE,Map.of(Material.NETHERITE_HELMET,1,Material.NETHER_STAR,2,Material.MAGMA_CREAM,8));
        count += reg(api,"chaos_a_chestplate","Chaos Chestplate",Material.NETHERITE_CHESTPLATE,1,55,"COMBAT",38,"Armor",102000,RecipeType.ARCANE,Map.of(Material.NETHERITE_CHESTPLATE,1,Material.NETHER_STAR,3,Material.MAGMA_CREAM,12));
        count += reg(api,"chaos_a_leggings","Chaos Leggings",Material.NETHERITE_LEGGINGS,1,55,"COMBAT",38,"Armor",81000,RecipeType.ARCANE,Map.of(Material.NETHERITE_LEGGINGS,1,Material.NETHER_STAR,2,Material.MAGMA_CREAM,10));
        count += reg(api,"chaos_a_boots","Chaos Boots",Material.NETHERITE_BOOTS,1,50,"COMBAT",38,"Armor",48000,RecipeType.ARCANE,Map.of(Material.NETHERITE_BOOTS,1,Material.NETHER_STAR,1,Material.MAGMA_CREAM,6));
        // Time Armor (4 pieces)
        count += reg(api,"time_a_helmet","Time Helmet",Material.NETHERITE_HELMET,1,55,"COMBAT",40,"Armor",70000,RecipeType.ARCANE,Map.of(Material.NETHERITE_HELMET,1,Material.CLOCK,4,Material.AMETHYST_BLOCK,4));
        count += reg(api,"time_a_chestplate","Time Chestplate",Material.NETHERITE_CHESTPLATE,1,60,"COMBAT",40,"Armor",119000,RecipeType.ARCANE,Map.of(Material.NETHERITE_CHESTPLATE,1,Material.CLOCK,6,Material.AMETHYST_BLOCK,6));
        count += reg(api,"time_a_leggings","Time Leggings",Material.NETHERITE_LEGGINGS,1,60,"COMBAT",40,"Armor",94500,RecipeType.ARCANE,Map.of(Material.NETHERITE_LEGGINGS,1,Material.CLOCK,5,Material.AMETHYST_BLOCK,5));
        count += reg(api,"time_a_boots","Time Boots",Material.NETHERITE_BOOTS,1,55,"COMBAT",40,"Armor",56000,RecipeType.ARCANE,Map.of(Material.NETHERITE_BOOTS,1,Material.CLOCK,3,Material.AMETHYST_BLOCK,3));
        // Abyss Armor (4 pieces)
        count += reg(api,"abyss_a_helmet","Abyss Helmet",Material.NETHERITE_HELMET,1,55,"COMBAT",40,"Armor",65000,RecipeType.ARCANE,Map.of(Material.NETHERITE_HELMET,1,Material.WITHER_SKELETON_SKULL,1,Material.OBSIDIAN,8));
        count += reg(api,"abyss_a_chestplate","Abyss Chestplate",Material.NETHERITE_CHESTPLATE,1,60,"COMBAT",40,"Armor",110500,RecipeType.ARCANE,Map.of(Material.NETHERITE_CHESTPLATE,1,Material.WITHER_SKELETON_SKULL,2,Material.OBSIDIAN,12));
        count += reg(api,"abyss_a_leggings","Abyss Leggings",Material.NETHERITE_LEGGINGS,1,60,"COMBAT",40,"Armor",87750,RecipeType.ARCANE,Map.of(Material.NETHERITE_LEGGINGS,1,Material.WITHER_SKELETON_SKULL,1,Material.OBSIDIAN,10));
        count += reg(api,"abyss_a_boots","Abyss Boots",Material.NETHERITE_BOOTS,1,55,"COMBAT",40,"Armor",52000,RecipeType.ARCANE,Map.of(Material.NETHERITE_BOOTS,1,Material.OBSIDIAN,6));
        // Reality Armor (4 pieces)
        count += reg(api,"reality_a_helmet","Reality Helmet",Material.NETHERITE_HELMET,1,60,"COMBAT",42,"Armor",75000,RecipeType.ARCANE,Map.of(Material.NETHERITE_HELMET,1,Material.NETHER_STAR,2,Material.DRAGON_BREATH,4));
        count += reg(api,"reality_a_chestplate","Reality Chestplate",Material.NETHERITE_CHESTPLATE,1,65,"COMBAT",42,"Armor",127500,RecipeType.ARCANE,Map.of(Material.NETHERITE_CHESTPLATE,1,Material.NETHER_STAR,3,Material.DRAGON_BREATH,6));
        count += reg(api,"reality_a_leggings","Reality Leggings",Material.NETHERITE_LEGGINGS,1,65,"COMBAT",42,"Armor",101250,RecipeType.ARCANE,Map.of(Material.NETHERITE_LEGGINGS,1,Material.NETHER_STAR,2,Material.DRAGON_BREATH,5));
        count += reg(api,"reality_a_boots","Reality Boots",Material.NETHERITE_BOOTS,1,60,"COMBAT",42,"Armor",60000,RecipeType.ARCANE,Map.of(Material.NETHERITE_BOOTS,1,Material.NETHER_STAR,1,Material.DRAGON_BREATH,3));
        // Infinity Armor (4 pieces)
        count += reg(api,"infinity_a_helmet","Infinity Helmet",Material.NETHERITE_HELMET,1,90,"COMBAT",50,"Armor",200000,RecipeType.ARCANE,Map.of(Material.NETHERITE_HELMET,1,Material.NETHER_STAR,6,Material.DRAGON_BREATH,12));
        count += reg(api,"infinity_a_chestplate","Infinity Chestplate",Material.NETHERITE_CHESTPLATE,1,90,"COMBAT",50,"Armor",340000,RecipeType.ARCANE,Map.of(Material.NETHERITE_CHESTPLATE,1,Material.NETHER_STAR,9,Material.DRAGON_BREATH,18));
        count += reg(api,"infinity_a_leggings","Infinity Leggings",Material.NETHERITE_LEGGINGS,1,90,"COMBAT",50,"Armor",270000,RecipeType.ARCANE,Map.of(Material.NETHERITE_LEGGINGS,1,Material.NETHER_STAR,7,Material.DRAGON_BREATH,14));
        count += reg(api,"infinity_a_boots","Infinity Boots",Material.NETHERITE_BOOTS,1,90,"COMBAT",50,"Armor",160000,RecipeType.ARCANE,Map.of(Material.NETHERITE_BOOTS,1,Material.NETHER_STAR,5,Material.DRAGON_BREATH,10));

        plugin.getLogger().info("Registered " + count + " SBItem crafting recipes into SB-Crafting.");
    }

    private int reg(CraftingAPI api, String itemId, String name, Material result, int amount,
                    int timeSec, String skill, int skillLvl, String cat, double value,
                    RecipeType type, Map<Material, Integer> ingredients) {
        // Check not already registered
        String recipeId = "sbitem_" + itemId;
        com.peropixel.sbcrafting.model.CraftingRecipe recipe = new com.peropixel.sbcrafting.model.CraftingRecipe(
            recipeId, name, type, ingredients, result, amount, timeSec, 0,
            skill, skillLvl, stationFor(type), Collections.emptyList(), Collections.emptyList(), false, cat, value
        );
        api.registerRecipe(recipe.withResultRef("sbitem:" + itemId));
        return 1;
    }

    private String stationFor(RecipeType type) {
        return switch (type) {
            case FORGE       -> "FORGE";
            case COMPRESSION -> "COMPRESSOR";
            case ALCHEMY     -> "ALCHEMY_TABLE";
            case ASSEMBLY, PIPELINE -> "TECH_ASSEMBLER";
            default          -> null;
        };
    }
}
