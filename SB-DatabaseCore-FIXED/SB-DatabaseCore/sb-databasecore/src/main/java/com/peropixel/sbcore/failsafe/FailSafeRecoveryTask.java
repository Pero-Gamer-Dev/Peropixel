package com.peropixel.sbcore.failsafe;

import com.peropixel.sbcore.SBDatabaseCore;
import com.peropixel.sbcore.api.IslandData;
import com.peropixel.sbcore.api.PlayerData;
import com.peropixel.sbcore.database.QueryExecutor;
import org.bukkit.scheduler.BukkitTask;

import java.util.List;
import java.util.UUID;

/**
 * Periodically attempts to resync any fail-safe files left behind by
 * {@link FailSafeStorage} (created when MySQL was unreachable during a
 * save).
 *
 * <p>This matters most for players who have already disconnected - their
 * data is no longer in the cache, so the regular auto-save task can't pick
 * it up. This task scans the fail-safe directories directly and retries
 * each entry. {@link QueryExecutor#savePlayerData} / {@code saveIsland}
 * delete the fail-safe file automatically once the write succeeds.</p>
 */
public class FailSafeRecoveryTask {

    private final SBDatabaseCore plugin;
    private final QueryExecutor queryExecutor;
    private final FailSafeStorage storage;
    private BukkitTask task;

    public FailSafeRecoveryTask(SBDatabaseCore plugin, QueryExecutor queryExecutor, FailSafeStorage storage) {
        this.plugin = plugin;
        this.queryExecutor = queryExecutor;
        this.storage = storage;
    }

    /**
     * Schedules the repeating task. Does nothing if
     * {@code failsafe.recovery-interval-minutes <= 0}.
     */
    public void start() {
        long intervalMinutes = plugin.getConfig().getLong("failsafe.recovery-interval-minutes", 2);
        if (intervalMinutes <= 0) {
            plugin.getLogger().info("Fail-safe recovery task is disabled (failsafe.recovery-interval-minutes <= 0).");
            return;
        }

        long ticks = intervalMinutes * 60L * 20L;
        this.task = plugin.getServer().getScheduler().runTaskTimerAsynchronously(plugin, this::recover, ticks, ticks);
        plugin.getLogger().info("Fail-safe recovery scheduled every " + intervalMinutes + " minute(s).");
    }

    public void stop() {
        if (task != null) {
            task.cancel();
        }
    }

    private void recover() {
        List<UUID> pendingPlayers = storage.listPendingPlayers();
        if (!pendingPlayers.isEmpty()) {
            plugin.getLogger().info("Fail-safe recovery: attempting to resync " + pendingPlayers.size() + " player record(s)...");
            for (UUID uuid : pendingPlayers) {
                PlayerData data = storage.loadPlayer(uuid);
                if (data == null) {
                    continue;
                }
                data.markDirty();
                queryExecutor.savePlayerData(data).join();
            }
        }

        List<Integer> pendingIslands = storage.listPendingIslands();
        if (!pendingIslands.isEmpty()) {
            plugin.getLogger().info("Fail-safe recovery: attempting to resync " + pendingIslands.size() + " island record(s)...");
            for (int id : pendingIslands) {
                IslandData island = storage.loadIsland(id);
                if (island == null) {
                    continue;
                }
                island.markDirty();
                queryExecutor.saveIsland(island).join();
            }
        }
    }
}
