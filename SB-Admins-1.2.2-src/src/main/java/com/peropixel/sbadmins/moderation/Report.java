package com.peropixel.sbadmins.moderation;

import java.util.UUID;

public final class Report {
    private final int id;
    private final UUID reporter;
    private final String reporterName;
    private final UUID target;
    private final String targetName;
    private final String reason;
    private final long createdAt;
    private boolean open;

    public Report(int id, UUID reporter, String reporterName, UUID target, String targetName,
                  String reason, long createdAt, boolean open) {
        this.id = id;
        this.reporter = reporter;
        this.reporterName = reporterName;
        this.target = target;
        this.targetName = targetName;
        this.reason = reason;
        this.createdAt = createdAt;
        this.open = open;
    }

    public int id() { return id; }
    public UUID reporter() { return reporter; }
    public String reporterName() { return reporterName; }
    public UUID target() { return target; }
    public String targetName() { return targetName; }
    public String reason() { return reason; }
    public long createdAt() { return createdAt; }
    public boolean open() { return open; }
    public void setOpen(boolean open) { this.open = open; }
}
