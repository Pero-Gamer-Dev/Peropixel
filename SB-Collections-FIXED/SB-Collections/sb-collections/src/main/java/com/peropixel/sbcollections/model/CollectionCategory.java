package com.peropixel.sbcollections.model;
import org.bukkit.Material;
public enum CollectionCategory {
    MINING("Mining","⛏",Material.IRON_PICKAXE,"Master the depths. Mine ores, unlock tools and armor."),
    FARMING("Farming","🌾",Material.WHEAT,"Grow the island. Farm crops, unlock seeds and tools."),
    COMBAT("Combat","⚔",Material.IRON_SWORD,"Dominate battle. Kill mobs, unlock weapons and armor."),
    FORAGING("Foraging","🪵",Material.OAK_LOG,"Fell forests. Chop wood, unlock axes and bags."),
    FISHING("Fishing","🎣",Material.FISHING_ROD,"Reel in power. Fish drops, unlock rods and consumables."),
    ARMOR("Armor","🛡",Material.IRON_CHESTPLATE,"Build your defence. Unlock armor sets and set bonuses."),
    ARTIFACT("Artifact","🌌",Material.NETHER_STAR,"Discover relics. Unlock artifacts and power items."),
    UTILITY("Utility","🔧",Material.REDSTONE,"Automate everything. Unlock modules, bags, energy items."),
    MAGIC("Magic","✨",Material.AMETHYST_SHARD,"Channel magic. Unlock enchanted materials and gear."),
    SPECIAL("Special","💎",Material.DIAMOND,"Rare catalysts. Unlock endgame materials and recipes.");
    private final String displayName,icon,description; private final Material guiIcon;
    CollectionCategory(String d,String i,Material m,String desc){displayName=d;icon=i;guiIcon=m;description=desc;}
    public String getDisplayName(){return displayName;} public String getIcon(){return icon;}
    public Material getGuiIcon(){return guiIcon;} public String getDescription(){return description;}
}
