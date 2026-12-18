package com.peropixel.sbcore.listener;

import com.peropixel.sbcore.SBDatabaseCore;
import com.peropixel.sbcore.database.DatabaseAPIImpl;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.bukkit.event.player.PlayerQuitEvent;

/**
 * Implements the join/quit half of the data flow:
 *
 * <pre>
 * Player joins -&gt; SB-Core loads data from DB -&gt; cache
 * ...
 * Player quits -&gt; SB-Core saves data -&gt; (optionally) removes from cache
 * </pre>
 */
public class PlayerConnectionListener implements Listener {

    private final SBDatabaseCore plugin;
    private final DatabaseAPIImpl databaseAPI;

    public PlayerConnectionListener(SBDatabaseCore plugin, DatabaseAPIImpl databaseAPI) {
        this.plugin = plugin;
        this.databaseAPI = databaseAPI;
    }

    /**
     * Loads the player's data as early as possible - before they're even
     * allowed to join the world - so that by the time
     * {@code PlayerJoinEvent} fires for any other plugin, the data is
     * already cached and {@code PlayerDataLoadEvent} has been fired.
     *
     * <p>{@link AsyncPlayerPreLoginEvent} is already called off the main
     * thread, so blocking here with {@code .join()} is safe and does not
     * freeze the server.</p>
     */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onPreLogin(AsyncPlayerPreLoginEvent event) {
        // Paper 1.21: use PlayerLoginResult instead of the deprecated inner
        // AsyncPlayerPreLoginEvent.Result enum.
        if (event.getLoginResult() != AsyncPlayerPreLoginEvent.Result.ALLOWED) {
            return;
        }

        try {
            databaseAPI.markRealPlayerKey(event.getUniqueId());
            databaseAPI.loadPlayerData(event.getUniqueId()).join();
        } catch (Exception ex) {
            plugin.getLogger().severe("Failed to load data for " + event.getUniqueId() + ": " + ex.getMessage());
            event.disallow(AsyncPlayerPreLoginEvent.Result.KICK_OTHER,
                    Component.text("§cFailed to load your data. Please try rejoining in a few seconds."));
        }
    }

    /**
     * Saves the player's data on quit. If
     * {@code cache.unload-delay-seconds} is 0 (default), the data is
     * removed from the cache as soon as the save completes. Otherwise it
     * stays cached for the configured delay in case the player rejoins
     * quickly (e.g. during a server transfer).
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        long delaySeconds = plugin.getConfig().getLong("cache.unload-delay-seconds", 0);

        if (delaySeconds <= 0) {
            databaseAPI.savePlayerData(player.getUniqueId(), true);
            databaseAPI.unmarkRealPlayerKey(player.getUniqueId());
            return;
        }

        databaseAPI.savePlayerData(player.getUniqueId(), false);

        Bukkit.getScheduler().runTaskLaterAsynchronously(plugin, () -> {
            boolean stillOnline = Bukkit.getOnlinePlayers().stream()
                    .anyMatch(p -> p.getUniqueId().equals(player.getUniqueId()));

            if (!stillOnline) {
                databaseAPI.unloadPlayerData(player.getUniqueId());
            }
        }, delaySeconds * 20L);
    }
}
