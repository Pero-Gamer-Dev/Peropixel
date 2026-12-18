package com.peropixel.sbcombat.abilities.impl;
import com.peropixel.sbcombat.SBCombat;
import com.peropixel.sbcombat.abilities.*;
import com.peropixel.sbcombat.effects.EffectType;
import com.peropixel.sbcombat.mobs.CustomMob;
import org.bukkit.*;
import org.bukkit.entity.*;
public class Howl extends AbstractAbility {
    public Howl(SBCombat p){super(p);}
    public String getId(){return "howl";} public String getDisplayName(){return "Howl";}
    public long getCooldownMs(){return 20000;} public double getActivationChance(){return 0.15;}
    public AbilityTargetType getTargetType(){return AbilityTargetType.SELF;}
    public void execute(CustomMob mob, Player target){
        mob.applyEffect(EffectType.ENRAGED_E,100,1.5);
        mob.getEntity().getWorld().playSound(mob.getEntity().getLocation(),Sound.ENTITY_WOLF_HOWL,2f,0.8f);
        mob.getEntity().getWorld().spawnParticle(Particle.SOUL,mob.getEntity().getLocation().add(0,1,0),40,1,1,1,0.05);
        announce(mob,"§6§lHOWL! §7The wolf's fury grows! §c+50% damage!");
    }
}
