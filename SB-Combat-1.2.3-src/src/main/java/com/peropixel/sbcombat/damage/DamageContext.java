package com.peropixel.sbcombat.damage;

import com.peropixel.sbcombat.mobs.CustomMob;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;

/** Immutable snapshot of a single damage event before resolution. */
public class DamageContext {
    private final LivingEntity attacker;   // may be null (environmental)
    private final LivingEntity target;
    private final Player attackerPlayer;  // non-null if player is attacker
    private final CustomMob attackerMob;  // non-null if custom mob is attacker
    private final CustomMob targetMob;    // non-null if target is custom mob
    private final double rawDamage;
    private final DamageType damageType;
    private final boolean isAbilityDamage;
    private final boolean isMeleeDamage;
    private final String abilityId;       // null if not ability

    private DamageContext(Builder b) {
        attacker=b.attacker; target=b.target; attackerPlayer=b.attackerPlayer;
        attackerMob=b.attackerMob; targetMob=b.targetMob; rawDamage=b.rawDamage;
        damageType=b.damageType; isAbilityDamage=b.isAbilityDamage;
        isMeleeDamage=b.isMeleeDamage; abilityId=b.abilityId;
    }

    public LivingEntity getAttacker()      { return attacker; }
    public LivingEntity getTarget()        { return target; }
    public Player getAttackerPlayer()      { return attackerPlayer; }
    public CustomMob getAttackerMob()      { return attackerMob; }
    public CustomMob getTargetMob()        { return targetMob; }
    public double getRawDamage()           { return rawDamage; }
    public DamageType getDamageType()      { return damageType; }
    public boolean isAbilityDamage()       { return isAbilityDamage; }
    public boolean isMeleeDamage()         { return isMeleeDamage; }
    public String getAbilityId()           { return abilityId; }
    public boolean isPlayerAttacker()      { return attackerPlayer != null; }
    public boolean isMobAttacker()         { return attackerMob != null; }
    public boolean isTargetCustomMob()     { return targetMob != null; }

    public static Builder builder(LivingEntity target, double rawDamage, DamageType type) {
        return new Builder(target, rawDamage, type);
    }

    public static class Builder {
        LivingEntity attacker, target;
        Player attackerPlayer; CustomMob attackerMob, targetMob;
        double rawDamage; DamageType damageType;
        boolean isAbilityDamage, isMeleeDamage=true;
        String abilityId;

        Builder(LivingEntity target, double raw, DamageType type){ this.target=target; rawDamage=raw; damageType=type; }
        public Builder attacker(LivingEntity a)     { attacker=a; return this; }
        public Builder attackerPlayer(Player p)     { attackerPlayer=p; attacker=p; return this; }
        public Builder attackerMob(CustomMob m)     { attackerMob=m; return this; }
        public Builder targetMob(CustomMob m)       { targetMob=m; return this; }
        public Builder ability(String id)           { abilityId=id; isAbilityDamage=true; isMeleeDamage=false; return this; }
        public Builder ranged()                     { isMeleeDamage=false; return this; }
        public DamageContext build()                { return new DamageContext(this); }
    }
}
