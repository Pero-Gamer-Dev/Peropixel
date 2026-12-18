package com.peropixel.sbcore.api;

import org.bukkit.Bukkit;

/**
 * Single entry point for other Peropixel SkyBlock plugins to obtain
 * {@link DatabaseAPI}, hiding Bukkit's {@code ServicesManager} boilerplate.
 *
 * <p>This class lives in the {@code api} package so dependent plugins only
 * ever need to compile against {@code api.*} classes (this provider,
 * {@code DatabaseAPI}, {@code PlayerData}, {@code IslandData}, the
 * {@code events} package, and {@code JsonUtil}) - none of
 * SB-DatabaseCore's internal {@code database}/{@code cache}/{@code task}
 * classes are part of the contract.</p>
 *
 * <h2>Typical usage in {@code onEnable}</h2>
 * <pre>{@code
 * @Override
 * public void onEnable() {
 *     if (!SBCoreProvider.isAvailable()) {
 *         getLogger().severe("SB-DatabaseCore is required but not available - disabling.");
 *         Bukkit.getPluginManager().disablePlugin(this);
 *         return;
 *     }
 *     // ... register listeners, etc.
 * }
 * }</pre>
 *
 * <h2>Typical usage elsewhere</h2>
 * <pre>{@code
 * DatabaseAPI db = SBCoreProvider.get();
 * if (db != null && db.isLoaded(player.getUniqueId())) {
 *     db.addCoins(player.getUniqueId(), 100);
 * }
 * }</pre>
 *
 * <p>Make sure your plugin declares {@code depend: [SB-DatabaseCore]} in
 * its {@code plugin.yml} so SB-DatabaseCore is guaranteed to be enabled
 * (and its API registered) before your plugin's {@code onEnable} runs.</p>
 */
public final class SBCoreProvider {

    private SBCoreProvider() {
    }

    /**
     * @return the registered {@link DatabaseAPI}, or {@code null} if
     * SB-DatabaseCore is not installed or has not finished enabling.
     */
    public static DatabaseAPI get() {
        return Bukkit.getServicesManager().load(DatabaseAPI.class);
    }

    /**
     * @return {@code true} if the API is registered <em>and</em> its
     * underlying MySQL connection pool is currently healthy.
     */
    public static boolean isAvailable() {
        DatabaseAPI api = get();
        return api != null && api.isDatabaseConnected();
    }

    /**
     * @return the registered {@link DatabaseAPI}.
     * @throws IllegalStateException if SB-DatabaseCore is not installed or
     * not yet enabled. Only use this where a {@code null} result would
     * indicate a setup error (e.g. after declaring a hard {@code depend} on
     * SB-DatabaseCore) - prefer {@link #get()} where the absence of the API
     * should be handled gracefully.
     */
    public static DatabaseAPI getOrThrow() {
        DatabaseAPI api = get();
        if (api == null) {
            throw new IllegalStateException(
                    "SB-DatabaseCore API is not available. Make sure SB-DatabaseCore is installed, " +
                            "enabled, and listed under 'depend' in your plugin.yml.");
        }
        return api;
    }
}
