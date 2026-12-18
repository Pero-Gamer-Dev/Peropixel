package com.peropixel.sbsentinel.detection.mining;

import com.peropixel.sbsentinel.SBSentinel;
import com.peropixel.sbsentinel.core.Confidence;
import com.peropixel.sbsentinel.detection.AbstractCheck;
import com.peropixel.sbsentinel.detection.Category;
import com.peropixel.sbsentinel.detection.CheckResult;
import com.peropixel.sbsentinel.player.PlayerState;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;

public final class MiningRateCheck extends AbstractCheck {
    public MiningRateCheck(SBSentinel plugin) {
        super(plugin, "MINING_GENERAL", Category.MINING, "Abnormal block-break rate");
    }

    @Override
    public CheckResult analyze(Player player, PlayerState state, Object context) {
        if (!isEnabled() || !categoryOn()) return clean(player);
        if (player.getGameMode() == GameMode.CREATIVE) return clean(player);
        int breaks = state.breakTick();
        int max = plugin.checksConfig().getInt("checks.mining.max-breaks-per-second", 18);
        if (breaks > max + 8) return flag(player, state, Confidence.HIGH, 3, "bps=" + breaks);
        if (breaks > max) return flag(player, state, Confidence.MEDIUM, 2, "bps=" + breaks);
        return clean(player);
    }
}
