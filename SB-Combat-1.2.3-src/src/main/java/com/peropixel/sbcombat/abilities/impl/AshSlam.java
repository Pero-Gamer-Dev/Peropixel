package com.peropixel.sbcombat.abilities.impl;
import com.peropixel.sbcombat.SBCombat;
import com.peropixel.sbcombat.abilities.*;
import com.peropixel.sbcombat.damage.DamageType;
import com.peropixel.sbcombat.mobs.CustomMob;
import org.bukkit.*;
import org.bukkit.entity.*;
public class AshSlam extends AbstractAbility {
    public AshSlam(SBCombat p){super(p);}
    public String getId(){return "ash_slam";} public String getDisplayName(){return "Ash Slam";}
    public long getCooldownMs(){return 12000;} public double getActivationChance(){return 0.25;}
    public AbilityTargetType getTargetType(){return AbilityTargetType.AOE;}
    public void execute(CustomMob mob, Player target){
        Location loc = mob.getEntity().getLocation();
        mob.getEntity().getWorld().spawnParticle(Particle.ASH,loc.add(0,1,0),80,2,1,2,0.1);
        mob.getEntity().getWorld().playSound(loc,Sound.ENTITY_GENERIC_EXPLODE,1.5f,0.7f);
        for(Entity e : mob.getEntity().getNearbyEntities(6,4,6)){
            if(e instanceof Player p){ dealDamage(mob,p,1.8,DamageType.PHYSICAL); knockback(p,loc,1.2); }
        }
        announce(mob,"§6§lASH SLAM! §7Ground shakes beneath the ashen!");
    }
}
