package com.peropixel.sbislands.manager;

import com.peropixel.sbcore.api.IslandData;
import com.peropixel.sbislands.SBIslands;
import com.peropixel.sbislands.model.ActiveIslandEvent;
import com.peropixel.sbislands.model.IslandEventType;
import com.peropixel.sbislands.model.IslandProfile;
import com.peropixel.sbislands.model.IslandTrait;
import com.peropixel.sbislands.util.Lang;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Schedules and manages dynamic island events.
 *
 * <h2>How events fire</h2>
 * A repeating task runs every {@code event.check-interval-minutes} (default
 * 5). For each island that has at least one online member and no active
 * event, a weighted random roll determines whether an event fires (overall
 * chance = {@code event.fire-chance}, default 15%). If it fires, a weighted
 * random selection picks the event type — islands with matching traits get a
 * higher weight for their synergistic event type.
 *
 * <h2>Event lifecycle</h2>
 * <ol>
 *   <li>Scheduler fires → event is created, stored in {@code activeEvents}.</li>
 *   <li>All online members receive an announcement message.</li>
 *   <li>Event-specific gameplay effects are applied by
 *       {@link com.peropixel.sbislands.listener.IslandListener}
 *       checking {@link #getActiveEvent(int)}.</li>
 *   <li>An expiry task fires when {@link ActiveIslandEvent#getDurationSeconds()}
 *       elapses, removes the event, and announces its end.</li>
 * </ol>
 */
public class IslandEventManager {

    private final SBIslands plugin;
    private final IslandManager islandManager;

    /** islandId → currently active event */
    private final Map<Integer, ActiveIslandEvent> activeEvents = new ConcurrentHashMap<>();

    private final Random random = new Random();
    private BukkitTask schedulerTask;

    /** Set after plugin enables (avoids circular dependency at construction time). */
    private com.peropixel.sbislands.listener.IslandEventEffectListener effectListener;

    public IslandEventManager(SBIslands plugin, IslandManager islandManager) {
        this.plugin = plugin;
        this.islandManager = islandManager;
    }

    /** Called by SBIslands.onEnable once all managers are wired up. */
    public void setEffectListener(com.peropixel.sbislands.listener.IslandEventEffectListener effectListener) {
        this.effectListener = effectListener;
    }

    // ------------------------------------------------------------------
    // Startup / shutdown
    // ------------------------------------------------------------------

    public void start() {
        long intervalMinutes = plugin.getConfig().getLong("events.check-interval-minutes", 5);
        long ticks = intervalMinutes * 60L * 20L;

        this.schedulerTask = Bukkit.getScheduler().runTaskTimer(plugin, this::tickEvents, ticks, ticks);
        plugin.getLogger().info("Island event scheduler started (checks every " + intervalMinutes + " min).");
    }

    public void stop() {
        if (schedulerTask != null) schedulerTask.cancel();
        activeEvents.clear();
    }

    // ------------------------------------------------------------------
    // Scheduler tick
    // ------------------------------------------------------------------

    private void tickEvents() {
        double fireChance = plugin.getConfig().getDouble("events.fire-chance", 0.15);

        for (Player player : Bukkit.getOnlinePlayers()) {
            IslandData island = islandManager.getIslandDataForPlayer(player.getUniqueId());
            if (island == null) continue;
            if (activeEvents.containsKey(island.getId())) continue; // already has one
            if (!island.getOwnerUuid().equals(player.getUniqueId())) continue; // one roll per island

            if (random.nextDouble() < fireChance) {
                fireEvent(island);
            }
        }
    }

    // ------------------------------------------------------------------
    // Fire / expire
    // ------------------------------------------------------------------

    /**
     * Fires a weighted-random event on the given island. Also called by
     * admin commands ({@code /isadmin forceevent}).
     */
    public void fireEvent(IslandData island) {
        IslandProfile profile = IslandProfile.from(island);
        IslandEventType type = pickEventType(profile.getTrait());
        startEvent(island.getId(), type);
    }

    public void fireEvent(IslandData island, IslandEventType type) {
        startEvent(island.getId(), type);
    }

    private void startEvent(int islandId, IslandEventType type) {
        ActiveIslandEvent event = new ActiveIslandEvent(islandId, type);
        activeEvents.put(islandId, event);

        broadcastToIsland(islandId,
                Lang.EVENT_STARTED
                        .replace("{event}", type.getDisplayName())
                        .replace("{desc}", type.getDescription())
                        .replace("{duration}", String.valueOf(type.getDurationSeconds())));

        // Trigger type-specific gameplay effects
        if (effectListener != null) {
            IslandData island = islandManager.getIslandData(islandId);
            if (island != null) {
                effectListener.onEventStart(island, type);
            }
        }

        // Schedule expiry
        long expiryTicks = type.getDurationSeconds() * 20L;
        Bukkit.getScheduler().runTaskLater(plugin, () -> expireEvent(islandId, type), expiryTicks);
    }

    private void expireEvent(int islandId, IslandEventType type) {
        ActiveIslandEvent removed = activeEvents.remove(islandId);
        if (removed == null) return; // already removed (e.g. island deleted)
        broadcastToIsland(islandId,
                Lang.EVENT_ENDED.replace("{event}", type.getDisplayName()));
    }

    // ------------------------------------------------------------------
    // Weighted random selection
    // ------------------------------------------------------------------

    private IslandEventType pickEventType(IslandTrait trait) {
        IslandEventType[] types = IslandEventType.values();
        int totalWeight = 0;
        int[] weights = new int[types.length];

        for (int i = 0; i < types.length; i++) {
            int w = types[i].getWeightBase();
            // Synergistic boost: double the weight for the event matching the trait
            if (trait != null && isSynergistic(types[i], trait)) w *= 2;
            weights[i] = w;
            totalWeight += w;
        }

        int roll = random.nextInt(totalWeight);
        int sum = 0;
        for (int i = 0; i < types.length; i++) {
            sum += weights[i];
            if (roll < sum) return types[i];
        }
        return types[0]; // fallback
    }

    private boolean isSynergistic(IslandEventType event, IslandTrait trait) {
        return switch (event) {
            case GROWTH_BOOST -> trait == IslandTrait.FARMING_BOOST;
            case MOB_INVASION -> trait == IslandTrait.AGGRESSIVE_MOBS;
            case METEOR_DROP -> trait == IslandTrait.MINING_HASTE || trait == IslandTrait.LUCKY_DROPS;
            case TREASURE_EVENT -> trait == IslandTrait.LUCKY_DROPS;
        };
    }

    // ------------------------------------------------------------------
    // Query
    // ------------------------------------------------------------------

    public ActiveIslandEvent getActiveEvent(int islandId) {
        ActiveIslandEvent event = activeEvents.get(islandId);
        if (event != null && event.isExpired()) {
            activeEvents.remove(islandId);
            return null;
        }
        return event;
    }

    public Collection<ActiveIslandEvent> getAllActiveEvents() {
        return Collections.unmodifiableCollection(activeEvents.values());
    }

    public boolean hasActiveEvent(int islandId) {
        return getActiveEvent(islandId) != null;
    }

    // ------------------------------------------------------------------
    // Helper
    // ------------------------------------------------------------------

    private void broadcastToIsland(int islandId, String message) {
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (islandManager.isMember(player.getUniqueId(), islandId)) {
                player.sendMessage(message);
            }
        }
    }
}
