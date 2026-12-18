package com.peropixel.sbcombat.spawn;

import com.peropixel.sbcombat.SBCombat;
import com.peropixel.sbcombat.mobs.*;
import org.bukkit.*;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.*;
import org.bukkit.persistence.PersistentDataType;

import java.util.UUID;

/**
 * Creates and spawns CustomMob instances.
 * Stamps PDC keys on the entity for identity.
 * Applies vanilla attribute overrides to match computed MobStats.
 */
public class MobFactory {

    private final SBCombat plugin;

    public MobFactory(SBCombat plugin) { this.plugin = plugin; }

    public CustomMob spawn(String templateId, int level, MobTier tier, MobDifficulty difficulty, Location loc) {
        MobTemplate template = plugin.getMobRegistry().getTemplate(templateId)
            .orElseThrow(() -> new IllegalArgumentException("Unknown mob template: " + templateId));

        MobStats stats = template.computeStats(level, tier, difficulty);
        String instanceId = UUID.randomUUID().toString();

        CustomMob mob = new CustomMob(instanceId, templateId, template, stats, tier, difficulty, level, loc);

        // Spawn the Bukkit entity
        if (loc.getWorld() == null) throw new IllegalStateException("World is not loaded");
        int maxGlobal = plugin.getConfig().getInt("mobs.max-global", 500);
        if (plugin.getMobRegistry().instanceCount() >= maxGlobal) {
            throw new IllegalStateException("Global custom-mob cap reached (" + maxGlobal + ")");
        }
        // CUSTOM reason lets protection plugins (SB-Zones) tell our spawns from natural ones.
        org.bukkit.entity.Entity spawned = loc.getWorld().spawnEntity(loc, template.getEntityType(),
            org.bukkit.event.entity.CreatureSpawnEvent.SpawnReason.CUSTOM);
        if (!(spawned instanceof LivingEntity entity) || !spawned.isValid()) {
            if (spawned != null) spawned.remove();
            throw new IllegalStateException("spawn of '" + templateId + "' was cancelled by another plugin at "
                + loc.getBlockX() + "," + loc.getBlockY() + "," + loc.getBlockZ() + " (" + loc.getWorld().getName() + ")");
        }
        mob.setEntity(entity);
        entity.setPersistent(false);                 // never saved to disk: no orphans after restarts
        if (entity instanceof Mob keep) keep.setRemoveWhenFarAway(false);

        // Stamp PDC
        var pdc = entity.getPersistentDataContainer();
        var ns  = plugin.getNamespacedKey();
        pdc.set(new NamespacedKey(plugin, "mob"),         PersistentDataType.STRING, "true");
        pdc.set(new NamespacedKey(plugin, "mob_id"),      PersistentDataType.STRING, templateId);
        pdc.set(new NamespacedKey(plugin, "instance_id"), PersistentDataType.STRING, instanceId);
        pdc.set(new NamespacedKey(plugin, "level"),       PersistentDataType.INTEGER, level);
        pdc.set(new NamespacedKey(plugin, "tier"),        PersistentDataType.STRING, tier.name());

        // Vanilla attribute overrides
        applyAttributes(entity, stats);

        // Display name
        entity.setCustomName(mob.getDisplayName());
        entity.setCustomNameVisible(true);

        // Remove vanilla AI (we handle it)
        if (entity instanceof Mob m) {
            m.setAware(true);  // keep aware so they can pathfind
            // Remove default drops — our LootEngine handles them
            entity.addScoreboardTag("no_vanilla_drops");
        }

        // Register
        plugin.getMobRegistry().addInstance(mob);

        // Boss bar for elite+
        if (tier.usesBossBar()) {
            plugin.getDisplayEngine().createBossBar(mob);
        }

        // Display health bar above head
        plugin.getDisplayEngine().spawnHealthBar(mob);

        return mob;
    }

    private void applyAttributes(LivingEntity entity, MobStats stats) {
        // Paper 1.21 dropped GENERIC_* names. Vanilla HP is capped for display;
        // true SkyBlock HP lives on CustomMob.
        double vanillaHp = Math.min(stats.getMaxHealth(), 2048.0);
        setAttr(entity, Attribute.MAX_HEALTH,              vanillaHp);
        try { entity.setHealth(vanillaHp); } catch (Exception ignored) {}
        setAttr(entity, Attribute.ATTACK_DAMAGE,           stats.getDamage());
        setAttr(entity, Attribute.MOVEMENT_SPEED,          stats.getMovementSpeed());
        setAttr(entity, Attribute.KNOCKBACK_RESISTANCE,    stats.getKnockbackResistance());
        setAttr(entity, Attribute.FOLLOW_RANGE,            stats.getDetectionRange());
    }

    private void setAttr(LivingEntity e, Attribute attr, double value) {
        var inst = e.getAttribute(attr);
        if (inst != null) inst.setBaseValue(value);
    }
}
