package com.peropixel.sbadmins.staff;

import java.util.UUID;

public final class StaffProfile {
    public enum Status { ACTIVE, SUSPENDED, REMOVED }

    private final UUID uuid;
    private String username;
    private String rankId;
    private Status status = Status.ACTIVE;
    private long joinedAt = System.currentTimeMillis();
    private long lastPromotion;
    private long lastDemotion;
    private boolean vanish;
    private boolean staffMode;
    private String nick;
    private String notes = "";

    public StaffProfile(UUID uuid, String username) {
        this.uuid = uuid;
        this.username = username == null ? "unknown" : username;
    }

    public UUID uuid() { return uuid; }
    public String username() { return username; }
    public void setUsername(String username) { if (username != null) this.username = username; }
    public String rankId() { return rankId; }
    public void setRankId(String rankId) { this.rankId = rankId; }
    public Status status() { return status; }
    public void setStatus(Status status) { this.status = status == null ? Status.ACTIVE : status; }
    public boolean active() { return status == Status.ACTIVE && rankId != null && !rankId.isBlank(); }
    public long joinedAt() { return joinedAt; }
    public void setJoinedAt(long joinedAt) { this.joinedAt = joinedAt; }
    public long lastPromotion() { return lastPromotion; }
    public void setLastPromotion(long lastPromotion) { this.lastPromotion = lastPromotion; }
    public long lastDemotion() { return lastDemotion; }
    public void setLastDemotion(long lastDemotion) { this.lastDemotion = lastDemotion; }
    public boolean vanish() { return vanish; }
    public void setVanish(boolean vanish) { this.vanish = vanish; }
    public boolean staffMode() { return staffMode; }
    public void setStaffMode(boolean staffMode) { this.staffMode = staffMode; }
    public String nick() { return nick; }
    public void setNick(String nick) { this.nick = nick; }
    public String notes() { return notes == null ? "" : notes; }
    public void setNotes(String notes) { this.notes = notes == null ? "" : notes; }
}
