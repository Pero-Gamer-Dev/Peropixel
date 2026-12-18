package com.peropixel.sbislands.api;

import java.util.UUID;

/**
 * Minimal public API exposed by SB-Islands for other plugins that need
 * read-only access to a player's island state — primarily for synergy /
 * bonus calculations (e.g. SB-Skills boosting Farming XP based on island
 * level, or applying island trait synergy on top of skill perks).
 *
 * <p>This is intentionally small. Full island management stays internal to
 * SB-Islands — other plugins should never need to mutate island state
 * directly.</p>
 */
public interface IslandsAPI {

    /**
     * @return the island level of the island the given player belongs to
     * (owner or member), or {@code 0} if they have no island or it's not
     * currently loaded.
     */
    int getIslandLevel(UUID playerUuid);

    /**
     * @return the display name of the player's island trait (e.g.
     * {@code "Farming Boost"}), or {@code null} if they have no island or
     * no trait assigned.
     */
    String getIslandTraitName(UUID playerUuid);

    /**
     * @return the internal enum name of the player's island trait (e.g.
     * {@code "FARMING_BOOST"}), useful for exact matching without a
     * compile-time dependency on SB-Islands' {@code IslandTrait} enum, or
     * {@code null} if not applicable.
     */
    String getIslandTraitKey(UUID playerUuid);

    /**
     * @return the island trait's current tier (1-3) for the player's
     * island, or {@code 0} if not applicable.
     */
    int getIslandTraitTier(UUID playerUuid);

    /** @return {@code true} if the player currently has an island loaded. */
    boolean hasIsland(UUID playerUuid);
}
