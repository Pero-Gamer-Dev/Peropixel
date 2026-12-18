package com.peropixel.sbskills.model;

/**
 * The single active, cooldown-based ability unlocked by each
 * {@link SkillCategory}. Abilities unlock at {@link #UNLOCK_LEVEL} and are
 * triggered with {@code /skill ability <skill>} or a configurable item
 * right-click (see {@code SkillAbilityManager}).
 *
 * <p>Cooldown and power scale with skill level — see
 * {@link com.peropixel.sbskills.manager.SkillAbilityManager}.</p>
 */
public enum SkillAbility {

    EARTH_BREAK(
            SkillCategory.MINING,
            "Earth Break",
            "Instantly mine all blocks of the same type in a 3×3×3 area around your target block.",
            60 // base cooldown seconds
    ),
    GROWTH_BURST(
            SkillCategory.FARMING,
            "Growth Burst",
            "Instantly grows all crops within a 5-block radius to maturity.",
            90
    ),
    RAGE_MODE(
            SkillCategory.COMBAT,
            "Rage Mode",
            "For 8 seconds, gain +40% damage and +20% attack speed, at the cost of +15% incoming damage.",
            120
    ),
    TIMBER(
            SkillCategory.FORAGING,
            "Timber!",
            "Fells an entire tree instantly, dropping all logs and a bonus sapling.",
            75
    ),
    TSUNAMI_CAST(
            SkillCategory.FISHING,
            "Tsunami Cast",
            "Your next catch is guaranteed to be a treasure or sea-monster encounter.",
            150
    );

    /** Skill level required to unlock the active ability. */
    public static final int UNLOCK_LEVEL = 15;

    private final SkillCategory skill;
    private final String displayName;
    private final String description;
    private final int    baseCooldownSeconds;

    SkillAbility(SkillCategory skill, String displayName, String description, int baseCooldownSeconds) {
        this.skill               = skill;
        this.displayName         = displayName;
        this.description         = description;
        this.baseCooldownSeconds = baseCooldownSeconds;
    }

    public SkillCategory getSkill()       { return skill; }
    public String getDisplayName()        { return displayName; }
    public String getDescription()        { return description; }
    public int getBaseCooldownSeconds()   { return baseCooldownSeconds; }

    /**
     * Cooldown scales down with level: -1% per level above the unlock
     * level, floored at 50% of the base cooldown.
     */
    public int getCooldownSeconds(int skillLevel) {
        int levelsAboveUnlock = Math.max(0, skillLevel - UNLOCK_LEVEL);
        double reduction = Math.min(0.5, levelsAboveUnlock * 0.01);
        return (int) Math.round(baseCooldownSeconds * (1.0 - reduction));
    }

    public static SkillAbility forSkill(SkillCategory skill) {
        for (SkillAbility a : values()) {
            if (a.skill == skill) return a;
        }
        throw new IllegalStateException("No ability defined for " + skill);
    }
}
