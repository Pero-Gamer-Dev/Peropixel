package com.peropixel.sbskills.manager;

import org.bukkit.Bukkit;
import org.bukkit.scheduler.BukkitTask;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tracks short-lived, in-memory-only ability effects that don't belong in
 * the persisted {@code SkillProfile} — e.g. "Rage Mode is active until tick
 * X" or "next fishing catch is guaranteed special". These reset on
 * server restart by design (they're meant to be momentary combat/action
 * effects, not progression).
 */
public class AbilityStateTracker {

    /** uuid → epoch ms when Rage Mode (combat ability) ends. */
    private final Map<UUID, Long> rageModeUntil = new ConcurrentHashMap<>();

    /** uuids with a guaranteed-treasure flag set by Tsunami Cast. */
    private final Set<UUID> guaranteedTreasure = ConcurrentHashMap.newKeySet();

    // ------------------------------------------------------------------
    // Rage Mode (Combat ability)
    // ------------------------------------------------------------------

    public void markRageMode(UUID uuid, long durationTicks) {
        long durationMs = durationTicks * 50L; // 1 tick = 50ms
        rageModeUntil.put(uuid, System.currentTimeMillis() + durationMs);
    }

    public boolean isRageModeActive(UUID uuid) {
        Long until = rageModeUntil.get(uuid);
        if (until == null) return false;
        if (System.currentTimeMillis() >= until) {
            rageModeUntil.remove(uuid);
            return false;
        }
        return true;
    }

    // ------------------------------------------------------------------
    // Tsunami Cast (Fishing ability) — guaranteed next catch
    // ------------------------------------------------------------------

    public void markGuaranteedTreasure(UUID uuid) {
        guaranteedTreasure.add(uuid);
    }

    /** Consumes (and clears) the guaranteed-treasure flag if set. */
    public boolean consumeGuaranteedTreasure(UUID uuid) {
        return guaranteedTreasure.remove(uuid);
    }

    // ------------------------------------------------------------------
    // Cleanup
    // ------------------------------------------------------------------

    public void clear(UUID uuid) {
        rageModeUntil.remove(uuid);
        guaranteedTreasure.remove(uuid);
    }
}
