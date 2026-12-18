package com.peropixel.sbcombat.abilities.impl;
import com.peropixel.sbcombat.SBCombat;
import com.peropixel.sbcombat.abilities.*;
import com.peropixel.sbcombat.damage.DamageType;
import com.peropixel.sbcombat.mobs.CustomMob;
import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.util.Vector;
public class SavageCharge extends AbstractAbility {
    public SavageCharge(SBCombat p){super(p);}
    public String getId(){return "savage_charge";} public String getDisplayName(){return "Savage Charge";}
    public long getCooldownMs(){return 15000;} public double getActivationChance(){return 0.30;}
    public AbilityTargetType getTargetType(){return AbilityTargetType.SINGLE_TARGET;}
    public void execute(CustomMob mob, Player target){
        Vector dir=target.getLocation().toVector().subtract(mob.getEntity().getLocation().toVector()).normalize().multiply(2.0);
        mob.getEntity().setVelocity(dir);
        org.bukkit.Bukkit.getScheduler().runTaskLater(plugin,()->{
            for(Entity e:mob.getEntity().getNearbyEntities(3,2,3))
                if(e instanceof Player p){dealDamage(mob,p,3.5,DamageType.PHYSICAL);knockback(p,mob.getEntity().getLocation(),2.5);}
            mob.getEntity().getWorld().spawnParticle(Particle.EXPLOSION,mob.getEntity().getLocation(),5,1,0.5,1);
        },8L);
        announce(mob,"§c§lSAVAGE CHARGE! §7The beast charges!");
    }
}
