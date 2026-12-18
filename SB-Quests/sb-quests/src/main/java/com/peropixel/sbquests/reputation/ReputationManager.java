package com.peropixel.sbquests.reputation;

import com.peropixel.sbquests.SBQuests;
import org.bukkit.entity.Player;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Guild-based reputation system.
 * Reputation is earned by completing quests that have a reputationGroup set.
 * Levels: 1 (Stranger) → 2 (Acquaintance) → 3 (Friendly) → 4 (Honored)
 *       → 5 (Revered) → 6 (Exalted) → 7 (Legendary)
 * Each level unlocks quest chains and reduces quest cooldowns.
 */
public class ReputationManager {

    private static final long[] LEVEL_THRESHOLDS = {0, 100, 300, 700, 1500, 3000, 6000, 12000};
    private static final String[] LEVEL_NAMES = {
        "", "Stranger","Acquaintance","Friendly","Honored","Revered","Exalted","Legendary"
    };
    private static final String[] LEVEL_COLORS = {
        "", "§7","§f","§a","§b","§6","§5","§d"
    };

    private final SBQuests plugin;
    // profileId → group → [rep, level]
    private final Map<UUID, Map<String, long[]>> cache = new ConcurrentHashMap<>();

    public ReputationManager(SBQuests plugin) { this.plugin = plugin; }

    public void loadPlayer(Player player, UUID profileId) {
        cache.computeIfAbsent(profileId, k -> new ConcurrentHashMap<>());
        plugin.getRepository().loadReputation(profileId, "GUILD").thenAccept(data -> {
            cache.get(profileId).put("GUILD", data);
        });
    }

    public void unloadPlayer(UUID profileId) {
        Map<String, long[]> data = cache.remove(profileId);
        if (data != null) data.forEach((group, arr) ->
            plugin.getRepository().saveReputation(profileId, group, arr[0], (int)arr[1]));
    }

    public void addReputation(Player player, UUID profileId, String group, long amount) {
        Map<String, long[]> playerRep = cache.computeIfAbsent(profileId, k -> new ConcurrentHashMap<>());
        long[] data = playerRep.computeIfAbsent(group, k -> new long[]{0L, 1L});
        long oldRep = data[0];
        data[0] += amount;
        int newLevel = calculateLevel(data[0]);
        if (newLevel > (int)data[1]) {
            data[1] = newLevel;
            player.sendMessage("");
            player.sendMessage("§6§l✦ REPUTATION LEVEL UP! §e" + group + " §6→ §e"
                + LEVEL_COLORS[newLevel] + LEVEL_NAMES[newLevel] + " §7(Level " + newLevel + ")");
            player.sendMessage("§7New quests and bonuses unlocked!");
            player.sendMessage("");
        }
        // Throttled save
        if (data[0] / 50 != oldRep / 50) plugin.getRepository().saveReputation(profileId, group, data[0], (int)data[1]);
    }

    public long getReputation(UUID profileId, String group) {
        return cache.getOrDefault(profileId, Map.of())
                    .getOrDefault(group, new long[]{0L, 1L})[0];
    }

    public int getLevel(UUID profileId, String group) {
        return (int) cache.getOrDefault(profileId, Map.of())
                          .getOrDefault(group, new long[]{0L, 1L})[1];
    }

    public String getLevelName(int level) {
        return level < LEVEL_NAMES.length ? LEVEL_NAMES[level] : "Unknown";
    }

    public String getLevelColor(int level) {
        return level < LEVEL_COLORS.length ? LEVEL_COLORS[level] : "§f";
    }

    public long getNextThreshold(int level) {
        return level < LEVEL_THRESHOLDS.length - 1 ? LEVEL_THRESHOLDS[level + 1] : LEVEL_THRESHOLDS[LEVEL_THRESHOLDS.length - 1];
    }

    /** Cooldown reduction: each reputation level reduces cooldowns by 5% */
    public double getCooldownMultiplier(UUID profileId) {
        int level = getLevel(profileId, "GUILD");
        return Math.max(0.50, 1.0 - (level - 1) * 0.05);
    }

    private int calculateLevel(long rep) {
        int level = 1;
        for (int i = 1; i < LEVEL_THRESHOLDS.length; i++) if (rep >= LEVEL_THRESHOLDS[i]) level = i;
        return Math.min(level, LEVEL_THRESHOLDS.length - 1);
    }

    public void saveAll() {
        cache.forEach((pid, groups) -> groups.forEach((group, arr) ->
            plugin.getRepository().saveReputation(pid, group, arr[0], (int)arr[1])));
    }
}
