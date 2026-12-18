package com.peropixel.sbenchanting.model;

import org.bukkit.Material;
import java.util.*;

/**
 * Immutable definition of a custom enchant type.
 * Instances loaded by EnchantRegistry on startup.
 */
public final class EnchantDefinition {

    private final String enchantId;
    private final String displayName;
    private final String description;
    private final EnchantType type;
    private final int maxLevel;            // normal cap (e.g. 10)
    private final int overEnchantMaxLevel; // over-enchant cap (e.g. 50)
    private final double baseSuccessRate;  // 0.0 - 1.0 at level 1
    private final double baseStatValue;    // stat bonus per level (for STAT type)
    private final String targetStat;       // ItemStat name (for STAT type), null for ABILITY/SPECIAL
    private final String abilityId;        // ItemAbility id (for ABILITY type), null for STAT
    private final ScalingFormula formula;
    private final Map<Material, Integer> requiredMaterials; // per enchant attempt
    private final List<String> incompatibleWith;   // enchant IDs that conflict
    private final List<String> synergyWith;        // enchant IDs that synergize
    private final String synergyAbilityId;         // unlocked when synergy pair both present
    private final String itemTypeRestriction;      // "WEAPON","TOOL","ARMOR", or null (any)
    private final String rarityMinimum;            // minimum item rarity required, or null
    private final double failurePenalty;           // 0.0 = no penalty on fail; 1.0 = remove level
    private final boolean allowOverEnchant;

    public EnchantDefinition(Builder b) {
        enchantId          = b.enchantId;
        displayName        = b.displayName;
        description        = b.description;
        type               = b.type;
        maxLevel           = b.maxLevel;
        overEnchantMaxLevel= b.overEnchantMaxLevel;
        baseSuccessRate    = b.baseSuccessRate;
        baseStatValue      = b.baseStatValue;
        targetStat         = b.targetStat;
        abilityId          = b.abilityId;
        formula            = b.formula;
        requiredMaterials  = Collections.unmodifiableMap(b.requiredMaterials);
        incompatibleWith   = Collections.unmodifiableList(b.incompatibleWith);
        synergyWith        = Collections.unmodifiableList(b.synergyWith);
        synergyAbilityId   = b.synergyAbilityId;
        itemTypeRestriction= b.itemTypeRestriction;
        rarityMinimum      = b.rarityMinimum;
        failurePenalty     = b.failurePenalty;
        allowOverEnchant   = b.allowOverEnchant;
    }

    // --- Getters ---
    public String getEnchantId()            { return enchantId; }
    public String getDisplayName()          { return displayName; }
    public String getDescription()          { return description; }
    public EnchantType getType()            { return type; }
    public int getMaxLevel()                { return maxLevel; }
    public int getOverEnchantMaxLevel()     { return overEnchantMaxLevel; }
    public double getBaseSuccessRate()      { return baseSuccessRate; }
    public String getTargetStat()           { return targetStat; }
    public String getAbilityId()            { return abilityId; }
    public ScalingFormula getFormula()      { return formula; }
    public Map<Material, Integer> getRequiredMaterials() { return requiredMaterials; }
    public List<String> getIncompatibleWith() { return incompatibleWith; }
    public List<String> getSynergyWith()    { return synergyWith; }
    public String getSynergyAbilityId()     { return synergyAbilityId; }
    public String getItemTypeRestriction()  { return itemTypeRestriction; }
    public String getRarityMinimum()        { return rarityMinimum; }
    public double getFailurePenalty()       { return failurePenalty; }
    public boolean isAllowOverEnchant()     { return allowOverEnchant; }

    public double getStatValueAtLevel(int level) {
        return formula.calculate(baseStatValue, level, 1.0);
    }

    public double getSuccessRateAtLevel(int level) {
        // Each level reduces base success by 5%
        return Math.max(0.05, baseSuccessRate - (level - 1) * 0.05);
    }

    public static Builder builder(String id) { return new Builder(id); }

    public static class Builder {
        String enchantId, displayName, description, targetStat, abilityId,
               synergyAbilityId, itemTypeRestriction, rarityMinimum;
        EnchantType type = EnchantType.STAT;
        int maxLevel = 10, overEnchantMaxLevel = 50;
        double baseSuccessRate = 0.80, baseStatValue = 5.0, failurePenalty = 0.0;
        ScalingFormula formula = ScalingFormula.LINEAR;
        Map<Material,Integer> requiredMaterials = new LinkedHashMap<>();
        List<String> incompatibleWith = new ArrayList<>(), synergyWith = new ArrayList<>();
        boolean allowOverEnchant = true;

        Builder(String id) { this.enchantId = id; }
        public Builder name(String n)               { displayName = n; return this; }
        public Builder desc(String d)               { description = d; return this; }
        public Builder type(EnchantType t)          { type = t; return this; }
        public Builder maxLevel(int m)              { maxLevel = m; return this; }
        public Builder overMax(int m)               { overEnchantMaxLevel = m; return this; }
        public Builder successRate(double r)        { baseSuccessRate = r; return this; }
        public Builder statValue(double v)          { baseStatValue = v; return this; }
        public Builder stat(String s)               { targetStat = s; return this; }
        public Builder ability(String a)            { abilityId = a; type = EnchantType.ABILITY; return this; }
        public Builder formula(ScalingFormula f)    { formula = f; return this; }
        public Builder material(Material m, int qty){ requiredMaterials.put(m, qty); return this; }
        public Builder incompatible(String... ids)  { incompatibleWith.addAll(List.of(ids)); return this; }
        public Builder synergy(String id, String abilId){ synergyWith.add(id); synergyAbilityId = abilId; return this; }
        public Builder restrict(String type)        { itemTypeRestriction = type; return this; }
        public Builder minRarity(String r)          { rarityMinimum = r; return this; }
        public Builder penalty(double p)            { failurePenalty = p; return this; }
        public Builder noOverEnchant()              { allowOverEnchant = false; return this; }
        public EnchantDefinition build()            { return new EnchantDefinition(this); }
    }
}
