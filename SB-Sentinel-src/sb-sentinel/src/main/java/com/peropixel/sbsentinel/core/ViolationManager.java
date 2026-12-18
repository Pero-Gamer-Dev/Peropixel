package com.peropixel.sbsentinel.core;

import com.peropixel.sbsentinel.SBSentinel;
import com.peropixel.sbsentinel.detection.CheckResult;
import com.peropixel.sbsentinel.player.PlayerState;

public final class ViolationManager {
    private final SBSentinel plugin;

    public ViolationManager(SBSentinel plugin) { this.plugin = plugin; }

    public void apply(PlayerState state, CheckResult result) {
        if (!result.flag()) return;
        int max = plugin.getConfig().getInt("violations.max-vl", 100);
        int next = Math.min(max, state.violationLevel() + Math.max(1, result.severity()));
        state.setViolationLevel(next);
        state.bumpCategory(result.category(), result.severity());
        state.setConfidence(Confidence.of(next));
        state.addDetection(result.checkId());
    }

    public void decayAll() {
        if (!plugin.getConfig().getBoolean("violations.decay", true)) return;
        int amount = plugin.getConfig().getInt("violations.decay-amount", 1);
        plugin.players().all().forEach(s -> s.decay(amount));
    }
}
