package com.peropixel.sbcore.task;

import com.peropixel.sbcore.SBDatabaseCore;
import com.peropixel.sbcore.database.DatabaseAPIImpl;
import org.bukkit.Bukkit;
import org.bukkit.scheduler.BukkitTask;

/**
 * Periodically saves every cached player record that has unsaved changes,
 * as configured by {@code auto-save.interval-minutes} in {@code config.yml}.
 *
 * <p>After each save pass, also prunes any cached entries for players who
 * are no longer online (see
 * {@link DatabaseAPIImpl#pruneOfflineCache()}) as a defense-in-depth measure
 * against cache memory leaks.</p>
 */
public class AutoSaveTask {

    private final SBDatabaseCore plugin;
    private final DatabaseAPIImpl databaseAPI;
    private BukkitTask task;

    public AutoSaveTask(SBDatabaseCore plugin, DatabaseAPIImpl databaseAPI) {
        this.plugin = plugin;
        this.databaseAPI = databaseAPI;
    }

    /**
     * Schedules the repeating task. Does nothing if
     * {@code auto-save.interval-minutes <= 0}.
     */
    public void start() {
        long intervalMinutes = plugin.getConfig().getLong("auto-save.interval-minutes", 5);
        if (intervalMinutes <= 0) {
            plugin.getLogger().info("Auto-save is disabled (auto-save.interval-minutes <= 0).");
            return;
        }

        long ticks = intervalMinutes * 60L * 20L;
        boolean debug = plugin.getConfig().getBoolean("debug", false);

        this.task = plugin.getServer().getScheduler().runTaskTimerAsynchronously(plugin, () -> {
            long start = System.currentTimeMillis();

            databaseAPI.saveAllPlayers().thenAccept(count -> {
                if (debug && count > 0) {
                    long took = System.currentTimeMillis() - start;
                    plugin.getLogger().info("Auto-save: saved " + count + " player record(s) in " + took + "ms.");
                }

                // pruneOfflineCache() calls Bukkit.getPlayer(), which must run on the main thread.
                Bukkit.getScheduler().runTask(plugin, () -> {
                    int pruned = databaseAPI.pruneOfflineCache();
                    if (debug && pruned > 0) {
                        plugin.getLogger().info("Auto-save: pruned " + pruned + " offline cache entr" +
                                (pruned == 1 ? "y" : "ies") + ".");
                    }
                });
            });
        }, ticks, ticks);

        plugin.getLogger().info("Auto-save scheduled every " + intervalMinutes + " minute(s).");
    }

    /**
     * Cancels the repeating task. Safe to call even if {@link #start()}
     * was never called or auto-save was disabled.
     */
    public void stop() {
        if (task != null) {
            task.cancel();
        }
    }
}
