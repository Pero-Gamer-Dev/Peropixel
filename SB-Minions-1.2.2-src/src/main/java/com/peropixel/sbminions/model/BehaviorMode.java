package com.peropixel.sbminions.model;

/**
 * Player-controlled behavior style that the {@link com.peropixel.sbminions.brain.MinionBrain}
 * reads before deciding what task to execute.
 *
 * <p>Each mode trades one resource (speed, energy, output diversity) for
 * another. The player can change mode via the minion GUI at any time —
 * it takes effect on the next brain cycle.</p>
 */
public enum BehaviorMode {

    BALANCED(
            "Balanced",
            "🔵",
            "Standard behavior — equal priority on speed, efficiency, and output.",
            1.0, 1.0, 1.0
    ),
    SPEED(
            "Speed",
            "⚡",
            "Acts as fast as possible. Uses 25% more energy per action.",
            0.75, 1.25, 1.0
    ),
    EFFICIENCY(
            "Efficiency",
            "🟢",
            "Acts slowly but uses 30% less energy. Best for long idle sessions.",
            1.40, 0.70, 1.0
    ),
    PROFIT(
            "Profit",
            "💰",
            "Prioritizes high-value drops and auto-sells immediately. Slower tick.",
            1.25, 1.0, 1.30
    ),
    TARGETED(
            "Targeted",
            "🎯",
            "Focuses exclusively on the primary drop — skips secondary outputs.",
            0.90, 0.90, 1.0
    );

    private final String displayName;
    private final String icon;
    private final String description;
    private final double speedMultiplier;
    private final double energyMultiplier;
    private final double profitMultiplier;

    BehaviorMode(String displayName, String icon, String description,
                 double speedMultiplier, double energyMultiplier, double profitMultiplier) {
        this.displayName      = displayName;
        this.icon             = icon;
        this.description      = description;
        this.speedMultiplier  = speedMultiplier;
        this.energyMultiplier = energyMultiplier;
        this.profitMultiplier = profitMultiplier;
    }

    public String getDisplayName()     { return displayName; }
    public String getIcon()            { return icon; }
    public String getDescription()     { return description; }
    public double getSpeedMultiplier() { return speedMultiplier; }
    public double getEnergyMultiplier(){ return energyMultiplier; }
    public double getProfitMultiplier(){ return profitMultiplier; }
}
