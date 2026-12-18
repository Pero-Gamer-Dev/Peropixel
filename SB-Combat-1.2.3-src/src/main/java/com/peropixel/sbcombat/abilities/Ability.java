package com.peropixel.sbcombat.abilities;

import com.peropixel.sbcombat.mobs.CustomMob;
import org.bukkit.entity.Player;

/** Base interface for all mob abilities. */
public interface Ability {
    String getId();
    String getDisplayName();
    long getCooldownMs();
    double getActivationChance(); // 0.0–1.0
    AbilityTargetType getTargetType();
    boolean canUse(CustomMob mob, Player target);
    void execute(CustomMob mob, Player target);
}
