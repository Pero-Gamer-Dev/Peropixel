package com.peropixel.sbcombat.abilities.impl;
import com.peropixel.sbcombat.SBCombat;
import com.peropixel.sbcombat.abilities.*;
import com.peropixel.sbcombat.damage.DamageType;
import com.peropixel.sbcombat.mobs.CustomMob;
import org.bukkit.*;
import org.bukkit.entity.*;
public class CrystalShatter extends AbstractAbility {
    public CrystalShatter(SBCombat p){super(p);}
    public String getId(){return "crystal_shatter";} public String getDisplayName(){return "Crystal Shatter";}
    public long getCooldownMs(){return 18000;} public double getActivationChance(){return 0.25;}
    public AbilityTargetType getTargetType(){return AbilityTargetType.AOE;}
    public void execute(CustomMob mob, Player target){
        Location loc=mob.getEntity().getLocation();
        loc.getWorld().spawnParticle(Particle.END_ROD,loc.add(0,1,0),100,3,2,3,0.3);
        loc.getWorld().playSound(loc,Sound.BLOCK_GLASS_BREAK,2f,0.5f);
        for(Entity e:mob.getEntity().getNearbyEntities(8,5,8))
            if(e instanceof Player p){dealDamage(mob,p,3.0,DamageType.MAGIC);knockback(p,loc,2.0);}
        announce(mob,"§b§lCRYSTAL SHATTER! §7Crystal shards tear through everything!");
    }
}
