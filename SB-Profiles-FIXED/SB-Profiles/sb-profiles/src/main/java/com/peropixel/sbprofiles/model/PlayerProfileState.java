package com.peropixel.sbprofiles.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/**
 * Holds the runtime (in-memory) state for one online player:
 * <ul>
 *   <li>Their full list of {@link Profile} objects (loaded from the
 *       {@code profiles} table on join)</li>
 *   <li>Which slot is currently active</li>
 *   <li>A switch-cooldown timestamp to prevent rapid switching</li>
 *   <li>A flag indicating whether a switch is currently in progress
 *       (async save+load) so we can block commands mid-switch</li>
 * </ul>
 *
 * One instance of this class lives in {@link com.peropixel.sbprofiles.manager.ProfileManager}'s
 * cache for every online player, and is discarded when they disconnect.
 */
public class PlayerProfileState {

    private final UUID ownerUuid;
    private final List<Profile> profiles;
    private int activeSlot;
    private long lastSwitchAt = 0L;
    private volatile boolean switching = false;

    public PlayerProfileState(UUID ownerUuid, List<Profile> profiles, int activeSlot) {
        this.ownerUuid  = ownerUuid;
        this.profiles   = new ArrayList<>(profiles);
        this.activeSlot = activeSlot;
    }

    // ------------------------------------------------------------------
    // Profile list
    // ------------------------------------------------------------------

    public List<Profile> getProfiles() {
        return Collections.unmodifiableList(profiles);
    }

    public int getProfileCount() {
        return profiles.size();
    }

    /** Returns the profile at the given slot, or {@code null} if it doesn't exist. */
    public Profile getProfile(int slot) {
        return profiles.stream()
                .filter(p -> p.getSlot() == slot)
                .findFirst()
                .orElse(null);
    }

    public void addProfile(Profile profile) {
        profiles.add(profile);
    }

    public boolean removeProfile(int slot) {
        return profiles.removeIf(p -> p.getSlot() == slot);
    }

    /**
     * Returns the next free slot index (the lowest slot number not yet
     * occupied). Returns {@code -1} if all slots up to {@code maxSlots}
     * are taken.
     */
    public int nextFreeSlot(int maxSlots) {
        for (int i = 0; i < maxSlots; i++) {
            final int s = i;
            if (profiles.stream().noneMatch(p -> p.getSlot() == s)) {
                return i;
            }
        }
        return -1;
    }

    // ------------------------------------------------------------------
    // Active slot
    // ------------------------------------------------------------------

    public int getActiveSlot() {
        return activeSlot;
    }

    public void setActiveSlot(int slot) {
        this.activeSlot = slot;
    }

    public Profile getActiveProfile() {
        return getProfile(activeSlot);
    }

    // ------------------------------------------------------------------
    // Switch cooldown
    // ------------------------------------------------------------------

    public long getLastSwitchAt() {
        return lastSwitchAt;
    }

    public void recordSwitch() {
        this.lastSwitchAt = System.currentTimeMillis();
    }

    public boolean isOnCooldown(long cooldownSeconds) {
        return (System.currentTimeMillis() - lastSwitchAt) < (cooldownSeconds * 1000L);
    }

    public long secondsUntilReady(long cooldownSeconds) {
        long elapsed = System.currentTimeMillis() - lastSwitchAt;
        long remaining = (cooldownSeconds * 1000L) - elapsed;
        return Math.max(0L, remaining / 1000L);
    }

    // ------------------------------------------------------------------
    // Switching flag (prevents double-switches during async operations)
    // ------------------------------------------------------------------

    public boolean isSwitching() { return switching; }
    public void setSwitching(boolean switching) { this.switching = switching; }

    public UUID getOwnerUuid() { return ownerUuid; }
}
