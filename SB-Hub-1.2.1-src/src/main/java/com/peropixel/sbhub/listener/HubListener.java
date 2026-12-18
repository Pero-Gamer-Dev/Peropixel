package com.peropixel.sbhub.listener;

import com.peropixel.sbhub.SBHub;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.Location;
import org.bukkit.World;

import java.util.UUID;

/**
 * Handles:
 * - PlayerJoinEvent → deliver pending payouts + items from Bazaar orders
 * - AsyncPlayerChatEvent → intercept chat during dialogue sessions
 * - PlayerQuitEvent → cleanup dialogue sessions
 */
public class HubListener implements Listener {

    private final SBHub plugin;

    public HubListener(SBHub plugin) { this.plugin = plugin; }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        UUID uuid = player.getUniqueId();
        // Deliver any pending Bazaar payouts / items
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            plugin.getRepository().deliverPendingRewards(uuid, player);
            // Welcome message if they join in the hub world
            String hubWorld = plugin.getConfig().getString("spawn.world", "");
            if (!hubWorld.isBlank() && player.getWorld() != null
                    && player.getWorld().getName().equalsIgnoreCase(hubWorld)) {
                sendHubWelcome(player);
            }
        }, 20L);
    }

    private void sendHubWelcome(Player player) {
        player.sendMessage("");
        player.sendMessage("§6§l✦ Welcome to Peropixel Hub!");
        player.sendMessage("§7Use §e/hub souls §7to check your Magic Souls.");
        player.sendMessage("§7Visit the Bazaar, Shops, and NPCs to get started.");
        player.sendMessage("");
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        plugin.getDialogueEngine().endDialogueSilent(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onChat(AsyncPlayerChatEvent event) {
        Player player = event.getPlayer();
        if (!plugin.getDialogueEngine().isInDialogue(player)) return;
        event.setCancelled(true);
        String message = event.getMessage();
        Bukkit.getScheduler().runTask(plugin, () ->
            plugin.getDialogueEngine().handleChat(player, message));
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onHubRespawn(PlayerRespawnEvent event) {
        Player player = event.getPlayer();
        String hubWorld = plugin.getConfig().getString("spawn.world", "world");
        // If they died in the hub world (or void), send to hub spawn
        Location death = player.getLocation();
        boolean inHub = death.getWorld() != null && death.getWorld().getName().equalsIgnoreCase(hubWorld);
        if (!inHub && death.getY() > -64) return;
        Location spawn = resolveSpawn("spawn");
        if (spawn != null) event.setRespawnLocation(spawn);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onHubVoid(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        if (event.getCause() != EntityDamageEvent.DamageCause.VOID) return;
        String hubWorld = plugin.getConfig().getString("spawn.world", "world");
        if (player.getWorld() == null || !player.getWorld().getName().equalsIgnoreCase(hubWorld)) return;
        event.setCancelled(true);
        Location spawn = resolveSpawn("spawn");
        if (spawn != null) {
            player.setFallDistance(0f);
            player.teleport(spawn);
            player.sendMessage("§e✦ You fell into the void and were returned to Hub spawn.");
        }
    }

    private Location resolveSpawn(String key) {
        String worldName = plugin.getConfig().getString(key + ".world");
        if (worldName == null || worldName.isBlank()) return null;
        World w = Bukkit.getWorld(worldName);
        if (w == null) return null;
        return new Location(w,
            plugin.getConfig().getDouble(key + ".x"),
            plugin.getConfig().getDouble(key + ".y"),
            plugin.getConfig().getDouble(key + ".z"),
            (float) plugin.getConfig().getDouble(key + ".yaw"),
            (float) plugin.getConfig().getDouble(key + ".pitch"));
    }
}
