package com.peropixel.sbsentinel.core;

import com.peropixel.sbsentinel.SBSentinel;
import com.peropixel.sbsentinel.detection.Category;
import com.peropixel.sbsentinel.detection.CheckResult;
import com.peropixel.sbsentinel.detection.DetectionCheck;
import com.peropixel.sbsentinel.player.PlayerState;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;

public final class DetectionEngine {
    private final SBSentinel plugin;

    public DetectionEngine(SBSentinel plugin) { this.plugin = plugin; }

    public void run(Player player, String checkId, Object context) {
        if (!plugin.getConfig().getBoolean("analysis.enabled", true)) return;
        if (player.getGameMode() == GameMode.SPECTATOR) return;
        DetectionCheck check = plugin.checks().get(checkId);
        if (check == null || !check.isEnabled()) return;
        PlayerState state = plugin.players().of(player);
        if (inGrace(player, state)) return;
        if (plugin.exemptions().isExempt(player.getUniqueId(), check.getCategory())) return;
        if (state.tps() < 16.0 || state.ping() > plugin.checksConfig().getInt("checks.network.high-ping-ms", 350)) {
            if (check.getCategory() == Category.MOVEMENT) return;
        }
        try {
            CheckResult result = check.analyze(player, state, context);
            if (result == null || !result.flag()) return;
            plugin.violations().apply(state, result);
            plugin.evidence().record(player, state, result);
            plugin.alerts().maybeAlert(player, state, result);
            plugin.mitigation().apply(player, state, result);
        } catch (Exception ex) {
            check.setEnabled(false);
            plugin.getLogger().warning("Disabled failing check " + checkId + ": " + ex.getMessage());
        }
    }

    private boolean inGrace(Player player, PlayerState state) {
        long grace = plugin.getConfig().getLong("analysis.join-grace-ticks", 60) * 50L;
        return System.currentTimeMillis() - state.sessionStart() < grace;
    }
}
