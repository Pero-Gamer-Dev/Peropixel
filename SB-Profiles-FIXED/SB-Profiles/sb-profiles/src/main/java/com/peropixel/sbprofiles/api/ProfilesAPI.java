package com.peropixel.sbprofiles.api;

import java.util.UUID;

/**
 * Public API exposed by SB-Profiles to other Peropixel SkyBlock plugins
 * (SB-Skills, SB-Islands, SB-Economy, ...) that need their data to be
 * automatically split per-profile.
 *
 * <h2>Why this exists</h2>
 * SB-Profiles gives each profile its own <b>virtual UUID</b>, which
 * SB-DatabaseCore treats as an independent player record (own coins,
 * island_id, skills_data, inventory_data). Any plugin that wants its data
 * to be profile-aware must resolve a player's real UUID to their
 * <em>currently active</em> virtual UUID before calling SB-Core, instead
 * of using {@code player.getUniqueId()} directly.
 *
 * <h2>Usage</h2>
 * <pre>{@code
 * UUID dataUuid = ProfilesAPI.isAvailable()
 *         ? ProfilesProvider.get().getActiveVirtualUuid(player.getUniqueId())
 *         : null;
 * if (dataUuid == null) dataUuid = player.getUniqueId(); // fallback: profiles not installed
 *
 * PlayerData data = databaseAPI.getPlayerData(dataUuid);
 * }</pre>
 *
 * <p>Plugins should always fall back to the real UUID when SB-Profiles is
 * not installed, so they keep working standalone (just without
 * multi-profile support).</p>
 */
public interface ProfilesAPI {

    /**
     * Resolves the active virtual UUID for the given real player UUID.
     *
     * @param realUuid the player's actual Mojang UUID
     * @return the virtual UUID of their currently active profile, or
     * {@code null} if the player is not online / has no profile state
     * loaded (e.g. called too early, before {@code AsyncPlayerPreLoginEvent}
     * finishes)
     */
    UUID getActiveVirtualUuid(UUID realUuid);

    /**
     * @return {@code true} if profile state is currently loaded for this
     * player (i.e. {@link #getActiveVirtualUuid} will return non-null).
     */
    boolean hasActiveProfile(UUID realUuid);

    /**
     * @return the 1-based slot number of the player's active profile
     * (matches what's shown in {@code /profile list}), or {@code -1} if
     * not loaded.
     */
    int getActiveProfileNumber(UUID realUuid);

    /**
     * @return the display name of the player's active profile, or
     * {@code null} if not loaded.
     */
    String getActiveProfileName(UUID realUuid);
}
