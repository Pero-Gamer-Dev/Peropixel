package com.peropixel.sbminions.manager;

import com.peropixel.sbminions.model.MinionInstance;

import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tracks which minions belong to each island (keyed by island-owner UUID).
 * Applies island-level bonuses and enforces per-island limits independently
 * of the global {@link MinionManager} cache.
 */
public class IslandMinionManager {

    private final Map<UUID, java.util.Set<String>> islandIndex = new ConcurrentHashMap<>();
    private final Map<String, MinionInstance> minionRefs = new ConcurrentHashMap<>();

    public void register(MinionInstance minion) {
        islandIndex.computeIfAbsent(minion.getIslandOwnerUuid(),
                k -> ConcurrentHashMap.newKeySet()).add(minion.getMinionId());
        minionRefs.put(minion.getMinionId(), minion);
    }

    public void unregister(MinionInstance minion) {
        var set = islandIndex.get(minion.getIslandOwnerUuid());
        if (set != null) set.remove(minion.getMinionId());
        minionRefs.remove(minion.getMinionId());
    }

    public Collection<MinionInstance> getMinions(UUID islandOwnerUuid) {
        var set = islandIndex.get(islandOwnerUuid);
        if (set == null) return Collections.emptyList();
        java.util.List<MinionInstance> result = new java.util.ArrayList<>();
        for (String id : set) {
            MinionInstance m = minionRefs.get(id);
            if (m != null) result.add(m);
        }
        return result;
    }

    public int getCount(UUID islandOwnerUuid) {
        var set = islandIndex.get(islandOwnerUuid);
        return set != null ? set.size() : 0;
    }
}
