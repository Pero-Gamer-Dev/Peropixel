package com.peropixel.sbsentinel.detection.interaction;

import com.peropixel.sbsentinel.SBSentinel;
import com.peropixel.sbsentinel.core.Confidence;
import com.peropixel.sbsentinel.detection.AbstractCheck;
import com.peropixel.sbsentinel.detection.Category;
import com.peropixel.sbsentinel.detection.CheckResult;
import com.peropixel.sbsentinel.player.PlayerState;
import org.bukkit.Location;
import org.bukkit.entity.Player;

public final class InteractionDistanceCheck extends AbstractCheck {
    public InteractionDistanceCheck(SBSentinel plugin) {
        super(plugin, "INTERACTION_GENERAL", Category.INTERACTION, "Interaction out of reach");
    }

    @Override
    public CheckResult analyze(Player player, PlayerState state, Object context) {
        if (!isEnabled() || !categoryOn()) return clean(player);
        if (!(context instanceof Location loc)) return clean(player);
        if (!loc.getWorld().equals(player.getWorld())) return clean(player);
        double dist = player.getEyeLocation().distance(loc);
        double max = plugin.checksConfig().getDouble("checks.interaction.max-distance", 7.0);
        if (dist > max + 2) return flag(player, state, Confidence.HIGH, 3, String.format("dist=%.2f", dist));
        if (dist > max) return flag(player, state, Confidence.LOW, 1, String.format("dist=%.2f", dist));
        return clean(player);
    }
}
