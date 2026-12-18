package com.peropixel.sbislands.model;

/**
 * Roles that members can hold on an island, ordered from lowest to highest.
 * Permissions are cumulative — every role can do what lower roles can do.
 *
 * <pre>
 * VISITOR  – can visit only (auto-assigned to non-members browsing a public island)
 * MEMBER   – can build, farm, and interact inside island boundaries
 * TRUSTED  – can open island settings, invite/kick MEMBER-rank players
 * CO_OWNER – can do almost everything except /is delete
 * OWNER    – full control, one per island
 * </pre>
 */
public enum IslandRole {

    VISITOR(0, "Visitor"),
    MEMBER(1, "Member"),
    TRUSTED(2, "Trusted"),
    CO_OWNER(3, "Co-Owner"),
    OWNER(4, "Owner");

    private final int rank;
    private final String displayName;

    IslandRole(int rank, String displayName) {
        this.rank = rank;
        this.displayName = displayName;
    }

    public int getRank() {
        return rank;
    }

    public String getDisplayName() {
        return displayName;
    }

    /** @return true if this role can do everything that {@code other} can. */
    public boolean isAtLeast(IslandRole other) {
        return this.rank >= other.rank;
    }

    /** @return the next role above this one, or {@code null} if OWNER. */
    public IslandRole promote() {
        IslandRole[] values = values();
        return rank + 1 < values.length ? values[rank + 1] : null;
    }

    /** @return the role below this one, or {@code null} if VISITOR. */
    public IslandRole demote() {
        IslandRole[] values = values();
        return rank - 1 >= 0 ? values[rank - 1] : null;
    }

    /** Finds a role by display name (case-insensitive). */
    public static IslandRole fromName(String name) {
        for (IslandRole r : values()) {
            if (r.displayName.equalsIgnoreCase(name) || r.name().equalsIgnoreCase(name)) {
                return r;
            }
        }
        return null;
    }
}
