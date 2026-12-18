package com.peropixel.sbislands.model;

/**
 * A randomly-assigned trait that gives an island a unique gameplay quirk.
 *
 * <p>Every island is assigned one trait at creation time. Traits
 * <b>evolve</b> through 3 tiers as the island levels up (see
 * {@link #tierForLevel(int)}), with tier 2 roughly doubling the tier-1
 * effect and tier 3 tripling it ({@link #magnitudeForTier(int)}).</p>
 *
 * <p>Each trait also has a "synergy" {@link SkillType} - while this trait is
 * active, that skill's effect multiplier gets an extra boost
 * (see {@code TraitManager#getSkillSynergyBonus}), representing the trait
 * and skill tree reinforcing each other.</p>
 *
 * <p>{@code /is reroll} replaces an island's trait with a new random one
 * (excluding its current trait). Trait reroll tokens are a rare drop from
 * Treasure Events.</p>
 */
public enum IslandTrait {

    FARMING_BOOST(
            "Farming Boost",
            "Crops grow faster and have a chance to yield bonus produce.",
            SkillType.FARMING,
            0.15 // tier 1: +15% crop growth speed & +15% bonus-harvest chance
    ),
    LUCKY_DROPS(
            "Lucky Drops",
            "Blocks and mobs have an increased chance to drop bonus loot.",
            SkillType.MINING,
            0.10 // tier 1: +10% chance of an extra drop
    ),
    AGGRESSIVE_MOBS(
            "Aggressive Mobs",
            "Hostile mobs spawn more often and drop more loot, but hit harder.",
            SkillType.COMBAT,
            0.20 // tier 1: +20% hostile spawn rate, mob loot & mob damage
    ),
    DEFENSIVE_BUFFS(
            "Defensive Buffs",
            "Members take less damage and regenerate health faster.",
            SkillType.COMBAT,
            0.10 // tier 1: -10% incoming damage, +10% regen
    ),
    MINING_HASTE(
            "Mining Haste",
            "Mining is faster and has a chance to yield bonus ore.",
            SkillType.MINING,
            0.15 // tier 1: +15% mining speed (Haste-like) & +15% bonus-ore chance
    ),
    GENEROUS_SPAWNS(
            "Generous Spawns",
            "Passive mob breeding is more effective and build limits are higher.",
            SkillType.UTILITY,
            0.20 // tier 1: +20% to passive-mob & storage build limits
    );

    private final String displayName;
    private final String description;
    private final SkillType synergySkill;
    private final double baseMagnitude;

    IslandTrait(String displayName, String description, SkillType synergySkill, double baseMagnitude) {
        this.displayName = displayName;
        this.description = description;
        this.synergySkill = synergySkill;
        this.baseMagnitude = baseMagnitude;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getDescription() {
        return description;
    }

    /**
     * @return the {@link SkillType} that this trait synergizes with - that
     * skill's effect multiplier gets an extra bonus while this trait is
     * active.
     */
    public SkillType getSynergySkill() {
        return synergySkill;
    }

    /**
     * @return the tier-1 strength of this trait's effect, e.g.
     * {@code 0.15} for a +15% bonus. Multiply by
     * {@link #magnitudeForTier(int)} to get the effective strength at a
     * given tier.
     */
    public double getBaseMagnitude() {
        return baseMagnitude;
    }

    /**
     * @return the trait tier (1-3) for the given island level. Tier 2
     * unlocks at level 10, tier 3 at level 25.
     */
    public static int tierForLevel(int islandLevel) {
        if (islandLevel >= 25) {
            return 3;
        }
        if (islandLevel >= 10) {
            return 2;
        }
        return 1;
    }

    /**
     * @return the magnitude multiplier for a given tier: {@code 1.0} for
     * tier 1, {@code 2.0} for tier 2, {@code 3.0} for tier 3.
     */
    public static double magnitudeForTier(int tier) {
        return Math.max(1, Math.min(tier, 3));
    }

    /**
     * @return this trait's effective magnitude (base * tier multiplier) for
     * the given island level, e.g. {@code FARMING_BOOST} at level 25 ->
     * {@code 0.15 * 3.0 = 0.45} (a +45% bonus).
     */
    public double getEffectiveMagnitude(int islandLevel) {
        return baseMagnitude * magnitudeForTier(tierForLevel(islandLevel));
    }
}
