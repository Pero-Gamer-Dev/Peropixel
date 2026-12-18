package com.peropixel.sbminions.model;

/**
 * Top-level category grouping {@link MinionType}s. Determines which
 * SB-Skills skill contributes efficiency bonuses to minions in this
 * category, and which environment factors apply.
 */
public enum MinionCategory {

    MINING  ("Mining",   "⛏",  "Breaks ores and stone blocks."),
    FARMING ("Farming",  "🌾", "Harvests crops and kills passive animals."),
    COMBAT  ("Combat",   "⚔",  "Kills hostile mobs for drops."),
    FORAGING("Foraging", "🪓", "Chops trees and collects plant materials."),
    FISHING ("Fishing",  "🎣", "Catches fish, treasures, and clay.");

    private final String displayName;
    private final String icon;
    private final String description;

    MinionCategory(String displayName, String icon, String description) {
        this.displayName = displayName;
        this.icon        = icon;
        this.description = description;
    }

    public String getDisplayName() { return displayName; }
    public String getIcon()        { return icon; }
    public String getDescription() { return description; }
}
