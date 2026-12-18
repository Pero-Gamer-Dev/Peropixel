package com.peropixel.sbcombat.abilities.impl;
import com.peropixel.sbcombat.SBCombat;
import com.peropixel.sbcombat.abilities.*;
import com.peropixel.sbcombat.damage.DamageType;
import com.peropixel.sbcombat.mobs.CustomMob;
import org.bukkit.*;
import org.bukkit.entity.*;
public class SonicBoom extends AbstractAbility {
    public SonicBoom(SBCombat p){super(p);}
    public String getId(){return "sonic_boom";} public String getDisplayName(){return "Sonic Boom";}
    public long getCooldownMs(){return 20000;} public double getActivationChance(){return 0.30;}
    public AbilityTargetType getTargetType(){return AbilityTargetType.AOE;}
    public void execute(CustomMob mob, Player target){
        Location loc=mob.getEntity().getLocation();
        loc.getWorld().playSound(loc,Sound.ENTITY_WARDEN_SONIC_BOOM,3f,1f);
        loc.getWorld().spawnParticle(Particle.SONIC_BOOM,loc.add(0,1,0),1,0,0,0);
        for(Entity e:mob.getEntity().getNearbyEntities(15,8,15))
            if(e instanceof Player p){dealDamage(mob,p,4.0,DamageType.TRUE);knockback(p,loc,3.0);}
        announce(mob,"§e§lSONIC BOOM! §7Brace yourselves!");
    }
}
