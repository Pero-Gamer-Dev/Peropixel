package com.peropixel.sbcore.api;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * In-memory representation of a single row in the {@code islands} table.
 *
 * <p><b>Thread-safety:</b> {@code level}, {@code size} and
 * {@code extraData} are read/written under a private lock, and the
 * {@code members} list is a {@link CopyOnWriteArrayList}, so concurrent
 * reads are safe and {@link #getMembers()} returns a stable snapshot.</p>
 *
 * <p><b>Validation:</b> {@link #setLevel(int)} and {@link #setSize(int)}
 * reject invalid values with {@link IllegalArgumentException}. Values
 * loaded from the database go through
 * {@code com.peropixel.sbcore.util.DataValidator} first, since existing bad
 * data in the database is sanitized rather than rejected.</p>
 *
 * <p>{@code extraData} is an opaque JSON blob, just like
 * {@code PlayerData}'s {@code skillsData}/{@code inventoryData} - SB-Core
 * never reads or writes its contents. It exists so gameplay plugins (e.g.
 * SB-Islands) can store island type, traits, skill trees, warps, reviews,
 * build-limit counters, etc. without needing their own database
 * connection. Use {@link JsonUtil} to (de)serialize a
 * {@code Map<String, Object>}, or maintain your own DTO with Gson.</p>
 */
public class IslandData {

    private final int id;
    private final UUID ownerUuid;
    // Declared as CopyOnWriteArrayList (not the List interface) so that
    // addIfAbsent() is available without a cast.
    private final CopyOnWriteArrayList<UUID> members;
    private final Object lock = new Object();

    private int level;
    private int size;
    private String extraData;

    private final AtomicBoolean dirty = new AtomicBoolean(false);

    public IslandData(int id, UUID ownerUuid, List<UUID> members, int level, int size, String extraData) {
        this.id = id;
        this.ownerUuid = ownerUuid;
        this.members = new CopyOnWriteArrayList<>(members == null ? new ArrayList<>() : members);
        this.level = level;
        this.size = size;
        this.extraData = (extraData == null || extraData.isBlank()) ? "{}" : extraData;
    }

    public int getId() {
        return id;
    }

    public UUID getOwnerUuid() {
        return ownerUuid;
    }

    /**
     * @return an unmodifiable snapshot of the island's members (does not
     * include the owner).
     */
    public List<UUID> getMembers() {
        return Collections.unmodifiableList(members);
    }

    public int getLevel() {
        synchronized (lock) {
            return level;
        }
    }

    public int getSize() {
        synchronized (lock) {
            return size;
        }
    }

    /**
     * @return the raw opaque JSON data owned by gameplay plugins (e.g.
     * SB-Islands). Never {@code null}; defaults to {@code "{}"}.
     */
    public String getExtraData() {
        synchronized (lock) {
            return extraData;
        }
    }

    /**
     * Sets the raw opaque JSON data. A {@code null} or blank value is
     * normalized to {@code "{}"}.
     */
    public void setExtraData(String extraData) {
        synchronized (lock) {
            this.extraData = (extraData == null || extraData.isBlank()) ? "{}" : extraData;
        }
        markDirty();
    }

    public boolean isDirty() {
        return dirty.get();
    }

    public boolean isMember(UUID uuid) {
        return ownerUuid.equals(uuid) || members.contains(uuid);
    }

    public void addMember(UUID member) {
        if (members.addIfAbsent(member)) {
            markDirty();
        }
    }

    public void removeMember(UUID member) {
        if (members.remove(member)) {
            markDirty();
        }
    }

    /**
     * @throws IllegalArgumentException if {@code level} is less than 1
     */
    public void setLevel(int level) {
        if (level < 1) {
            throw new IllegalArgumentException("level must be at least 1, was " + level);
        }
        synchronized (lock) {
            this.level = level;
        }
        markDirty();
    }

    /**
     * @throws IllegalArgumentException if {@code size} is not positive
     */
    public void setSize(int size) {
        if (size <= 0) {
            throw new IllegalArgumentException("size must be positive, was " + size);
        }
        synchronized (lock) {
            this.size = size;
        }
        markDirty();
    }

    public void markDirty() {
        dirty.set(true);
    }

    public void markClean() {
        dirty.set(false);
    }

    @Override
    public String toString() {
        synchronized (lock) {
            return "IslandData{" +
                    "id=" + id +
                    ", ownerUuid=" + ownerUuid +
                    ", members=" + members.size() +
                    ", level=" + level +
                    ", size=" + size +
                    ", extraDataBytes=" + extraData.length() +
                    '}';
        }
    }
}
