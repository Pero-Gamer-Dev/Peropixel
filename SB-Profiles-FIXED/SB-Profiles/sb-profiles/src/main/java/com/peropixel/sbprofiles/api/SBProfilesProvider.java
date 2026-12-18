package com.peropixel.sbprofiles.api;

import org.bukkit.Bukkit;

/**
 * Static accessor for the {@link ProfilesAPI}, mirroring SB-DatabaseCore's
 * {@code SBCoreProvider} pattern.
 *
 * <h2>Usage from another plugin (e.g. SB-Skills)</h2>
 * <pre>{@code
 * UUID dataUuid = SBProfilesProvider.isAvailable()
 *         ? SBProfilesProvider.get().getActiveVirtualUuid(player.getUniqueId())
 *         : null;
 * if (dataUuid == null) dataUuid = player.getUniqueId();
 * }</pre>
 *
 * <p>Add {@code softdepend: [SB-Profiles]} in your plugin.yml so SB-Profiles
 * loads first when present, but your plugin still works without it.</p>
 */
public final class SBProfilesProvider {

    private SBProfilesProvider() {}

    /**
     * @return the registered {@link ProfilesAPI}, or {@code null} if
     * SB-Profiles is not installed or not yet enabled.
     */
    public static ProfilesAPI get() {
        return Bukkit.getServicesManager().load(ProfilesAPI.class);
    }

    /** @return {@code true} if the API is registered and available. */
    public static boolean isAvailable() {
        return get() != null;
    }
}
