package com.peropixel.sbsentinel.detection;

import com.peropixel.sbsentinel.player.PlayerState;
import org.bukkit.entity.Player;

public interface DetectionCheck {
    String getId();
    Category getCategory();
    String getDescription();
    boolean isEnabled();
    void setEnabled(boolean enabled);
    String getVersion();
    CheckResult analyze(Player player, PlayerState state, Object context);
}
