package com.peropixel.sbskills.model;

/**
 * A bonus that activates when a player has meaningful levels in two
 * different skills simultaneously. Synergy strength scales with the
 * <b>lower</b> of the two skill levels (so both skills must be developed
 * to get the full bonus).
 *
 * <p>Synergy bonuses are computed live (never stored) by
 * {@code SkillManager#getSynergyMultiplier} — see that class for how each
 * synergy's effect is applied.</p>
 */
public enum SkillSynergy {

    MINING_COMBAT(
            SkillCategory.MINING, SkillCategory.COMBAT,
            "Cave Fighter",
            "Bonus damage and crit chance while fighting underground (Y < 40).",
            0.25 // max bonus at level 50/50
    ),
    FARMING_FORAGING(
            SkillCategory.FARMING, SkillCategory.FORAGING,
            "Green Thumb",
            "Bonus XP and yield when harvesting crops or trees on your own island.",
            0.20
    ),
    FISHING_COMBAT(
            SkillCategory.FISHING, SkillCategory.COMBAT,
            "Sea Warrior",
            "Bonus damage and loot against sea-monster catches and aquatic mobs.",
            0.25
    ),
    MINING_FORAGING(
            SkillCategory.MINING, SkillCategory.FORAGING,
            "Resourceful",
            "Small chance for bonus drops when mining or chopping wood.",
            0.15
    ),
    FARMING_FISHING(
            SkillCategory.FARMING, SkillCategory.FISHING,
            "Aquaculture",
            "Bonus chance for rare bait drops while farming near water.",
            0.15
    );

    private final SkillCategory skillA;
    private final SkillCategory skillB;
    private final String displayName;
    private final String description;
    private final double maxBonus;

    SkillSynergy(SkillCategory skillA, SkillCategory skillB,
                 String displayName, String description, double maxBonus) {
        this.skillA      = skillA;
        this.skillB      = skillB;
        this.displayName = displayName;
        this.description = description;
        this.maxBonus    = maxBonus;
    }

    public SkillCategory getSkillA()  { return skillA; }
    public SkillCategory getSkillB()  { return skillB; }
    public String getDisplayName()    { return displayName; }
    public String getDescription()    { return description; }
    public double getMaxBonus()       { return maxBonus; }

    public boolean involves(SkillCategory skill) {
        return skillA == skill || skillB == skill;
    }

    /**
     * @return the synergy bonus given the two skills' current levels.
     * Scales linearly with the lower of the two levels, capped at
     * {@link #getMaxBonus()} at level 50/50.
     */
    public double computeBonus(int levelA, int levelB) {
        int lower = Math.min(levelA, levelB);
        return maxBonus * (lower / (double) SkillCategory.MAX_LEVEL);
    }

    /** @return all synergies that involve the given skill. */
    public static SkillSynergy[] synergiesFor(SkillCategory skill) {
        return java.util.Arrays.stream(values())
                .filter(s -> s.involves(skill))
                .toArray(SkillSynergy[]::new);
    }
}
