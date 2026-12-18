package com.peropixel.sbskills.model;

/**
 * Defines a repeatable skill mission template. Actual per-player progress
 * is tracked in {@link MissionProgress}, stored in the skill JSON blob.
 *
 * <p>Missions are intentionally simple counter objectives — "do X, N times,
 * possibly within constraint Y" — interpreted by
 * {@code SkillMissionManager} as gameplay events occur.</p>
 */
public enum SkillMissionType {

    MINE_IRON_NO_DEATH(
            SkillCategory.MINING, "Mine 500 Iron (No Death)",
            "Mine 500 iron ore without dying. Progress resets on death.",
            500, true,
            300, 5 // xp reward, skill tokens reward
    ),
    HARVEST_MUTATED_CROPS(
            SkillCategory.FARMING, "Harvest 100 Mutated Crops",
            "Harvest 100 crops that triggered the Mutator path's mutation effect.",
            100, false,
            400, 6
    ),
    DEFEAT_MOBS_STREAK(
            SkillCategory.COMBAT, "Defeat 250 Mobs (No Death)",
            "Defeat 250 hostile mobs without dying. Progress resets on death.",
            250, true,
            350, 5
    ),
    FELL_TREES(
            SkillCategory.FORAGING, "Fell 150 Trees",
            "Chop down the base log of 150 trees.",
            150, false,
            250, 4
    ),
    CATCH_TREASURE(
            SkillCategory.FISHING, "Catch 50 Treasures",
            "Reel in 50 treasure-tier fishing catches.",
            50, false,
            450, 6
    );

    private final SkillCategory skill;
    private final String displayName;
    private final String description;
    private final int    targetCount;
    private final boolean resetsOnDeath;
    private final int    xpReward;
    private final int    tokenReward;

    SkillMissionType(SkillCategory skill, String displayName, String description,
                      int targetCount, boolean resetsOnDeath, int xpReward, int tokenReward) {
        this.skill         = skill;
        this.displayName   = displayName;
        this.description   = description;
        this.targetCount   = targetCount;
        this.resetsOnDeath = resetsOnDeath;
        this.xpReward      = xpReward;
        this.tokenReward   = tokenReward;
    }

    public SkillCategory getSkill()   { return skill; }
    public String getDisplayName()    { return displayName; }
    public String getDescription()    { return description; }
    public int getTargetCount()       { return targetCount; }
    public boolean resetsOnDeath()    { return resetsOnDeath; }
    public int getXpReward()          { return xpReward; }
    public int getTokenReward()       { return tokenReward; }

    public static SkillMissionType[] missionsFor(SkillCategory skill) {
        return java.util.Arrays.stream(values())
                .filter(m -> m.skill == skill)
                .toArray(SkillMissionType[]::new);
    }
}
