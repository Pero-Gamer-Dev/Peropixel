package com.peropixel.sbsentinel.detection;

import com.peropixel.sbsentinel.core.Confidence;

import java.util.UUID;

public final class CheckResult {
    private final UUID uuid;
    private final String checkId;
    private final Category category;
    private final Confidence confidence;
    private final int severity;
    private final String evidence;
    private final boolean flag;

    public CheckResult(UUID uuid, String checkId, Category category, Confidence confidence,
                       int severity, String evidence, boolean flag) {
        this.uuid = uuid;
        this.checkId = checkId;
        this.category = category;
        this.confidence = confidence;
        this.severity = severity;
        this.evidence = evidence;
        this.flag = flag;
    }

    public static CheckResult clean(UUID uuid, String checkId, Category category) {
        return new CheckResult(uuid, checkId, category, Confidence.NORMAL, 0, "", false);
    }

    public UUID uuid() { return uuid; }
    public String checkId() { return checkId; }
    public Category category() { return category; }
    public Confidence confidence() { return confidence; }
    public int severity() { return severity; }
    public String evidence() { return evidence; }
    public boolean flag() { return flag; }
}
