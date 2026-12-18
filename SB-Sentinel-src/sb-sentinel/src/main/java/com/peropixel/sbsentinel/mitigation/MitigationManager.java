package com.peropixel.sbsentinel.mitigation;

import com.peropixel.sbsentinel.SBSentinel;
import com.peropixel.sbsentinel.core.Confidence;
import com.peropixel.sbsentinel.detection.CheckResult;
import com.peropixel.sbsentinel.player.PlayerState;
import org.bukkit.entity.Player;

public final class MitigationManager {
    private final SBSentinel plugin;

    public MitigationManager(SBSentinel plugin) { this.plugin = plugin; }

    public MitigationAction decide(CheckResult result) {
        return switch (result.confidence()) {
            case CRITICAL -> MitigationAction.STAFF_REVIEW;
            case HIGH -> MitigationAction.SETBACK;
            case MEDIUM -> MitigationAction.ALERT;
            default -> MitigationAction.LOG;
        };
    }

    public void apply(Player player, PlayerState state, CheckResult result) {
        if (plugin.getConfig().getBoolean("safe-mode", true)) return;
        MitigationAction action = decide(result);
        if (action == MitigationAction.SETBACK && result.category().name().equals("MOVEMENT")) {
            if (state.safeLoc() != null) player.teleport(state.safeLoc());
        }
        if (action == MitigationAction.STAFF_REVIEW && plugin.getConfig().getBoolean("automatic_punishment.enabled", false)) {
            plugin.integrations().recommendFreeze(player);
        }
    }
}
