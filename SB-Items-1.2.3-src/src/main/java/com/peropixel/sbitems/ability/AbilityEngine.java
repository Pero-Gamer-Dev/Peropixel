package com.peropixel.sbitems.ability;

import com.peropixel.sbitems.SBItems;
import com.peropixel.sbitems.model.*;
import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.*;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.*;

/**
 * Central dispatcher for all SBItem ability triggers.
 * Each ability ID is handled by its own logic block.
 * Cooldowns tracked per player per ability in memory.
 *
 * call sites:
 *  - CombatEngine    → HIT_ENTITY
 *  - ItemListener    → RIGHT_CLICK, LEFT_CLICK, SNEAK_RIGHT_CLICK, CONSUME
 *  - StatEngine      → PASSIVE (applied continuously)
 *  - ItemListener    → TAKE_DAMAGE (armor set bonuses)
 *  - ToolEngine      → BLOCK_BREAK
 */
public class AbilityEngine {

    private final SBItems plugin;
    private final Random  random = new Random();
    // key: playerUUID + ":" + abilityId → cooldown expiry ms
    private final Map<String, Long> cooldowns = new HashMap<>();

    public AbilityEngine(SBItems plugin) { this.plugin = plugin; }

    // ------------------------------------------------------------------
    // Main dispatch
    // ------------------------------------------------------------------

    public void trigger(Player player, LivingEntity target, ItemAbility ability, ItemStack sourceStack) {
        if (ability.isPassive()) return; // passives handled by StatEngine/CombatEngine directly

        // Cooldown check
        if (ability.hasCooldown()) {
            String cdKey = player.getUniqueId() + ":" + ability.getAbilityId();
            long now = System.currentTimeMillis();
            long exp = cooldowns.getOrDefault(cdKey, 0L);
            if (now < exp) {
                double remaining = (exp - now) / 1000.0;
                player.sendMessage("§c✦ " + ability.getDisplayName() + " §7on cooldown — §f" + String.format("%.1f", remaining) + "s remaining.");
                return;
            }
            cooldowns.put(cdKey, now + ability.getCooldownMs());
        }

        dispatch(player, target, ability, sourceStack);
    }

    /** Convenience: trigger without a target entity. */
    public void trigger(Player player, ItemAbility ability, ItemStack sourceStack) {
        trigger(player, null, ability, sourceStack);
    }

    // ------------------------------------------------------------------
    // Ability dispatch by ID
    // ------------------------------------------------------------------

    private void dispatch(Player player, LivingEntity target, ItemAbility ab, ItemStack stack) {
        switch (ab.getAbilityId()) {

            // --- Weapon: HIT_ENTITY passives with on-hit effects ---
            case "ember_strike"    -> applyFire(target, (int)ab.getParam("fire_ticks"), ab.getParam("fire_damage"));
            case "lightning_call"  -> { if (random.nextDouble() < ab.getParam("lightning_chance")) strikeAt(target); }
            case "frost_bite"      -> applyPotion(target, PotionEffectType.SLOWNESS, (int)ab.getParam("slow_ticks"), (int)ab.getParam("slow_amp"));
            case "lifesteal"       -> heal(player, target == null ? 0 : target.getMaxHealth() * ab.getParam("steal_pct"));
            case "backstab"        -> {} // handled in CombatEngine conditionally
            case "chaos_strike"    -> applyRandomEffect(player, target);
            case "time_split"      -> { if (target != null && random.nextDouble() < ab.getParam("double_chance")) delayedHit(player, target, ab.getParam("second_pct")); }
            case "storm_strike"    -> { if (target != null && random.nextDouble() < ab.getParam("lightning_chance")) strikeAt(target); }

            // --- Weapon: RIGHT_CLICK active ---
            case "sonic_boom"      -> sonicBoom(player, ab);
            case "bleeding_swipe"  -> bleedingSwipe(player, ab);
            case "gravity_slam"    -> gravitySlam(player, ab);
            case "death_harvest"   -> deathHarvest(player, ab);
            case "chain_lightning" -> chainLightning(player, ab);
            case "dimension_shift" -> dimensionShift(player, ab);
            case "reality_rend"    -> {} // handled in CombatEngine (random bonus)

            // --- Tool: BLOCK_BREAK ---
            case "crystal_luck"    -> {} // handled in ToolEngine
            case "golden_log"      -> {} // handled in ToolEngine
            case "auto_replant"    -> {} // handled in ToolEngine

            // --- Tool: RIGHT_CLICK ---
            case "tree_topple"     -> plugin.getToolEngine().fellTree(player, ab);
            case "seismic_blast"   -> plugin.getToolEngine().seismicBlast(player, ab);
            case "titan_sweep"     -> plugin.getToolEngine().titanSweep(player, ab);
            case "growth_burst"    -> plugin.getToolEngine().growthBurst(player, ab);

            // --- Backpacks ---
            case "backpack_small", "backpack_medium", "backpack_large" -> plugin.getToolEngine().openBackpack(player, ab, stack);

            // --- Artifacts: RIGHT_CLICK ---
            case "minion_charge"   -> minionCharge(player, ab);

            // --- Consumables ---
            case "divine_blessing" -> godPotion(player, ab);
            case "fishing_boost"   -> fishingBoost(player, ab);

            // --- Special ---
            case "glitch_use"      -> glitchEffect(player, ab);

            // --- Armor set: TAKE_DAMAGE ---
            case "burn_aura"       -> { if (target != null) applyFire(target, (int)ab.getParam("fire_ticks"), 1.0); }
            case "ice_reflect"     -> { if (target != null) applyPotion(target, PotionEffectType.SLOWNESS, (int)ab.getParam("slow_ticks"), (int)ab.getParam("slow_amp")); }
            case "storm_strike_set"-> { if (target != null && random.nextDouble() < 0.30) strikeAt(target); }

            default -> plugin.getLogger().warning("Unknown ability: " + ab.getAbilityId());
        }
    }

    // ------------------------------------------------------------------
    // Active ability implementations
    // ------------------------------------------------------------------

    private void sonicBoom(Player p, ItemAbility ab) {
        double radius = ab.getParam("aoe_radius");
        double dmg    = ab.getParam("aoe_damage");
        int nausea    = (int)ab.getParam("nausea_ticks");
        p.getWorld().spawnParticle(Particle.SONIC_BOOM, p.getLocation().add(p.getLocation().getDirection().multiply(2)), 1);
        p.getWorld().playSound(p.getLocation(), Sound.ENTITY_WARDEN_SONIC_BOOM, 1.5f, 1.0f);
        for (Entity e : p.getNearbyEntities(radius, radius, radius)) {
            if (!(e instanceof LivingEntity le) || e == p) continue;
            le.damage(dmg, p);
            applyPotion(le, PotionEffectType.NAUSEA, nausea, 0);
        }
        msg(p, "§b💥 Sonic Boom! Shockwave unleashed!");
    }

    private void bleedingSwipe(Player p, ItemAbility ab) {
        double range   = ab.getParam("range");
        long ticks     = (long)ab.getParam("bleed_ticks");
        double pct     = ab.getParam("hp_pct_per_tick");
        int count = 0;
        for (Entity e : p.getNearbyEntities(range, range, range)) {
            if (!(e instanceof LivingEntity le) || e == p) continue;
            plugin.getCombatEngine().startBleed(le, ticks * 50L, pct);
            le.getWorld().spawnParticle(Particle.DAMAGE_INDICATOR, le.getLocation().add(0,1,0), 5, 0.3, 0.3, 0.3, 0);
            count++;
        }
        msg(p, "§c🩸 Bleeding Swipe! " + count + " enemies bleeding for 10s!");
        p.getWorld().playSound(p.getLocation(), Sound.ENTITY_PLAYER_ATTACK_SWEEP, 1.5f, 0.6f);
    }

    private void gravitySlam(Player p, ItemAbility ab) {
        double radius = ab.getParam("pull_radius");
        double dmg    = ab.getParam("slam_damage");
        double kb     = ab.getParam("knockback_mult");
        if (radius <= 0) radius = 6.0;
        if (dmg <= 0) dmg = 12.0;
        if (kb <= 0) kb = 3.0;
        int count = 0;
        for (Entity e : p.getNearbyEntities(radius, radius, radius)) {
            if (!(e instanceof LivingEntity le) || e.equals(p)) continue;
            org.bukkit.util.Vector pull = p.getLocation().toVector().subtract(le.getLocation().toVector());
            if (pull.lengthSquared() < 0.0001) pull = p.getLocation().getDirection();
            pull.normalize();
            le.setVelocity(pull.clone().multiply(1.5).setY(0.5));
            final org.bukkit.util.Vector slamDir = pull.clone();
            final double slamDmg = dmg;
            final double slamKb = kb;
            new BukkitRunnable() { @Override public void run() {
                if (!le.isDead() && le.isValid()) {
                    le.setVelocity(slamDir.clone().multiply(-slamKb).setY(0.35));
                    le.damage(slamDmg, p);
                }
            }}.runTaskLater(plugin, 8L);
            count++;
        }
        p.getWorld().spawnParticle(Particle.EXPLOSION, p.getLocation(), 6, 0.6, 0.3, 0.6, 0);
        p.getWorld().playSound(p.getLocation(), Sound.ENTITY_IRON_GOLEM_ATTACK, 1.5f, 0.5f);
        p.getWorld().playSound(p.getLocation(), Sound.ENTITY_GENERIC_EXPLODE, 0.6f, 1.4f);
        msg(p, "§6⚒ Gravity Slam! §7Hit §f" + count + " §7enemies.");
    }

    private void deathHarvest(Player p, ItemAbility ab) {
        double radius = ab.getParam("aoe_radius");
        double dmg    = ab.getParam("aoe_damage");
        double healPct= ab.getParam("heal_pct");
        double totalDmg = 0;
        for (Entity e : p.getNearbyEntities(radius, radius, radius)) {
            if (!(e instanceof LivingEntity le) || e == p) continue;
            le.damage(dmg, p); totalDmg += dmg;
        }
        if (totalDmg > 0) heal(p, totalDmg * healPct);
        p.getWorld().spawnParticle(Particle.SWEEP_ATTACK, p.getLocation().add(0,1,0), 8, 0.5, 0.3, 0.5, 0);
        p.getWorld().playSound(p.getLocation(), Sound.ENTITY_PLAYER_ATTACK_SWEEP, 1.5f, 0.7f);
        msg(p, "§5☠ Death Harvest! Healed §a" + String.format("%.1f", totalDmg * healPct) + " HP§5 from " + (int)(totalDmg/dmg) + " targets!");
    }

    private void chainLightning(Player p, ItemAbility ab) {
        int jumps     = (int)ab.getParam("jump_count");
        double range  = ab.getParam("jump_range");
        double dmg    = ab.getParam("damage_per_jump");
        List<LivingEntity> hit = new ArrayList<>();
        LivingEntity current = findNearest(p, range, hit);
        for (int i = 0; i < jumps && current != null; i++) {
            current.damage(dmg, p); current.getWorld().strikeLightningEffect(current.getLocation());
            hit.add(current); current = findNearest(current, range, hit);
        }
        msg(p, "§e⚡ Chain Lightning! Hit " + hit.size() + " targets!");
    }

    private void dimensionShift(Player p, ItemAbility ab) {
        double dist   = ab.getParam("distance");
        double dmg    = ab.getParam("pass_damage");
        var dir = p.getLocation().getDirection().normalize();
        List<LivingEntity> passed = new ArrayList<>();
        for (double d = 1; d <= dist; d++) {
            var loc = p.getLocation().add(dir.clone().multiply(d));
            for (Entity e : p.getNearbyEntities(1, 1, 1)) {
                if (e instanceof LivingEntity le && le != p && !passed.contains(le)) {
                    le.damage(dmg, p); passed.add(le);
                }
            }
        }
        var dest = p.getLocation().add(dir.multiply(dist));
        dest.setY(p.getWorld().getHighestBlockYAt(dest) + 1);
        p.teleport(dest);
        p.getWorld().spawnParticle(Particle.PORTAL, p.getLocation(), 20, 0.5, 1, 0.5, 0.2);
        msg(p, "§5✦ Dimension Shift! Passed through " + passed.size() + " entities!");
    }

    private void minionCharge(Player p, ItemAbility ab) {
        double range = ab.getParam("range");
        try {
            var api = Bukkit.getServicesManager().load(com.peropixel.sbminions.api.MinionAPI.class);
            if (api == null) { msg(p, "§cMinion system not available."); return; }
            var minions = api.getMinionsByOwner(p.getUniqueId());
            int count = 0;
            for (var m : minions) {
                org.bukkit.World mWorld = Bukkit.getWorld(m.getWorldName());
                if (mWorld == null) continue; // world not loaded, skip
                org.bukkit.Location mLoc = m.getLocation(mWorld);
                if (mLoc == null) continue;
                if (mLoc.distance(p.getLocation()) <= range) {
                    api.addEnergy(m.getMinionId(), 100); count++;
                }
            }
            msg(p, "§e⚡ Energy Orb: Recharged §f" + count + "§e nearby minions!");
        } catch (Exception e) { msg(p, "§cCould not reach Minion API."); }
    }

    private void godPotion(Player p, ItemAbility ab) {
        int dur = (int)ab.getParam("duration_ticks");
        PotionEffect[] effects = {
            new PotionEffect(PotionEffectType.SPEED,        dur, 1),
            new PotionEffect(PotionEffectType.HASTE,        dur, 1),
            new PotionEffect(PotionEffectType.STRENGTH,     dur, 1),
            new PotionEffect(PotionEffectType.RESISTANCE,   dur, 1),
            new PotionEffect(PotionEffectType.JUMP_BOOST,   dur, 1),
            new PotionEffect(PotionEffectType.NIGHT_VISION, dur, 0),
            new PotionEffect(PotionEffectType.WATER_BREATHING,dur,0),
            new PotionEffect(PotionEffectType.FIRE_RESISTANCE,dur,0),
            new PotionEffect(PotionEffectType.REGENERATION, dur, 1),
            new PotionEffect(PotionEffectType.SATURATION,   dur, 0)
        };
        for (PotionEffect ef : effects) p.addPotionEffect(ef);
        p.getWorld().spawnParticle(Particle.TOTEM_OF_UNDYING, p.getLocation().add(0,1,0), 60, 0.5, 0.5, 0.5, 0.3);
        p.getWorld().playSound(p.getLocation(), Sound.ITEM_TOTEM_USE, 1.0f, 1.0f);
        msg(p, "§6✦ §lGod Potion§r§6! All buffs active for §e24 hours§6!");
    }

    private void fishingBoost(Player p, ItemAbility ab) {
        int dur = (int)ab.getParam("duration_ticks");
        int amp = (int)ab.getParam("lure_amp");
        p.addPotionEffect(new PotionEffect(PotionEffectType.LUCK, dur, amp));
        p.addPotionEffect(new PotionEffect(PotionEffectType.DOLPHINS_GRACE, dur, 0));
        msg(p, "§b🎣 Fisher Pie: Fishing boost active for §e10 minutes§b!");
    }

    private void glitchEffect(Player p, ItemAbility ab) {
        int roll = random.nextInt(5);
        switch (roll) {
            case 0 -> {
                var loc = p.getLocation().add(random.nextInt(10)-5, 0, random.nextInt(10)-5);
                loc.setY(p.getWorld().getHighestBlockYAt(loc) + 1);
                p.teleport(loc); msg(p, "§5⚠ Glitch: Teleported!"); }
            case 1 -> { heal(p, 10); msg(p, "§a⚠ Glitch: Healed 10 HP!"); }
            case 2 -> { p.getWorld().createExplosion(p.getLocation(), 2.0f, false, false); msg(p, "§c⚠ Glitch: Explosion!"); }
            case 3 -> { p.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 200, 4)); msg(p, "§e⚠ Glitch: Speed!"); }
            case 4 -> {
                var loot = new org.bukkit.inventory.ItemStack(Material.values()[random.nextInt(Material.values().length)]);
                p.getWorld().dropItemNaturally(p.getLocation(), loot); msg(p, "§d⚠ Glitch: Random item dropped!"); }
        }
    }

    private void applyRandomEffect(Player p, LivingEntity target) {
        if (target == null) return;
        int roll = random.nextInt(6);
        switch (roll) {
            case 0 -> applyFire(target, 60, 2.0);
            case 1 -> applyPotion(target, PotionEffectType.SLOWNESS, 80, 1);
            case 2 -> strikeAt(target);
            case 3 -> plugin.getCombatEngine().startBleed(target, 5000, 0.02);
            case 4 -> applyPotion(target, PotionEffectType.POISON, 100, 0);
            case 5 -> heal(p, 5);
        }
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private void applyFire(LivingEntity e, int ticks, double damagePerTick) { if (e != null) e.setFireTicks(Math.max(e.getFireTicks(), ticks)); }
    private void applyPotion(LivingEntity e, PotionEffectType t, int dur, int amp) { if (e != null) e.addPotionEffect(new PotionEffect(t, dur, amp)); }
    private void strikeAt(LivingEntity e) { if (e != null) e.getWorld().strikeLightning(e.getLocation()); }
    private void heal(Player p, double amount) {
        var attr = p.getAttribute(org.bukkit.attribute.Attribute.MAX_HEALTH);
        if (attr != null) p.setHealth(Math.min(attr.getValue(), p.getHealth() + amount));
    }
    private void delayedHit(Player p, LivingEntity t, double pct) {
        new BukkitRunnable() { @Override public void run() { if (!t.isDead()) t.damage(t.getLastDamageCause() != null ? t.getLastDamageCause().getDamage() * pct : 2, p); }
        }.runTaskLater(plugin, 2L);
    }
    private LivingEntity findNearest(Entity from, double range, List<LivingEntity> exclude) {
        return from.getNearbyEntities(range, range, range).stream()
            .filter(e -> e instanceof LivingEntity && !exclude.contains(e) && e != from)
            .map(e -> (LivingEntity)e).min(Comparator.comparingDouble(e -> e.getLocation().distanceSquared(from.getLocation()))).orElse(null);
    }
    private void msg(Player p, String m) { p.sendMessage("§6[§eSBItems§6] §r" + m); }

    public boolean isOnCooldown(Player p, String abilityId) {
        return System.currentTimeMillis() < cooldowns.getOrDefault(p.getUniqueId() + ":" + abilityId, 0L);
    }
    public long getRemainingCooldown(Player p, String abilityId) {
        return Math.max(0L, cooldowns.getOrDefault(p.getUniqueId() + ":" + abilityId, 0L) - System.currentTimeMillis());
    }
}
