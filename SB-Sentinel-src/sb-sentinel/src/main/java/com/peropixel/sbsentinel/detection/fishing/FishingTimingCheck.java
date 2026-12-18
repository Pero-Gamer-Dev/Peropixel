package com.peropixel.sbsentinel.detection.fishing;

import com.peropixel.sbsentinel.SBSentinel;
import com.peropixel.sbsentinel.core.Confidence;
import com.peropixel.sbsentinel.detection.AbstractCheck;
import com.peropixel.sbsentinel.detection.Category;
import com.peropixel.sbsentinel.detection.CheckResult;
import com.peropixel.sbsentinel.player.PlayerState;
import org.bukkit.entity.Player;

public final class FishingTimingCheck extends AbstractCheck {
    public FishingTimingCheck(SBSentinel plugin) {
        super(plugin, "FISHING_GENERAL", Category.FISHING, "Impossible fish catch timing");
    }

    @Override
    public CheckResult analyze(Player player, PlayerState state, Object context) {
        if (!isEnabled() || !categoryOn()) return clean(player);
        long now = System.currentTimeMillis();
        long min = plugin.checksConfig().getLong("checks.fishing.min-catch-ms", 250);
        if (state.lastFishMs() > 0 && now - state.lastFishMs() < min) {
            return flag(player, state, Confidence.MEDIUM, 2, "dt=" + (now - state.lastFishMs()));
        }
        return clean(player);
    }
}
