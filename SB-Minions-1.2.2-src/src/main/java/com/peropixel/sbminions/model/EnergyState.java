package com.peropixel.sbminions.model;

/**
 * Current activity state of a minion, derived from its energy level.
 * The {@link com.peropixel.sbminions.brain.MinionBrain} checks this before
 * scheduling any task.
 */
public enum EnergyState {

    OVERCHARGED("Overcharged", "⚡", "§6", 1.40, 2.0),
    ACTIVE     ("Active",      "🟢", "§a", 1.0,  1.0),
    LOW_ENERGY ("Low Energy",  "🟡", "§e", 0.60, 0.75),
    EMPTY      ("Depleted",    "🔴", "§c", 0.0,  0.0);

    private final String displayName;
    private final String icon;
    private final String chatColor;
    private final double speedMultiplier;
    private final double drainMultiplier;

    EnergyState(String displayName, String icon, String chatColor,
                double speedMultiplier, double drainMultiplier) {
        this.displayName    = displayName;
        this.icon           = icon;
        this.chatColor      = chatColor;
        this.speedMultiplier = speedMultiplier;
        this.drainMultiplier = drainMultiplier;
    }

    public String getDisplayName()      { return displayName; }
    public String getIcon()             { return icon; }
    public String getChatColor()        { return chatColor; }
    public double getSpeedMultiplier()  { return speedMultiplier; }
    public double getDrainMultiplier()  { return drainMultiplier; }

    /** Derives the correct energy state from a raw energy value. */
    public static EnergyState fromEnergy(int energy, int max, int lowThreshold) {
        if (energy <= 0)           return EMPTY;
        if (energy < lowThreshold) return LOW_ENERGY;
        if (energy > max * 0.95)   return OVERCHARGED;
        return ACTIVE;
    }
}
