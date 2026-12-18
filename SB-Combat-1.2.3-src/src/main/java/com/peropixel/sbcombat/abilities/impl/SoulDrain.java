package com.peropixel.sbcombat.abilities.impl;
import com.peropixel.sbcombat.SBCombat;
import com.peropixel.sbcombat.abilities.*;
import com.peropixel.sbcombat.damage.DamageType;
import com.peropixel.sbcombat.mobs.CustomMob;
import org.bukkit.*;
import org.bukkit.entity.Player;
public class SoulDrain extends AbstractAbility {
    public SoulDrain(SBCombat p){super(p);}
    public String getId(){return "soul_drain";} public String getDisplayName(){return "Soul Drain";}
    public long getCooldownMs(){return 25000;} public double getActivationChance(){return 0.20;}
    public AbilityTargetType getTargetType(){return AbilityTargetType.SINGLE_TARGET;}
    public void execute(CustomMob mob, Player target){
        dealDamage(mob,target,3.0,DamageType.VOID);
        double stolen=mob.getStats().getDamage()*3.0*0.30;
        mob.applyHeal(stolen);
        mob.getEntity().getWorld().spawnParticle(Particle.SOUL,target.getLocation(),40,0.5,1,0.5,0.05);
        announce(mob,"§5§lSOUL DRAIN! §7Life force consumed — Gravekeeper healed §a+" + (int)stolen);
    }
}
