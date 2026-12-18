package com.peropixel.sbskills.model;

import java.util.Map;

/**
 * One of three specialization paths a player chooses for a given
 * {@link SkillCategory} at level {@link SkillCategory#PATH_CHOICE_LEVEL}.
 *
 * <p>Each path defines a small set of named perk multipliers
 * ({@link #getPerks()}), interpreted by the relevant gameplay listener.
 * Perk strength scales with skill level via
 * {@link com.peropixel.sbskills.manager.SkillManager#getPathPerkValue}.</p>
 */
public enum SkillPath {

    // ------------------------------------------------------------------
    // MINING
    // ------------------------------------------------------------------
    ORE_EXTRACTOR(SkillCategory.MINING, "Ore Extractor", "💎",
            "More drops, rare gem chance, fortune boost.",
            perks("fortune_bonus", 0.30, "rare_gem_chance", 0.05, "drop_multiplier", 0.20)),
    CRUSHER(SkillCategory.MINING, "Crusher", "💥",
            "Break multiple blocks at once with faster mining.",
            perks("aoe_radius", 1.0, "mining_speed", 0.35, "aoe_chance", 0.25)),
    ALCHEMIST_MINER(SkillCategory.MINING, "Alchemist Miner", "🧪",
            "Chance to convert ores into special materials.",
            perks("conversion_chance", 0.12, "special_material_chance", 0.06, "xp_bonus", 0.15)),

    // ------------------------------------------------------------------
    // FARMING
    // ------------------------------------------------------------------
    GROWTH_MASTER(SkillCategory.FARMING, "Growth Master", "🌿",
            "Crops grow significantly faster.",
            perks("growth_speed", 0.40, "harvest_bonus", 0.10, "xp_bonus", 0.10)),
    RANCHER(SkillCategory.FARMING, "Rancher", "🐄",
            "Animal breeding and drops are boosted.",
            perks("breeding_speed", 0.35, "animal_drop_bonus", 0.25, "rare_drop_chance", 0.08)),
    MUTATOR(SkillCategory.FARMING, "Mutator", "🧬",
            "Chance for mutated crops with rare bonus loot.",
            perks("mutation_chance", 0.07, "mutation_value_bonus", 0.50, "xp_bonus", 0.12)),

    // ------------------------------------------------------------------
    // COMBAT
    // ------------------------------------------------------------------
    BERSERKER(SkillCategory.COMBAT, "Berserker", "🩸",
            "High damage output, reduced defense.",
            perks("damage_bonus", 0.30, "defense_penalty", 0.15, "lifesteal_chance", 0.10)),
    GUARDIAN(SkillCategory.COMBAT, "Guardian", "🛡",
            "Tanky build — high defense, steady damage.",
            perks("defense_bonus", 0.30, "damage_reduction", 0.20, "thorns_chance", 0.15)),
    SHADOW(SkillCategory.COMBAT, "Shadow", "☠",
            "Critical hits and brief invisibility on kill.",
            perks("crit_chance", 0.20, "crit_multiplier", 0.50, "invis_on_kill_chance", 0.10)),

    // ------------------------------------------------------------------
    // FORAGING
    // ------------------------------------------------------------------
    LUMBERJACK(SkillCategory.FORAGING, "Lumberjack", "🪵",
            "Chop entire trees instantly with bonus wood.",
            perks("tree_fell_chance", 0.20, "wood_bonus", 0.30, "chop_speed", 0.25)),
    NATURALIST(SkillCategory.FORAGING, "Naturalist", "🍃",
            "Rare sapling and foliage drop chance, faster sapling growth.",
            perks("rare_sapling_chance", 0.10, "sapling_growth_speed", 0.30, "xp_bonus", 0.12)),
    TRAPPER(SkillCategory.FORAGING, "Trapper", "🦊",
            "Bonus loot from forest mobs and hidden treasure chance.",
            perks("forest_mob_loot_bonus", 0.25, "hidden_treasure_chance", 0.06, "xp_bonus", 0.10)),

    // ------------------------------------------------------------------
    // FISHING
    // ------------------------------------------------------------------
    DEEP_DIVER(SkillCategory.FISHING, "Deep Diver", "🌊",
            "Higher chance of rare and treasure catches.",
            perks("treasure_chance", 0.10, "rare_fish_chance", 0.15, "catch_speed", 0.20)),
    MONSTER_HUNTER(SkillCategory.FISHING, "Monster Hunter", "🦈",
            "Sea monster catches give bonus combat XP and loot.",
            perks("sea_monster_chance", 0.15, "monster_loot_bonus", 0.35, "combat_xp_bonus", 0.20)),
    MERCHANT_ANGLER(SkillCategory.FISHING, "Merchant Angler", "🪙",
            "Catches sell for more, occasional bonus coin drops.",
            perks("sell_price_bonus", 0.25, "bonus_coin_chance", 0.12, "xp_bonus", 0.10));

    private final SkillCategory skill;
    private final String displayName;
    private final String icon;
    private final String description;
    private final Map<String, Double> perks;

    SkillPath(SkillCategory skill, String displayName, String icon,
              String description, Map<String, Double> perks) {
        this.skill       = skill;
        this.displayName = displayName;
        this.icon        = icon;
        this.description = description;
        this.perks       = perks;
    }

    public SkillCategory getSkill()    { return skill; }
    public String getDisplayName()     { return displayName; }
    public String getIcon()            { return icon; }
    public String getDescription()     { return description; }
    public Map<String, Double> getPerks() { return perks; }

    /** @return the base value of a named perk, or 0.0 if this path doesn't have it. */
    public double getPerkBase(String perkKey) {
        return perks.getOrDefault(perkKey, 0.0);
    }

    /** @return all three paths belonging to the given skill, in declaration order. */
    public static SkillPath[] pathsFor(SkillCategory skill) {
        return java.util.Arrays.stream(values())
                .filter(p -> p.skill == skill)
                .toArray(SkillPath[]::new);
    }

    private static Map<String, Double> perks(Object... kv) {
        Map<String, Double> map = new java.util.LinkedHashMap<>();
        for (int i = 0; i < kv.length; i += 2) {
            map.put((String) kv[i], (Double) kv[i + 1]);
        }
        return map;
    }
}
