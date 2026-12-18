package com.peropixel.sbcombat.listeners;

import com.peropixel.sbcombat.SBCombat;
import com.peropixel.sbcombat.damage.*;
import com.peropixel.sbcombat.mobs.CustomMob;
import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.entity.*;
import org.bukkit.event.player.*;

import java.util.Optional;

/**
 * Routes all Bukkit combat events into SBCombat systems.
 *
 * EntityDamageByEntityEvent → DamageEngine → DamageApplier
 * EntityDeathEvent          → MobLifecycleManager (if custom mob died via vanilla)
 * PlayerJoinEvent           → add to boss bar if near a boss
 * EntityTargetEvent         → suppress vanilla targeting AI for custom mobs
 * CreatureSpawnEvent        → cancel certain vanilla spawns in combat zones
 */
public class CombatListener implements Listener {

    private final SBCombat plugin;

    public CombatListener(SBCombat plugin) { this.plugin = plugin; }

    // ------------------------------------------------------------------
    // Main damage routing
    // ------------------------------------------------------------------

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDamage(EntityDamageByEntityEvent event) {
        Entity rawDamager = event.getDamager();
        Entity target     = event.getEntity();

        // Resolve actual attacker (could be a projectile)
        Entity damager = rawDamager instanceof Projectile proj
            && proj.getShooter() instanceof Entity shooter ? shooter : rawDamager;

        boolean damagerIsCustom = damager instanceof LivingEntity le
            && plugin.getMobRegistry().isCustomMob(le);
        boolean targetIsCustom  = target instanceof LivingEntity le
            && plugin.getMobRegistry().isCustomMob(le);

        // If neither side is a custom mob, let vanilla handle it
        if (!damagerIsCustom && !targetIsCustom) return;

        // Cancel vanilla damage — we handle it ourselves
        event.setCancelled(true);

        Player attackerPlayer = damager instanceof Player p ? p : null;
        Optional<CustomMob> attackerMob = damagerIsCustom
            ? plugin.getMobRegistry().getByEntity(damager.getUniqueId()) : Optional.empty();
        Optional<CustomMob> targetMob = targetIsCustom
            ? plugin.getMobRegistry().getByEntity(target.getUniqueId()) : Optional.empty();

        if (!(target instanceof LivingEntity targetLE)) return;

        // Build damage context
        double raw = event.getDamage();
        DamageType type = DamageType.PHYSICAL;

        var ctxBuilder = DamageContext.builder(targetLE, raw, type);
        if (attackerPlayer != null) ctxBuilder.attackerPlayer(attackerPlayer);
        else attackerMob.ifPresent(ctxBuilder::attackerMob);
        targetMob.ifPresent(ctxBuilder::targetMob);

        DamageContext ctx = ctxBuilder.build();
        DamageResult result = plugin.getDamageEngine().calculate(ctx);
        plugin.getDamageApplier().apply(result, ctx);
    }

    // ------------------------------------------------------------------
    // Vanilla death guard — catch any custom mob that dies outside our system
    // ------------------------------------------------------------------

    @EventHandler(priority = EventPriority.MONITOR)
    public void onEntityDeath(EntityDeathEvent event) {
        // Notify auto-spawn system
        try {
            var pdc = event.getEntity().getPersistentDataContainer();
            var key = new org.bukkit.NamespacedKey(plugin, "instance_id");
            if (pdc.has(key, org.bukkit.persistence.PersistentDataType.STRING)) {
                String inst = pdc.get(key, org.bukkit.persistence.PersistentDataType.STRING);
                if (inst != null && plugin.getAutoSpawnManager() != null) {
                    plugin.getAutoSpawnManager().onMobDeath(inst);
                }
            }
        } catch (Exception ignored) {}

        if (!(event.getEntity() instanceof LivingEntity le)) return;
        if (!plugin.getMobRegistry().isCustomMob(le)) return;

        Optional<CustomMob> mobOpt = plugin.getMobRegistry().getByEntity(le.getUniqueId());
        mobOpt.ifPresent(mob -> {
            // Clear vanilla drops — we handle loot
            event.getDrops().clear();
            event.setDroppedExp(0);

            // If not already handled by DamageApplier (edge case)
            if (mob.getCurrentHealth() > 0) {
                mob.setCurrentHealth(0);
                plugin.getMobLifecycleManager().onMobDeath(mob,
                    DamageContext.builder(le, 0, DamageType.TRUE).build());
            }
        });
    }

    // ------------------------------------------------------------------
    // Suppress vanilla AI targeting for our custom mobs
    // ------------------------------------------------------------------

    @EventHandler(priority = EventPriority.HIGH)
    public void onTarget(EntityTargetEvent event) {
        // Keep vanilla pathfinding toward players; only block targeting other custom mobs.
        if (!plugin.getMobRegistry().isCustomMob(event.getEntity())) return;
        if (event.getTarget() != null && plugin.getMobRegistry().isCustomMob(event.getTarget())) {
            event.setCancelled(true);
        }
    }

    // ------------------------------------------------------------------
    // Suppress vanilla damage from our custom mob entities
    // (prevents double-damage from vanilla attack + our system)
    // ------------------------------------------------------------------

    @EventHandler(priority = EventPriority.LOWEST)
    public void onVanillaDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof LivingEntity le)) return;
        if (!plugin.getMobRegistry().isCustomMob(le)) return;
        // Suppress all environmental damage on custom mobs
        // (fire, lava, fall, etc.) unless it's significant
        if (event.getCause() != EntityDamageEvent.DamageCause.ENTITY_ATTACK
            && event.getCause() != EntityDamageEvent.DamageCause.PROJECTILE) {
            event.setCancelled(true);
        }
    }

    // ------------------------------------------------------------------
    // Player join — add to boss bar if near an active boss
    // ------------------------------------------------------------------

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            plugin.getMobRegistry().getAllInstances().stream()
                .filter(mob -> mob.getTier().usesBossBar() && mob.isLoaded())
                .filter(mob -> mob.getEntity().getLocation().distanceSquared(player.getLocation()) < 10000)
                .forEach(mob -> plugin.getDisplayEngine().addPlayerToBossBar(mob, player));
        }, 20L);
    }

    // ------------------------------------------------------------------
    // Prevent custom mob item drops from vanilla mechanics
    // ------------------------------------------------------------------

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = false)
    public void onCreatureSpawn(CreatureSpawnEvent event) {
        // Custom SB-Combat spawns use SpawnReason.CUSTOM — always allow those
        var reason = event.getSpawnReason();
        if (reason == CreatureSpawnEvent.SpawnReason.CUSTOM
                || reason == CreatureSpawnEvent.SpawnReason.COMMAND
                || reason == CreatureSpawnEvent.SpawnReason.SPAWNER_EGG) return;

        // Block vanilla/natural spawns (NATURAL, CHUNK_GEN, DEFAULT, etc.)
        switch (reason) {
            case NATURAL, CHUNK_GEN, DEFAULT, REINFORCEMENTS, NETHER_PORTAL, ENDER_PEARL,
                 VILLAGE_INVASION, VILLAGE_DEFENSE, PATROL, RAID, TRIAL_SPAWNER -> event.setCancelled(true);
            default -> { }
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onVanillaCreeperExplode(EntityExplodeEvent event) {
        if (!(event.getEntity() instanceof Creeper)) return;
        // Custom combat mobs are tagged; only cancel vanilla creepers
        var key = new org.bukkit.NamespacedKey(plugin, "instance_id");
        if (event.getEntity().getPersistentDataContainer().has(key,
                org.bukkit.persistence.PersistentDataType.STRING)) return;
        event.setCancelled(true);
        event.blockList().clear();
    }

    // ------------------------------------------------------------------
    // Orphans: custom mobs that survived in a chunk file (crash / unload) have no registry entry
    // and would stand there unkillable by our engine. Remove them when their chunk loads.
    // ------------------------------------------------------------------

    @EventHandler
    public void onEntitiesLoad(org.bukkit.event.world.EntitiesLoadEvent event) {
        var key = new org.bukkit.NamespacedKey(plugin, "instance_id");
        for (Entity e : event.getEntities()) {
            if (!(e instanceof LivingEntity le)) continue;
            if (!le.getPersistentDataContainer().has(key, org.bukkit.persistence.PersistentDataType.STRING)) continue;
            if (plugin.getMobRegistry().isCustomMob(le)) continue;
            le.remove();
        }
    }
}
