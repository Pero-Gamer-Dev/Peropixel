package com.peropixel.sbsentinel.detection.economy;

import com.peropixel.sbsentinel.SBSentinel;
import com.peropixel.sbsentinel.core.Confidence;
import com.peropixel.sbsentinel.detection.AbstractCheck;
import com.peropixel.sbsentinel.detection.Category;
import com.peropixel.sbsentinel.detection.CheckResult;
import com.peropixel.sbsentinel.player.PlayerState;
import org.bukkit.entity.Player;

public final class EconomyValidationCheck extends AbstractCheck {
    public EconomyValidationCheck(SBSentinel plugin) {
        super(plugin, "ECONOMY_GENERAL", Category.ECONOMY, "Suspicious reward / coin flow");
    }

    @Override
    public CheckResult analyze(Player player, PlayerState state, Object context) {
        if (!isEnabled() || !categoryOn()) return clean(player);
        if (context instanceof Number amount && amount.doubleValue() > 1_000_000) {
            return flag(player, state, Confidence.HIGH, 3, "amount=" + amount);
        }
        return clean(player);
    }
}
