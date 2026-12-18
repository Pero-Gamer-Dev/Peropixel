package com.peropixel.sbitems.engine;

import com.peropixel.sbitems.SBItems;
import com.peropixel.sbitems.model.*;
import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.*;

import java.util.*;

/**
 * Intercepts EntityDamageByEntityEvent and replaces vanilla damage
 * with the SBItem stat system:
 *   Final Damage = (BASE_DMG + STRENGTH*0.5) * critMult * skillMult * conditionals
 *
 * Also handles:
 * - Crit calculation + visual (lightning flash, sound, particle)
 * - Passive weapon ability triggers (HIT_ENTITY)
 * - Set-bonus HIT_ENTITY abilities (storm strike etc.)
 * - Skill XP grant on kill
 * - Item evolution XP grant on hit
 */
public class CombatEngine {

    private final SBItems plugin;
    private final Random random = new Random();

    // Bleed tracker: entityId → {endTime, damagePerTick}
    private final Map<UUID, double[]> bleedingEntities = new HashMap<>();

    public CombatEngine(SBItems plugin) { this.plugin = plugin; }

    public void handleAttack(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Player attacker)) return;
        if (!(event.getEntity() instanceof LivingEntity target)) return;

        ItemStack hand = attacker.getInventory().getItemInMainHand();
        Optional<SBItem> itemOpt = plugin.getItemRegistry().fromItemStack(hand);
        ItemStats stats = plugin.getStatEngine().getCachedStats(attacker);

        // Base damage from stats (or vanilla if no SBItem)
        double baseDmg = itemOpt.isPresent()
            ? stats.get(ItemStat.DAMAGE) + stats.get(ItemStat.STRENGTH) * 0.5
            : event.getDamage();

        // Crit
        double critChance = stats.get(ItemStat.CRIT_CHANCE) / 100.0;
        boolean isCrit    = random.nextDouble() < Math.min(critChance, 1.0);
        double critMult   = isCrit ? 1.0 + stats.get(ItemStat.CRIT_DAMAGE) / 100.0 : 1.0;
        double finalDmg   = baseDmg * critMult;

        // Conditional passives from held item
        if (itemOpt.isPresent()) {
            finalDmg = applyPassiveConditions(attacker, target, itemOpt.get(), finalDmg, stats);
        }

        // Set-bonus passive conditionals (storm set etc.)
        ItemStack[] armor = attacker.getInventory().getArmorContents();
        for (ItemStack piece : armor) {
            Optional<SBItem> def = plugin.getItemRegistry().fromItemStack(piece);
            if (def.isEmpty()) continue;
            String setId = def.get().getSetId();
            if (setId == null) continue;
            plugin.getItemRegistry().getSetBonus(setId).ifPresent(bonus -> {
                for (ItemAbility ab : bonus.getBonusAbilities()) {
                    if (ab.getTrigger() == AbilityTrigger.HIT_ENTITY) {
                        plugin.getAbilityEngine().trigger(attacker, target, ab, hand);
                    }
                }
            });
        }

        // Apply damage
        event.setDamage(Math.max(0.5, finalDmg));

        // Crit visuals
        if (isCrit) {
            target.getWorld().spawnParticle(Particle.CRIT, target.getLocation().add(0, 1, 0), 12, 0.3, 0.3, 0.3, 0.1);
            attacker.playSound(attacker.getLocation(), Sound.ENTITY_PLAYER_ATTACK_CRIT, 1.0f, 1.2f);
            showDamageIndicator(target, finalDmg, true);
        } else {
            showDamageIndicator(target, finalDmg, false);
        }

        // HIT_ENTITY abilities on held item
        if (itemOpt.isPresent()) {
            for (ItemAbility ab : itemOpt.get().getAbilities()) {
                if (ab.getTrigger() == AbilityTrigger.HIT_ENTITY) {
                    plugin.getAbilityEngine().trigger(attacker, target, ab, hand);
                }
            }
        }

        // Item XP (1 XP per hit)
        if (itemOpt.isPresent()) {
            plugin.getItemManager().addItemXp(attacker, hand, 1);
        }

        // Skill XP on kill (deferred check)
        if (target.getHealth() - event.getFinalDamage() <= 0) {
            onKill(attacker, target, itemOpt);
        }
    }

    public void onBowShoot(Player shooter, ItemStack bow, Entity projectile) {
        Optional<SBItem> itemOpt = plugin.getItemRegistry().fromItemStack(bow);
        if (itemOpt.isEmpty()) return;
        if (!(projectile instanceof AbstractArrow arrow)) return;

        for (ItemAbility ab : itemOpt.get().getAbilities()) {
            if (!"phase_arrow".equals(ab.getAbilityId()) && !"echo_arrow".equals(ab.getAbilityId())) continue;
            int pierce = (int) ab.getParam("pierce_count");
            if (pierce <= 0) pierce = 3;
            // Vanilla pierceLevel N means the arrow can pass through N entities.
            // To hit up to 3 enemies we need pierceLevel 2 (hit 1 + pass 2).
            arrow.setPierceLevel(Math.max(0, Math.min(127, pierce - 1)));
            arrow.setBounce(false);
            if ("phase_arrow".equals(ab.getAbilityId())) {
                try { arrow.setVisualFire(false); } catch (Throwable ignored) {}
            }
        }
    }

    public void handleProjectileHit(EntityDamageByEntityEvent event, Player shooter, Projectile projectile) {
        if (!(event.getEntity() instanceof LivingEntity target)) return;
        ItemStack bow = shooter.getInventory().getItemInMainHand();
        Optional<SBItem> itemOpt = plugin.getItemRegistry().fromItemStack(bow);
        ItemStats stats = plugin.getStatEngine().getCachedStats(shooter);

        double baseDmg = itemOpt.isPresent()
                ? stats.get(ItemStat.DAMAGE) + stats.get(ItemStat.STRENGTH) * 0.5
                : event.getDamage();

        if (itemOpt.isPresent()) {
            for (ItemAbility ab : itemOpt.get().getAbilities()) {
                if ("phase_arrow".equals(ab.getAbilityId())) {
                    double pct = ab.getParam("damage_pct");
                    if (pct <= 0) pct = 0.80;
                    baseDmg *= pct;
                }
            }
            baseDmg = applyPassiveConditions(shooter, target, itemOpt.get(), baseDmg, stats);
        }

        double critChance = stats.get(ItemStat.CRIT_CHANCE) / 100.0;
        boolean isCrit = random.nextDouble() < Math.min(critChance, 1.0);
        double critMult = isCrit ? 1.0 + stats.get(ItemStat.CRIT_DAMAGE) / 100.0 : 1.0;
        event.setDamage(Math.max(0.5, baseDmg * critMult));

        if (itemOpt.isPresent()) {
            plugin.getItemManager().addItemXp(shooter, bow, 1);
            if (target.getHealth() - event.getFinalDamage() <= 0) {
                onKill(shooter, target, itemOpt);
            }
        }
    }

    private double applyPassiveConditions(Player attacker, LivingEntity target, SBItem item, double dmg, ItemStats stats) {
        for (ItemAbility ab : item.getAbilities()) {
            if (ab.getTrigger() != AbilityTrigger.PASSIVE) continue;
            dmg = switch (ab.getAbilityId()) {
                case "stone_slayer"  -> isStoneType(target) ? dmg * (1 + ab.getParam("stone_bonus")) : dmg;
                case "prey_mark"     -> isPassiveAnimal(target) ? dmg * (1 + ab.getParam("animal_bonus")) : dmg;
                case "backstab"      -> isBackstab(attacker, target) ? dmg * (1 + ab.getParam("backstab_bonus")) : dmg;
                case "void_surge"    -> isDark(target) ? dmg * (1 + ab.getParam("dark_bonus")) : dmg;
                case "solar_flare"   -> isDay(target)  ? dmg * (1 + ab.getParam("day_bonus")) : dmg;
                case "moonlight"     -> isNight(target) ? dmg * (1 + ab.getParam("night_bonus")) : dmg;
                case "phase_arrow"   -> dmg; // handled separately in projectile
                case "stone_slayer_pickup" -> dmg;
                default              -> dmg;
            };
        }
        return dmg;
    }

    private void onKill(Player killer, LivingEntity victim, Optional<SBItem> item) {
        // Skill XP
        int xp = (int)(victim.getMaxHealth() * 0.5);
        grantSkillXp(killer, "COMBAT", xp);

        // Moonlight HP regen on kill
        item.ifPresent(it -> it.getAbilities().stream()
            .filter(ab -> "moonlight".equals(ab.getAbilityId()) && isNight(victim))
            .findFirst().ifPresent(ab -> {
                double hp = ab.getParam("hp_regen");
                killer.setHealth(Math.min(killer.getAttribute(org.bukkit.attribute.Attribute.MAX_HEALTH).getValue(), killer.getHealth() + hp));
            }));
    }

    /** Tick bleed effects — called every 20 ticks from plugin scheduler. */
    public void tickBleed() {
        long now = System.currentTimeMillis();
        Iterator<Map.Entry<UUID, double[]>> it = bleedingEntities.entrySet().iterator();
        while (it.hasNext()) {
            var entry = it.next();
            Entity e = Bukkit.getEntity(entry.getKey());
            if (!(e instanceof LivingEntity le) || !le.isValid() || le.isDead()) { it.remove(); continue; }
            double[] data = entry.getValue(); // [endTimeMs, pctPerTick]
            if (now > data[0]) { it.remove(); continue; }
            double dmg = le.getMaxHealth() * data[1];
            le.damage(dmg);
            le.getWorld().spawnParticle(Particle.DAMAGE_INDICATOR, le.getLocation().add(0,1,0), 3, 0.2, 0.2, 0.2, 0);
        }
    }

    public void startBleed(LivingEntity target, long durationMs, double pctPerTick) {
        bleedingEntities.put(target.getUniqueId(), new double[]{ System.currentTimeMillis() + durationMs, pctPerTick });
    }

    // --- Conditionals ---
    private boolean isBackstab(Player a, LivingEntity t) {
        var tDir = t.getLocation().getDirection(); var aDir = a.getLocation().getDirection();
        return tDir.dot(aDir) > 0.5;
    }
    private boolean isDark(Entity e)  { return e.getLocation().getBlock().getLightLevel() <= 7; }
    private boolean isDay(Entity e)   { return e.getWorld().getTime() < 12300 || e.getWorld().getTime() > 23850; }
    private boolean isNight(Entity e) { return !isDay(e); }
    private boolean isStoneType(Entity e) { return e instanceof Silverfish || e instanceof Guardian || e instanceof IronGolem || e instanceof Golem; }
    private boolean isPassiveAnimal(Entity e) { return e instanceof Animals && !(e instanceof Wolf) && !(e instanceof PolarBear); }

    private void showDamageIndicator(LivingEntity target, double dmg, boolean crit) {
        String tag = crit ? "§c§l✦ " + (int)dmg : "§f" + (int)dmg;
        target.getWorld().spawnParticle(Particle.DAMAGE_INDICATOR, target.getLocation().add(0, 2, 0), 1, 0.1, 0.1, 0.1, 0);
    }

    private void grantSkillXp(Player p, String skill, int xp) {
        try {
            var sp = (com.peropixel.sbskills.SBSkills) Bukkit.getPluginManager().getPlugin("SB-Skills");
            if (sp != null) sp.getSkillManager().grantXp(p, com.peropixel.sbskills.model.SkillCategory.valueOf(skill), xp);
        } catch (Exception ignored) {}
    }
}
