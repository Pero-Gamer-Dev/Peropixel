package com.peropixel.sbsentinel.detection.network;

import com.peropixel.sbsentinel.SBSentinel;
import com.peropixel.sbsentinel.core.Confidence;
import com.peropixel.sbsentinel.detection.AbstractCheck;
import com.peropixel.sbsentinel.detection.Category;
import com.peropixel.sbsentinel.detection.CheckResult;
import com.peropixel.sbsentinel.player.PlayerState;
import org.bukkit.entity.Player;

public final class LatencyCheck extends AbstractCheck {
    public LatencyCheck(SBSentinel plugin) {
        super(plugin, "NETWORK_GENERAL", Category.NETWORK, "High latency context (not a cheat flag by itself)");
    }

    @Override
    public CheckResult analyze(Player player, PlayerState state, Object context) {
        if (!isEnabled() || !categoryOn()) return clean(player);
        int high = plugin.checksConfig().getInt("checks.network.high-ping-ms", 350);
        if (state.ping() >= high) {
            return new CheckResult(player.getUniqueId(), getId(), getCategory(), Confidence.LOW, 0,
                "ping=" + state.ping(), false);
        }
        return clean(player);
    }
}
