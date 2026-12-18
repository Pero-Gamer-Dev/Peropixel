package com.peropixel.sbminions.model;

import org.bukkit.Material;

/**
 * All 51 minion types across the five {@link MinionCategory}s.
 *
 * <p>Each type defines:</p>
 * <ul>
 *   <li>{@link #getCategory()} — which skill provides efficiency bonuses</li>
 *   <li>{@link #getPrimaryDrop()} — the main item this minion produces</li>
 *   <li>{@link #getBaseTickIntervalSeconds()} — how often (at tier 1) the
 *       minion performs one action; lower tiers are faster after upgrades</li>
 *   <li>{@link #getBaseXpPerAction()} — XP granted to the owner's SB-Skills
 *       skill of the matching category on each successful action</li>
 *   <li>{@link #getBaseCoinValuePerDrop()} — coins per primary drop item,
 *       used by the auto-sell pipeline</li>
 * </ul>
 */
public enum MinionType {

    // ------------------------------------------------------------------
    // ⛏ MINING MINIONS (14)
    // ------------------------------------------------------------------
    COBBLESTONE (MinionCategory.MINING,   "Cobblestone Minion",  Material.COBBLESTONE,     6,  2,  0.5),
    COAL        (MinionCategory.MINING,   "Coal Minion",         Material.COAL,             8,  3,  2.0),
    IRON        (MinionCategory.MINING,   "Iron Minion",         Material.RAW_IRON,         10, 4,  3.5),
    GOLD        (MinionCategory.MINING,   "Gold Minion",         Material.RAW_GOLD,         12, 5,  5.0),
    DIAMOND     (MinionCategory.MINING,   "Diamond Minion",      Material.DIAMOND,          20, 10, 40.0),
    LAPIS       (MinionCategory.MINING,   "Lapis Minion",        Material.LAPIS_LAZULI,     14, 5,  4.0),
    EMERALD     (MinionCategory.MINING,   "Emerald Minion",      Material.EMERALD,          22, 10, 50.0),
    REDSTONE    (MinionCategory.MINING,   "Redstone Minion",     Material.REDSTONE,         10, 4,  2.5),
    QUARTZ      (MinionCategory.MINING,   "Quartz Minion",       Material.QUARTZ,           12, 5,  6.0),
    OBSIDIAN    (MinionCategory.MINING,   "Obsidian Minion",     Material.OBSIDIAN,         16, 6,  8.0),
    GLOWSTONE   (MinionCategory.MINING,   "Glowstone Minion",    Material.GLOWSTONE_DUST,   10, 4,  3.0),
    SAND        (MinionCategory.MINING,   "Sand Minion",         Material.SAND,             6,  2,  0.8),
    END_STONE   (MinionCategory.MINING,   "End Stone Minion",    Material.END_STONE,        8,  3,  1.5),
    SNOW        (MinionCategory.MINING,   "Snow Minion",         Material.SNOWBALL,         6,  2,  0.3),

    // ------------------------------------------------------------------
    // 🌾 FARMING MINIONS (16)
    // ------------------------------------------------------------------
    WHEAT       (MinionCategory.FARMING,  "Wheat Minion",        Material.WHEAT,            8,  3,  0.5),
    CARROT      (MinionCategory.FARMING,  "Carrot Minion",       Material.CARROT,           8,  3,  0.6),
    POTATO      (MinionCategory.FARMING,  "Potato Minion",       Material.POTATO,           8,  3,  0.6),
    PUMPKIN     (MinionCategory.FARMING,  "Pumpkin Minion",      Material.PUMPKIN,          12, 5,  2.0),
    MELON       (MinionCategory.FARMING,  "Melon Minion",        Material.MELON_SLICE,      10, 4,  1.0),
    MUSHROOM    (MinionCategory.FARMING,  "Mushroom Minion",     Material.RED_MUSHROOM,     14, 5,  1.5),
    CACTUS      (MinionCategory.FARMING,  "Cactus Minion",       Material.CACTUS,           10, 4,  0.8),
    SUGAR_CANE  (MinionCategory.FARMING,  "Sugar Cane Minion",   Material.SUGAR_CANE,       8,  3,  0.7),
    FEATHER     (MinionCategory.FARMING,  "Feather Minion",      Material.FEATHER,          10, 4,  1.5),
    COCOA_BEANS (MinionCategory.FARMING,  "Cocoa Beans Minion",  Material.COCOA_BEANS,      12, 4,  1.2),
    NETHER_WART (MinionCategory.FARMING,  "Nether Wart Minion",  Material.NETHER_WART,      14, 5,  3.0),
    PIG         (MinionCategory.FARMING,  "Pig Minion",          Material.PORKCHOP,         14, 5,  2.0),
    SHEEP       (MinionCategory.FARMING,  "Sheep Minion",        Material.WHITE_WOOL,       14, 5,  2.5),
    COW         (MinionCategory.FARMING,  "Cow Minion",          Material.LEATHER,          14, 5,  2.0),
    CHICKEN     (MinionCategory.FARMING,  "Chicken Minion",      Material.CHICKEN,          12, 4,  1.5),
    RABBIT      (MinionCategory.FARMING,  "Rabbit Minion",       Material.RABBIT,           12, 4,  1.8),

    // ------------------------------------------------------------------
    // ⚔ COMBAT MINIONS (10)
    // ------------------------------------------------------------------
    ZOMBIE      (MinionCategory.COMBAT,   "Zombie Minion",       Material.ROTTEN_FLESH,     10, 5,  0.5),
    SKELETON    (MinionCategory.COMBAT,   "Skeleton Minion",     Material.BONE,             12, 5,  1.5),
    SPIDER      (MinionCategory.COMBAT,   "Spider Minion",       Material.STRING,           10, 5,  1.0),
    CAVE_SPIDER (MinionCategory.COMBAT,   "Cave Spider Minion",  Material.SPIDER_EYE,       14, 6,  2.5),
    CREEPER     (MinionCategory.COMBAT,   "Creeper Minion",      Material.GUNPOWDER,        16, 7,  3.0),
    ENDERMAN    (MinionCategory.COMBAT,   "Enderman Minion",     Material.ENDER_PEARL,      20, 8,  8.0),
    GHAST       (MinionCategory.COMBAT,   "Ghast Minion",        Material.GHAST_TEAR,       24, 10, 15.0),
    SLIME       (MinionCategory.COMBAT,   "Slime Minion",        Material.SLIME_BALL,       12, 5,  2.0),
    BLAZE       (MinionCategory.COMBAT,   "Blaze Minion",        Material.BLAZE_ROD,        18, 8,  10.0),
    MAGMA_CUBE  (MinionCategory.COMBAT,   "Magma Cube Minion",   Material.MAGMA_CREAM,      16, 7,  6.0),

    // ------------------------------------------------------------------
    // 🪓 FORAGING MINIONS (7)
    // ------------------------------------------------------------------
    OAK         (MinionCategory.FORAGING, "Oak Minion",          Material.OAK_LOG,          8,  4,  0.8),
    SPRUCE      (MinionCategory.FORAGING, "Spruce Minion",       Material.SPRUCE_LOG,       8,  4,  0.8),
    BIRCH       (MinionCategory.FORAGING, "Birch Minion",        Material.BIRCH_LOG,        8,  4,  0.8),
    DARK_OAK    (MinionCategory.FORAGING, "Dark Oak Minion",     Material.DARK_OAK_LOG,     10, 5,  1.2),
    ACACIA      (MinionCategory.FORAGING, "Acacia Minion",       Material.ACACIA_LOG,       10, 5,  1.2),
    JUNGLE_WOOD (MinionCategory.FORAGING, "Jungle Minion",       Material.JUNGLE_LOG,       10, 5,  1.2),
    FLOWER      (MinionCategory.FORAGING, "Flower Minion",       Material.POPPY,            10, 3,  0.5),

    // ------------------------------------------------------------------
    // 🎣 FISHING MINIONS (2)
    // ------------------------------------------------------------------
    FISHING     (MinionCategory.FISHING,  "Fishing Minion",      Material.COD,              20, 8,  3.0),
    CLAY        (MinionCategory.FISHING,  "Clay Minion",         Material.CLAY_BALL,        16, 6,  1.5),

    // ------------------------------------------------------------------
    // 🔥 INFERNO MINIONS (boss drop only, 2x speed, not craftable)
    // ------------------------------------------------------------------
    FIRESTORM   (MinionCategory.COMBAT,   "Firestorm Minion",    Material.BLAZE_ROD,        3,  12, 8.0),
    FORESTRY    (MinionCategory.FORAGING, "Forestry Minion",     Material.OAK_LOG,          3,  10, 4.0),
    DRILLBLASTER(MinionCategory.MINING,   "DrillBlaster Minion", Material.DIAMOND_BLOCK,    3,  14, 20.0),
    FISHERCLOD  (MinionCategory.FISHING,  "FisherClod Minion",   Material.COD,              3,  10, 5.0);


    private final MinionCategory category;
    private final String displayName;
    private final Material primaryDrop;
    private final int baseTickIntervalSeconds;
    private final int baseXpPerAction;
    private final double baseCoinValuePerDrop;

    MinionType(MinionCategory category, String displayName, Material primaryDrop,
               int baseTickIntervalSeconds, int baseXpPerAction, double baseCoinValuePerDrop) {
        this.category                = category;
        this.displayName             = displayName;
        this.primaryDrop             = primaryDrop;
        this.baseTickIntervalSeconds = baseTickIntervalSeconds;
        this.baseXpPerAction         = baseXpPerAction;
        this.baseCoinValuePerDrop    = baseCoinValuePerDrop;
    }

    public MinionCategory getCategory()              { return category; }
    public String         getDisplayName()           { return displayName; }
    public Material       getPrimaryDrop()           { return primaryDrop; }
    public int            getBaseTickIntervalSeconds(){ return baseTickIntervalSeconds; }
    public int            getBaseXpPerAction()       { return baseXpPerAction; }
    public double         getBaseCoinValuePerDrop()  { return baseCoinValuePerDrop; }

    /** Boss-drop only; not craftable. */
    public boolean isInferno() {
        return this == FIRESTORM || this == FORESTRY || this == DRILLBLASTER || this == FISHERCLOD;
    }

    public boolean isCraftable() {
        return !isInferno();
    }

    /**
     * Effective tick interval after tier scaling.
     * Each tier reduces the interval by 8% (min 1 second).
     */
    public int getTickIntervalForTier(int tier) {
        double reduction = Math.pow(0.92, tier - 1);
        return Math.max(1, (int) Math.round(baseTickIntervalSeconds * reduction));
    }

    /** @return all types belonging to the given category. */
    public static MinionType[] forCategory(MinionCategory cat) {
        java.util.List<MinionType> list = new java.util.ArrayList<>();
        for (MinionType t : values()) {
            if (t.category == cat) list.add(t);
        }
        return list.toArray(new MinionType[0]);
    }
}
