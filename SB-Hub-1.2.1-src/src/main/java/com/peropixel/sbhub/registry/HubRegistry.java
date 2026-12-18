package com.peropixel.sbhub.registry;

import com.peropixel.sbhub.SBHub;
import com.peropixel.sbhub.model.bazaar.*;
import com.peropixel.sbhub.model.shop.*;
import com.peropixel.sbhub.model.dialogue.*;
import org.bukkit.Material;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Central registry for all Hub-owned definitions:
 *   - BazaarProducts (code-defined catalogue)
 *   - Shops (static + rotating)
 *   - DialogueTrees (NPC scripts)
 *
 * NPC definitions (placement, location) are managed by NpcManager
 * and stored in the database. Registry holds the logical definitions.
 *
 * Architecture rule: SB-Hub owns ONLY interface/presentation data.
 * Economy, items, quests, skills → delegate to those plugins via API.
 */
public class HubRegistry {

    private final SBHub plugin;

    private final Map<String, BazaarProduct> bazaarProducts = new ConcurrentHashMap<>();
    private final Map<String, Shop>          shops          = new ConcurrentHashMap<>();
    private final Map<String, DialogueTree>  dialogues      = new ConcurrentHashMap<>();

    public HubRegistry(SBHub plugin) { this.plugin = plugin; }

    public void load() {
        bazaarProducts.clear(); shops.clear(); dialogues.clear();
        loadBazaarCatalogue();
        loadShops();
        loadDialogues();
        plugin.getLogger().info("HubRegistry: " + bazaarProducts.size() + " bazaar products, "
            + shops.size() + " shops, " + dialogues.size() + " dialogues.");
    }

    // ── BAZAAR CATALOGUE ─────────────────────────────────────────────
    // Format: id, display, category, material, basePrice, floor, ceiling, maxChangePerUpdate

    private void loadBazaarCatalogue() {
        // ── Farming ──────────────────────────────────────────────────
        baz("wheat",          "Wheat",             BazaarCategory.FARMING,   Material.WHEAT,            2.0,   0.5,   20.0,  0.10);
        baz("carrot",         "Carrot",             BazaarCategory.FARMING,   Material.CARROT,           2.5,   0.5,   25.0,  0.10);
        baz("potato",         "Potato",             BazaarCategory.FARMING,   Material.POTATO,           2.5,   0.5,   25.0,  0.10);
        baz("beetroot",       "Beetroot",           BazaarCategory.FARMING,   Material.BEETROOT,         3.0,   0.5,   30.0,  0.10);
        baz("melon_slice",    "Melon Slice",        BazaarCategory.FARMING,   Material.MELON_SLICE,      1.5,   0.3,   15.0,  0.10);
        baz("pumpkin",        "Pumpkin",            BazaarCategory.FARMING,   Material.PUMPKIN,          5.0,   1.0,   50.0,  0.10);
        baz("sugar_cane",     "Sugar Cane",         BazaarCategory.FARMING,   Material.SUGAR_CANE,       2.0,   0.5,   20.0,  0.10);
        baz("nether_wart",    "Nether Wart",        BazaarCategory.FARMING,   Material.NETHER_WART,      5.0,   1.0,   50.0,  0.12);
        baz("mushroom_red",   "Red Mushroom",       BazaarCategory.FARMING,   Material.RED_MUSHROOM,     4.0,   1.0,   40.0,  0.10);
        baz("cactus",         "Cactus",             BazaarCategory.FARMING,   Material.CACTUS,           2.0,   0.5,   20.0,  0.10);
        baz("cocoa_beans",    "Cocoa Beans",        BazaarCategory.FARMING,   Material.COCOA_BEANS,      3.0,   0.5,   30.0,  0.10);
        baz("seeds",          "Seeds",              BazaarCategory.FARMING,   Material.WHEAT_SEEDS,      1.0,   0.2,   10.0,  0.08);

        // ── Mining ───────────────────────────────────────────────────
        baz("cobblestone",    "Cobblestone",        BazaarCategory.MINING,    Material.COBBLESTONE,      1.0,   0.1,   10.0,  0.05);
        baz("coal",           "Coal",               BazaarCategory.MINING,    Material.COAL,             5.0,   1.0,   50.0,  0.10);
        baz("iron_ingot",     "Iron Ingot",         BazaarCategory.MINING,    Material.IRON_INGOT,       20.0,  5.0,  200.0,  0.12);
        baz("gold_ingot",     "Gold Ingot",         BazaarCategory.MINING,    Material.GOLD_INGOT,       40.0, 10.0,  400.0,  0.12);
        baz("diamond",        "Diamond",            BazaarCategory.MINING,    Material.DIAMOND,          200.0,50.0, 2000.0,  0.15);
        baz("emerald",        "Emerald",            BazaarCategory.MINING,    Material.EMERALD,          150.0,40.0, 1500.0,  0.15);
        baz("redstone",       "Redstone",           BazaarCategory.MINING,    Material.REDSTONE,         8.0,  2.0,   80.0,  0.10);
        baz("lapis_lazuli",   "Lapis Lazuli",       BazaarCategory.MINING,    Material.LAPIS_LAZULI,     10.0, 2.0,  100.0,  0.10);
        baz("quartz",         "Nether Quartz",      BazaarCategory.MINING,    Material.QUARTZ,           8.0,  2.0,   80.0,  0.10);
        baz("obsidian",       "Obsidian",           BazaarCategory.MINING,    Material.OBSIDIAN,         25.0, 5.0,  250.0,  0.10);
        baz("netherite_scrap","Netherite Scrap",    BazaarCategory.MINING,    Material.NETHERITE_SCRAP,  500.0,100.0,5000.0, 0.20);
        baz("copper_ingot",   "Copper Ingot",       BazaarCategory.MINING,    Material.COPPER_INGOT,     12.0, 3.0,  120.0,  0.10);
        baz("amethyst_shard", "Amethyst Shard",     BazaarCategory.MINING,    Material.AMETHYST_SHARD,   30.0, 8.0,  300.0,  0.12);

        // ── Foraging ─────────────────────────────────────────────────
        baz("oak_log",        "Oak Log",            BazaarCategory.FORAGING,  Material.OAK_LOG,          3.0,  0.5,   30.0,  0.08);
        baz("birch_log",      "Birch Log",          BazaarCategory.FORAGING,  Material.BIRCH_LOG,        3.0,  0.5,   30.0,  0.08);
        baz("spruce_log",     "Spruce Log",         BazaarCategory.FORAGING,  Material.SPRUCE_LOG,       3.0,  0.5,   30.0,  0.08);
        baz("jungle_log",     "Jungle Log",         BazaarCategory.FORAGING,  Material.JUNGLE_LOG,       4.0,  1.0,   40.0,  0.08);
        baz("acacia_log",     "Acacia Log",         BazaarCategory.FORAGING,  Material.ACACIA_LOG,       3.5,  0.5,   35.0,  0.08);
        baz("dark_oak_log",   "Dark Oak Log",       BazaarCategory.FORAGING,  Material.DARK_OAK_LOG,     4.0,  1.0,   40.0,  0.08);
        baz("mangrove_log",   "Mangrove Log",       BazaarCategory.FORAGING,  Material.MANGROVE_LOG,     5.0,  1.0,   50.0,  0.10);
        baz("bamboo",         "Bamboo",             BazaarCategory.FORAGING,  Material.BAMBOO,           2.0,  0.3,   20.0,  0.08);

        // ── Fishing ──────────────────────────────────────────────────
        baz("cod",            "Cod",                BazaarCategory.FISHING,   Material.COD,              5.0,  1.0,   50.0,  0.10);
        baz("salmon",         "Salmon",             BazaarCategory.FISHING,   Material.SALMON,           6.0,  1.0,   60.0,  0.10);
        baz("tropical_fish",  "Tropical Fish",      BazaarCategory.FISHING,   Material.TROPICAL_FISH,    10.0, 2.0,  100.0,  0.12);
        baz("pufferfish",     "Pufferfish",         BazaarCategory.FISHING,   Material.PUFFERFISH,       15.0, 3.0,  150.0,  0.12);
        baz("prismarine_crystals","Prismarine",     BazaarCategory.FISHING,   Material.PRISMARINE_CRYSTALS,20.0,5.0, 200.0, 0.12);
        baz("nautilus_shell", "Nautilus Shell",     BazaarCategory.FISHING,   Material.NAUTILUS_SHELL,   50.0,10.0,  500.0,  0.15);
        baz("ink_sac",        "Ink Sac",            BazaarCategory.FISHING,   Material.INK_SAC,          5.0,  1.0,   50.0,  0.10);
        baz("lily_pad",       "Lily Pad",           BazaarCategory.FISHING,   Material.LILY_PAD,         3.0,  0.5,   30.0,  0.08);

        // ── Combat ───────────────────────────────────────────────────
        baz("gunpowder",      "Gunpowder",          BazaarCategory.COMBAT,    Material.GUNPOWDER,        12.0, 3.0,  120.0,  0.12);
        baz("blaze_rod",      "Blaze Rod",          BazaarCategory.COMBAT,    Material.BLAZE_ROD,        25.0, 5.0,  250.0,  0.12);
        baz("ender_pearl",    "Ender Pearl",        BazaarCategory.COMBAT,    Material.ENDER_PEARL,      30.0, 8.0,  300.0,  0.15);
        baz("ghast_tear",     "Ghast Tear",         BazaarCategory.COMBAT,    Material.GHAST_TEAR,       80.0,20.0,  800.0,  0.15);
        baz("nether_star",    "Nether Star",        BazaarCategory.COMBAT,    Material.NETHER_STAR,    2000.0,500.0,20000.0, 0.25);
        baz("wither_skull",   "Wither Skull",       BazaarCategory.COMBAT,    Material.WITHER_SKELETON_SKULL,500.0,100.0,5000.0,0.20);

        // ── Mob Drops ────────────────────────────────────────────────
        baz("bone",           "Bone",               BazaarCategory.MOB_DROPS, Material.BONE,             4.0,  1.0,   40.0,  0.08);
        baz("string",         "String",             BazaarCategory.MOB_DROPS, Material.STRING,           5.0,  1.0,   50.0,  0.10);
        baz("spider_eye",     "Spider Eye",         BazaarCategory.MOB_DROPS, Material.SPIDER_EYE,       8.0,  2.0,   80.0,  0.10);
        baz("rotten_flesh",   "Rotten Flesh",       BazaarCategory.MOB_DROPS, Material.ROTTEN_FLESH,     2.0,  0.3,   20.0,  0.08);
        baz("feather",        "Feather",            BazaarCategory.MOB_DROPS, Material.FEATHER,          5.0,  1.0,   50.0,  0.10);
        baz("leather",        "Leather",            BazaarCategory.MOB_DROPS, Material.LEATHER,          8.0,  2.0,   80.0,  0.10);
        baz("rabbit_hide",    "Rabbit Hide",        BazaarCategory.MOB_DROPS, Material.RABBIT_HIDE,      6.0,  1.0,   60.0,  0.10);
        baz("phantom_membrane","Phantom Membrane",  BazaarCategory.MOB_DROPS, Material.PHANTOM_MEMBRANE, 40.0,10.0,  400.0,  0.15);
        baz("slime_ball",     "Slime Ball",         BazaarCategory.MOB_DROPS, Material.SLIME_BALL,       10.0, 2.0,  100.0,  0.10);
        baz("magma_cream",    "Magma Cream",        BazaarCategory.MOB_DROPS, Material.MAGMA_CREAM,      15.0, 3.0,  150.0,  0.12);

        // ── Special / Enchanted Materials ────────────────────────────
        baz("void_crystal",   "Void Crystal",       BazaarCategory.SPECIAL,   Material.AMETHYST_SHARD,  3000.0,500.0,30000.0,0.20);
        baz("solar_fragment", "Solar Fragment",     BazaarCategory.SPECIAL,   Material.GLOWSTONE_DUST,  3500.0,500.0,35000.0,0.20);
        baz("lunar_fragment", "Lunar Fragment",     BazaarCategory.SPECIAL,   Material.PHANTOM_MEMBRANE,3500.0,500.0,35000.0,0.20);
        baz("dimensional_alloy","Dimensional Alloy",BazaarCategory.SPECIAL,   Material.NETHERITE_SCRAP, 5000.0,1000.0,50000.0,0.25);
        baz("infinity_dust",  "Infinity Dust",      BazaarCategory.SPECIAL,   Material.NETHER_STAR,   100000.0,10000.0,1000000.0,0.30);
        baz("ancient_essence","Ancient Essence",    BazaarCategory.SPECIAL,   Material.GHAST_TEAR,     25000.0,5000.0,250000.0,0.25);
        baz("reality_shard",  "Reality Shard",      BazaarCategory.SPECIAL,   Material.PRISMARINE_CRYSTALS,15000.0,3000.0,150000.0,0.25);
        baz("chaos_core",     "Chaos Core",         BazaarCategory.SPECIAL,   Material.MAGMA_CREAM,    20000.0,4000.0,200000.0,0.25);
        // Inferno / SB-Items craftables
        baz("hyper_blaze_rod", "Hyper Blaze Rod",    BazaarCategory.MATERIALS,    Material.BLAZE_ROD,       40.0,  10.0,  400.0, 0.15);
        baz("enchanted_wood",  "Enchanted Wood",     BazaarCategory.ENCHANTMENTS,  Material.OAK_LOG,          4.0,   1.0,   40.0, 0.12);
        baz("iron_drill",      "Iron Drill",         BazaarCategory.MATERIALS,    Material.IRON_PICKAXE,  2500.0, 500.0,25000.0,0.20);
        baz("flame_helmet",    "Flame Helmet",       BazaarCategory.MATERIALS,    Material.NETHERITE_HELMET,8000.0,2000.0,80000.0,0.20);
        baz("flame_chest",     "Flame Chestplate",   BazaarCategory.MATERIALS,    Material.NETHERITE_CHESTPLATE,12000.0,3000.0,120000.0,0.20);
        baz("enchanted_cobble","Enchanted Cobble",   BazaarCategory.ENCHANTMENTS,    Material.COBBLESTONE,     20.0,   5.0,  200.0, 0.10);
        baz("enchanted_iron",  "Enchanted Iron",     BazaarCategory.ENCHANTMENTS,    Material.IRON_INGOT,      80.0,  20.0,  800.0, 0.12);
        baz("enchanted_diamond","Enchanted Diamond", BazaarCategory.ENCHANTMENTS,    Material.DIAMOND,        400.0, 100.0, 4000.0, 0.15);

        // ── Minion Upgrades ──────────────────────────────────────────
        baz("minion_fuel_small",  "Small Minion Fuel",   BazaarCategory.MINION_UPGRADES, Material.COAL,             50.0,  10.0,  500.0, 0.15);
        baz("minion_fuel_large",  "Large Minion Fuel",   BazaarCategory.MINION_UPGRADES, Material.COAL_BLOCK,      250.0,  50.0, 2500.0, 0.15);
        baz("minion_expander",    "Minion Expander",     BazaarCategory.MINION_UPGRADES, Material.HOPPER,          800.0, 200.0, 8000.0, 0.18);
        baz("super_compactor",    "Super Compactor",     BazaarCategory.MINION_UPGRADES, Material.DIAMOND_BLOCK,  2500.0, 500.0,25000.0, 0.20);
        baz("minion_auto_smelter","Auto Smelter",        BazaarCategory.MINION_UPGRADES, Material.FURNACE,         1200.0, 300.0,12000.0, 0.18);
        baz("minion_storage_upgrade","Storage Upgrade",  BazaarCategory.MINION_UPGRADES, Material.CHEST,           600.0, 150.0, 6000.0, 0.15);

        // ── Rare Utility Items (Uncommon–Epic from SB-Items style) ──
        baz("lucky_charm",        "Lucky Charm",         BazaarCategory.MATERIALS, Material.RABBIT_FOOT,         1500.0, 300.0,15000.0, 0.18);
        baz("miners_talisman",    "Miner's Talisman",    BazaarCategory.MATERIALS, Material.IRON_PICKAXE,        2000.0, 400.0,20000.0, 0.18);
        baz("farmers_blessing",   "Farmer's Blessing",   BazaarCategory.MATERIALS, Material.GOLDEN_HOE,          1800.0, 350.0,18000.0, 0.18);
        baz("void_pearl",         "Void Pearl",          BazaarCategory.MATERIALS, Material.ENDER_PEARL,         3500.0, 700.0,35000.0, 0.20);
        baz("ancient_relic",      "Ancient Relic",       BazaarCategory.MATERIALS, Material.HEART_OF_THE_SEA,    8000.0,2000.0,80000.0, 0.22);

        // ── Enchantment Books (apply with Anvil) ─────────────────────
        baz("enchant_sharpness",  "Sharpness Book",      BazaarCategory.ENCHANTMENTS, Material.ENCHANTED_BOOK,  500.0, 100.0, 5000.0, 0.15);
        baz("enchant_fortify",    "Fortify Book",        BazaarCategory.ENCHANTMENTS, Material.ENCHANTED_BOOK,  600.0, 120.0, 6000.0, 0.15);
        baz("enchant_vitality",   "Vitality Book",       BazaarCategory.ENCHANTMENTS, Material.ENCHANTED_BOOK,  700.0, 150.0, 7000.0, 0.15);
        baz("enchant_critical_eye","Critical Eye Book",  BazaarCategory.ENCHANTMENTS, Material.ENCHANTED_BOOK,  800.0, 200.0, 8000.0, 0.16);
        baz("enchant_harvest",    "Harvest Book",        BazaarCategory.ENCHANTMENTS, Material.ENCHANTED_BOOK,  550.0, 110.0, 5500.0, 0.15);
        baz("enchant_excavation", "Excavation Book",     BazaarCategory.ENCHANTMENTS, Material.ENCHANTED_BOOK,  650.0, 130.0, 6500.0, 0.15);
        baz("enchant_fortune_favor","Fortune Favor Book",BazaarCategory.ENCHANTMENTS, Material.ENCHANTED_BOOK,  900.0, 200.0, 9000.0, 0.16);
    }

    // ── SHOPS ─────────────────────────────────────────────────────────
    private void loadShops() {

        // General Server Shop
        Shop general = new Shop("general", "§6✦ Server Shop", Shop.ShopType.STATIC)
            .desc("Buy and sell items at fixed prices.").icon(Material.EMERALD);

        ShopSection tools = new ShopSection("tools", "Tools", Material.IRON_PICKAXE)
            .add(ShopItem.buy("wooden_pick", "Wooden Pickaxe", Material.WOODEN_PICKAXE, 10))
            .add(ShopItem.buy("stone_pick",  "Stone Pickaxe",  Material.STONE_PICKAXE,  25))
            .add(ShopItem.buy("iron_pick",   "Iron Pickaxe",   Material.IRON_PICKAXE,   100))
            .add(ShopItem.buy("golden_pick", "Golden Pickaxe", Material.GOLDEN_PICKAXE, 80))
            .add(ShopItem.buy("diamond_pick","Diamond Pickaxe",Material.DIAMOND_PICKAXE,500))
            .add(ShopItem.buy("iron_axe",    "Iron Axe",       Material.IRON_AXE,       80))
            .add(ShopItem.buy("diamond_axe", "Diamond Axe",    Material.DIAMOND_AXE,    450))
            .add(ShopItem.buy("iron_shovel", "Iron Shovel",    Material.IRON_SHOVEL,    60))
            .add(ShopItem.buy("iron_hoe",    "Iron Hoe",       Material.IRON_HOE,       60))
            .add(ShopItem.buy("fishing_rod", "Fishing Rod",    Material.FISHING_ROD,    50));

        ShopSection building = new ShopSection("building", "Building Blocks", Material.BRICKS)
            .add(ShopItem.both("cobblestone",  "Cobblestone",  Material.COBBLESTONE,  2,  1))
            .add(ShopItem.both("stone",        "Stone",        Material.STONE,        3,  1))
            .add(ShopItem.both("dirt",         "Dirt",         Material.DIRT,         1, 0.5))
            .add(ShopItem.both("sand",         "Sand",         Material.SAND,         2,  1))
            .add(ShopItem.both("gravel",       "Gravel",       Material.GRAVEL,       2,  1))
            .add(ShopItem.both("oak_planks",   "Oak Planks",   Material.OAK_PLANKS,   3,  1))
            .add(ShopItem.both("glass",        "Glass",        Material.GLASS,        5,  2))
            .add(ShopItem.buy("obsidian",      "Obsidian",     Material.OBSIDIAN,     30))
            .add(ShopItem.buy("end_stone",     "End Stone",    Material.END_STONE,    20))
            .add(ShopItem.buy("netherrack",    "Netherrack",   Material.NETHERRACK,   5));

        ShopSection food = new ShopSection("food", "Food", Material.BREAD)
            .add(ShopItem.both("bread",        "Bread",        Material.BREAD,        5,  3))
            .add(ShopItem.both("cooked_beef",  "Steak",        Material.COOKED_BEEF, 15,  8))
            .add(ShopItem.buy("golden_carrot", "Golden Carrot",Material.GOLDEN_CARROT,30))
            .add(ShopItem.buy("golden_apple",  "Golden Apple", Material.GOLDEN_APPLE,100))
            .add(ShopItem.buy("chorus_fruit",  "Chorus Fruit", Material.CHORUS_FRUIT, 20));

        ShopSection misc = new ShopSection("misc", "Miscellaneous", Material.CHEST)
            .add(ShopItem.buy("chest",         "Chest",        Material.CHEST,        20))
            .add(ShopItem.buy("furnace",       "Furnace",      Material.FURNACE,      30))
            .add(ShopItem.buy("crafting_table","Crafting Table",Material.CRAFTING_TABLE,10))
            .add(ShopItem.buy("hopper",        "Hopper",       Material.HOPPER,       50))
            .add(ShopItem.buy("dispenser",     "Dispenser",    Material.DISPENSER,    40))
            .add(ShopItem.buy("dropper",       "Dropper",      Material.DROPPER,      30))
            .add(ShopItem.buy("piston",        "Piston",       Material.PISTON,       25))
            .add(ShopItem.buy("torch",         "Torch x16",    Material.TORCH,         5).stack(16))
            .add(ShopItem.buy("string",        "String",       Material.STRING,        5))
            .add(ShopItem.buy("flint_and_steel","Flint & Steel",Material.FLINT_AND_STEEL,15))
            .add(ShopItem.buy("bucket",        "Bucket",       Material.BUCKET,       20))
            .add(ShopItem.buy("water_bucket",  "Water Bucket", Material.WATER_BUCKET, 25))
            .add(ShopItem.buy("lava_bucket",   "Lava Bucket",  Material.LAVA_BUCKET,  50))
            .add(ShopItem.buy("name_tag",      "Name Tag",     Material.NAME_TAG,    150))
            .add(ShopItem.buy("saddle",        "Saddle",       Material.SADDLE,      200))
            .add(ShopItem.buy("ender_chest",   "Ender Chest",  Material.ENDER_CHEST, 100))
            .add(ShopItem.buy("bookshelf",     "Bookshelf",    Material.BOOKSHELF,    40))
            .add(ShopItem.buy("enchanting_table","Enchanting Table",Material.ENCHANTING_TABLE,200))
            .add(ShopItem.buy("anvil",         "Anvil",        Material.ANVIL,       150));

        ShopSection dyes = new ShopSection("dyes", "Dyes & Wool", Material.RED_DYE)
            .add(ShopItem.buy("white_dye",  "White Dye",   Material.WHITE_DYE,   3))
            .add(ShopItem.buy("red_dye",    "Red Dye",     Material.RED_DYE,     3))
            .add(ShopItem.buy("blue_dye",   "Blue Dye",    Material.BLUE_DYE,    3))
            .add(ShopItem.buy("yellow_dye", "Yellow Dye",  Material.YELLOW_DYE,  3))
            .add(ShopItem.buy("green_dye",  "Green Dye",   Material.GREEN_DYE,   3))
            .add(ShopItem.buy("black_dye",  "Black Dye",   Material.BLACK_DYE,   3))
            .add(ShopItem.buy("white_wool", "White Wool",  Material.WHITE_WOOL,  5))
            .add(ShopItem.buy("red_wool",   "Red Wool",    Material.RED_WOOL,    5))
            .add(ShopItem.buy("blue_wool",  "Blue Wool",   Material.BLUE_WOOL,   5));

        general.section(tools).section(building).section(food).section(misc).section(dyes);
        shops.put("general", general);

        // Rotating Special Shop
        Shop rotating = new Shop("rotating", "§d✦ Rotating Merchant", Shop.ShopType.ROTATING)
            .desc("Stock changes every 24 hours — check back daily!").icon(Material.NETHER_STAR)
            .rotation(86_400_000L); // 24h

        ShopSection rotatingItems = new ShopSection("daily", "Daily Specials", Material.NETHER_STAR)
            .add(ShopItem.custom("jungle_axe_r",  "Jungle Axe",   Material.DIAMOND_AXE,  "jungle_axe",   2500).lore("§7Limited availability!"))
            .add(ShopItem.custom("energy_orb_r",  "Energy Orb",   Material.GLOWSTONE_DUST,"energy_orb",  4000).lore("§7Recharges your minions!"))
            .add(ShopItem.custom("void_crystal_r","Void Crystal",  Material.AMETHYST_SHARD,"void_crystal", 3000).lore("§7Rare enchanting material"))
            .add(ShopItem.custom("time_relic_r",  "Time Relic",   Material.CLOCK,         "time_relic",  10000).lore("§7Speeds up crafting!"))
            .add(ShopItem.buy("nether_star_r",    "Nether Star",  Material.NETHER_STAR,   2000).stock(3, 86_400_000L))
            .add(ShopItem.buy("golden_apple_r",   "Enchanted Golden Apple", Material.ENCHANTED_GOLDEN_APPLE, 500).stock(10, 86_400_000L));

        rotating.section(rotatingItems);
        shops.put("rotating", rotating);
    }

    // ── DIALOGUES ─────────────────────────────────────────────────────
    private void loadDialogues() {

        // Tutorial Guide dialogue
        DialogueTree tutorial = new DialogueTree("tutorial_guide","npc_tutorial","line_welcome",true)
            .add(new DialogueLine("line_welcome","§6Guide","§fWelcome to §bPeropixel SkyBlock§f! I'm here to help you get started.")
                .choice(new DialogueChoice("Tell me about skills","line_skills",null,null))
                .choice(new DialogueChoice("Tell me about minions","line_minions",null,null))
                .choice(new DialogueChoice("Start the tutorial quest","line_start_quest",null,"first_steps"))
                .next("line_welcome"))
            .add(new DialogueLine("line_skills","§6Guide","§fSkills are leveled up through actions — mining, farming, combat and more! Higher levels unlock powerful bonuses.")
                .choice(new DialogueChoice("Back","line_welcome",null,null)).next(null))
            .add(new DialogueLine("line_minions","§6Guide","§fMinions are automated workers that collect resources for you while you're offline! Place them on your island to start.")
                .choice(new DialogueChoice("Back","line_welcome",null,null)).next(null))
            .add(new DialogueLine("line_start_quest","§6Guide","§fExcellent! Let's begin your adventure. The world is yours to explore. Good luck!")
                .next(null));

        // Quest Giver NPC
        DialogueTree questGiver = new DialogueTree("quest_giver_main","npc_questgiver","qg_greet",true)
            .add(new DialogueLine("qg_greet","§aQuest Giver","§fI have tasks for those brave enough to take them. Are you interested?")
                .choice(new DialogueChoice("Show me your quests","qg_open_quests",null,null))
                .choice(new DialogueChoice("Not right now","qg_bye",null,null)))
            .add(new DialogueLine("qg_open_quests","§aQuest Giver","§fOf course! Check the quest board for available tasks.")
                .next(null))
            .add(new DialogueLine("qg_bye","§aQuest Giver","§fCome back when you're ready for a challenge!").next(null));

        // Bazaar NPC
        DialogueTree bazaarNpc = new DialogueTree("bazaar_npc_main","npc_bazaar","baz_greet",true)
            .add(new DialogueLine("baz_greet","§6Bazaar Merchant","§fWelcome to the Bazaar! Buy and sell items at player-driven prices.")
                .choice(new DialogueChoice("Open the Bazaar","baz_open",null,null))
                .choice(new DialogueChoice("What is the Bazaar?","baz_explain",null,null)))
            .add(new DialogueLine("baz_open","§6Bazaar Merchant","§fHere you go! Prices fluctuate based on supply and demand.").next(null))
            .add(new DialogueLine("baz_explain","§6Bazaar Merchant","§fThe Bazaar lets players buy and sell resources. Prices change automatically based on how much is being traded!")
                .choice(new DialogueChoice("Got it, open it!","baz_open",null,null))
                .choice(new DialogueChoice("Thanks, not now","baz_bye",null,null)))
            .add(new DialogueLine("baz_bye","§6Bazaar Merchant","§fCome back any time!").next(null));

        dialogues.put("tutorial_guide", tutorial);
        dialogues.put("quest_giver_main", questGiver);
        dialogues.put("bazaar_npc_main", bazaarNpc);
    }

    // ── Accessors ─────────────────────────────────────────────────────
    public Optional<BazaarProduct> getBazaarProduct(String id){ return Optional.ofNullable(bazaarProducts.get(id)); }
    public Collection<BazaarProduct> getAllBazaarProducts()    { return bazaarProducts.values(); }
    public List<BazaarProduct> getBazaarByCategory(BazaarCategory cat){ return bazaarProducts.values().stream().filter(p->p.getCategory()==cat).sorted(Comparator.comparing(BazaarProduct::getDisplayName)).toList(); }
    public Optional<Shop> getShop(String id)                   { return Optional.ofNullable(shops.get(id)); }
    public Collection<Shop> getAllShops()                       { return shops.values(); }
    public Optional<DialogueTree> getDialogue(String id)       { return Optional.ofNullable(dialogues.get(id)); }
    public void registerBazaarProduct(BazaarProduct p)         { bazaarProducts.put(p.getProductId(), p); }
    public void registerShop(Shop s)                           { shops.put(s.getShopId(), s); }
    public void registerDialogue(DialogueTree d)               { dialogues.put(d.getDialogueId(), d); }

    private void baz(String id,String name,BazaarCategory cat,Material mat,double base,double floor,double ceil,double maxChange){
        bazaarProducts.put(id, new BazaarProduct(id,name,cat,mat,base,floor,ceil,maxChange));
    }
}
