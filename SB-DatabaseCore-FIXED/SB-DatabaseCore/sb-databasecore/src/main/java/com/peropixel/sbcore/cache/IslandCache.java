package com.peropixel.sbcore.cache;

import com.peropixel.sbcore.api.IslandData;

import java.util.Collection;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Holds {@link IslandData} that has been loaded from the database, keyed by
 * island ID.
 *
 * <p>Backed by a {@link ConcurrentHashMap} - safe to read/write from any
 * thread.</p>
 */
public class IslandCache {

    private final Map<Integer, IslandData> cache = new ConcurrentHashMap<>();

    public void put(int id, IslandData data) {
        cache.put(id, data);
    }

    public IslandData get(int id) {
        return cache.get(id);
    }

    public void remove(int id) {
        cache.remove(id);
    }

    public Collection<IslandData> getAll() {
        return cache.values();
    }

    public int size() {
        return cache.size();
    }
}
