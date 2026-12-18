package com.peropixel.sbislands.model;

import org.bukkit.Material;

import java.util.EnumMap;
import java.util.Map;

/**
 * The island type chosen at creation time via the island creation GUI.
 *
 * <p>Each type provides a real gameplay bonus (not just a different
 * starter platform): a boosted XP multiplier for one {@link SkillType}, plus
 * a matching gameplay multiplier (crop growth for Farming-leaning types,
 * mob loot for Combat-leaning types, etc.). See
 * {@link #getSkillXpMultiplier(SkillType)}, {@link #getCropGrowthMultiplier()}
 * and {@link #getMobLootMultiplier()}.</p>
 */
public enum IslandType {

    NORMAL(
            "Normal",
            Material.GRASS_BLOCK,
            "A balanced island with a small bonus to all skills - " +
                    "great for players who don't want to specialize early.",
            allSkills(1.10), 1.0, 1.0
    ),
    JUNGLE(
            "Jungle",
            Material.JUNGLE_SAPLING,
            "Lush and humid - crops grow faster and Farming XP is boosted.",
            skillOnly(SkillType.FARMING, 1.25), 1.20, 1.0
    ),
    SNOWY(
            "Snowy",
            Material.SNOW_BLOCK,
            "A frozen tundra - hostile mobs hit harder but drop more loot, " +
                    "and Combat XP is boosted.",
            skillOnly(SkillType.COMBAT, 1.25), 1.0, 1.20
    ),
    DESERT(
            "Desert",
            Material.SAND,
            "Sun-baked sand and stone - ores are easier to find and Mining " +
                    "XP is boosted.",
            skillOnly(SkillType.MINING, 1.25), 1.0, 1.0
    );

    private final String displayName;
    private final Material icon;
    private final String description;
    private final Map<SkillType, Double> skillXpMultipliers;
    private final double cropGrowthMultiplier;
    private final double mobLootMultiplier;

    IslandType(String displayName, Material icon, String description,
               Map<SkillType, Double> skillXpMultipliers,
               double cropGrowthMultiplier, double mobLootMultiplier) {
        this.displayName = displayName;
        this.icon = icon;
        this.description = description;
        this.skillXpMultipliers = skillXpMultipliers;
        this.cropGrowthMultiplier = cropGrowthMultiplier;
        this.mobLootMultiplier = mobLootMultiplier;
    }

    public String getDisplayName() {
        return displayName;
    }

    public Material getIcon() {
        return icon;
    }

    public String getDescription() {
        return description;
    }

    /**
     * @return the XP multiplier this island type grants for the given
     * skill (e.g. {@code 1.25} for Jungle + Farming). Defaults to
     * {@code 1.0} for skills not specifically boosted.
     */
    public double getSkillXpMultiplier(SkillType skill) {
        return skillXpMultipliers.getOrDefault(skill, 1.0);
    }

    /**
     * @return the multiplier applied to crop growth speed on this island
     * type (DESERT &amp; SNOWY are not crop-focused, so this is {@code 1.0}
     * for them).
     */
    public double getCropGrowthMultiplier() {
        return cropGrowthMultiplier;
    }

    /**
     * @return the multiplier applied to mob loot quantity/quality on this
     * island type.
     */
    public double getMobLootMultiplier() {
        return mobLootMultiplier;
    }

    private static Map<SkillType, Double> allSkills(double multiplier) {
        Map<SkillType, Double> map = new EnumMap<>(SkillType.class);
        for (SkillType skill : SkillType.values()) {
            map.put(skill, multiplier);
        }
        return map;
    }

    private static Map<SkillType, Double> skillOnly(SkillType skill, double multiplier) {
        Map<SkillType, Double> map = new EnumMap<>(SkillType.class);
        map.put(skill, multiplier);
        return map;
    }
}
