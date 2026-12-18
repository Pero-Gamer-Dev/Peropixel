package com.peropixel.sbcore.cache;

import com.peropixel.sbcore.api.PlayerData;

import java.util.Collection;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Holds {@link PlayerData} for every player currently considered "loaded"
 * (online, or recently online within the configured unload delay).
 *
 * <p>Backed by a {@link ConcurrentHashMap} - safe to read/write from any
 * thread.</p>
 */
public class PlayerCache {

    private final Map<UUID, PlayerData> cache = new ConcurrentHashMap<>();

    public void put(UUID uuid, PlayerData data) {
        cache.put(uuid, data);
    }

    public PlayerData get(UUID uuid) {
        return cache.get(uuid);
    }

    public boolean contains(UUID uuid) {
        return cache.containsKey(uuid);
    }

    public void remove(UUID uuid) {
        cache.remove(uuid);
    }

    /**
     * @return a live, unmodifiable-by-contract view of every cached
     * player's data. Safe to iterate while the underlying map is being
     * modified by other threads.
     */
    public Collection<PlayerData> getAll() {
        return cache.values();
    }

    public int size() {
        return cache.size();
    }
}
