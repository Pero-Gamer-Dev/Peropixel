package com.peropixel.sbcombat.abilities.impl;
import com.peropixel.sbcombat.SBCombat;
import com.peropixel.sbcombat.abilities.*;
import com.peropixel.sbcombat.damage.DamageType;
import com.peropixel.sbcombat.effects.EffectType;
import com.peropixel.sbcombat.mobs.CustomMob;
import org.bukkit.*;
import org.bukkit.entity.Player;
public class VenomBite extends AbstractAbility {
    public VenomBite(SBCombat p){super(p);}
    public String getId(){return "venom_bite";} public String getDisplayName(){return "Venom Bite";}
    public long getCooldownMs(){return 8000;} public double getActivationChance(){return 0.30;}
    public AbilityTargetType getTargetType(){return AbilityTargetType.SINGLE_TARGET;}
    public void execute(CustomMob mob, Player target){
        dealDamage(mob,target,1.2,DamageType.POISON);
        mob.getEntity().getWorld().spawnParticle(Particle.DRIPPING_WATER,target.getLocation(),20,0.3,0.5,0.3);
        target.addPotionEffect(new org.bukkit.potion.PotionEffect(org.bukkit.potion.PotionEffectType.POISON,60,1));
        announce(mob,"§2§l☠ VENOM BITE! §7" + target.getName() + " is poisoned!");
    }
}
