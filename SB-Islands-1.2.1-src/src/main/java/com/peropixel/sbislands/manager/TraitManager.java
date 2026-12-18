package com.peropixel.sbislands.manager;

import com.peropixel.sbcore.api.IslandData;
import com.peropixel.sbislands.SBIslands;
import com.peropixel.sbislands.model.IslandProfile;
import com.peropixel.sbislands.model.IslandTrait;
import com.peropixel.sbislands.model.SkillType;

import java.util.Random;
import java.util.UUID;

/**
 * Applies island trait effects at runtime.
 *
 * <p>The core rule is: every trait effect = baseMagnitude × tier multiplier,
 * where tier is determined by the island's current level (tier 1 → 0–9,
 * tier 2 → 10–24, tier 3 → 25+). Traits also provide a synergy bonus to
 * their matching {@link SkillType}.</p>
 *
 * <p>Examples of where other listeners/managers call back here:</p>
 * <ul>
 *   <li>{@code IslandListener#onBlockGrow} → {@link #applyFarmingBonus(UUID, double)}</li>
 *   <li>{@code IslandListener#onEntityDeath} → {@link #applyLootBonus(UUID, int)}</li>
 *   <li>{@code IslandListener#onEntityDamage} → {@link #applyDamageMultiplier(UUID, double, boolean)}</li>
 *   <li>{@code SkillManager#getEffectMultiplier} → {@link #getSkillSynergyBonus(UUID, SkillType)}</li>
 * </ul>
 */
public class TraitManager {

    private final SBIslands plugin;
    private final IslandManager islandManager;
    private final Random random = new Random();

    /** Synergy bonus added to a skill's multiplier when trait matches (flat per-level). */
    private static final double SYNERGY_BONUS_PER_TIER = 0.05; // +5% per trait tier

    public TraitManager(SBIslands plugin, IslandManager islandManager) {
        this.plugin = plugin;
        this.islandManager = islandManager;
    }

    // ------------------------------------------------------------------
    // Trait retrieval
    // ------------------------------------------------------------------

    public IslandTrait getTraitFor(UUID playerUuid) {
        IslandProfile profile = islandManager.getProfileForPlayer(playerUuid);
        return profile != null ? profile.getTrait() : null;
    }

    private int getIslandLevel(UUID playerUuid) {
        IslandProfile profile = islandManager.getProfileForPlayer(playerUuid);
        return profile != null ? profile.getIslandLevel() : 1;
    }

    // ------------------------------------------------------------------
    // Farming Boost
    // ------------------------------------------------------------------

    /**
     * @param playerUuid a player on the island
     * @param baseDuration the unmodified crop growth tick duration
     * @return the modified duration (lower = faster)
     */
    public double applyFarmingBonus(UUID playerUuid, double baseDuration) {
        IslandTrait trait = getTraitFor(playerUuid);
        if (trait != IslandTrait.FARMING_BOOST) return baseDuration;

        int level = getIslandLevel(playerUuid);
        double magnitude = trait.getEffectiveMagnitude(level);
        return baseDuration * (1.0 - magnitude);
    }

    /**
     * @return true if the harvest event should produce an extra drop (bonus
     * harvest chance from {@code FARMING_BOOST}).
     */
    public boolean rollBonusHarvest(UUID playerUuid) {
        IslandTrait trait = getTraitFor(playerUuid);
        if (trait != IslandTrait.FARMING_BOOST) return false;
        double magnitude = trait.getEffectiveMagnitude(getIslandLevel(playerUuid));
        return random.nextDouble() < magnitude;
    }

    // ------------------------------------------------------------------
    // Lucky Drops
    // ------------------------------------------------------------------

    /**
     * @param originalAmount original drop amount
     * @return potentially increased drop amount (1 extra per successful roll)
     */
    public int applyLootBonus(UUID playerUuid, int originalAmount) {
        IslandTrait trait = getTraitFor(playerUuid);
        if (trait != IslandTrait.LUCKY_DROPS) return originalAmount;
        double magnitude = trait.getEffectiveMagnitude(getIslandLevel(playerUuid));
        int bonus = 0;
        for (int i = 0; i < originalAmount; i++) {
            if (random.nextDouble() < magnitude) bonus++;
        }
        return originalAmount + bonus;
    }

    // ------------------------------------------------------------------
    // Aggressive Mobs (boosts mob spawn rate AND loot AND mob damage)
    // ------------------------------------------------------------------

    /** @return modified spawn delay (lower = faster). */
    public long applyMobSpawnBonus(UUID playerUuid, long baseDelay) {
        IslandTrait trait = getTraitFor(playerUuid);
        if (trait != IslandTrait.AGGRESSIVE_MOBS) return baseDelay;
        double magnitude = trait.getEffectiveMagnitude(getIslandLevel(playerUuid));
        return (long) (baseDelay * (1.0 - magnitude));
    }

    /**
     * Applies aggressive mob loot and damage modifiers.
     *
     * @param isAttackDamage if true, scales mob-→-player damage; if false,
     *                       scales mob loot quantity
     */
    public double applyDamageMultiplier(UUID playerUuid, double base, boolean isAttackDamage) {
        IslandTrait trait = getTraitFor(playerUuid);
        if (trait != IslandTrait.AGGRESSIVE_MOBS) return base;
        double magnitude = trait.getEffectiveMagnitude(getIslandLevel(playerUuid));
        return base * (1.0 + magnitude);
    }

    // ------------------------------------------------------------------
    // Defensive Buffs
    // ------------------------------------------------------------------

    /** @return modified incoming damage (reduced by defensive buff). */
    public double applyDefensiveReduction(UUID playerUuid, double incomingDamage) {
        IslandTrait trait = getTraitFor(playerUuid);
        if (trait != IslandTrait.DEFENSIVE_BUFFS) return incomingDamage;
        double magnitude = trait.getEffectiveMagnitude(getIslandLevel(playerUuid));
        return incomingDamage * (1.0 - magnitude);
    }

    // ------------------------------------------------------------------
    // Mining Haste
    // ------------------------------------------------------------------

    /** @return true if an extra ore drop should be generated. */
    public boolean rollBonusOre(UUID playerUuid) {
        IslandTrait trait = getTraitFor(playerUuid);
        if (trait != IslandTrait.MINING_HASTE) return false;
        double magnitude = trait.getEffectiveMagnitude(getIslandLevel(playerUuid));
        return random.nextDouble() < magnitude;
    }

    // ------------------------------------------------------------------
    // Generous Spawns (build limit boost — queried by BuildLimitManager)
    // ------------------------------------------------------------------

    /**
     * @return a multiplier applied on top of the normal build limit for
     * the given island (1.0 + trait magnitude, or 1.0 if trait doesn't
     * apply).
     */
    public double getBuildLimitBonus(UUID ownerUuid) {
        IslandTrait trait = getTraitFor(ownerUuid);
        if (trait != IslandTrait.GENEROUS_SPAWNS) return 1.0;
        double magnitude = trait.getEffectiveMagnitude(getIslandLevel(ownerUuid));
        return 1.0 + magnitude;
    }

    // ------------------------------------------------------------------
    // Trait ↔ skill synergy
    // ------------------------------------------------------------------

    /**
     * Extra multiplier added to a skill's effectiveness when the island's
     * trait matches that skill's synergy.
     *
     * @param playerUuid any member of the island
     * @param skill the skill to check
     * @return additional multiplier (e.g. {@code 0.10} for a +10% extra)
     */
    public double getSkillSynergyBonus(UUID playerUuid, SkillType skill) {
        IslandTrait trait = getTraitFor(playerUuid);
        if (trait == null || trait.getSynergySkill() != skill) return 0.0;
        int tier = IslandTrait.tierForLevel(getIslandLevel(playerUuid));
        return tier * SYNERGY_BONUS_PER_TIER;
    }

    // ------------------------------------------------------------------
    // Reroll
    // ------------------------------------------------------------------

    /**
     * Rerolls the island trait for the player's island, consuming one
     * reroll token.
     *
     * @return the new trait, or {@code null} if the player has no island or
     * no tokens.
     */
    public IslandTrait rerollTrait(UUID playerUuid) {
        IslandData island = islandManager.getIslandDataForPlayer(playerUuid);
        if (island == null) return null;

        IslandProfile profile = IslandProfile.from(island);
        if (!profile.spendRerollToken()) return null;

        IslandTrait current = profile.getTrait();
        IslandTrait[] traits = IslandTrait.values();
        IslandTrait newTrait;
        do {
            newTrait = traits[random.nextInt(traits.length)];
        } while (newTrait == current && traits.length > 1);

        profile.setTrait(newTrait);
        profile.save(island);
        islandManager.saveIsland(island);
        return newTrait;
    }
}
