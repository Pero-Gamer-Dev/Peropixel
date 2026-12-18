package com.peropixel.sbcombat.mobs;

import org.bukkit.entity.EntityType;
import java.util.*;

/**
 * Reusable base definition for a class of mobs.
 * CustomMob instances inherit from a template and override with level/tier/difficulty scaling.
 *
 * Stat growth formulas:
 *   health  = baseHealth  × (1 + level × healthGrowth)  × tierMult × diffMult
 *   damage  = baseDamage  × (1 + level × damageGrowth)  × tierMult × diffMult
 *   defense = baseDefense + level × defenseGrowth        × tierMult × diffMult
 */
public class MobTemplate {

    private final String templateId;
    private final EntityType entityType;

    // Base stats
    private final double baseHealth, baseDamage, baseDefense, baseMagicResist;
    private final double baseSpeed, baseAttackSpeed;
    private final double baseDetectionRange, baseAttackRange;
    private final double baseKnockbackResist, baseCritResist;

    // Growth per level
    private final double healthGrowth, damageGrowth, defenseGrowth;

    // Allowed tiers + difficulties
    private final Set<MobTier> allowedTiers;
    private final List<String> defaultAbilityIds;
    private final boolean canFly;
    private final boolean isUndead;

    public MobTemplate(Builder b) {
        templateId=b.templateId; entityType=b.entityType;
        baseHealth=b.baseHealth; baseDamage=b.baseDamage; baseDefense=b.baseDefense;
        baseMagicResist=b.baseMagicResist; baseSpeed=b.baseSpeed;
        baseAttackSpeed=b.baseAttackSpeed; baseDetectionRange=b.baseDetectionRange;
        baseAttackRange=b.baseAttackRange; baseKnockbackResist=b.baseKnockbackResist;
        baseCritResist=b.baseCritResist; healthGrowth=b.healthGrowth;
        damageGrowth=b.damageGrowth; defenseGrowth=b.defenseGrowth;
        allowedTiers=b.allowedTiers; defaultAbilityIds=b.defaultAbilityIds;
        canFly=b.canFly; isUndead=b.isUndead;
    }

    /** Compute final MobStats for a given level/tier/difficulty combo. */
    public MobStats computeStats(int level, MobTier tier, MobDifficulty diff) {
        double hp  = baseHealth  * (1 + level * healthGrowth)  * tier.getHealthMult()  * diff.getHealthMult();
        double dmg = baseDamage  * (1 + level * damageGrowth)  * tier.getDamageMult()  * diff.getDamageMult();
        double def = (baseDefense + level * defenseGrowth)     * tier.getDefenseMult() * diff.getDefenseMult();
        double spd = baseSpeed * diff.getSpeedMult();
        return MobStats.builder()
            .maxHealth(Math.max(1, hp)).damage(Math.max(1, dmg))
            .defense(Math.max(0, def)).magicResistance(baseMagicResist)
            .knockbackResistance(baseKnockbackResist).critResistance(baseCritResist)
            .movementSpeed(Math.min(1.0, spd)).attackSpeed(baseAttackSpeed)
            .detectionRange(baseDetectionRange).attackRange(baseAttackRange)
            .level(level).tier(tier).difficulty(diff).build();
    }

    public String getTemplateId()          { return templateId; }
    public EntityType getEntityType()      { return entityType; }
    public double getBaseHealth()          { return baseHealth; }
    public double getBaseDamage()          { return baseDamage; }
    public boolean canFly()                { return canFly; }
    public boolean isUndead()              { return isUndead; }
    public List<String> getDefaultAbilities(){ return defaultAbilityIds; }
    public Set<MobTier> getAllowedTiers()  { return allowedTiers; }

    public static Builder builder(String id, EntityType type) { return new Builder(id, type); }

    public static class Builder {
        String templateId; EntityType entityType;
        double baseHealth=100, baseDamage=10, baseDefense=5, baseMagicResist=5;
        double baseSpeed=0.23, baseAttackSpeed=1.0;
        double baseDetectionRange=16, baseAttackRange=2.0;
        double baseKnockbackResist=0, baseCritResist=0;
        double healthGrowth=0.15, damageGrowth=0.10, defenseGrowth=0.5;
        Set<MobTier> allowedTiers = EnumSet.allOf(MobTier.class);
        List<String> defaultAbilityIds = new ArrayList<>();
        boolean canFly=false, isUndead=false;

        Builder(String id, EntityType t){ templateId=id; entityType=t; }
        public Builder baseHealth(double v)         { baseHealth=v; return this; }
        public Builder baseDamage(double v)         { baseDamage=v; return this; }
        public Builder baseDefense(double v)        { baseDefense=v; return this; }
        public Builder baseMagicResist(double v)    { baseMagicResist=v; return this; }
        public Builder baseSpeed(double v)          { baseSpeed=v; return this; }
        public Builder baseAttackSpeed(double v)    { baseAttackSpeed=v; return this; }
        public Builder detectionRange(double v)     { baseDetectionRange=v; return this; }
        public Builder baseDetectionRange(double v) { baseDetectionRange=v; return this; }
        public Builder attackRange(double v)        { baseAttackRange=v; return this; }
        public Builder baseAttackRange(double v)    { baseAttackRange=v; return this; }
        public Builder knockbackResist(double v)    { baseKnockbackResist=v; return this; }
        public Builder baseKnockbackResist(double v){ baseKnockbackResist=v; return this; }
        public Builder critResist(double v)         { baseCritResist=v; return this; }
        public Builder baseCritResist(double v)     { baseCritResist=v; return this; }
        public Builder healthGrowth(double v)       { healthGrowth=v; return this; }
        public Builder damageGrowth(double v)       { damageGrowth=v; return this; }
        public Builder defenseGrowth(double v)      { defenseGrowth=v; return this; }
        public Builder allowedTiers(MobTier... t)   { allowedTiers=EnumSet.copyOf(Set.of(t)); return this; }
        public Builder abilities(String... ids)     { defaultAbilityIds.addAll(List.of(ids)); return this; }
        public Builder canFly()                     { canFly=true; return this; }
        public Builder undead()                     { isUndead=true; return this; }
        public MobTemplate build()                  { return new MobTemplate(this); }
    }
}
