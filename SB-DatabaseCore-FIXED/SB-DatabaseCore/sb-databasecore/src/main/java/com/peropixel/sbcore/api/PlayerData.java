package com.peropixel.sbcore.api;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * In-memory representation of a single player's data row.
 *
 * <p>Instances of this class live in {@code PlayerCache} while a player is
 * online (and, depending on configuration, briefly after they disconnect).
 * Other plugins receive this object via {@link DatabaseAPI#getPlayerData(UUID)}
 * and may read/write it directly - every mutator marks the record as
 * "dirty" so the auto-save task and shutdown routine know it needs to be
 * persisted.</p>
 *
 * <p><b>Thread-safety:</b> all reads and writes of {@code coins},
 * {@code islandId}, {@code skillsData} and {@code inventoryData} are
 * synchronized on a private lock, and compound operations
 * ({@link #addCoins(double)}, {@link #removeCoins(double)}) are performed
 * atomically under that same lock. This means it is safe for multiple
 * plugins (or async tasks) to call these methods concurrently without
 * lost updates - whether they go through {@code DatabaseAPI}'s convenience
 * methods or call this object's methods directly.</p>
 *
 * <p><b>Validation:</b> setters reject {@code NaN}/infinite values and
 * negative balances/IDs with {@link IllegalArgumentException}, so a bug in
 * a dependent plugin fails loudly instead of silently corrupting a
 * player's saved data. Values loaded from the database go through a
 * separate sanitization pass (see
 * {@code com.peropixel.sbcore.util.DataValidator}) before reaching this
 * class, since existing bad data in the database can't simply be
 * "rejected".</p>
 *
 * <p>{@code skillsData} and {@code inventoryData} are stored as raw JSON
 * strings. SB-DatabaseCore does not interpret their contents - it is up to
 * SB-Skills / SB-Items (and friends) to agree on a schema and (de)serialize
 * it, e.g. using {@link JsonUtil}.</p>
 */
public class PlayerData {

    private final UUID uuid;
    private final Object lock = new Object();

    private double coins;
    private Integer islandId; // null = player does not own/belong to an island
    private String skillsData;
    private String inventoryData;

    private final AtomicBoolean dirty = new AtomicBoolean(false);
    private volatile long lastSaved;

    public PlayerData(UUID uuid, double coins, Integer islandId, String skillsData, String inventoryData) {
        this.uuid = uuid;
        this.coins = coins;
        this.islandId = islandId;
        this.skillsData = (skillsData == null || skillsData.isBlank()) ? "{}" : skillsData;
        this.inventoryData = (inventoryData == null || inventoryData.isBlank()) ? "{}" : inventoryData;
    }

    /**
     * Creates a brand-new record with default values for a player who has
     * never been seen on the network before.
     */
    public static PlayerData createDefault(UUID uuid) {
        return new PlayerData(uuid, 0.0, null, "{}", "{}");
    }

    // ------------------------------------------------------------------
    // Getters
    // ------------------------------------------------------------------

    public UUID getUuid() {
        return uuid;
    }

    public double getCoins() {
        synchronized (lock) {
            return coins;
        }
    }

    public Integer getIslandId() {
        synchronized (lock) {
            return islandId;
        }
    }

    public String getSkillsData() {
        synchronized (lock) {
            return skillsData;
        }
    }

    public String getInventoryData() {
        synchronized (lock) {
            return inventoryData;
        }
    }

    public boolean isDirty() {
        return dirty.get();
    }

    public long getLastSaved() {
        return lastSaved;
    }

    // ------------------------------------------------------------------
    // Mutators - all mark the record dirty, all thread-safe & validated
    // ------------------------------------------------------------------

    /**
     * Sets the player's coin balance directly.
     *
     * @throws IllegalArgumentException if {@code coins} is negative,
     * {@code NaN}, or infinite
     */
    public void setCoins(double coins) {
        requireFinite(coins, "coins");
        requireNonNegative(coins, "coins");
        synchronized (lock) {
            this.coins = coins;
        }
        markDirty();
    }

    /**
     * Atomically adds (or subtracts, if negative) coins and returns the new
     * balance. Unlike {@link #removeCoins(double)}, this does not prevent
     * the balance from going negative - use {@code removeCoins} if you need
     * a "sufficient funds" check.
     *
     * @throws IllegalArgumentException if {@code amount} is {@code NaN} or
     * infinite
     */
    public double addCoins(double amount) {
        requireFinite(amount, "amount");
        double result;
        synchronized (lock) {
            this.coins += amount;
            result = this.coins;
        }
        markDirty();
        return result;
    }

    /**
     * Atomically attempts to remove coins. Fails (returns {@code false},
     * no change) if the player does not have enough.
     *
     * @throws IllegalArgumentException if {@code amount} is negative,
     * {@code NaN}, or infinite
     */
    public boolean removeCoins(double amount) {
        requireFinite(amount, "amount");
        requireNonNegative(amount, "amount");
        synchronized (lock) {
            if (this.coins < amount) {
                return false;
            }
            this.coins -= amount;
        }
        markDirty();
        return true;
    }

    /**
     * @throws IllegalArgumentException if {@code islandId} is present but
     * not positive
     */
    public void setIslandId(Integer islandId) {
        if (islandId != null && islandId <= 0) {
            throw new IllegalArgumentException("islandId must be positive (or null), was " + islandId);
        }
        synchronized (lock) {
            this.islandId = islandId;
        }
        markDirty();
    }

    /**
     * Sets the raw {@code skills_data} JSON. A {@code null} or blank value
     * is normalized to {@code "{}"}.
     */
    public void setSkillsData(String skillsData) {
        synchronized (lock) {
            this.skillsData = (skillsData == null || skillsData.isBlank()) ? "{}" : skillsData;
        }
        markDirty();
    }

    /**
     * Sets the raw {@code inventory_data} JSON. A {@code null} or blank
     * value is normalized to {@code "{}"}.
     */
    public void setInventoryData(String inventoryData) {
        synchronized (lock) {
            this.inventoryData = (inventoryData == null || inventoryData.isBlank()) ? "{}" : inventoryData;
        }
        markDirty();
    }

    // ------------------------------------------------------------------
    // Dirty-tracking helpers (used internally by SB-DatabaseCore)
    // ------------------------------------------------------------------

    public void markDirty() {
        dirty.set(true);
    }

    public void markClean() {
        dirty.set(false);
    }

    public void updateLastSaved() {
        this.lastSaved = System.currentTimeMillis();
    }

    // ------------------------------------------------------------------
    // Validation helpers
    // ------------------------------------------------------------------

    private static void requireFinite(double value, String name) {
        if (Double.isNaN(value) || Double.isInfinite(value)) {
            throw new IllegalArgumentException(name + " must be a finite number, was " + value);
        }
    }

    private static void requireNonNegative(double value, String name) {
        if (value < 0) {
            throw new IllegalArgumentException(name + " must not be negative, was " + value);
        }
    }

    @Override
    public String toString() {
        synchronized (lock) {
            return "PlayerData{" +
                    "uuid=" + uuid +
                    ", coins=" + coins +
                    ", islandId=" + islandId +
                    ", dirty=" + dirty.get() +
                    '}';
        }
    }
}
