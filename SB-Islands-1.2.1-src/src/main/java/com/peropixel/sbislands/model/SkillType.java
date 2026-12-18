package com.peropixel.sbislands.model;

/**
 * The four upgrade paths of an island's skill tree.
 *
 * <p>Each skill has its own XP total (stored in {@link IslandProfile}) and
 * level, derived via {@link #levelForXp(int)}. Every level grants a
 * {@code +1%} effectiveness bonus to that skill's gameplay effect (see
 * {@link #effectMultiplier(int)}), up to {@link #MAX_LEVEL}.</p>
 *
 * <p>Gameplay effects per skill:</p>
 * <ul>
 *   <li>{@link #FARMING} - crop growth speed &amp; bonus harvest chance</li>
 *   <li>{@link #MINING} - bonus ore drop chance &amp; mining speed</li>
 *   <li>{@link #COMBAT} - bonus mob loot chance</li>
 *   <li>{@link #UTILITY} - hopper/generator speed &amp; build limit bonus</li>
 * </ul>
 */
public enum SkillType {

    FARMING("Farming", "Crop growth speed and harvest yield"),
    MINING("Mining", "Ore drop chance and mining speed"),
    COMBAT("Combat", "Mob loot chance and combat effectiveness"),
    UTILITY("Utility", "Hopper/generator speed and build limits");

    /** Maximum attainable skill level. */
    public static final int MAX_LEVEL = 50;

    /** Effectiveness bonus granted per level (1% per level). */
    public static final double PER_LEVEL_BONUS = 0.01;

    private final String displayName;
    private final String description;

    SkillType(String displayName, String description) {
        this.displayName = displayName;
        this.description = description;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getDescription() {
        return description;
    }

    /**
     * XP curve: level N requires {@code 50 * N^2} total XP. This gives a
     * gentle early curve (level 1 at 50 XP, level 5 at 1250 XP) and a
     * steeper late game (level 50 at 125,000 XP).
     */
    public static int xpForLevel(int level) {
        if (level <= 0) {
            return 0;
        }
        return 50 * level * level;
    }

    /**
     * @return the skill level for a given total XP amount, capped at
     * {@link #MAX_LEVEL}.
     */
    public static int levelForXp(int xp) {
        if (xp <= 0) {
            return 0;
        }
        int level = (int) Math.sqrt(xp / 50.0);
        return Math.min(level, MAX_LEVEL);
    }

    /**
     * @return the XP required to reach the next level from {@code currentXp},
     * or {@code -1} if already at {@link #MAX_LEVEL}.
     */
    public static int xpForNextLevel(int currentXp) {
        int level = levelForXp(currentXp);
        if (level >= MAX_LEVEL) {
            return -1;
        }
        return xpForLevel(level + 1);
    }

    /**
     * @return the multiplier applied to this skill's gameplay effect at the
     * given level, e.g. {@code 1.20} at level 20 (a flat +1% per level).
     * Does not include trait synergy - see
     * {@code TraitManager#getSkillSynergyBonus}.
     */
    public static double effectMultiplier(int level) {
        return 1.0 + (Math.min(level, MAX_LEVEL) * PER_LEVEL_BONUS);
    }
}
