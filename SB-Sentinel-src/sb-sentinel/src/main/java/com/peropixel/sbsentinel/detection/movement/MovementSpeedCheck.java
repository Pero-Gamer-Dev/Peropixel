package com.peropixel.sbsentinel.detection.movement;

import com.peropixel.sbsentinel.SBSentinel;
import com.peropixel.sbsentinel.core.Confidence;
import com.peropixel.sbsentinel.detection.AbstractCheck;
import com.peropixel.sbsentinel.detection.Category;
import com.peropixel.sbsentinel.detection.CheckResult;
import com.peropixel.sbsentinel.player.PlayerState;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

public final class MovementSpeedCheck extends AbstractCheck {
    public MovementSpeedCheck(SBSentinel plugin) {
        super(plugin, "MOVEMENT_GENERAL", Category.MOVEMENT, "Abnormal horizontal speed");
    }

    @Override
    public CheckResult analyze(Player player, PlayerState state, Object context) {
        if (!isEnabled() || !categoryOn()) return clean(player);
        if (!(context instanceof Location to) || state.lastLoc() == null) return clean(player);
        if (player.getGameMode() == GameMode.CREATIVE || player.getGameMode() == GameMode.SPECTATOR) return clean(player);
        if (player.isInsideVehicle() || player.isGliding() || player.isFlying()) return clean(player);
        Location from = state.lastLoc();
        if (!from.getWorld().equals(to.getWorld())) return clean(player);
        long now = System.currentTimeMillis();
        long dt = Math.max(1, now - (state.lastMoveMs() == 0 ? now - 50 : state.lastMoveMs()));
        double dx = to.getX() - from.getX();
        double dz = to.getZ() - from.getZ();
        double dist = Math.sqrt(dx * dx + dz * dz);
        double bps = dist * (1000.0 / dt);
        double max = plugin.checksConfig().getDouble("checks.movement.max-horizontal-bps", 12.5);
        var speed = player.getPotionEffect(PotionEffectType.SPEED);
        if (speed != null) max += (speed.getAmplifier() + 1) * 2.4;
        if (player.isSprinting()) max += 1.6;
        if (player.isSwimming()) max += 2.0;
        Vector vel = player.getVelocity();
        if (Math.abs(vel.getX()) + Math.abs(vel.getZ()) > 0.8) max += 6;
        if (bps > max + 6) {
            return flag(player, state, Confidence.HIGH, 4, String.format("speed=%.2f max=%.2f", bps, max));
        }
        if (bps > max) {
            return flag(player, state, Confidence.MEDIUM, 2, String.format("speed=%.2f max=%.2f", bps, max));
        }
        return clean(player);
    }
}
