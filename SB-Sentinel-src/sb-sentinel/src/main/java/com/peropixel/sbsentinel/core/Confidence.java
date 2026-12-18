package com.peropixel.sbsentinel.core;

public enum Confidence {
    NORMAL(0), LOW(1), MEDIUM(2), HIGH(3), CRITICAL(4);

    private final int rank;
    Confidence(int rank) { this.rank = rank; }
    public int rank() { return rank; }

    public static Confidence of(int vl) {
        if (vl >= 40) return CRITICAL;
        if (vl >= 18) return HIGH;
        if (vl >= 8) return MEDIUM;
        if (vl >= 3) return LOW;
        return NORMAL;
    }

    public static Confidence parse(String raw, Confidence fallback) {
        if (raw == null) return fallback;
        try { return Confidence.valueOf(raw.trim().toUpperCase()); }
        catch (Exception e) { return fallback; }
    }
}
