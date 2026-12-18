package com.peropixel.sbislands.api;

import org.bukkit.Bukkit;

/**
 * Static accessor for {@link IslandsAPI}, mirroring SB-DatabaseCore's
 * {@code SBCoreProvider} pattern.
 *
 * <pre>{@code
 * if (SBIslandsProvider.isAvailable()) {
 *     int islandLevel = SBIslandsProvider.get().getIslandLevel(player.getUniqueId());
 * }
 * }</pre>
 */
public final class SBIslandsProvider {

    private SBIslandsProvider() {}

    public static IslandsAPI get() {
        return Bukkit.getServicesManager().load(IslandsAPI.class);
    }

    public static boolean isAvailable() {
        return get() != null;
    }
}
