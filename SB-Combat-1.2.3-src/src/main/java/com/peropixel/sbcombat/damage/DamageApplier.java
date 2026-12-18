package com.peropixel.sbcombat.damage;

import com.peropixel.sbcombat.SBCombat;
import com.peropixel.sbcombat.mobs.CustomMob;
import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.event.entity.EntityDamageEvent;

/**
 * Applies a DamageResult to the target entity.
 * For CustomMobs: updates currentHealth, triggers death if needed.
 * For Players: adjusts vanilla HP via entity.damage() with NoDamageTicks bypass.
 */
public class DamageApplier {

    private final SBCombat plugin;

    public DamageApplier(SBCombat plugin) { this.plugin = plugin; }

    public void apply(DamageResult result, DamageContext ctx) {
        if (result.getFinalDamage() <= 0) return;
        LivingEntity target = ctx.getTarget();

        // ── Custom mob takes damage ────────────────────────────────────
        if (ctx.isTargetCustomMob()) {
            CustomMob mob = ctx.getTargetMob();
            mob.applyDamage(result.getFinalDamage(), ctx.isPlayerAttacker() ? ctx.getAttackerPlayer().getUniqueId() : null);

            // Sync vanilla HP for death detection (keeps vanilla death drops, exp, etc.)
            double ratio = mob.getCurrentHealth() / mob.getMaxHealth();
            var maxAttr = target.getAttribute(org.bukkit.attribute.Attribute.MAX_HEALTH);
            double vanillaMaxHp = maxAttr != null ? maxAttr.getValue() : 20.0;
            try {
                target.setHealth(Math.max(0.01, Math.min(vanillaMaxHp, ratio * vanillaMaxHp)));
            } catch (Exception ignored) {}

            // Damage indicator
            plugin.getDisplayEngine().showDamageIndicator(target.getLocation(), result);

            // Death
            if (mob.getCurrentHealth() <= 0) {
                plugin.getMobLifecycleManager().onMobDeath(mob, ctx);
            }

            // Update health bar hologram
            plugin.getDisplayEngine().updateHealthBar(mob);
            return;
        }

        // ── Player takes damage ────────────────────────────────────────
        if (target instanceof Player player) {
            target.setNoDamageTicks(0);
            target.damage(result.getFinalDamage());
            plugin.getDisplayEngine().showDamageIndicator(target.getLocation(), result);

            if (result.isCritical()) {
                target.getWorld().spawnParticle(Particle.CRIT, target.getLocation().add(0,1,0), 20, 0.3,0.5,0.3);
            }
        }
    }
}
