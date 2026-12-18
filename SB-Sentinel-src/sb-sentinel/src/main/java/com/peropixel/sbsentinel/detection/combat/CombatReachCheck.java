package com.peropixel.sbsentinel.detection.combat;

import com.peropixel.sbsentinel.SBSentinel;
import com.peropixel.sbsentinel.core.Confidence;
import com.peropixel.sbsentinel.detection.AbstractCheck;
import com.peropixel.sbsentinel.detection.Category;
import com.peropixel.sbsentinel.detection.CheckResult;
import com.peropixel.sbsentinel.player.PlayerState;
import org.bukkit.GameMode;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

public final class CombatReachCheck extends AbstractCheck {
    public CombatReachCheck(SBSentinel plugin) {
        super(plugin, "COMBAT_TARGETING", Category.COMBAT, "Abnormal attack reach");
    }

    @Override
    public CheckResult analyze(Player player, PlayerState state, Object context) {
        if (!isEnabled() || !categoryOn()) return clean(player);
        if (!(context instanceof Entity target)) return clean(player);
        if (player.getGameMode() == GameMode.CREATIVE) return clean(player);
        double dist = player.getEyeLocation().distance(target.getLocation().add(0, target.getHeight() * 0.5, 0));
        double max = plugin.checksConfig().getDouble("checks.combat.max-reach", 4.8);
        if (dist > max + 1.5) return flag(player, state, Confidence.HIGH, 4, String.format("reach=%.2f", dist));
        if (dist > max) return flag(player, state, Confidence.MEDIUM, 2, String.format("reach=%.2f", dist));
        return clean(player);
    }
}
