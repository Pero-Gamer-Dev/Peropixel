package com.peropixel.sbcombat.abilities.impl;
import com.peropixel.sbcombat.SBCombat;
import com.peropixel.sbcombat.abilities.*;
import com.peropixel.sbcombat.damage.DamageType;
import com.peropixel.sbcombat.mobs.CustomMob;
import org.bukkit.*;
import org.bukkit.entity.*;
public class EmberBreath extends AbstractAbility {
    public EmberBreath(SBCombat p){super(p);}
    public String getId(){return "ember_breath";} public String getDisplayName(){return "Ember Breath";}
    public long getCooldownMs(){return 15000;} public double getActivationChance(){return 0.20;}
    public AbilityTargetType getTargetType(){return AbilityTargetType.AOE;}
    public void execute(CustomMob mob, Player target){
        Location loc = mob.getEntity().getLocation();
        for(int i=0;i<5;i++){
            final int fi=i;
            org.bukkit.Bukkit.getScheduler().runTaskLater(plugin,()->{
                loc.getWorld().spawnParticle(Particle.FLAME,loc.clone().add(0,1,0),40,2,0.5,2,0.1);
                for(Entity e:mob.getEntity().getNearbyEntities(5,3,5))
                    if(e instanceof Player p) dealDamage(mob,p,0.6,DamageType.FIRE);
            },fi*4L);
        }
        announce(mob,"§c§lEMBER BREATH! §7Flee the flames!");
    }
}
