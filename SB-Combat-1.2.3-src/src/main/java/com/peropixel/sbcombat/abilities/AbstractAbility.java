package com.peropixel.sbcombat.abilities;

import com.peropixel.sbcombat.SBCombat;
import com.peropixel.sbcombat.mobs.CustomMob;
import com.peropixel.sbcombat.damage.*;
import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.util.Vector;

import java.util.Random;

/** Convenience base class with access to plugin systems and common helpers. */
public abstract class AbstractAbility implements Ability {

    protected final SBCombat plugin;
    protected static final Random RNG = new Random();

    protected AbstractAbility(SBCombat plugin) { this.plugin = plugin; }

    @Override public boolean canUse(CustomMob mob, Player target) {
        return mob != null && mob.isLoaded() && target != null && target.isOnline();
    }

    protected void dealDamage(CustomMob mob, LivingEntity target, double mult, DamageType type) {
        if (mob == null || target == null || !target.isValid()) return;
        double raw = mob.getStats().getDamage() * mult;
        var ctx = DamageContext.builder(target, raw, type).attackerMob(mob)
            .ability(getId()).build();
        var result = plugin.getDamageEngine().calculate(ctx);
        plugin.getDamageApplier().apply(result, ctx);
    }

    protected void knockback(LivingEntity target, Location from, double force) {
        if (target == null || from == null) return;
        Vector dir = target.getLocation().toVector().subtract(from.toVector());
        if (dir.lengthSquared() < 0.0001) dir = new Vector(0, 0.3, 0);
        else dir.normalize();
        dir.setY(0.3);
        dir.multiply(force);
        target.setVelocity(dir);
    }

    protected void announce(CustomMob mob, String msg) {
        if (mob == null || !mob.isLoaded()) return;
        mob.getEntity().getNearbyEntities(60, 60, 60).stream()
            .filter(e -> e instanceof Player)
            .forEach(p -> ((Player) p).sendMessage(mob.getTier().getColor() + "§l[" + mob.getDisplayName() + "§l] §r" + msg));
    }

    protected void titleAnnounce(CustomMob mob, String title, String sub) {
        if (mob == null || !mob.isLoaded()) return;
        mob.getEntity().getNearbyEntities(60, 60, 60).stream()
            .filter(e -> e instanceof Player)
            .forEach(p -> ((Player) p).sendTitle(title, sub, 5, 40, 15));
    }

    protected Location center(CustomMob mob) {
        return mob.getEntity().getLocation();
    }
}
