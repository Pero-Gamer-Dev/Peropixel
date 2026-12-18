package com.peropixel.sbcombat.abilities.impl;

import com.peropixel.sbcombat.SBCombat;
import com.peropixel.sbcombat.abilities.AbilityTargetType;
import com.peropixel.sbcombat.abilities.AbstractAbility;
import com.peropixel.sbcombat.damage.DamageType;
import com.peropixel.sbcombat.mobs.CustomMob;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

/**
 * Fallback ability used for template IDs that do not have a dedicated class.
 * Deals AOE damage and plays a burst so bosses are never "silent".
 */
public class GenericPulseAbility extends AbstractAbility {

    private final String id;
    private final String displayName;
    private final long cooldownMs;
    private final double chance;
    private final double multiplier;
    private final DamageType type;
    private final Particle particle;
    private final Sound sound;

    public GenericPulseAbility(SBCombat plugin, String id, String displayName,
                               long cooldownMs, double chance, double multiplier,
                               DamageType type, Particle particle, Sound sound) {
        super(plugin);
        this.id = id;
        this.displayName = displayName;
        this.cooldownMs = cooldownMs;
        this.chance = chance;
        this.multiplier = multiplier;
        this.type = type;
        this.particle = particle;
        this.sound = sound;
    }

    @Override public String getId() { return id; }
    @Override public String getDisplayName() { return displayName; }
    @Override public long getCooldownMs() { return cooldownMs; }
    @Override public double getActivationChance() { return chance; }
    @Override public AbilityTargetType getTargetType() { return AbilityTargetType.AOE; }

    @Override
    public void execute(CustomMob mob, Player target) {
        if (!mob.isLoaded()) return;
        Location loc = mob.getEntity().getLocation();
        mob.getEntity().getWorld().spawnParticle(particle, loc.clone().add(0, 1, 0), 40, 1.5, 1, 1.5, 0.05);
        mob.getEntity().getWorld().playSound(loc, sound, 1.2f, 0.9f);
        for (Entity e : mob.getEntity().getNearbyEntities(6, 4, 6)) {
            if (e instanceof Player p) {
                dealDamage(mob, p, multiplier, type);
            }
        }
        announce(mob, "§e" + displayName + "§7!");
    }
}
