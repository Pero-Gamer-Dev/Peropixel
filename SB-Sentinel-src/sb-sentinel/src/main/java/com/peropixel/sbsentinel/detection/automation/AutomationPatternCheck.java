package com.peropixel.sbsentinel.detection.automation;

import com.peropixel.sbsentinel.SBSentinel;
import com.peropixel.sbsentinel.core.Confidence;
import com.peropixel.sbsentinel.detection.AbstractCheck;
import com.peropixel.sbsentinel.detection.Category;
import com.peropixel.sbsentinel.detection.CheckResult;
import com.peropixel.sbsentinel.player.PlayerState;
import org.bukkit.entity.Player;

public final class AutomationPatternCheck extends AbstractCheck {
    public AutomationPatternCheck(SBSentinel plugin) {
        super(plugin, "AUTOMATION_PATTERN", Category.AUTOMATION, "Highly repetitive action pattern");
    }

    @Override
    public CheckResult analyze(Player player, PlayerState state, Object context) {
        if (!isEnabled() || !categoryOn()) return clean(player);
        int threshold = plugin.checksConfig().getInt("checks.automation.repeat-threshold", 14);
        if (state.actionRepeat() >= threshold + 8) {
            return flag(player, state, Confidence.HIGH, 3, "repeat=" + state.actionRepeat() + " action=" + state.lastAction());
        }
        if (state.actionRepeat() >= threshold) {
            return flag(player, state, Confidence.LOW, 1, "repeat=" + state.actionRepeat() + " action=" + state.lastAction());
        }
        return clean(player);
    }
}
