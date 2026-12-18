package com.peropixel.sbzones.listener;

import com.peropixel.sbzones.SBZones;
import com.peropixel.sbzones.model.flag.ZoneFlag;
import com.peropixel.sbzones.model.zone.*;
import net.md_5.bungee.api.ChatColor;
import net.md_5.bungee.api.ChatMessageType;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.block.*;
import org.bukkit.event.entity.*;
import org.bukkit.event.player.*;
import org.bukkit.event.world.*;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Routes all Bukkit events through ProtectionEngine and RegenEngine.
 *
 * Also tracks player zone entry/exit for:
 *   - Entry / exit messages
 *   - Title display on zone entry
 *   - Action-bar zone name while inside
 *   - Quest objective tracking (OPEN_GUI / discover node hooks)
 */
public class ZoneListener implements Listener {

    private final SBZones plugin;
    // playerUUID → last known primary zone ID (for entry/exit detection)
    private final Map<UUID, String> playerZone = new ConcurrentHashMap<>();

    public ZoneListener(SBZones plugin) { this.plugin = plugin; }

    // ------------------------------------------------------------------
    // Block break
    // ------------------------------------------------------------------

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        Block block = event.getBlock();
        Player player = event.getPlayer();
        Location loc = block.getLocation();

        Optional<Zone> opt = plugin.getZoneRegistry().getPrimaryZone(loc);
        if (opt.isEmpty()) return;
        Zone zone = opt.get();

        if (!plugin.getProtectionEngine().canBreak(player, loc, block.getType(), block.getBlockData())) {
            event.setCancelled(true); return;
        }

        // Tree regen (foraging) — snapshot before breaking
        if (zone.isRegenEnabled() && zone.isTreeRegen()
                && (block.getType().name().endsWith("_LOG") || block.getType().name().endsWith("_WOOD"))) {
            plugin.getRegenEngine().queueTree(zone, block);
        } else if (zone.isRegenEnabled()) {
            plugin.getRegenEngine().queueBlock(zone, block);
        }

        // Track collection XP for quest/collection systems
        trackCollectionActivity(player, zone, block.getType());
    }

    // ------------------------------------------------------------------
    // Block place
    // ------------------------------------------------------------------

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        if (!plugin.getProtectionEngine().canPlace(event.getPlayer(), event.getBlock().getLocation(), event.getBlock().getType()))
            event.setCancelled(true);
    }

    // ------------------------------------------------------------------
    // PvP / Entity damage
    // ------------------------------------------------------------------

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDamage(EntityDamageByEntityEvent event) {
        Entity damager = event.getDamager();
        Entity target  = event.getEntity();

        Player attackerPlayer = damager instanceof Player p ? p
            : damager instanceof Projectile proj && proj.getShooter() instanceof Player sp ? sp : null;

        // PvP
        if (attackerPlayer != null && target instanceof Player victim) {
            if (!plugin.getProtectionEngine().canPvP(attackerPlayer, victim))
                event.setCancelled(true);
            return;
        }

        // Player attacking mob (PvE)
        if (attackerPlayer != null && target instanceof LivingEntity && !(target instanceof Player)) {
            if (!plugin.getProtectionEngine().canPvE(attackerPlayer, target.getLocation()))
                event.setCancelled(true);
            return;
        }

        // Mob attacking player
        if (target instanceof Player victim && !(damager instanceof Player)) {
            if (!plugin.getProtectionEngine().canMobDamage(victim, damager.getLocation()))
                event.setCancelled(true);
        }
    }

    // ------------------------------------------------------------------
    // Mob spawn
    // ------------------------------------------------------------------

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onMobSpawn(CreatureSpawnEvent event) {
        // The mob-spawn flag only stops natural/ambient spawning. Anything placed on purpose
        // (SB-Combat auto-spawn and /combat spawn use CUSTOM, staff use eggs/commands) must pass,
        // otherwise zones with mob-spawn=false silently kill every custom mob spawn.
        switch (event.getSpawnReason()) {
            case CUSTOM, COMMAND, SPAWNER_EGG, SPELL, SHOULDER_ENTITY,
                 BUILD_SNOWMAN, BUILD_IRONGOLEM, BUILD_WITHER, CURED, DROWNED, EXPLOSION,
                 SLIME_SPLIT, METAMORPHOSIS, MOUNT, JOCKEY, TRAP, SILVERFISH_BLOCK -> { return; }
            default -> { }
        }
        if (!plugin.getProtectionEngine().canMobSpawn(event.getLocation()))
            event.setCancelled(true);
    }

    // ------------------------------------------------------------------
    // Explosion
    // ------------------------------------------------------------------

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onExplode(EntityExplodeEvent event) {
        if (!plugin.getProtectionEngine().canExplode(event.getLocation())) {
            event.blockList().clear(); event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBlockExplode(BlockExplodeEvent event) {
        if (!plugin.getProtectionEngine().canExplode(event.getBlock().getLocation()))
            event.blockList().clear();
    }

    // ------------------------------------------------------------------
    // Fire spread
    // ------------------------------------------------------------------

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onFireSpread(BlockSpreadEvent event) {
        if (event.getSource().getType() == Material.FIRE || event.getNewState().getType() == Material.FIRE)
            if (!plugin.getProtectionEngine().canFireSpread(event.getBlock().getLocation()))
                event.setCancelled(true);
    }

    // ------------------------------------------------------------------
    // Fluid flow
    // ------------------------------------------------------------------

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onFluidFlow(BlockFromToEvent event) {
        if (!plugin.getProtectionEngine().canFluidFlow(event.getToBlock().getLocation()))
            event.setCancelled(true);
    }

    // ------------------------------------------------------------------
    // Piston
    // ------------------------------------------------------------------

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPiston(BlockPistonExtendEvent event) {
        if (!plugin.getProtectionEngine().canPiston(event.getBlock().getLocation()))
            event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPistonRetract(BlockPistonRetractEvent event) {
        if (!plugin.getProtectionEngine().canPiston(event.getBlock().getLocation()))
            event.setCancelled(true);
    }

    // ------------------------------------------------------------------
    // Container / Interact
    // ------------------------------------------------------------------

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent event) {
        if (event.getClickedBlock() == null) return;
        Block b = event.getClickedBlock();
        if (isContainer(b.getType())) {
            if (!plugin.getProtectionEngine().canInteractContainer(event.getPlayer(), b.getLocation()))
                event.setCancelled(true);
        }
    }

    // ------------------------------------------------------------------
    // Fishing
    // ------------------------------------------------------------------

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onFish(PlayerFishEvent event) {
        if (!plugin.getProtectionEngine().canFish(event.getPlayer(), event.getHook().getLocation()))
            event.setCancelled(true);
    }

    // ------------------------------------------------------------------
    // Item drop
    // ------------------------------------------------------------------

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDrop(PlayerDropItemEvent event) {
        if (!plugin.getProtectionEngine().canDropItem(event.getPlayer(), event.getPlayer().getLocation()))
            event.setCancelled(true);
    }

    // ------------------------------------------------------------------
    // Player move — zone entry/exit detection
    // ------------------------------------------------------------------

    @EventHandler(priority = EventPriority.MONITOR)
    public void onMove(PlayerMoveEvent event) {
        if (event.getFrom().getBlockX() == event.getTo().getBlockX()
            && event.getFrom().getBlockY() == event.getTo().getBlockY()
            && event.getFrom().getBlockZ() == event.getTo().getBlockZ()) return;

        Player player = event.getPlayer();
        UUID uid = player.getUniqueId();
        String prevZoneId = playerZone.get(uid);

        Optional<Zone> currentOpt = plugin.getZoneRegistry().getPrimaryZone(event.getTo());
        String currentZoneId = currentOpt.map(Zone::getZoneId).orElse(null);

        if (Objects.equals(prevZoneId, currentZoneId)) return; // same zone, no change

        // Exit previous zone
        if (prevZoneId != null) {
            plugin.getZoneRegistry().get(prevZoneId).ifPresent(oldZone -> {
                String exitMsg = oldZone.getExitMessage();
                if (!exitMsg.isBlank())
                    player.sendMessage(translate(exitMsg.replace("{zone}", oldZone.getDisplayName())));
            });
        }

        // Enter new zone
        if (currentOpt.isPresent()) {
            Zone zone = currentOpt.get();
            playerZone.put(uid, zone.getZoneId());
            sendZoneEntry(player, zone);
        } else {
            playerZone.remove(uid);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) { playerZone.remove(event.getPlayer().getUniqueId()); }
    @EventHandler
    public void onJoin(PlayerJoinEvent event)  { playerZone.remove(event.getPlayer().getUniqueId()); }

    // ------------------------------------------------------------------
    // Entry messages / titles
    // ------------------------------------------------------------------

    private void sendZoneEntry(Player player, Zone zone) {
        // Entry message
        String msg = zone.getEntryMessage();
        if (!msg.isBlank())
            player.sendMessage(translate(msg.replace("{zone}", zone.getDisplayName())
                .replace("{type}", zone.getType().getDisplayName())));

        // Entry title
        if (zone.showEntryTitle()) {
            String title    = translate(zone.getType().getColor() + zone.getType().getIcon() + " " + zone.getDisplayName());
            String subtitle = translate("&7" + zone.getType().getDescription().substring(0, Math.min(40, zone.getType().getDescription().length())));
            player.sendTitle(title, subtitle, 10, 40, 20);
        }

        // Action bar zone name (brief)
        player.spigot().sendMessage(ChatMessageType.ACTION_BAR,
            TextComponent.fromLegacyText(translate(zone.getType().getColor() + zone.getType().getIcon()
                + " Entered: &f" + zone.getDisplayName()))[0]);

        // Track quest objective: DISCOVER_NODE
        try {
            var api = Bukkit.getServicesManager().load(com.peropixel.sbquests.api.QuestsAPI.class);
            if (api != null)
                api.trackProgress(player, com.peropixel.sbquests.model.ObjectiveType.DISCOVER_NODE, zone.getZoneId(), 1);
        } catch (Exception ignored) {}
    }

    // ------------------------------------------------------------------
    // Collection XP tracking
    // ------------------------------------------------------------------

    private void trackCollectionActivity(Player player, Zone zone, Material mat) {
        try {
            var api = Bukkit.getServicesManager().load(com.peropixel.sbcollections.api.CollectionsAPI.class);
            if (api == null) return;
            switch (zone.getType()) {
                case MINING   -> api.grantXp(player, com.peropixel.sbcollections.model.CollectionCategory.MINING, 2);
                case FARMING  -> api.grantXp(player, com.peropixel.sbcollections.model.CollectionCategory.FARMING, 3);
                case FORAGING -> api.grantXp(player, com.peropixel.sbcollections.model.CollectionCategory.FORAGING, 2);
                default -> {}
            }
        } catch (Exception ignored) {}
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private boolean isContainer(Material mat) {
        if (mat == null) return false;
        String n = mat.name();
        return n.contains("CHEST") || n.contains("BARREL") || n.contains("HOPPER")
            || n.contains("FURNACE") || n.contains("DISPENSER") || n.contains("DROPPER")
            || n.contains("SHULKER") || mat == Material.ENDER_CHEST
            || mat == Material.BREWING_STAND || mat == Material.BEACON;
    }

    private String translate(String s) {
        return ChatColor.translateAlternateColorCodes('&', s);
    }

    public Optional<Zone> getCurrentZone(Player player) {
        String id = playerZone.get(player.getUniqueId());
        return id == null ? Optional.empty() : plugin.getZoneRegistry().get(id);
    }
}
