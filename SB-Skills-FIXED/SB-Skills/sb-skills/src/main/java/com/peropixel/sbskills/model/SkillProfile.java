package com.peropixel.sbskills.model;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.annotations.SerializedName;
import com.peropixel.sbcore.api.PlayerData;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;

/**
 * The full Peropixel Unique Skills data model for one profile.
 *
 * <p>Serialized to/from {@link PlayerData#getSkillsData()} as JSON — this
 * is the exact field SB-DatabaseCore reserved for skill plugins. Because
 * SB-Skills always operates on the <b>active virtual UUID</b> supplied by
 * SB-Profiles, this data is automatically per-profile: switching profiles
 * switches which {@code SkillProfile} is active.</p>
 *
 * <h2>Per-skill state</h2>
 * For each {@link SkillCategory}, this class tracks:
 * <ul>
 *   <li>Total XP (level is derived, never stored directly)</li>
 *   <li>Chosen {@link SkillPath} (null until level 10)</li>
 *   <li>Skill tokens earned and spent on path upgrades</li>
 *   <li>Path upgrade levels (0-5 per path, each adding +10% to that path's perks)</li>
 *   <li>Ability last-used timestamp (for cooldown tracking)</li>
 *   <li>Mission progress counters</li>
 * </ul>
 */
public class SkillProfile {

    // ------------------------------------------------------------------
    // Serialized fields — keyed by SkillCategory#name()
    // ------------------------------------------------------------------

    @SerializedName("xp")
    private Map<String, Integer> xp = new HashMap<>();

    @SerializedName("path")
    private Map<String, String> chosenPath = new HashMap<>();

    @SerializedName("tokens")
    private Map<String, Integer> tokens = new HashMap<>();

    /** pathName → upgrade level (0-5) for that specific path's perk tree. */
    @SerializedName("pathUpgrades")
    private Map<String, Integer> pathUpgrades = new HashMap<>();

    /** skillName → epoch ms of last ability use. */
    @SerializedName("abilityCooldowns")
    private Map<String, Long> abilityCooldowns = new HashMap<>();

    /** missionName → current progress count. */
    @SerializedName("missionProgress")
    private Map<String, Integer> missionProgress = new HashMap<>();

    /** missionName → true once claimed (prevents re-claiming, allows re-roll). */
    @SerializedName("missionClaimed")
    private Map<String, Boolean> missionClaimed = new HashMap<>();

    private static final Gson GSON = new GsonBuilder().disableHtmlEscaping().create();

    // ------------------------------------------------------------------
    // Factory
    // ------------------------------------------------------------------

    public static SkillProfile from(PlayerData data) {
        String json = data.getSkillsData();
        if (json == null || json.isBlank() || json.equals("{}")) {
            return new SkillProfile();
        }
        try {
            SkillProfile p = GSON.fromJson(json, SkillProfile.class);
            if (p == null) return new SkillProfile();
            if (p.xp == null)               p.xp = new HashMap<>();
            if (p.chosenPath == null)       p.chosenPath = new HashMap<>();
            if (p.tokens == null)           p.tokens = new HashMap<>();
            if (p.pathUpgrades == null)     p.pathUpgrades = new HashMap<>();
            if (p.abilityCooldowns == null) p.abilityCooldowns = new HashMap<>();
            if (p.missionProgress == null)  p.missionProgress = new HashMap<>();
            if (p.missionClaimed == null)   p.missionClaimed = new HashMap<>();
            return p;
        } catch (Exception ex) {
            return new SkillProfile();
        }
    }

    public void save(PlayerData data) {
        data.setSkillsData(GSON.toJson(this));
    }

    // ------------------------------------------------------------------
    // XP / Level
    // ------------------------------------------------------------------

    public int getXp(SkillCategory skill) {
        return xp.getOrDefault(skill.name(), 0);
    }

    public void addXp(SkillCategory skill, int amount) {
        xp.put(skill.name(), Math.max(0, getXp(skill) + amount));
    }

    public int getLevel(SkillCategory skill) {
        return SkillCategory.levelForXp(getXp(skill));
    }

    public Map<SkillCategory, Integer> getAllLevels() {
        Map<SkillCategory, Integer> map = new EnumMap<>(SkillCategory.class);
        for (SkillCategory s : SkillCategory.values()) map.put(s, getLevel(s));
        return map;
    }

    // ------------------------------------------------------------------
    // Path choice
    // ------------------------------------------------------------------

    public SkillPath getChosenPath(SkillCategory skill) {
        String name = chosenPath.get(skill.name());
        if (name == null) return null;
        try {
            return SkillPath.valueOf(name);
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    public boolean hasChosenPath(SkillCategory skill) {
        return getChosenPath(skill) != null;
    }

    /**
     * Sets the chosen path for a skill. Does not validate level — callers
     * (SkillManager) must check {@code getLevel(skill) >= PATH_CHOICE_LEVEL}.
     */
    public void setChosenPath(SkillPath path) {
        chosenPath.put(path.getSkill().name(), path.name());
    }

    public boolean needsPathChoice(SkillCategory skill) {
        return getLevel(skill) >= SkillCategory.PATH_CHOICE_LEVEL && !hasChosenPath(skill);
    }

    // ------------------------------------------------------------------
    // Skill tokens
    // ------------------------------------------------------------------

    public int getTokens(SkillCategory skill) {
        return tokens.getOrDefault(skill.name(), 0);
    }

    public void addTokens(SkillCategory skill, int amount) {
        tokens.put(skill.name(), Math.max(0, getTokens(skill) + amount));
    }

    public boolean spendTokens(SkillCategory skill, int amount) {
        int current = getTokens(skill);
        if (current < amount) return false;
        tokens.put(skill.name(), current - amount);
        return true;
    }

    // ------------------------------------------------------------------
    // Path upgrades (perk tree)
    // ------------------------------------------------------------------

    public static final int MAX_PATH_UPGRADE = 5;
    public static final int TOKEN_COST_PER_UPGRADE = 3;

    public int getPathUpgradeLevel(SkillPath path) {
        return pathUpgrades.getOrDefault(path.name(), 0);
    }

    public boolean canUpgradePath(SkillPath path) {
        return getPathUpgradeLevel(path) < MAX_PATH_UPGRADE;
    }

    /**
     * Attempts to spend tokens to increase a path's upgrade level by 1.
     * @return true if the upgrade succeeded
     */
    public boolean upgradePath(SkillPath path) {
        if (!canUpgradePath(path)) return false;
        if (!spendTokens(path.getSkill(), TOKEN_COST_PER_UPGRADE)) return false;
        pathUpgrades.put(path.name(), getPathUpgradeLevel(path) + 1);
        return true;
    }

    /** @return the multiplier bonus from path upgrades — +10% per upgrade level. */
    public double getPathUpgradeMultiplier(SkillPath path) {
        return 1.0 + (getPathUpgradeLevel(path) * 0.10);
    }

    // ------------------------------------------------------------------
    // Ability cooldowns
    // ------------------------------------------------------------------

    public long getLastAbilityUse(SkillCategory skill) {
        return abilityCooldowns.getOrDefault(skill.name(), 0L);
    }

    public void recordAbilityUse(SkillCategory skill) {
        abilityCooldowns.put(skill.name(), System.currentTimeMillis());
    }

    /** @return seconds remaining on cooldown, or 0 if ready. */
    public long getAbilityCooldownRemaining(SkillCategory skill, int cooldownSeconds) {
        long elapsed = (System.currentTimeMillis() - getLastAbilityUse(skill)) / 1000L;
        return Math.max(0, cooldownSeconds - elapsed);
    }

    // ------------------------------------------------------------------
    // Mission progress
    // ------------------------------------------------------------------

    public int getMissionProgress(SkillMissionType mission) {
        return missionProgress.getOrDefault(mission.name(), 0);
    }

    public void addMissionProgress(SkillMissionType mission, int amount) {
        if (isMissionComplete(mission)) return; // already done, don't overflow
        int updated = Math.min(mission.getTargetCount(), getMissionProgress(mission) + amount);
        missionProgress.put(mission.name(), updated);
    }

    public void resetMissionProgress(SkillMissionType mission) {
        missionProgress.put(mission.name(), 0);
        missionClaimed.put(mission.name(), false);
    }

    public boolean isMissionComplete(SkillMissionType mission) {
        return getMissionProgress(mission) >= mission.getTargetCount();
    }

    public boolean isMissionClaimed(SkillMissionType mission) {
        return missionClaimed.getOrDefault(mission.name(), false);
    }

    public void claimMission(SkillMissionType mission) {
        missionClaimed.put(mission.name(), true);
    }

    /** Resets progress for all death-sensitive missions (called on player death). */
    public void resetDeathSensitiveMissions() {
        for (SkillMissionType mission : SkillMissionType.values()) {
            if (mission.resetsOnDeath() && !isMissionClaimed(mission)) {
                missionProgress.put(mission.name(), 0);
            }
        }
    }
}
