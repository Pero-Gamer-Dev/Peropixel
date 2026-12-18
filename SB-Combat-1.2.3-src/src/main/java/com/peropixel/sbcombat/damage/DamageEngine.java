package com.peropixel.sbcombat.damage;

import com.peropixel.sbcombat.SBCombat;
import com.peropixel.sbcombat.mobs.CustomMob;
import com.peropixel.sbcombat.mobs.MobStats;
import com.peropixel.sbcombat.effects.EffectType;
import org.bukkit.entity.Player;
import java.util.Random;

/**
 * Resolves all damage through the full pipeline:
 *   Raw → Defense reduction → Magic resistance → Crit → Effect modifiers → Final
 *
 * Formula:
 *   physicalReduction = defense / (defense + 100)
 *   magicReduction    = magicRes / (magicRes + 100)
 *   effectiveDamage   = raw * (1 - reduction)
 *   critDamage        = effectiveDamage * (1 + critDamageMult) if crit
 *
 * TRUE damage bypasses all reductions.
 * VOID damage bypasses magic resistance only.
 * HEAL is negative (grants HP).
 */
public class DamageEngine {

    private final SBCombat plugin;
    private final Random rng = new Random();

    // Base crit chance/damage when no SB-Items stats available
    private static final double BASE_CRIT_CHANCE  = 0.05;
    private static final double BASE_CRIT_DAMAGE  = 1.5;

    public DamageEngine(SBCombat plugin) { this.plugin = plugin; }

    public DamageResult calculate(DamageContext ctx) {
        double raw = ctx.getRawDamage();
        if (raw <= 0) return new DamageResult(0, 0, 0, false, false, ctx.getDamageType());

        // Player attacker: read stats from SB-Items
        double playerDamage = raw;
        double critChance = BASE_CRIT_CHANCE;
        double critDamageMult = BASE_CRIT_DAMAGE;

        if (ctx.isPlayerAttacker()) {
            double[] pStats = plugin.getIntegrations().getPlayerCombatStats(ctx.getAttackerPlayer());
            playerDamage += pStats[0];   // bonus damage
            critChance   += pStats[1];   // bonus crit chance
            critDamageMult += pStats[2]; // bonus crit damage
        }

        // Crit check
        boolean isCrit = rollCrit(critChance, ctx);
        if (isCrit) playerDamage *= critDamageMult;

        // Defense reduction
        double finalDamage = playerDamage;
        double absorbed = 0;

        if (ctx.isTargetCustomMob()) {
            CustomMob target = ctx.getTargetMob();
            MobStats stats = target.getStats();

            if (ctx.getDamageType() != DamageType.TRUE) {
                if (ctx.getDamageType().isAffectedByDefense()) {
                    double reduction = stats.getDefense() / (stats.getDefense() + 100.0);
                    // VULNERABLE effect reduces defense
                    if (target.hasEffect(EffectType.VULNERABLE)) reduction *= 0.5;
                    absorbed += playerDamage * reduction;
                    finalDamage = playerDamage * (1 - reduction);
                }
                if (ctx.getDamageType().isAffectedByMagicRes() && ctx.getDamageType() != DamageType.VOID) {
                    double magRed = stats.getMagicResistance() / (stats.getMagicResistance() + 100.0);
                    absorbed += finalDamage * magRed;
                    finalDamage *= (1 - magRed);
                }
            }

            // Crit resistance
            if (isCrit && stats.getCritResistance() > 0) {
                double critAbsorb = (finalDamage * (critDamageMult - 1)) * stats.getCritResistance();
                absorbed += critAbsorb; finalDamage -= critAbsorb;
            }

            // SHIELDED effect absorbs 30% damage
            if (target.hasEffect(EffectType.SHIELDED)) {
                double shield = finalDamage * 0.3;
                absorbed += shield; finalDamage -= shield;
            }

            // WEAKENED mob takes extra 20%
            if (target.hasEffect(EffectType.WEAKENED)) finalDamage *= 1.20;
            // MARKED mob takes extra 30%
            if (target.hasEffect(EffectType.MARKED))   finalDamage *= 1.30;
        }

        // Mob attacking player: defense from SB-Items armor stats
        if (ctx.isMobAttacker() && ctx.getTarget() instanceof Player player) {
            double armor = plugin.getIntegrations().getPlayerDefense(player);
            double magRes = plugin.getIntegrations().getPlayerMagicResist(player);
            if (ctx.getDamageType().isAffectedByDefense()) {
                double red = armor / (armor + 100.0);
                absorbed += finalDamage * red;
                finalDamage *= (1 - red);
            }
            if (ctx.getDamageType().isAffectedByMagicRes()) {
                double red = magRes / (magRes + 100.0);
                absorbed += finalDamage * red;
                finalDamage *= (1 - red);
            }
        }

        finalDamage = Math.max(1, finalDamage); // minimum 1 damage
        return new DamageResult(finalDamage, raw, absorbed, isCrit, false, ctx.getDamageType());
    }

    private boolean rollCrit(double chance, DamageContext ctx) {
        // Mobs attacking players: use mob crit chance (lower)
        if (ctx.isMobAttacker()) chance = 0.10;
        // Ability damage always can crit
        return rng.nextDouble() < Math.min(0.95, chance);
    }
}
