package com.peropixel.sbislands.model;

/**
 * Represents a single dynamic event that is currently active on one island.
 * Created by {@code IslandEventManager} when an event fires, and discarded
 * when it expires or is manually cancelled.
 */
public class ActiveIslandEvent {

    private final int islandId;
    private final IslandEventType type;
    private final long startedAt;
    private final long expiresAt;

    public ActiveIslandEvent(int islandId, IslandEventType type) {
        this.islandId = islandId;
        this.type = type;
        this.startedAt = System.currentTimeMillis();
        this.expiresAt = startedAt + (type.getDurationSeconds() * 1000L);
    }

    public int getIslandId() {
        return islandId;
    }

    public IslandEventType getType() {
        return type;
    }

    public long getStartedAt() {
        return startedAt;
    }

    public long getExpiresAt() {
        return expiresAt;
    }

    /** @return seconds remaining until this event expires (0 if already expired). */
    public long getSecondsRemaining() {
        return Math.max(0, (expiresAt - System.currentTimeMillis()) / 1000L);
    }

    public boolean isExpired() {
        return System.currentTimeMillis() >= expiresAt;
    }
}
