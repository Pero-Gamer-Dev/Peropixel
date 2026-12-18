package com.peropixel.sbcrafting.model;

import org.bukkit.Material;

/**
 * All craftable station types in SB-Crafting.
 * Stations are placed in the world by players and unlock specific recipe types.
 * All new stations (Cooking, Refinery, Arcane Forge, Enchanting Station)
 * are craftable via the Tech Assembler and unlocked via SB-Collections.
 */
public enum StationType {

    // ── Original 4 ─────────────────────────────────────────────────
    FORGE            ("Forge",              "🔥", Material.BLAST_FURNACE,    RecipeType.FORGE,       "Smelts ores and metals into ingots."),
    COMPRESSOR       ("Compressor",          "⬛", Material.PISTON,           RecipeType.COMPRESSION, "Compresses bulk materials into dense blocks."),
    ALCHEMY_TABLE    ("Alchemy Table",       "⚗", Material.BREWING_STAND,    RecipeType.ALCHEMY,     "Brews potions and magical concoctions."),
    TECH_ASSEMBLER   ("Tech Assembler",      "🔧", Material.CRAFTING_TABLE,   RecipeType.ASSEMBLY,    "Assembles advanced technological items."),

    // ── New stations ────────────────────────────────────────────────
    COOKING_STATION  ("Cooking Station",     "🍳", Material.SMOKER,           RecipeType.COOKING,     "Cooks food items and consumables. Unlocked: Collection Tier 1."),
    REFINERY         ("Refinery",            "⚙",  Material.GRINDSTONE,       RecipeType.REFINING,    "Refines raw materials into enchanted materials. Unlocked: Collection Tier 2."),
    ARCANE_FORGE     ("Arcane Forge",        "🔮", Material.ENCHANTING_TABLE, RecipeType.ARCANE,      "Forges mythic and endgame items. Unlocked: Collection Magic Tier 3."),
    ENCHANTING_STATION("Enchanting Station","✨",  Material.BOOKSHELF,        RecipeType.ENCHANTING,  "Combines enchanted materials for gear upgrades. Unlocked: Collection Magic Tier 2.");

    private final String displayName, icon, description;
    private final Material blockMaterial;
    private final RecipeType compatibleType;

    StationType(String d, String i, Material m, RecipeType t, String desc) {
        displayName = d; icon = i; blockMaterial = m; compatibleType = t; description = desc;
    }

    public String getDisplayName()        { return displayName; }
    public String getIcon()               { return icon; }
    public Material getBlockMaterial()    { return blockMaterial; }
    public RecipeType getCompatibleType() { return compatibleType; }
    public String getDescription()        { return description; }
    public String getConfigKey()          { return name().toLowerCase().replace("_", "-"); }

    public String getCategory() {
        return switch (this) {
            case FORGE, COMPRESSOR              -> "Metals";
            case ALCHEMY_TABLE, ARCANE_FORGE    -> "Magic";
            case TECH_ASSEMBLER, REFINERY       -> "Advanced";
            case COOKING_STATION                -> "Food";
            case ENCHANTING_STATION             -> "Enchanting";
        };
    }

    public String getCraftingRecipeId() { return "station_" + name().toLowerCase(); }
}
