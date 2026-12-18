package com.peropixel.sbzones.model.zone;

import org.bukkit.Material;

/**
 * Built-in zone types for the public SkyBlock resource world.
 * CUSTOM allows admin-defined zones with arbitrary flags.
 */
public enum ZoneType {
    MINING   ("Mining",   "⛏",  Material.IRON_PICKAXE,   "§7", "Public mining area. Players may break configured ore/stone blocks."),
    FARMING  ("Farming",  "🌾", Material.WHEAT,           "§a", "Public farming area. Players may harvest mature crops only."),
    FORAGING ("Foraging", "🌲", Material.OAK_LOG,         "§6", "Public forest area. Players may break configured log/wood blocks. Trees regenerate."),
    FISHING  ("Fishing",  "🎣", Material.FISHING_ROD,     "§3", "Fishing area. No block breaking or placing. Fishing allowed."),
    COMBAT   ("Combat",   "⚔", Material.IRON_SWORD,      "§c", "Combat zone. PvP/PvE configurable. Environment protected."),
    CUSTOM   ("Custom",   "✨", Material.NETHER_STAR,     "§d", "Custom zone with administrator-defined flags and rules."),
    SPAWN    ("Spawn",    "🏠", Material.RESPAWN_ANCHOR,  "§b", "Spawn/safe zone. No block breaking, placing, PvP, or PvE damage. Full protection.");

    private final String displayName, icon, description, color;
    private final Material guiIcon;

    ZoneType(String d, String i, Material m, String c, String desc) {
        displayName = d; icon = i; guiIcon = m; color = c; description = desc;
    }

    public String getDisplayName() { return displayName; }
    public String getIcon()        { return icon; }
    public Material getGuiIcon()   { return guiIcon; }
    public String getColor()       { return color; }
    public String getDescription() { return description; }
    public String getPrefix()      { return color + icon + " §f[" + displayName + "] "; }
}
