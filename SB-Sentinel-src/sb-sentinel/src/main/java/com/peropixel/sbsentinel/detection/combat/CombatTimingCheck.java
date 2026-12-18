package com.peropixel.sbsentinel.detection.combat;

import com.peropixel.sbsentinel.SBSentinel;
import com.peropixel.sbsentinel.core.Confidence;
import com.peropixel.sbsentinel.detection.AbstractCheck;
import com.peropixel.sbsentinel.detection.Category;
import com.peropixel.sbsentinel.detection.CheckResult;
import com.peropixel.sbsentinel.player.PlayerState;
import org.bukkit.entity.Player;

public final class CombatTimingCheck extends AbstractCheck {
    public CombatTimingCheck(SBSentinel plugin) {
        super(plugin, "COMBAT_TIMING", Category.COMBAT, "Impossible attack cadence");
    }

    @Override
    public CheckResult analyze(Player player, PlayerState state, Object context) {
        if (!isEnabled() || !categoryOn()) return clean(player);
        long now = System.currentTimeMillis();
        long min = plugin.checksConfig().getLong("checks.combat.min-attack-ms", 40);
        if (state.lastAttackMs() > 0 && now - state.lastAttackMs() < min) {
            return flag(player, state, Confidence.MEDIUM, 2, "dt=" + (now - state.lastAttackMs()) + "ms");
        }
        return clean(player);
    }
}
