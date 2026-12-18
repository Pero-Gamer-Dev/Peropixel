package com.peropixel.sbskills.listener;

import com.peropixel.sbskills.SBSkills;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

/**
 * Cleans up transient (non-persisted) ability state when a player
 * disconnects, so it doesn't leak in {@code AbilityStateTracker}'s maps.
 *
 * <p>Note: actual skill progress (XP, paths, tokens, missions) is stored
 * inside SB-Core's {@code skills_data} field and is saved automatically by
 * SB-Core / SB-Profiles on quit — SB-Skills doesn't need its own save-on-quit
 * logic for that data.</p>
 */
public class SkillJoinQuitListener implements Listener {

    private final SBSkills plugin;

    public SkillJoinQuitListener(SBSkills plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        plugin.getAbilityStateTracker().clear(event.getPlayer().getUniqueId());
    }
}
