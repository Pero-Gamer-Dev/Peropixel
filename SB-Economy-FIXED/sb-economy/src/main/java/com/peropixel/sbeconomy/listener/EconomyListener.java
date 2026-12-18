package com.peropixel.sbeconomy.listener;

import com.peropixel.sbcore.api.DatabaseAPI;
import com.peropixel.sbcore.api.SBCoreProvider;
import com.peropixel.sbeconomy.SBEconomy;
import com.peropixel.sbeconomy.util.Lang;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

/**
 * Listens for player join events.
 *
 * <p>When a player joins for the very first time (their coin balance is
 * exactly 0.0 and they have no transaction history), they receive the
 * configured starting balance as a welcome bonus.</p>
 */
public class EconomyListener implements Listener {

    private final SBEconomy plugin;

    public EconomyListener(SBEconomy plugin) {
        this.plugin = plugin;
    }

    /**
     * Fires after SB-Core has loaded the player's data
     * ({@code AsyncPlayerPreLoginEvent} handles that, so by
     * {@code PlayerJoinEvent} the cache is already populated).
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        var player = event.getPlayer();
        var uuid   = player.getUniqueId();

        // ── Starting balance ───────────────────────────────────────────
        DatabaseAPI db = SBCoreProvider.get();
        if (db != null && db.isLoaded(uuid)) {
            double balance  = db.getCoins(uuid);
            double starting = plugin.getConfig().getDouble("economy.starting-balance", 500.0);
            if (balance == 0.0 && starting > 0.0) {
                plugin.getEconomyManager().deposit(uuid, starting,
                        "First-join starting balance", null);
                player.sendMessage(Lang.FIRST_JOIN_BONUS
                        .replace("{amount}", plugin.getEconomyManager().format(starting)));
            }
        }

        // ── Bank account ───────────────────────────────────────────────
        plugin.getBankManager().loadAccount(uuid);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        plugin.getBankManager().unloadAccount(event.getPlayer().getUniqueId());
    }
}
