package com.peropixel.sbskills.model;

/**
 * The five skill categories ("Paths" at the top level) in the Peropixel
 * Unique Skills System.
 *
 * <p>Each skill levels up from XP using the same curve
 * (see {@link #xpForLevel(int)}), independently of the others. At
 * {@link #PATH_CHOICE_LEVEL} the player must choose one of three
 * {@link SkillPath} specializations for that skill — see {@link SkillPath}.</p>
 */
public enum SkillCategory {

    MINING  ("Mining",   "⛏", "Break blocks, find ore, shape the world."),
    FARMING ("Farming",  "🌾", "Grow crops, raise animals, cultivate the land."),
    COMBAT  ("Combat",   "⚔",  "Fight mobs and players, master the art of war."),
    FORAGING("Foraging", "🪓", "Chop wood, harvest the wilds."),
    FISHING ("Fishing",  "🎣", "Cast a line, reel in treasure and terror alike.");

    /**
     * Levels at which the player must make a path choice (the "Mastery
     * Path" system). There are only 3 {@link SkillPath} options per skill,
     * but 5 checkpoints — so:
     * <ul>
     *   <li>Checkpoints 1–3 (levels 10/20/30): the player picks from
     *       whichever paths they have NOT chosen yet, guaranteeing they
     *       try all three paths by level 30.</li>
     *   <li>Checkpoints 4–5 (levels 40/50): all three paths have already
     *       been unlocked once, so the player re-picks from all three —
     *       repeating a path adds a "Mastery Stack" that strengthens its
     *       perks further (see {@code SkillProfile#getPathMasteryStacks}).</li>
     * </ul>
     */
    public static final int[] MASTERY_CHECKPOINTS = {10, 20, 30, 40, 50};

    /** @deprecated use {@link #MASTERY_CHECKPOINTS}; kept for the first checkpoint. */
    @Deprecated
    public static final int PATH_CHOICE_LEVEL = MASTERY_CHECKPOINTS[0];

    /** Maximum attainable level for any skill. */
    public static final int MAX_LEVEL = 50;

    private final String displayName;
    private final String icon;
    private final String description;

    SkillCategory(String displayName, String icon, String description) {
        this.displayName = displayName;
        this.icon        = icon;
        this.description = description;
    }

    public String getDisplayName() { return displayName; }
    public String getIcon()        { return icon; }
    public String getDescription() { return description; }

    /**
     * XP curve: level N requires {@code 100 * N^1.8} total XP (cumulative).
     * Gentle early game, steep late game — level 10 ≈ 6,310 XP,
     * level 50 ≈ 196,000 XP.
     */
    public static int xpForLevel(int level) {
        if (level <= 0) return 0;
        return (int) Math.round(100 * Math.pow(level, 1.8));
    }

    /** @return the level for a given total XP amount, capped at {@link #MAX_LEVEL}. */
    public static int levelForXp(int totalXp) {
        if (totalXp <= 0) return 0;
        for (int lvl = MAX_LEVEL; lvl >= 1; lvl--) {
            if (totalXp >= xpForLevel(lvl)) return lvl;
        }
        return 0;
    }

    /** @return XP required to reach the next level, or -1 if already at max. */
    public static int xpForNextLevel(int totalXp) {
        int level = levelForXp(totalXp);
        if (level >= MAX_LEVEL) return -1;
        return xpForLevel(level + 1);
    }

    /** @return true if reaching this level should prompt a path-choice GUI. */
    public static boolean isPathChoiceLevel(int level) {
        for (int checkpoint : MASTERY_CHECKPOINTS) {
            if (checkpoint == level) return true;
        }
        return false;
    }
}
