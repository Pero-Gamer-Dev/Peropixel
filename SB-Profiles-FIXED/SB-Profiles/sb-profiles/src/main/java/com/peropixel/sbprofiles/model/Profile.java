package com.peropixel.sbprofiles.model;

import java.util.UUID;

/**
 * Represents a single profile owned by a real player.
 *
 * <h2>How profiles map to SB-DatabaseCore</h2>
 * SB-DatabaseCore stores player data keyed by UUID. Rather than creating a
 * separate database system, SB-Profiles uses a <b>virtual UUID</b> for each
 * profile so that every profile gets its own independent row in the
 * {@code players} table (and therefore its own coins, island_id,
 * skills_data, inventory_data).
 *
 * <p>The virtual UUID is deterministically derived from the real player UUID
 * and the profile slot index:
 * <pre>
 *   virtualUuid = UUID.nameUUIDFromBytes( realUuid.toString() + ":slot:" + slot )
 * </pre>
 * This means:
 * <ul>
 *   <li>Slot 0 is always "Profile 1", slot 1 is "Profile 2", etc.</li>
 *   <li>The mapping is stable — the same real player + slot always produces
 *       the same virtual UUID, even across server restarts.</li>
 *   <li>No extra lookup table is needed just to find the virtual UUID.</li>
 * </ul>
 *
 * <p>The {@code profiles} table in MySQL stores only the metadata that
 * SB-Core doesn't know about: the human-readable name, creation timestamp,
 * last-used timestamp, and the saved location fields.</p>
 */
public class Profile {

    private final UUID ownerUuid;    // real player UUID
    private final int slot;          // 0-based slot index (0 = Profile 1)
    private final UUID virtualUuid;  // used as the key in SB-Core's player table

    private String name;
    private final long createdAt;
    private long lastUsedAt;

    // Optional saved location (world name + coords)
    private String savedWorld;
    private double savedX;
    private double savedY;
    private double savedZ;
    private float savedYaw;
    private float savedPitch;

    public Profile(UUID ownerUuid, int slot, String name, long createdAt, long lastUsedAt) {
        this.ownerUuid  = ownerUuid;
        this.slot       = slot;
        this.virtualUuid = buildVirtualUuid(ownerUuid, slot);
        this.name       = name;
        this.createdAt  = createdAt;
        this.lastUsedAt = lastUsedAt;
    }

    // ------------------------------------------------------------------
    // Virtual UUID derivation
    // ------------------------------------------------------------------

    /**
     * Deterministically derives the virtual UUID for the given real player
     * and slot. Called both when creating a new profile and when loading an
     * existing one, so the UUID never needs to be stored in MySQL.
     */
    public static UUID buildVirtualUuid(UUID realPlayerUuid, int slot) {
        String seed = "sbprofiles:" + realPlayerUuid.toString() + ":slot:" + slot;
        return UUID.nameUUIDFromBytes(seed.getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }

    // ------------------------------------------------------------------
    // Getters
    // ------------------------------------------------------------------

    public UUID getOwnerUuid()   { return ownerUuid; }
    public int getSlot()         { return slot; }
    public UUID getVirtualUuid() { return virtualUuid; }
    public String getName()      { return name; }
    public long getCreatedAt()   { return createdAt; }
    public long getLastUsedAt()  { return lastUsedAt; }

    /** Display number shown to the player (slot 0 → "1"). */
    public int getDisplayNumber() { return slot + 1; }

    public String getSavedWorld() { return savedWorld; }
    public double getSavedX()     { return savedX; }
    public double getSavedY()     { return savedY; }
    public double getSavedZ()     { return savedZ; }
    public float getSavedYaw()    { return savedYaw; }
    public float getSavedPitch()  { return savedPitch; }
    public boolean hasSavedLocation() { return savedWorld != null; }

    // ------------------------------------------------------------------
    // Mutators
    // ------------------------------------------------------------------

    public void setName(String name)         { this.name = name; }
    public void setLastUsedAt(long time)     { this.lastUsedAt = time; }

    public void setSavedLocation(String world, double x, double y, double z,
                                 float yaw, float pitch) {
        this.savedWorld = world;
        this.savedX     = x;
        this.savedY     = y;
        this.savedZ     = z;
        this.savedYaw   = yaw;
        this.savedPitch = pitch;
    }

    @Override
    public String toString() {
        return "Profile{owner=" + ownerUuid + ", slot=" + slot
                + ", name='" + name + "', virtual=" + virtualUuid + '}';
    }
}
