package com.peropixel.sbcombat.abilities.impl;
import com.peropixel.sbcombat.SBCombat;
import com.peropixel.sbcombat.abilities.*;
import com.peropixel.sbcombat.damage.DamageType;
import com.peropixel.sbcombat.mobs.CustomMob;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;
public class ShadowDash extends AbstractAbility {
    public ShadowDash(SBCombat p){super(p);}
    public String getId(){return "shadow_dash";} public String getDisplayName(){return "Shadow Dash";}
    public long getCooldownMs(){return 10000;} public double getActivationChance(){return 0.35;}
    public AbilityTargetType getTargetType(){return AbilityTargetType.SINGLE_TARGET;}
    public void execute(CustomMob mob, Player target){
        mob.getEntity().getWorld().spawnParticle(Particle.PORTAL,mob.getEntity().getLocation(),50,0.5,1,0.5);
        mob.getEntity().teleport(target.getLocation().clone().add(0,0.5,0));
        mob.getEntity().getWorld().spawnParticle(Particle.PORTAL,mob.getEntity().getLocation(),50,0.5,1,0.5);
        dealDamage(mob,target,2.0,DamageType.PHYSICAL);
        announce(mob,"§8§lSHADOW DASH! §7" + target.getName() + " cannot escape!");
    }
}
