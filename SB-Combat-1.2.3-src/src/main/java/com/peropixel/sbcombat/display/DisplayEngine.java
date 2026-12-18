package com.peropixel.sbcombat.display;

import com.peropixel.sbcombat.SBCombat;
import com.peropixel.sbcombat.damage.DamageResult;
import com.peropixel.sbcombat.mobs.CustomMob;
import net.md_5.bungee.api.ChatMessageType;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.*;
import org.bukkit.boss.*;
import org.bukkit.entity.*;
import org.bukkit.util.Vector;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Handles all visual feedback:
 *   - Floating damage indicators (ArmorStand text)
 *   - Health bars above mob heads (hologram ArmorStand)
 *   - Boss bars (BossBar API for Elite/Boss/WorldBoss)
 *   - Kill / phase announcement titles
 */
public class DisplayEngine {

    private final SBCombat plugin;
    // instanceId → BossBar
    private final Map<String, BossBar> bossBars   = new ConcurrentHashMap<>();
    // instanceId → health bar ArmorStand UUID
    private final Map<String, UUID>    healthBars = new ConcurrentHashMap<>();

    public DisplayEngine(SBCombat plugin) { this.plugin = plugin; }

    // ------------------------------------------------------------------
    // Damage indicator: tiny floating ArmorStand that drifts up then dies
    // ------------------------------------------------------------------

    public void showDamageIndicator(Location loc, DamageResult result) {
        World world = loc.getWorld(); if (world == null) return;

        ArmorStand as = world.spawn(loc.clone().add(
            (Math.random()-0.5)*0.8, 1.8 + Math.random()*0.4, (Math.random()-0.5)*0.8),
            ArmorStand.class, stand -> {
                stand.setVisible(false);
                stand.setGravity(false);
                stand.setSmall(true);
                stand.setMarker(true);
                stand.setCustomNameVisible(true);
                stand.setCustomName(result.getIndicator());
                stand.setInvulnerable(true);
                stand.setSilent(true);
                stand.setPersistent(false);
            });

        // Drift upward then remove
        final double[] y = {0};
        var task = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            if (!as.isValid()) return;
            y[0] += 0.03;
            as.teleport(as.getLocation().add(0, 0.03, 0));
            // Fade after 12 ticks
        }, 0L, 1L);

        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            task.cancel();
            if (as.isValid()) as.remove();
        }, 16L);
    }

    // ------------------------------------------------------------------
    // Health bar hologram above mob head
    // ------------------------------------------------------------------

    public void spawnHealthBar(CustomMob mob) {
        if (!mob.isLoaded()) return;
        Location loc = mob.getEntity().getLocation().add(0, getHologramHeight(mob), 0);
        World world = loc.getWorld(); if (world == null) return;

        ArmorStand bar = world.spawn(loc, ArmorStand.class, as -> {
            as.setVisible(false); as.setGravity(false);
            as.setSmall(true); as.setMarker(true);
            as.setCustomNameVisible(true); as.setInvulnerable(true); as.setSilent(true); as.setPersistent(false);
            as.setCustomName(mob.getHealthBar());
            as.addScoreboardTag("sbcombat_hpbar");
            as.addScoreboardTag("sbcombat_hpbar_" + mob.getInstanceId());
        });

        healthBars.put(mob.getInstanceId(), bar.getUniqueId());
    }

    public void updateHealthBar(CustomMob mob) {
        UUID barId = healthBars.get(mob.getInstanceId()); if (barId == null) return;
        Entity e = Bukkit.getEntity(barId); if (!(e instanceof ArmorStand as)) return;

        if (!mob.isLoaded()) { as.remove(); healthBars.remove(mob.getInstanceId()); return; }

        // Stick to mob
        Location newLoc = mob.getEntity().getLocation().add(0, getHologramHeight(mob), 0);
        as.teleport(newLoc);
        as.setCustomName(mob.getHealthBar());

        // Update boss bar
        BossBar bb = bossBars.get(mob.getInstanceId());
        if (bb != null) {
            bb.setProgress(Math.max(0, Math.min(1, mob.getHealthPercent())));
            bb.setTitle(mob.getTier().getColor() + mob.getDisplayName()
                + " §7" + (int)mob.getCurrentHealth() + "§8/§7" + (int)mob.getMaxHealth());
        }
    }

    public void removeHealthBar(String instanceId) {
        UUID barId = healthBars.remove(instanceId);
        if (barId != null) { Entity e = Bukkit.getEntity(barId); if (e != null) e.remove(); }
    }

    // ------------------------------------------------------------------
    // Boss bar
    // ------------------------------------------------------------------

    public void createBossBar(CustomMob mob) {
        BarColor color = switch (mob.getTier()) {
            case ELITE     -> BarColor.PURPLE;
            case MINI_BOSS -> BarColor.YELLOW;
            case BOSS      -> BarColor.RED;
            case WORLD_BOSS-> BarColor.RED;
            default        -> BarColor.WHITE;
        };
        BarStyle style = mob.getTier() == com.peropixel.sbcombat.mobs.MobTier.WORLD_BOSS
            ? BarStyle.SEGMENTED_20 : BarStyle.SOLID;

        BossBar bar = Bukkit.createBossBar(
            mob.getTier().getColor() + mob.getDisplayName(), color, style,
            BarFlag.CREATE_FOG);
        bar.setProgress(1.0);
        bossBars.put(mob.getInstanceId(), bar);
    }

    public void addPlayerToBossBar(CustomMob mob, Player player) {
        BossBar bar = bossBars.get(mob.getInstanceId());
        if (bar != null) bar.addPlayer(player);
    }

    public void removeBossBar(String instanceId) {
        BossBar bar = bossBars.remove(instanceId);
        if (bar != null) { bar.removeAll(); }
    }

    // ------------------------------------------------------------------
    // Phase / kill announcements
    // ------------------------------------------------------------------

    public void announceBossPhase(CustomMob mob, int phase) {
        String title = mob.getTier().getColor() + "§lPHASE " + phase + " — " + mob.getDisplayName();
        String sub   = "§c⚡ Power surges! New abilities unlocked!";
        mob.getEntity().getNearbyEntities(80,80,80).stream()
            .filter(e -> e instanceof Player)
            .forEach(p -> {
                ((Player)p).sendTitle(title, sub, 10, 60, 20);
                ((Player)p).playSound(p.getLocation(), Sound.ENTITY_ENDER_DRAGON_GROWL, 1f, 0.7f);
            });
    }

    public void announceWorldBossSpawn(CustomMob mob) {
        Bukkit.broadcastMessage("§4§l[WORLD BOSS] §r" + mob.getTier().getColor() + mob.getDisplayName()
            + " §ehas awakened at §f" + mob.getSpawnLocation().getWorld().getName()
            + " §8[" + (int)mob.getSpawnLocation().getX() + "," + (int)mob.getSpawnLocation().getZ() + "]§e!");
        Bukkit.getOnlinePlayers().forEach(p -> {
            p.sendTitle("§4§l⚡ WORLD BOSS ⚡", mob.getTier().getColor() + mob.getDisplayName() + " §eawakens!", 15, 80, 20);
            p.playSound(p.getLocation(), Sound.ENTITY_ENDER_DRAGON_GROWL, 2f, 0.5f);
        });
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private double getHologramHeight(CustomMob mob) {
        return switch (mob.getTemplate().getEntityType()) {
            case ENDER_DRAGON -> 6.0;
            case GIANT, IRON_GOLEM -> 4.0;
            case RAVAGER, WARDEN -> 3.5;
            case WITHER -> 4.5;
            default -> 2.4;
        };
    }

    public void cleanup() {
        bossBars.values().forEach(BossBar::removeAll);
        bossBars.clear();
        healthBars.values().forEach(uuid -> {
            Entity e = Bukkit.getEntity(uuid); if (e != null) e.remove();
        });
        healthBars.clear();
    }
}
