package com.peropixel.sbsentinel.detection.inventory;

import com.peropixel.sbsentinel.SBSentinel;
import com.peropixel.sbsentinel.core.Confidence;
import com.peropixel.sbsentinel.detection.AbstractCheck;
import com.peropixel.sbsentinel.detection.Category;
import com.peropixel.sbsentinel.detection.CheckResult;
import com.peropixel.sbsentinel.player.PlayerState;
import org.bukkit.entity.Player;

public final class InventoryClickCheck extends AbstractCheck {
    public InventoryClickCheck(SBSentinel plugin) {
        super(plugin, "INVENTORY_TRANSACTION", Category.INVENTORY, "Abnormal inventory click rate");
    }

    @Override
    public CheckResult analyze(Player player, PlayerState state, Object context) {
        if (!isEnabled() || !categoryOn()) return clean(player);
        int clicks = state.clickTick();
        int max = plugin.checksConfig().getInt("checks.inventory.max-clicks-per-second", 22);
        if (clicks > max + 10) return flag(player, state, Confidence.HIGH, 3, "cps=" + clicks);
        if (clicks > max) return flag(player, state, Confidence.MEDIUM, 2, "cps=" + clicks);
        return clean(player);
    }
}
