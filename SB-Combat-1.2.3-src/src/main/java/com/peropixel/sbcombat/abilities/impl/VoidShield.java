package com.peropixel.sbcombat.abilities.impl;
import com.peropixel.sbcombat.SBCombat;
import com.peropixel.sbcombat.abilities.*;
import com.peropixel.sbcombat.effects.EffectType;
import com.peropixel.sbcombat.mobs.CustomMob;
import org.bukkit.*;
import org.bukkit.entity.Player;
public class VoidShield extends AbstractAbility {
    public VoidShield(SBCombat p){super(p);}
    public String getId(){return "void_shield";} public String getDisplayName(){return "Void Shield";}
    public long getCooldownMs(){return 25000;} public double getActivationChance(){return 0.20;}
    public AbilityTargetType getTargetType(){return AbilityTargetType.SELF;}
    public boolean canUse(CustomMob mob, Player t){return mob.getHealthPercent()<0.60;}
    public void execute(CustomMob mob, Player target){
        mob.applyEffect(EffectType.SHIELDED,100,0.3);
        mob.getEntity().getWorld().spawnParticle(Particle.PORTAL,mob.getEntity().getLocation().add(0,1,0),80,1,1,1,0.1);
        mob.getEntity().getWorld().playSound(mob.getEntity().getLocation(),Sound.BLOCK_ENCHANTMENT_TABLE_USE,1f,0.6f);
        announce(mob,"§5§lVOID SHIELD! §7Absorbing 30% of all incoming damage!");
    }
}
