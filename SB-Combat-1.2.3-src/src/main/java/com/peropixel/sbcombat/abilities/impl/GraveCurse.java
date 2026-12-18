package com.peropixel.sbcombat.abilities.impl;
import com.peropixel.sbcombat.SBCombat;
import com.peropixel.sbcombat.abilities.*;
import com.peropixel.sbcombat.damage.DamageType;
import com.peropixel.sbcombat.effects.EffectType;
import com.peropixel.sbcombat.mobs.CustomMob;
import org.bukkit.*;
import org.bukkit.entity.*;
public class GraveCurse extends AbstractAbility {
    public GraveCurse(SBCombat p){super(p);}
    public String getId(){return "grave_curse";} public String getDisplayName(){return "Grave Curse";}
    public long getCooldownMs(){return 20000;} public double getActivationChance(){return 0.25;}
    public AbilityTargetType getTargetType(){return AbilityTargetType.AOE;}
    public void execute(CustomMob mob, Player target){
        for(Entity e:mob.getEntity().getNearbyEntities(12,8,12)){
            if(e instanceof Player p){
                dealDamage(mob,p,2.0,DamageType.MAGIC);
                p.addPotionEffect(new org.bukkit.potion.PotionEffect(org.bukkit.potion.PotionEffectType.WEAKNESS,120,2));
                p.addPotionEffect(new org.bukkit.potion.PotionEffect(org.bukkit.potion.PotionEffectType.SLOWNESS,120,1));
            }
        }
        announce(mob,"§5§lGRAVE CURSE! §7All nearby fighters are weakened!");
    }
}
