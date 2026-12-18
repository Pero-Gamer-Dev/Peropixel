package com.peropixel.sbcore.database;

import com.peropixel.sbcore.SBDatabaseCore;
import com.peropixel.sbcore.api.DatabaseAPI;
import com.peropixel.sbcore.api.IslandData;
import com.peropixel.sbcore.api.PlayerData;
import com.peropixel.sbcore.api.events.PlayerDataLoadEvent;
import com.peropixel.sbcore.api.events.PlayerDataSaveEvent;
import com.peropixel.sbcore.api.events.PlayerDataUpdateEvent;
import com.peropixel.sbcore.cache.IslandCache;
import com.peropixel.sbcore.cache.PlayerCache;
import org.bukkit.Bukkit;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Default implementation of {@link DatabaseAPI}, registered with Bukkit's
 * {@code ServicesManager} by {@code SBDatabaseCore}.
 */
public class DatabaseAPIImpl implements DatabaseAPI {

    private final SBDatabaseCore plugin;
    private final PlayerCache playerCache;
    private final IslandCache islandCache;
    private final QueryExecutor queryExecutor;
    private final MySQLManager mySQLManager;
    /** Real player UUIDs loaded via login. Virtual profile UUIDs are not listed here. */
    private final Set<UUID> realPlayerKeys = ConcurrentHashMap.newKeySet();

    public DatabaseAPIImpl(SBDatabaseCore plugin, PlayerCache playerCache, IslandCache islandCache,
                            QueryExecutor queryExecutor, MySQLManager mySQLManager) {
        this.plugin = plugin;
        this.playerCache = playerCache;
        this.islandCache = islandCache;
        this.queryExecutor = queryExecutor;
        this.mySQLManager = mySQLManager;
    }

    // ------------------------------------------------------------------
    // Player data lifecycle
    // ------------------------------------------------------------------

    @Override
    public PlayerData getPlayerData(UUID uuid) {
        return playerCache.get(uuid);
    }

    @Override
    public boolean isLoaded(UUID uuid) {
        return playerCache.contains(uuid);
    }

    @Override
    public CompletableFuture<PlayerData> loadPlayerData(UUID uuid) {
        PlayerData cached = playerCache.get(uuid);
        if (cached != null) {
            return CompletableFuture.completedFuture(cached);
        }

        return queryExecutor.fetchPlayerData(uuid).thenApply(data -> {
            playerCache.put(uuid, data);
            Bukkit.getScheduler().runTask(plugin, () ->
                    Bukkit.getPluginManager().callEvent(new PlayerDataLoadEvent(uuid, data)));
            return data;
        });
    }

    /** Marks a UUID as a real connecting player so prune will not evict profile rows. */
    public void markRealPlayerKey(UUID uuid) {
        if (uuid != null) realPlayerKeys.add(uuid);
    }

    public void unmarkRealPlayerKey(UUID uuid) {
        if (uuid != null) realPlayerKeys.remove(uuid);
    }

    @Override
    public CompletableFuture<Void> savePlayerData(UUID uuid) {
        return savePlayerData(uuid, false);
    }

    @Override
    public CompletableFuture<Void> savePlayerData(UUID uuid, boolean unloadAfter) {
        PlayerData data = playerCache.get(uuid);
        if (data == null) {
            return CompletableFuture.completedFuture(null);
        }

        return queryExecutor.savePlayerData(data).thenRun(() -> {
            Bukkit.getScheduler().runTask(plugin, () ->
                    Bukkit.getPluginManager().callEvent(new PlayerDataSaveEvent(uuid, data)));
            if (unloadAfter) {
                playerCache.remove(uuid);
            }
        });
    }

    @Override
    public void unloadPlayerData(UUID uuid) {
        playerCache.remove(uuid);
    }

    @Override
    public CompletableFuture<Integer> saveAllPlayers() {
        AtomicInteger savedCount = new AtomicInteger(0);

        CompletableFuture<?>[] futures = playerCache.getAll().stream()
                .filter(PlayerData::isDirty)
                .map(data -> queryExecutor.savePlayerData(data).thenRun(() -> {
                    savedCount.incrementAndGet();
                    Bukkit.getScheduler().runTask(plugin, () ->
                            Bukkit.getPluginManager().callEvent(new PlayerDataSaveEvent(data.getUuid(), data)));
                }))
                .toArray(CompletableFuture[]::new);

        if (futures.length == 0) {
            return CompletableFuture.completedFuture(0);
        }

        return CompletableFuture.allOf(futures).thenApply(v -> savedCount.get());
    }

    // ------------------------------------------------------------------
    // Player data convenience accessors
    // ------------------------------------------------------------------

    @Override
    public double getCoins(UUID uuid) {
        PlayerData data = playerCache.get(uuid);
        return data != null ? data.getCoins() : 0.0;
    }

    @Override
    public void setCoins(UUID uuid, double amount) {
        PlayerData data = requireLoaded(uuid);
        double old = data.getCoins();
        data.setCoins(amount);
        fireUpdate(uuid, data, PlayerDataUpdateEvent.Field.COINS, old, amount);
    }

    @Override
    public double addCoins(UUID uuid, double amount) {
        PlayerData data = requireLoaded(uuid);
        double old = data.getCoins();
        double result = data.addCoins(amount);
        fireUpdate(uuid, data, PlayerDataUpdateEvent.Field.COINS, old, result);
        return result;
    }

    @Override
    public boolean removeCoins(UUID uuid, double amount) {
        PlayerData data = requireLoaded(uuid);
        double old = data.getCoins();
        boolean success = data.removeCoins(amount);
        if (success) {
            fireUpdate(uuid, data, PlayerDataUpdateEvent.Field.COINS, old, data.getCoins());
        }
        return success;
    }

    @Override
    public Integer getIslandId(UUID uuid) {
        PlayerData data = playerCache.get(uuid);
        return data != null ? data.getIslandId() : null;
    }

    @Override
    public void setIslandId(UUID uuid, Integer islandId) {
        PlayerData data = requireLoaded(uuid);
        Integer old = data.getIslandId();
        data.setIslandId(islandId);
        fireUpdate(uuid, data, PlayerDataUpdateEvent.Field.ISLAND_ID, old, islandId);
    }

    @Override
    public String getSkillsData(UUID uuid) {
        PlayerData data = playerCache.get(uuid);
        return data != null ? data.getSkillsData() : "{}";
    }

    @Override
    public void setSkillsData(UUID uuid, String json) {
        PlayerData data = requireLoaded(uuid);
        String old = data.getSkillsData();
        data.setSkillsData(json);
        fireUpdate(uuid, data, PlayerDataUpdateEvent.Field.SKILLS_DATA, old, data.getSkillsData());
    }

    @Override
    public String getInventoryData(UUID uuid) {
        PlayerData data = playerCache.get(uuid);
        return data != null ? data.getInventoryData() : "{}";
    }

    @Override
    public void setInventoryData(UUID uuid, String json) {
        PlayerData data = requireLoaded(uuid);
        String old = data.getInventoryData();
        data.setInventoryData(json);
        fireUpdate(uuid, data, PlayerDataUpdateEvent.Field.INVENTORY_DATA, old, data.getInventoryData());
    }

    // ------------------------------------------------------------------
    // Island data
    // ------------------------------------------------------------------

    @Override
    public IslandData getIslandData(int islandId) {
        return islandCache.get(islandId);
    }

    @Override
    public CompletableFuture<Optional<IslandData>> loadIslandData(int islandId) {
        IslandData cached = islandCache.get(islandId);
        if (cached != null) {
            return CompletableFuture.completedFuture(Optional.of(cached));
        }

        return queryExecutor.fetchIslandById(islandId).thenApply(opt -> {
            opt.ifPresent(island -> islandCache.put(island.getId(), island));
            return opt;
        });
    }

    @Override
    public CompletableFuture<Optional<IslandData>> getIslandByOwner(UUID ownerUuid) {
        for (IslandData island : islandCache.getAll()) {
            if (island.getOwnerUuid().equals(ownerUuid)) {
                return CompletableFuture.completedFuture(Optional.of(island));
            }
        }

        return queryExecutor.fetchIslandByOwner(ownerUuid).thenApply(opt -> {
            opt.ifPresent(island -> islandCache.put(island.getId(), island));
            return opt;
        });
    }

    @Override
    public CompletableFuture<IslandData> createIsland(UUID ownerUuid, int defaultSize) {
        return queryExecutor.insertIsland(ownerUuid, 1, defaultSize).thenApply(island -> {
            if (island != null) {
                islandCache.put(island.getId(), island);
            }
            return island;
        });
    }

    @Override
    public CompletableFuture<Void> saveIslandData(IslandData island) {
        return queryExecutor.saveIsland(island);
    }

    @Override
    public CompletableFuture<Boolean> deleteIsland(int islandId) {
        return queryExecutor.deleteIsland(islandId).thenApply(success -> {
            if (success) {
                islandCache.remove(islandId);
            }
            return success;
        });
    }

    @Override
    public CompletableFuture<List<IslandData>> getTopIslands(int limit) {
        return queryExecutor.fetchTopIslands(limit).thenApply(islands -> {
            for (IslandData island : islands) {
                islandCache.put(island.getId(), island);
            }
            return islands;
        });
    }

    // ------------------------------------------------------------------
    // Misc
    // ------------------------------------------------------------------

    @Override
    public boolean isDatabaseConnected() {
        return mySQLManager.isConnected();
    }

    // ------------------------------------------------------------------
    // Internal maintenance (not part of the public API)
    // ------------------------------------------------------------------

    /**
     * Removes cached entries for players who are no longer online and have
     * no unsaved changes.
     *
     * <p>{@code PlayerConnectionListener} already removes a player's entry
     * on quit (when {@code cache.unload-delay-seconds} is 0), so this is a
     * defense-in-depth safeguard against cache growth if a quit was ever
     * missed (plugin reloads, abnormal disconnects, etc.). Called by
     * {@link com.peropixel.sbcore.task.AutoSaveTask} on the main thread
     * after each auto-save pass.</p>
     *
     * @return the number of entries removed
     */
    public int pruneOfflineCache() {
        int pruned = 0;
        for (PlayerData data : playerCache.getAll()) {
            if (data.isDirty()) {
                continue; // will be retried/saved on the next cycle - don't lose it
            }
            UUID uuid = data.getUuid();
            // Virtual profile UUIDs stay cached until SB-Profiles unloads them.
            if (!realPlayerKeys.contains(uuid)) {
                continue;
            }
            if (Bukkit.getPlayer(uuid) == null) {
                playerCache.remove(uuid);
                realPlayerKeys.remove(uuid);
                pruned++;
            }
        }
        return pruned;
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private PlayerData requireLoaded(UUID uuid) {
        PlayerData data = playerCache.get(uuid);
        if (data == null) {
            throw new IllegalStateException("Player data for " + uuid + " is not loaded. " +
                    "Wait for PlayerDataLoadEvent (or call loadPlayerData) before using the convenience API.");
        }
        return data;
    }

    private void fireUpdate(UUID uuid, PlayerData data, PlayerDataUpdateEvent.Field field, Object oldValue, Object newValue) {
        Bukkit.getPluginManager().callEvent(new PlayerDataUpdateEvent(uuid, data, field, oldValue, newValue));
    }
}
