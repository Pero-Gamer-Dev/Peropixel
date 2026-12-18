package com.peropixel.sbcollections.engine;

import com.peropixel.sbcollections.SBCollections;
import com.peropixel.sbcollections.model.*;
import org.bukkit.entity.Player;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class ProgressManager {

    private final SBCollections plugin;
    private final Map<UUID, Map<CollectionCategory, CollectionProgress>> cache = new ConcurrentHashMap<>();

    public ProgressManager(SBCollections plugin) { this.plugin = plugin; }

    public void loadPlayer(Player player) {
        UUID pid = plugin.getCollectionEngine().resolveProfileIdPublic(player);
        if (cache.containsKey(pid)) return;
        plugin.getRepository().loadAll(pid).thenAccept(all -> {
            cache.put(pid, all);
            // Re-apply already-earned rewards silently (handles reloads and new rewards added later)
            for (var entry : all.entrySet()) {
                CollectionProgress p = entry.getValue();
                for (CollectionTier tier : plugin.getCollectionRegistry().getTiers(p.getCategory())) {
                    if (p.getTier() < tier.getTier()) continue;
                    for (CollectionReward r : tier.getRewards()) {
                        if (!p.hasClaimed(r.getRewardId()) && r.getType() != RewardType.CHOICE_REWARD)
                            plugin.getCollectionEngine().applyReward(player, pid, p, r);
                    }
                    // Re-unlock SB-Crafting recipes silently
                    for (String recipeId : tier.getRecipeUnlocks()) {
                        try {
                            var api = org.bukkit.Bukkit.getServicesManager().load(com.peropixel.sbcrafting.api.CraftingAPI.class);
                            if (api != null) api.forceUnlock(pid, recipeId);
                        } catch (Exception ignored) {}
                    }
                }
            }
        });
    }

    public void unloadPlayer(Player player) {
        UUID pid = plugin.getCollectionEngine().resolveProfileIdPublic(player);
        Map<CollectionCategory, CollectionProgress> data = cache.remove(pid);
        if (data != null) data.values().forEach(p -> plugin.getRepository().save(p));
    }

    public CollectionProgress getProgress(UUID pid, CollectionCategory cat) {
        return cache.computeIfAbsent(pid, k -> new EnumMap<>(CollectionCategory.class))
                    .computeIfAbsent(cat, k -> new CollectionProgress(pid, cat, 0, 0));
    }

    public Map<CollectionCategory, CollectionProgress> getAllProgress(UUID pid) {
        return cache.getOrDefault(pid, Collections.emptyMap());
    }

    public void saveAll() {
        cache.values().forEach(map -> map.values().forEach(p -> plugin.getRepository().save(p)));
    }
}
