package com.peropixel.sbcombat.abilities.impl;
import com.peropixel.sbcombat.SBCombat;
import com.peropixel.sbcombat.abilities.*;
import com.peropixel.sbcombat.damage.DamageType;
import com.peropixel.sbcombat.effects.EffectType;
import com.peropixel.sbcombat.mobs.CustomMob;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.potion.*;
public class FrostBite extends AbstractAbility {
    public FrostBite(SBCombat p){super(p);}
    public String getId(){return "frost_bite";} public String getDisplayName(){return "Frost Bite";}
    public long getCooldownMs(){return 10000;} public double getActivationChance(){return 0.30;}
    public AbilityTargetType getTargetType(){return AbilityTargetType.SINGLE_TARGET;}
    public void execute(CustomMob mob, Player target){
        dealDamage(mob,target,1.4,DamageType.ICE);
        target.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS,80,2));
        mob.getEntity().getWorld().spawnParticle(Particle.SNOWFLAKE,target.getLocation(),30,0.5,1,0.5);
        announce(mob,"§b§lFROST BITE! §7" + target.getName() + " is slowed by ice!");
    }
}
