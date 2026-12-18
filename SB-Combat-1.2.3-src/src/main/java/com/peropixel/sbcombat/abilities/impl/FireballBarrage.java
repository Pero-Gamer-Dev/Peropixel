package com.peropixel.sbcombat.abilities.impl;
import com.peropixel.sbcombat.SBCombat;
import com.peropixel.sbcombat.abilities.*;
import com.peropixel.sbcombat.damage.DamageType;
import com.peropixel.sbcombat.mobs.CustomMob;
import org.bukkit.*;
import org.bukkit.entity.*;
public class FireballBarrage extends AbstractAbility {
    public FireballBarrage(SBCombat p){super(p);}
    public String getId(){return "fireball_barrage";} public String getDisplayName(){return "Fireball Barrage";}
    public long getCooldownMs(){return 12000;} public double getActivationChance(){return 0.30;}
    public AbilityTargetType getTargetType(){return AbilityTargetType.PROJECTILE;}
    public void execute(CustomMob mob, Player target){
        for(int i=0;i<5;i++){
            final int fi=i;
            org.bukkit.Bukkit.getScheduler().runTaskLater(plugin,()->{
                SmallFireball fb=mob.getEntity().getWorld().spawn(mob.getEntity().getEyeLocation(),SmallFireball.class);
                fb.setVelocity(target.getEyeLocation().toVector().subtract(mob.getEntity().getEyeLocation().toVector()).normalize().multiply(1.2));
                fb.setYield(1.5f); fb.setIsIncendiary(true);
            },fi*3L);
        }
        announce(mob,"§c§lFIREBALL BARRAGE! §7Incoming!");
    }
}
