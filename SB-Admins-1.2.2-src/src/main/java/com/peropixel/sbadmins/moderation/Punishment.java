package com.peropixel.sbadmins.moderation;

import java.util.UUID;

public final class Punishment {
    public enum Type { KICK, WARN, MUTE, TEMPMUTE, BAN, TEMPBAN }

    private final UUID id;
    private final UUID target;
    private final String targetName;
    private final Type type;
    private final String reason;
    private final String staff;
    private final long createdAt;
    private final long expiresAt;
    private boolean active;

    public Punishment(UUID id, UUID target, String targetName, Type type, String reason,
                      String staff, long createdAt, long expiresAt, boolean active) {
        this.id = id;
        this.target = target;
        this.targetName = targetName;
        this.type = type;
        this.reason = reason;
        this.staff = staff;
        this.createdAt = createdAt;
        this.expiresAt = expiresAt;
        this.active = active;
    }

    public UUID id() { return id; }
    public UUID target() { return target; }
    public String targetName() { return targetName; }
    public Type type() { return type; }
    public String reason() { return reason; }
    public String staff() { return staff; }
    public long createdAt() { return createdAt; }
    public long expiresAt() { return expiresAt; }
    public boolean active() { return active && !expired(); }
    public void setActive(boolean active) { this.active = active; }
    public boolean expired() { return expiresAt > 0 && System.currentTimeMillis() >= expiresAt; }
    public boolean permanent() { return expiresAt <= 0; }
}
