package com.peropixel.sbcombat.spawn;

import com.peropixel.sbcombat.SBCombat;
import com.peropixel.sbcombat.combat.CombatState;
import com.peropixel.sbcombat.damage.DamageContext;
import com.peropixel.sbcombat.mobs.CustomMob;
import org.bukkit.*;
import org.bukkit.entity.Player;
import java.util.*;

/**
 * Handles mob death, loot, XP distribution, and kill notifications.
 */
public class MobLifecycleManager {

    private final SBCombat plugin;

    public MobLifecycleManager(SBCombat plugin) { this.plugin = plugin; }

    public void onMobDeath(CustomMob mob, DamageContext ctx) {
        mob.setCombatState(CombatState.DEAD);

        // Remove boss bar / health bar
        plugin.getDisplayEngine().removeBossBar(mob.getInstanceId());
        plugin.getDisplayEngine().removeHealthBar(mob.getInstanceId());

        // Kill message
        broadcastKill(mob, ctx);

        // Loot distribution (top contributors get drops)
        plugin.getLootEngine().distributeLoot(mob);

        // XP distribution by damage contribution
        distributeXP(mob);

        // Collection XP / Quest tracking
        notifyIntegrations(mob, ctx);

        // Remove from registry and kill entity
        plugin.getMobRegistry().removeInstance(mob.getInstanceId());
        if (mob.getEntity() != null && mob.getEntity().isValid()) {
            mob.getEntity().remove();
        }
    }

    private void broadcastKill(CustomMob mob, DamageContext ctx) {
        String killerName = ctx.isPlayerAttacker() ? ctx.getAttackerPlayer().getName() : "Unknown";
        String msg = mob.getTier().getColor() + "☠ " + mob.getDisplayName()
            + " §7was slain by §e" + killerName + "§7!";

        // World boss = server-wide
        if (mob.getTier() == com.peropixel.sbcombat.mobs.MobTier.WORLD_BOSS) {
            Bukkit.broadcastMessage("§6§l[World Boss] §r" + msg);
        } else if (mob.getTier().usesBossBar()) {
            mob.getEntity().getNearbyEntities(100,100,100).stream()
                .filter(e->e instanceof Player)
                .forEach(p->((Player)p).sendMessage(msg));
        }
    }

    private void distributeXP(CustomMob mob) {
        double totalDmg = mob.getTotalDamageDealt();
        if (totalDmg <= 0) return;
        int baseXp = mob.getLevel() * mob.getTier().getLootQuality();

        mob.getDamageContribution().forEach((uuid, dmg) -> {
            Player p = Bukkit.getPlayer(uuid);
            if (p == null) return;
            double share = dmg / totalDmg;
            int xp = (int)(baseXp * share);
            if (xp > 0) p.giveExp(xp);
            // SB-Skills XP
            plugin.getIntegrations().grantCombatSkillXp(p, (long)(xp * 2));
        });
    }

    private void notifyIntegrations(CustomMob mob, DamageContext ctx) {
        // Quest tracking: KILL_MOB
        mob.getDamageContribution().keySet().forEach(uid -> {
            Player p = Bukkit.getPlayer(uid);
            if (p == null) return;
            plugin.getIntegrations().trackMobKill(p, mob.getMobId(), mob.getTier());
            // Collection XP: COMBAT
            plugin.getIntegrations().grantCollectionXp(p, "COMBAT",
                (long)(mob.getStats().getMaxHealth() * 0.5));
        });
    }
}
