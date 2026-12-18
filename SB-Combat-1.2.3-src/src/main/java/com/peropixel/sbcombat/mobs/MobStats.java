package com.peropixel.sbcombat.mobs;

/**
 * Immutable calculated stats for a CustomMob at a given level/tier/difficulty.
 * Produced by the LevelEngine — never modify directly.
 */
public class MobStats {
    private final double maxHealth, damage, defense, magicResistance;
    private final double knockbackResistance, critResistance;
    private final double movementSpeed, attackSpeed;
    private final double detectionRange, attackRange;
    private final int level;
    private final MobTier tier;
    private final MobDifficulty difficulty;

    public MobStats(Builder b) {
        maxHealth=b.maxHealth; damage=b.damage; defense=b.defense;
        magicResistance=b.magicResistance; knockbackResistance=b.knockbackResistance;
        critResistance=b.critResistance; movementSpeed=b.movementSpeed;
        attackSpeed=b.attackSpeed; detectionRange=b.detectionRange;
        attackRange=b.attackRange; level=b.level; tier=b.tier; difficulty=b.difficulty;
    }

    public double getMaxHealth()          { return maxHealth; }
    public double getDamage()             { return damage; }
    public double getDefense()            { return defense; }
    public double getMagicResistance()    { return magicResistance; }
    public double getKnockbackResistance(){ return knockbackResistance; }
    public double getCritResistance()     { return critResistance; }
    public double getMovementSpeed()      { return movementSpeed; }
    public double getAttackSpeed()        { return attackSpeed; }
    public double getDetectionRange()     { return detectionRange; }
    public double getAttackRange()        { return attackRange; }
    public int getLevel()                 { return level; }
    public MobTier getTier()              { return tier; }
    public MobDifficulty getDifficulty()  { return difficulty; }

    public static Builder builder() { return new Builder(); }

    public static class Builder {
        double maxHealth=100, damage=10, defense=5, magicResistance=5;
        double knockbackResistance=0, critResistance=0;
        double movementSpeed=0.23, attackSpeed=1.0;
        double detectionRange=16, attackRange=2.0;
        int level=1; MobTier tier=MobTier.COMMON; MobDifficulty difficulty=MobDifficulty.NORMAL;

        public Builder maxHealth(double v)          { maxHealth=v; return this; }
        public Builder damage(double v)             { damage=v; return this; }
        public Builder defense(double v)            { defense=v; return this; }
        public Builder magicResistance(double v)    { magicResistance=v; return this; }
        public Builder knockbackResistance(double v){ knockbackResistance=v; return this; }
        public Builder critResistance(double v)     { critResistance=v; return this; }
        public Builder movementSpeed(double v)      { movementSpeed=v; return this; }
        public Builder attackSpeed(double v)        { attackSpeed=v; return this; }
        public Builder detectionRange(double v)     { detectionRange=v; return this; }
        public Builder attackRange(double v)        { attackRange=v; return this; }
        public Builder level(int v)                 { level=v; return this; }
        public Builder tier(MobTier v)              { tier=v; return this; }
        public Builder difficulty(MobDifficulty v)  { difficulty=v; return this; }
        public MobStats build()                     { return new MobStats(this); }
    }
}
