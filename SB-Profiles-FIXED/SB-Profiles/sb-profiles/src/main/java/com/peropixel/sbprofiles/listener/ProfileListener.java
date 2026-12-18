package com.peropixel.sbprofiles.listener;

import com.peropixel.sbprofiles.SBProfiles;
import com.peropixel.sbprofiles.util.Lang;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

/**
 * Loads profile data as early as possible (before the player enters the
 * world) and saves + cleans up on quit.
 */
public class ProfileListener implements Listener {

    private final SBProfiles plugin;

    public ProfileListener(SBProfiles plugin) {
        this.plugin = plugin;
    }

    /**
     * Loads the player's profiles during {@code AsyncPlayerPreLoginEvent}
     * (already off the main thread). Blocks with {@code .join()} since
     * we're not on the main thread and we need the data ready before the
     * player spawns.
     *
     * <p>If loading fails, the player is still allowed in — they'll see an
     * error message when they try to use {@code /profile}.</p>
     */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onPreLogin(AsyncPlayerPreLoginEvent event) {
        if (event.getLoginResult() != AsyncPlayerPreLoginEvent.Result.ALLOWED) return;

        try {
            plugin.getProfileManager().loadPlayer(event.getUniqueId()).join();
        } catch (Exception ex) {
            plugin.getLogger().severe("Failed to load profiles for "
                    + event.getUniqueId() + ": " + ex.getMessage());
            // Don't kick them — they can still play, just without multi-profile
        }
    }

    /**
     * Saves the current profile's SB-Core data, persists the active slot,
     * saves the player's location (if configured), and removes the runtime
     * state from the cache.
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        plugin.getProfileManager().applyActiveOnJoin(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        plugin.getProfileManager()
                .saveAndUnloadPlayer(event.getPlayer())
                .exceptionally(ex -> {
                    plugin.getLogger().severe("Failed to save profiles for "
                            + event.getPlayer().getUniqueId() + ": " + ex.getMessage());
                    return null;
                });
    }
}
