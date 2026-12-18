package com.peropixel.sbquests.engine;

import com.peropixel.sbquests.SBQuests;
import com.peropixel.sbquests.model.*;
import org.bukkit.entity.Player;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/** In-memory cache of all player quest progress. Loaded on join, flushed on quit. */
public class ProgressManager {

    private final SBQuests plugin;
    // profileId → questId → progress
    private final Map<UUID, Map<String, PlayerQuestProgress>> cache = new ConcurrentHashMap<>();
    // profileId → daily reroll count (resets each day)
    private final Map<UUID, Integer> dailyRerolls = new ConcurrentHashMap<>();

    public ProgressManager(SBQuests plugin) { this.plugin = plugin; }

    public void loadPlayer(Player player, UUID profileId) {
        if (cache.containsKey(profileId)) return;
        plugin.getRepository().loadPlayerProgress(profileId).thenAccept(map -> {
            cache.put(profileId, new ConcurrentHashMap<>(map));
        });
    }

    public void unloadPlayer(UUID profileId) {
        Map<String, PlayerQuestProgress> data = cache.remove(profileId);
        if (data != null) data.values().forEach(p -> plugin.getRepository().saveProgress(p));
        dailyRerolls.remove(profileId);
    }

    public PlayerQuestProgress getOrCreate(UUID profileId, String questId) {
        return cache.computeIfAbsent(profileId, k -> new ConcurrentHashMap<>())
                    .computeIfAbsent(questId, k -> new PlayerQuestProgress(profileId, questId));
    }

    public List<PlayerQuestProgress> getActive(UUID profileId) {
        return cache.getOrDefault(profileId, Map.of()).values().stream()
            .filter(p -> p.getStatus() == PlayerQuestProgress.Status.ACTIVE)
            .collect(Collectors.toList());
    }

    public List<PlayerQuestProgress> getAll(UUID profileId) {
        return new ArrayList<>(cache.getOrDefault(profileId, Map.of()).values());
    }

    public boolean canRerollDaily(UUID profileId) {
        return dailyRerolls.getOrDefault(profileId, 0) < 1; // 1 reroll per day
    }

    public void useReroll(UUID profileId) {
        dailyRerolls.merge(profileId, 1, Integer::sum);
    }

    public void saveAll() {
        cache.values().forEach(map -> map.values().forEach(p -> plugin.getRepository().saveProgress(p)));
    }
}
