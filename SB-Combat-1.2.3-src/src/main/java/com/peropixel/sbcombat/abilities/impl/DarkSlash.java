package com.peropixel.sbcombat.abilities.impl;
import com.peropixel.sbcombat.SBCombat;
import com.peropixel.sbcombat.abilities.*;
import com.peropixel.sbcombat.damage.DamageType;
import com.peropixel.sbcombat.effects.EffectType;
import com.peropixel.sbcombat.mobs.CustomMob;
import org.bukkit.*;
import org.bukkit.entity.Player;
public class DarkSlash extends AbstractAbility {
    public DarkSlash(SBCombat p){super(p);}
    public String getId(){return "dark_slash";} public String getDisplayName(){return "Dark Slash";}
    public long getCooldownMs(){return 8000;} public double getActivationChance(){return 0.40;}
    public AbilityTargetType getTargetType(){return AbilityTargetType.SINGLE_TARGET;}
    public void execute(CustomMob mob, Player target){
        dealDamage(mob,target,2.5,DamageType.PHYSICAL);
        mob.applyEffect(EffectType.MARKED,60,1.3);
        target.addPotionEffect(new org.bukkit.potion.PotionEffect(org.bukkit.potion.PotionEffectType.DARKNESS,40,1));
        announce(mob,"§5§lDARK SLASH! §7" + target.getName() + " is marked — vulnerable!");
    }
}
