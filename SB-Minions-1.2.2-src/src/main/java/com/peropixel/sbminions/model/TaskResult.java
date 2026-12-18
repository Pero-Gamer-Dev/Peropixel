package com.peropixel.sbminions.model;

import org.bukkit.Material;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Immutable result of one executed task produced by the TaskEngine.
 * Passed to the ProductionPipeline for routing.
 */
public class TaskResult {

    private final boolean success;
    private final Map<Material, Integer> drops;
    private final int xpGained;
    private final int energyConsumed;
    private final double coinsGenerated;
    private final String failReason;

    private TaskResult(boolean success, Map<Material, Integer> drops,
                       int xpGained, int energyConsumed, double coinsGenerated,
                       String failReason) {
        this.success        = success;
        this.drops          = Collections.unmodifiableMap(new LinkedHashMap<>(drops));
        this.xpGained       = xpGained;
        this.energyConsumed = energyConsumed;
        this.coinsGenerated = coinsGenerated;
        this.failReason     = failReason;
    }

    public static TaskResult success(Map<Material, Integer> drops, int xp, int energy) {
        return new TaskResult(true, drops, xp, energy, 0.0, null);
    }

    public static TaskResult withCoins(Map<Material, Integer> drops, int xp, int energy, double coins) {
        return new TaskResult(true, drops, xp, energy, coins, null);
    }

    public static TaskResult failure(String reason, int energy) {
        return new TaskResult(false, Map.of(), 0, energy, 0.0, reason);
    }

    public static TaskResult noEnergy() {
        return failure("No energy", 0);
    }

    public boolean isSuccess()                  { return success; }
    public Map<Material, Integer> getDrops()    { return drops; }
    public int getXpGained()                    { return xpGained; }
    public int getEnergyConsumed()              { return energyConsumed; }
    public double getCoinsGenerated()           { return coinsGenerated; }
    public String getFailReason()               { return failReason; }
    public int getTotalDropCount() {
        return drops.values().stream().mapToInt(Integer::intValue).sum();
    }
}
