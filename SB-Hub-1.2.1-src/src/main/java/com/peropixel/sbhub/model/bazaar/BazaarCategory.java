package com.peropixel.sbhub.model.bazaar;
import org.bukkit.Material;
public enum BazaarCategory {
    FARMING ("Farming","🌾",Material.WHEAT,"Crops and farming resources."),
    MINING  ("Mining","⛏",Material.IRON_ORE,"Ores and stone materials."),
    FORAGING("Foraging","🪵",Material.OAK_LOG,"Wood and foraging drops."),
    FISHING ("Fishing","🎣",Material.COD,"Fish and aquatic resources."),
    COMBAT  ("Combat","⚔",Material.IRON_SWORD,"Mob drops and combat items."),
    MOB_DROPS("Mob Drops","💀",Material.BONE,"Raw mob loot."),
    MATERIALS("Materials","📦",Material.IRON_INGOT,"Crafting materials."),
    MINION_UPGRADES("Minion Upgrades","🤖",Material.IRON_BLOCK,"Minion fuel, upgrades and modules."),
    ENCHANTMENTS("Enchantments","✨",Material.ENCHANTED_BOOK,"Custom enchantment books (apply with Anvil)."),
    SPECIAL ("Special","⭐",Material.NETHER_STAR,"Rare and special utility items.");
    private final String displayName,icon,description; private final Material icon2;
    BazaarCategory(String d,String i,Material m,String desc){displayName=d;icon=i;icon2=m;description=desc;}
    public String getDisplayName(){return displayName;} public String getIcon(){return icon;}
    public Material getGuiIcon(){return icon2;} public String getDescription(){return description;}
}
