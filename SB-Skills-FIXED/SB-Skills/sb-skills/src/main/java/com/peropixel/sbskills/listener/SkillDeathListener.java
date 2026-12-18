package com.peropixel.sbskills.listener;

import com.peropixel.sbskills.SBSkills;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;

/**
 * Resets progress on death-sensitive missions (e.g. "Mine 500 Iron — No
 * Death") when a player dies. Also clears any transient ability state
 * (Rage Mode, guaranteed-treasure flag) since those shouldn't persist
 * through death either.
 */
public class SkillDeathListener implements Listener {

    private final SBSkills plugin;

    public SkillDeathListener(SBSkills plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onDeath(PlayerDeathEvent event) {
        var player = event.getEntity();
        plugin.getMissionManager().onPlayerDeath(player);
        plugin.getAbilityStateTracker().clear(player.getUniqueId());
    }
}
