package com.peropixel.sbadmins.perm;

import java.util.UUID;

public final class PlayerPermission {
    private final UUID uuid;
    private final String node;
    private final boolean allowed;
    private final long expiresAt;
    private final String grantedBy;

    public PlayerPermission(UUID uuid, String node, boolean allowed, long expiresAt, String grantedBy) {
        this.uuid = uuid;
        this.node = node;
        this.allowed = allowed;
        this.expiresAt = expiresAt;
        this.grantedBy = grantedBy;
    }

    public UUID uuid() { return uuid; }
    public String node() { return node; }
    public boolean allowed() { return allowed; }
    public long expiresAt() { return expiresAt; }
    public String grantedBy() { return grantedBy; }
    public boolean expired() { return expiresAt > 0 && System.currentTimeMillis() >= expiresAt; }
    public boolean permanent() { return expiresAt <= 0; }
}
