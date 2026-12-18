package com.peropixel.sbsentinel.listeners;

import com.peropixel.sbsentinel.SBSentinel;
import com.peropixel.sbsentinel.exemption.ExemptionReason;
import com.peropixel.sbsentinel.player.PlayerState;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerFishEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.player.PlayerVelocityEvent;

public final class SentinelListener implements Listener {
    private final SBSentinel plugin;

    public SentinelListener(SBSentinel plugin) { this.plugin = plugin; }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        PlayerState state = plugin.players().of(player);
        state.setName(player.getName());
        state.setSafeLoc(player.getLocation().clone());
        state.setLastLoc(player.getLocation().clone());
        plugin.exemptions().add(player.getUniqueId(), ExemptionReason.JOIN_GRACE,
            plugin.getConfig().getLong("analysis.join-grace-ticks", 60) * 50L, "join");
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        plugin.players().remove(event.getPlayer().getUniqueId());
        plugin.exemptions().clear(event.getPlayer().getUniqueId());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onMove(PlayerMoveEvent event) {
        if (event.getTo() == null) return;
        if (event.getFrom().getX() == event.getTo().getX()
            && event.getFrom().getY() == event.getTo().getY()
            && event.getFrom().getZ() == event.getTo().getZ()) return;
        Player player = event.getPlayer();
        PlayerState state = plugin.players().of(player);
        refreshContext(player, state);
        plugin.engine().run(player, "MOVEMENT_GENERAL", event.getTo());
        if (player.isOnGround()) state.setSafeLoc(event.getTo().clone());
        state.setLastLoc(event.getTo().clone());
        state.setLastMoveMs(System.currentTimeMillis());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onTeleport(PlayerTeleportEvent event) {
        Player player = event.getPlayer();
        PlayerState state = plugin.players().of(player);
        state.setLastTeleportMs(System.currentTimeMillis());
        state.setSafeLoc(event.getTo() == null ? player.getLocation() : event.getTo().clone());
        state.setLastLoc(state.safeLoc());
        plugin.exemptions().add(player.getUniqueId(), ExemptionReason.SERVER_TELEPORT, 1500, "teleport");
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onVelocity(PlayerVelocityEvent event) {
        plugin.exemptions().add(event.getPlayer().getUniqueId(), ExemptionReason.KNOCKBACK, 800, "velocity");
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDamage(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Player player)) return;
        PlayerState state = plugin.players().of(player);
        refreshContext(player, state);
        plugin.engine().run(player, "COMBAT_TIMING", event.getEntity());
        plugin.engine().run(player, "COMBAT_TARGETING", event.getEntity());
        state.setLastAttackMs(System.currentTimeMillis());
        state.addAction("attack");
        plugin.engine().run(player, "AUTOMATION_PATTERN", "attack");
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent event) {
        if (event.getClickedBlock() == null) return;
        Player player = event.getPlayer();
        PlayerState state = plugin.players().of(player);
        plugin.engine().run(player, "INTERACTION_GENERAL", event.getClickedBlock().getLocation().add(0.5, 0.5, 0.5));
        state.addAction("interact:" + event.getClickedBlock().getType());
        plugin.engine().run(player, "AUTOMATION_PATTERN", "interact");
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        Player player = event.getPlayer();
        PlayerState state = plugin.players().of(player);
        plugin.engine().run(player, "MINING_GENERAL", event.getBlock());
        plugin.engine().run(player, "FARMING_GENERAL", event.getBlock());
        plugin.engine().run(player, "INTERACTION_GENERAL", event.getBlock().getLocation().add(0.5, 0.5, 0.5));
        state.addAction("break:" + event.getBlock().getType());
        plugin.engine().run(player, "AUTOMATION_PATTERN", "break");
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (event.getClickedInventory() == null) return;
        plugin.engine().run(player, "INVENTORY_TRANSACTION", event);
        plugin.players().of(player).addAction("invclick");
        plugin.engine().run(player, "AUTOMATION_PATTERN", "inv");
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onFish(PlayerFishEvent event) {
        if (event.getState() != PlayerFishEvent.State.CAUGHT_FISH) return;
        Player player = event.getPlayer();
        plugin.engine().run(player, "FISHING_GENERAL", event);
        plugin.players().of(player).setLastFishMs(System.currentTimeMillis());
    }

    private void refreshContext(Player player, PlayerState state) {
        state.setGameMode(player.getGameMode());
        state.setPing(player.getPing());
        try {
            double tps = Bukkit.getTPS()[0];
            state.setTps(tps);
            if (tps < 16) plugin.exemptions().add(player.getUniqueId(), ExemptionReason.SERVER_LAG, 1000, "tps");
        } catch (Exception ignored) {}
        String zone = plugin.integrations().zoneOf(player);
        if (!zone.isBlank()) state.setZone(zone);
    }
}
