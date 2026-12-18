package com.peropixel.sbcombat.abilities.impl;
import com.peropixel.sbcombat.SBCombat;
import com.peropixel.sbcombat.abilities.*;
import com.peropixel.sbcombat.damage.DamageType;
import com.peropixel.sbcombat.mobs.CustomMob;
import org.bukkit.*;
import org.bukkit.entity.*;
public class GroundSlam extends AbstractAbility {
    public GroundSlam(SBCombat p){super(p);}
    public String getId(){return "ground_slam";} public String getDisplayName(){return "Ground Slam";}
    public long getCooldownMs(){return 12000;} public double getActivationChance(){return 0.35;}
    public AbilityTargetType getTargetType(){return AbilityTargetType.AOE;}
    public void execute(CustomMob mob, Player target){
        Location loc=mob.getEntity().getLocation();
        loc.getWorld().spawnParticle(Particle.CLOUD, loc.clone().add(0, 0.5, 0), 80, 3, 0.2, 3, 0.05);
        loc.getWorld().spawnParticle(Particle.CRIT, loc.clone().add(0, 0.5, 0), 40, 2, 0.1, 2, 0.02);
        loc.getWorld().playSound(loc,Sound.ENTITY_IRON_GOLEM_ATTACK,2f,0.5f);
        for(Entity e:mob.getEntity().getNearbyEntities(10,4,10))
            if(e instanceof Player p){dealDamage(mob,p,4.0,DamageType.PHYSICAL);knockback(p,loc,3.0);}
        announce(mob,"§6§lGROUND SLAM! §7The earth shatters!");
    }
}
