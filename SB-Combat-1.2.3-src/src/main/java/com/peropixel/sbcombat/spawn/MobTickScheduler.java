package com.peropixel.sbcombat.spawn;

import com.peropixel.sbcombat.SBCombat;
import com.peropixel.sbcombat.mobs.CustomMob;
import org.bukkit.Bukkit;
import org.bukkit.scheduler.BukkitTask;

/**
 * Ticks all live CustomMob instances every 2 ticks.
 * Drives MobAI, ability cooldowns, effect ticks.
 */
public class MobTickScheduler {

    private final SBCombat plugin;
    private BukkitTask task;

    public MobTickScheduler(SBCombat plugin) { this.plugin = plugin; }

    public void start() {
        long interval = Math.max(1L, plugin.getConfig().getLong("mobs.tick-interval", 2L));
        task = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, interval, interval);
        plugin.getLogger().info("MobTickScheduler started (" + interval + " ticks).");
    }

    public void stop() { if (task != null) task.cancel(); }

    private void tick() {
        for (CustomMob mob : plugin.getMobRegistry().getAllInstances()) {
            if (!mob.isLoaded()) continue;
            try {
                plugin.getMobAI().tick(mob);
                plugin.getDisplayEngine().updateHealthBar(mob);
            } catch (Exception e) {
                plugin.getLogger().warning("AI tick error for " + mob + ": " + e.getMessage());
            }
        }
    }
}
