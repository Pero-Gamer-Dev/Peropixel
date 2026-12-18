package com.peropixel.sbislands.api;

import com.peropixel.sbcore.api.IslandData;
import com.peropixel.sbislands.manager.IslandManager;
import com.peropixel.sbislands.model.IslandProfile;
import com.peropixel.sbislands.model.IslandTrait;

import java.util.UUID;

/**
 * Default implementation of {@link IslandsAPI}, registered with Bukkit's
 * ServicesManager by {@code SBIslands#onEnable}.
 */
public class IslandsAPIImpl implements IslandsAPI {

    private final IslandManager islandManager;

    public IslandsAPIImpl(IslandManager islandManager) {
        this.islandManager = islandManager;
    }

    @Override
    public int getIslandLevel(UUID playerUuid) {
        IslandProfile profile = islandManager.getProfileForPlayer(playerUuid);
        return profile != null ? profile.getIslandLevel() : 0;
    }

    @Override
    public String getIslandTraitName(UUID playerUuid) {
        IslandProfile profile = islandManager.getProfileForPlayer(playerUuid);
        if (profile == null || profile.getTrait() == null) return null;
        return profile.getTrait().getDisplayName();
    }

    @Override
    public String getIslandTraitKey(UUID playerUuid) {
        IslandProfile profile = islandManager.getProfileForPlayer(playerUuid);
        if (profile == null || profile.getTrait() == null) return null;
        return profile.getTrait().name();
    }

    @Override
    public int getIslandTraitTier(UUID playerUuid) {
        IslandProfile profile = islandManager.getProfileForPlayer(playerUuid);
        if (profile == null || profile.getTrait() == null) return 0;
        return IslandTrait.tierForLevel(profile.getIslandLevel());
    }

    @Override
    public boolean hasIsland(UUID playerUuid) {
        IslandData data = islandManager.getIslandDataForPlayer(playerUuid);
        return data != null;
    }
}
