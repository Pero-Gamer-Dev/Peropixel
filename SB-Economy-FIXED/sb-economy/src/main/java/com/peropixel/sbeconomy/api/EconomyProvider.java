package com.peropixel.sbeconomy.api;

import org.bukkit.Bukkit;

/**
 * Static accessor for the {@link EconomyAPI}, mirroring the pattern of
 * {@code SBCoreProvider} in SB-DatabaseCore.
 *
 * <h2>Usage from another plugin</h2>
 * <pre>{@code
 * // In onEnable — verify SB-Economy is available
 * if (!EconomyProvider.isAvailable()) {
 *     getLogger().severe("SB-Economy not found!");
 *     Bukkit.getPluginManager().disablePlugin(this);
 *     return;
 * }
 *
 * // Anywhere on the main thread
 * EconomyAPI eco = EconomyProvider.get();
 * EconomyResponse result = eco.deposit(player.getUniqueId(), 100.0, "quest reward");
 * }</pre>
 *
 * <p>You do NOT need to add SB-Economy as a Maven dependency to use this
 * class — just copy this single file into your plugin or reference the jar
 * as a provided dependency and declare {@code softdepend: [SB-Economy]} in
 * your {@code plugin.yml}.</p>
 */
public final class EconomyProvider {

    private EconomyProvider() {}

    /**
     * @return the registered {@link EconomyAPI}, or {@code null} if
     * SB-Economy is not installed or not yet enabled.
     */
    public static EconomyAPI get() {
        return Bukkit.getServicesManager().load(EconomyAPI.class);
    }

    /**
     * @return {@code true} if the API is registered and available.
     */
    public static boolean isAvailable() {
        return get() != null;
    }

    /**
     * @return the API, never {@code null}.
     * @throws IllegalStateException if SB-Economy is not available.
     */
    public static EconomyAPI getOrThrow() {
        EconomyAPI api = get();
        if (api == null) {
            throw new IllegalStateException(
                    "SB-Economy is not available. Ensure it is installed and listed " +
                    "under 'depend' or 'softdepend' in your plugin.yml.");
        }
        return api;
    }
}
