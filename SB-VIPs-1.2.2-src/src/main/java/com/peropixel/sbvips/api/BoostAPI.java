package com.peropixel.sbvips.api;

import com.peropixel.sbvips.boosts.BoostType;

import java.util.UUID;

public interface BoostAPI {
    boolean hasBoost(UUID uuid, BoostType type);
    double getMultiplier(UUID uuid, BoostType type);
    long getRemainingMillis(UUID uuid, BoostType type);
    boolean activateBoost(UUID uuid, BoostType type, long durationMs, double multiplier);
    boolean extendBoost(UUID uuid, BoostType type, long extraMs);
    void removeBoost(UUID uuid, BoostType type);
}
