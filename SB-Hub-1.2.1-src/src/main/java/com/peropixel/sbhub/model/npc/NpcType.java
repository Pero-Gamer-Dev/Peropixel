package com.peropixel.sbhub.model.npc;
import org.bukkit.Material;
public enum NpcType {
    BAZAAR        ("Bazaar",          "§6",  Material.GOLD_INGOT,     "trader",    "Opens the Bazaar marketplace."),
    SHOP          ("Shop",            "§e",  Material.EMERALD,        "merchant",  "Opens the server shop."),
    ROTATING_SHOP ("Rotating Shop",   "§d",  Material.NETHER_STAR,    "special",   "Opens the rotating merchant shop."),
    AUCTION       ("Auction House",   "§b",  Material.DIAMOND,        "auctioneer","Opens the Auction House."),
    BANK          ("Bank",            "§6",  Material.GOLD_BLOCK,     "banker",    "Opens the bank."),
    QUEST         ("Quest Giver",     "§a",  Material.BOOK,           "questgiver","Opens the quest interface."),
    TUTORIAL      ("Tutorial Guide",  "§e",  Material.OAK_SIGN,       "guide",     "Starts the tutorial."),
    SKILLS        ("Skills Master",   "§b",  Material.EXPERIENCE_BOTTLE,"trainer", "Opens the skills menu."),
    COLLECTIONS   ("Collector",       "§5",  Material.AMETHYST_SHARD, "collector", "Opens the collections menu."),
    CRAFTING      ("Craftsman",       "§7",  Material.CRAFTING_TABLE, "craftsman", "Opens the crafting menu."),
    MINIONS       ("Minion Master",   "§a",  Material.COMPARATOR,     "engineer",  "Opens the minion interface."),
    UTILITY       ("Utility",         "§f",  Material.PAPER,          "default",   "Configurable utility NPC."),
    DIALOGUE      ("Story NPC",       "§e",  Material.FILLED_MAP,     "default",   "Story and dialogue NPC.");

    private final String displayName, color, defaultSkin, description;
    private final Material guiIcon;
    NpcType(String d,String c,Material m,String s,String desc){displayName=d;color=c;guiIcon=m;defaultSkin=s;description=desc;}
    public String getDisplayName(){return displayName;} public String getColor(){return color;}
    public Material getGuiIcon(){return guiIcon;} public String getDefaultSkin(){return defaultSkin;}
    public String getDescription(){return description;}
}
