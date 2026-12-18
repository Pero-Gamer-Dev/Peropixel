package com.peropixel.sbcombat.abilities.impl;
import com.peropixel.sbcombat.SBCombat;
import com.peropixel.sbcombat.abilities.*;
import com.peropixel.sbcombat.damage.DamageType;
import com.peropixel.sbcombat.mobs.CustomMob;
import org.bukkit.*;
import org.bukkit.entity.*;
public class VolcanicEruption extends AbstractAbility {
    public VolcanicEruption(SBCombat p){super(p);}
    public String getId(){return "volcanic_eruption";}
    public String getDisplayName(){return "VolcanicEruption";}
    public long getCooldownMs(){return 18000;} public double getActivationChance(){return 0.25;}
    public AbilityTargetType getTargetType(){return AbilityTargetType.AOE;}
    public void execute(CustomMob mob, Player target){
        Location loc=mob.getEntity().getLocation();
        loc.getWorld().spawnParticle(Particle.EXPLOSION,loc.add(0,1,0),30,3,2,3,0.5);
        loc.getWorld().playSound(loc,Sound.ENTITY_GENERIC_EXPLODE,3f,0.5f);
        for(Entity e:mob.getEntity().getNearbyEntities(15,8,15))
            if(e instanceof Player p) dealDamage(mob,p,5.0,DamageType.TRUE);
        announce(mob,"§4§lVolcanicEruption! §7Brace for impact!");
    }
}
