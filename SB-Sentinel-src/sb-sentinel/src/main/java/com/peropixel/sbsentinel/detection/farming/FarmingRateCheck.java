package com.peropixel.sbsentinel.detection.farming;

import com.peropixel.sbsentinel.SBSentinel;
import com.peropixel.sbsentinel.core.Confidence;
import com.peropixel.sbsentinel.detection.AbstractCheck;
import com.peropixel.sbsentinel.detection.Category;
import com.peropixel.sbsentinel.detection.CheckResult;
import com.peropixel.sbsentinel.player.PlayerState;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;

public final class FarmingRateCheck extends AbstractCheck {
    public FarmingRateCheck(SBSentinel plugin) {
        super(plugin, "FARMING_GENERAL", Category.FARMING, "Abnormal harvest cadence");
    }

    @Override
    public CheckResult analyze(Player player, PlayerState state, Object context) {
        if (!isEnabled() || !categoryOn()) return clean(player);
        if (!(context instanceof Block block)) return clean(player);
        if (!isCrop(block.getType())) return clean(player);
        int breaks = state.breakTick();
        int max = plugin.checksConfig().getInt("checks.farming.max-breaks-per-second", 16);
        if (breaks > max) return flag(player, state, Confidence.MEDIUM, 2, "crop-bps=" + breaks);
        return clean(player);
    }

    private static boolean isCrop(Material m) {
        String n = m.name();
        return n.contains("WHEAT") || n.contains("CARROT") || n.contains("POTATO")
            || n.contains("BEET") || n.contains("NETHER_WART") || n.contains("COCOA")
            || n.contains("SUGAR_CANE") || n.contains("BAMBOO") || n.contains("CACTUS");
    }
}
