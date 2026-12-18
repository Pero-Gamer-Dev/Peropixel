package com.peropixel.sbcombat.ai;

import com.peropixel.sbcombat.SBCombat;
import com.peropixel.sbcombat.combat.CombatState;
import com.peropixel.sbcombat.mobs.CustomMob;
import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.util.Vector;

import java.util.*;

/**
 * Per-mob AI tick executed by MobTickScheduler.
 *
 * State machine:
 *   IDLE       → scan for players within detectionRange → TARGETING
 *   TARGETING  → pathfind toward target → ATTACKING if in range
 *   ATTACKING  → execute melee/ranged attack, check abilities → USING_ABILITY
 *   USING_ABILITY → wait for ability to finish → ATTACKING
 *   FLEEING    → move away from all players (if below flee threshold)
 *
 * Pathfinding is done via vanilla Bukkit goal overrides
 * (setTarget on the underlying CraftEntity).
 */
public class MobAI {

    private final SBCombat plugin;
    private static final Random RNG = new Random();

    public MobAI(SBCombat plugin) { this.plugin = plugin; }

    /** Called every 2 ticks (10 times/second) per live mob. */
    public void tick(CustomMob mob) {
        if (!mob.isLoaded() || mob.getCombatState() == CombatState.DEAD) return;

        LivingEntity entity = mob.getEntity();

        // Tick status effects (reduce durations)
        mob.tickEffects();

        switch (mob.getCombatState()) {
            case IDLE      -> tickIdle(mob, entity);
            case TARGETING -> tickTargeting(mob, entity);
            case ATTACKING -> tickAttacking(mob, entity);
            case USING_ABILITY -> {} // ability manager controls this
            case FLEEING   -> tickFleeing(mob, entity);
            default        -> {}
        }
    }

    // ------------------------------------------------------------------
    // IDLE — scan for players
    // ------------------------------------------------------------------
    private void tickIdle(CustomMob mob, LivingEntity entity) {
        Player nearest = findNearestPlayer(entity, mob.getStats().getDetectionRange());
        if (nearest == null) return;

        mob.setCurrentTarget(nearest.getUniqueId());
        mob.setCombatState(CombatState.TARGETING);
        setVanillaTarget(entity, nearest);
    }

    // ------------------------------------------------------------------
    // TARGETING — pathfind toward target
    // ------------------------------------------------------------------
    private void tickTargeting(CustomMob mob, LivingEntity entity) {
        Player target = resolveTarget(mob);
        if (target == null) { mob.setCombatState(CombatState.IDLE); mob.setCurrentTarget(null); return; }

        double dist = entity.getLocation().distance(target.getLocation());

        // Lost sight / out of range
        if (dist > mob.getStats().getDetectionRange() * 1.5) {
            mob.setCombatState(CombatState.IDLE); mob.setCurrentTarget(null);
            clearVanillaTarget(entity); return;
        }

        // In attack range
        if (dist <= mob.getStats().getAttackRange()) {
            mob.setCombatState(CombatState.ATTACKING); return;
        }

        setVanillaTarget(entity, target);
        applyMovementSpeed(entity, mob.getStats().getMovementSpeed());
    }

    // ------------------------------------------------------------------
    // ATTACKING — melee/ranged + ability check
    // ------------------------------------------------------------------
    private void tickAttacking(CustomMob mob, LivingEntity entity) {
        Player target = resolveTarget(mob);
        if (target == null) { mob.setCombatState(CombatState.IDLE); return; }

        double dist = entity.getLocation().distance(target.getLocation());

        // Target moved out of attack range
        if (dist > mob.getStats().getAttackRange() + 0.5) {
            mob.setCombatState(CombatState.TARGETING); return;
        }

        // Face target
        faceTarget(entity, target.getLocation());

        // Ability check — delegate to AbilityEngine
        if (!mob.getActiveAbilityIds().isEmpty()) {
            boolean usedAbility = plugin.getAbilityEngine().tryUseAbility(mob, target);
            if (usedAbility) { mob.setCombatState(CombatState.USING_ABILITY); return; }
        }

        // Melee attack
        performMeleeAttack(mob, entity, target);
    }

    // ------------------------------------------------------------------
    // FLEEING
    // ------------------------------------------------------------------
    private void tickFleeing(CustomMob mob, LivingEntity entity) {
        if (mob.getHealthPercent() > 0.25) { mob.setCombatState(CombatState.IDLE); return; }
        // Move away from all nearby players
        Vector flee = new Vector(0,0,0);
        for (Player p : entity.getNearbyEntities(20,20,20).stream()
                .filter(e->e instanceof Player).map(e->(Player)e).toList()) {
            Vector away = entity.getLocation().toVector().subtract(p.getLocation().toVector()).normalize();
            flee.add(away);
        }
        if (flee.lengthSquared() > 0) {
            flee.normalize().multiply(mob.getStats().getMovementSpeed() * 1.5);
            entity.setVelocity(flee);
        }
    }

    // ------------------------------------------------------------------
    // Melee attack
    // ------------------------------------------------------------------
    private void performMeleeAttack(CustomMob mob, LivingEntity entity, Player target) {
        // Attack speed throttle — attackSpeed = attacks per second
        double attackIntervalTicks = 20.0 / mob.getStats().getAttackSpeed();
        // Simple: check if enough ticks have passed since last attack via metadata
        Object lastAttack = entity.hasMetadata("last_attack") && !entity.getMetadata("last_attack").isEmpty()
            ? entity.getMetadata("last_attack").get(0).value() : 0L;
        long tickNow = Bukkit.getServer().getCurrentTick();
        if (tickNow - (long)lastAttack < (long)attackIntervalTicks) return;

        entity.setMetadata("last_attack", new org.bukkit.metadata.FixedMetadataValue(plugin, tickNow));

        // Build damage context
        var ctx = com.peropixel.sbcombat.damage.DamageContext
            .builder(target, mob.getStats().getDamage(), com.peropixel.sbcombat.damage.DamageType.PHYSICAL)
            .attackerMob(mob).build();

        var result = plugin.getDamageEngine().calculate(ctx);
        plugin.getDamageApplier().apply(result, ctx);
    }

    // ------------------------------------------------------------------
    // Utility helpers
    // ------------------------------------------------------------------

    private Player findNearestPlayer(LivingEntity entity, double range) {
        Player nearest = null; double nearestDist = range * range;
        for (Entity e : entity.getNearbyEntities(range, range, range)) {
            if (!(e instanceof Player p) || p.getGameMode() == GameMode.CREATIVE
                || p.getGameMode() == GameMode.SPECTATOR) continue;
            double d = entity.getLocation().distanceSquared(p.getLocation());
            if (d < nearestDist) { nearestDist=d; nearest=p; }
        }
        return nearest;
    }

    private Player resolveTarget(CustomMob mob) {
        if (mob.getCurrentTarget() == null) return null;
        Player p = Bukkit.getPlayer(mob.getCurrentTarget());
        if (p == null || !p.isOnline() || p.getGameMode() == GameMode.CREATIVE
            || p.getGameMode() == GameMode.SPECTATOR) {
            mob.setCurrentTarget(null); return null;
        }
        return p;
    }

    private void setVanillaTarget(LivingEntity entity, LivingEntity target) {
        if (entity instanceof Mob m) m.setTarget(target);
    }

    private void clearVanillaTarget(LivingEntity entity) {
        if (entity instanceof Mob m) m.setTarget(null);
    }

    private void applyMovementSpeed(LivingEntity entity, double speed) {
        var inst = entity.getAttribute(org.bukkit.attribute.Attribute.MOVEMENT_SPEED);
        if (inst != null) inst.setBaseValue(speed);
    }

    private void faceTarget(LivingEntity entity, Location targetLoc) {
        Location eLoc = entity.getLocation();
        Vector dir = targetLoc.toVector().subtract(eLoc.toVector()).normalize();
        eLoc.setDirection(dir);
        entity.teleport(eLoc);
    }
}
