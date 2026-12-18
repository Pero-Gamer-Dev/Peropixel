package com.peropixel.sbsentinel.api;

import com.peropixel.sbsentinel.core.Confidence;
import com.peropixel.sbsentinel.exemption.ExemptionReason;
import com.peropixel.sbsentinel.player.PlayerState;

import java.util.UUID;

public interface SentinelAPI {
    boolean analysisEnabled();
    PlayerState getPlayerState(UUID uuid);
    int getViolationLevel(UUID uuid);
    Confidence getConfidence(UUID uuid);
    boolean isExempt(UUID uuid);
    void addExemption(UUID uuid, ExemptionReason reason, long durationMs, String source);
    void removeExemption(UUID uuid);
}
