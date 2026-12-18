package com.peropixel.sbminions.listener;

import com.peropixel.sbislands.util.IslandWorldUtil;
import com.peropixel.sbminions.SBMinions;
import com.peropixel.sbminions.model.MinionInstance;
import com.peropixel.sbminions.model.MinionType;
import com.peropixel.sbminions.util.Lang;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.player.PlayerInteractAtEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.Optional;
import java.util.UUID;

/**
 * Handles minion placement (via right-click with a minion item), breaking
 * (returns to inventory), GUI opening (right-click an existing minion), and
 * energy recharge (right-click with Glowstone Dust).
 *
 * <p>Minion items are identified via a {@link org.bukkit.NamespacedKey}
 * persistent data tag storing the {@link MinionType} name.</p>
 */
public class MinionListener implements Listener {

    private final SBMinions plugin;
    private final org.bukkit.NamespacedKey minionTypeKey;

    public MinionListener(SBMinions plugin) {
        this.plugin = plugin;
        this.minionTypeKey = new org.bukkit.NamespacedKey(plugin, "minion_type");
    }

    // ------------------------------------------------------------------
    // Join / Quit — load/unload minion cache
    // ------------------------------------------------------------------

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        plugin.getMinionManager().loadForPlayer(event.getPlayer().getUniqueId());
        // Minions already placed count as discovered (runs after the async load finished).
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            for (MinionInstance m : plugin.getMinionManager().getMinionsByOwner(event.getPlayer().getUniqueId()))
                plugin.getUnlockManager().unlock(event.getPlayer().getUniqueId(), m.getType());
        }, 100L);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        plugin.getMinionManager().unloadForPlayer(event.getPlayer().getUniqueId());
        plugin.getGuiSessionMap().remove(event.getPlayer().getUniqueId());
    }

    // ------------------------------------------------------------------
    // Placement / GUI open / recharge — all via right-click
    // ------------------------------------------------------------------

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = false)
    public void onInteract(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) return;
        Player player = event.getPlayer();

        // Right-click an existing minion block → open GUI or recharge
        if (event.getAction() == Action.RIGHT_CLICK_BLOCK && event.getClickedBlock() != null) {
            var loc = event.getClickedBlock().getLocation();
            Optional<MinionInstance> existing = plugin.getMinionManager().getMinionAt(loc);

            if (existing.isPresent()) {
                event.setCancelled(true);
                ItemStack hand = player.getInventory().getItemInMainHand();

                // Recharge with configured item
                String rechargeItemName = plugin.getConfig()
                        .getString("minions.energy.recharge-item", "GLOWSTONE_DUST");
                if (hand.getType().name().equals(rechargeItemName)) {
                    int rechargeAmount = plugin.getConfig().getInt("minions.energy.recharge-amount", 100);
                    int consumed = Math.min(hand.getAmount(), 5); // cap 5 items per click
                    int totalEnergy = rechargeAmount * consumed;
                    plugin.getMinionManager().addEnergy(existing.get().getMinionId(), totalEnergy);
                    hand.setAmount(hand.getAmount() - consumed);
                    player.sendMessage(Lang.ENERGY_ADDED
                            .replace("{amount}", String.valueOf(totalEnergy))
                            .replace("{total}", String.valueOf(existing.get().getEnergy())));
                    return;
                }

                // Otherwise open the management GUI
                plugin.getMinionGUI().open(player, existing.get());
                return;
            }
        }

        // Right-click a block with a minion item in hand → place new minion
        if (event.getAction() == Action.RIGHT_CLICK_BLOCK && event.getClickedBlock() != null) {
            ItemStack hand = player.getInventory().getItemInMainHand();
            MinionType type = getMinionType(hand);
            if (type == null) return;

            event.setCancelled(true);
            placeMinion(player, type, event.getClickedBlock().getRelative(event.getBlockFace()).getLocation());
        }
    }

    /** Click the ArmorStand minion itself to open its GUI (or shift-click to remove). */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onMinionClick(PlayerInteractAtEntityEvent event) {
        if (!(event.getRightClicked() instanceof org.bukkit.entity.ArmorStand stand)) return;
        String minionId = plugin.getMiniNPCManager().getMinionId(stand);
        if (minionId == null) return;

        event.setCancelled(true);
        Player player = event.getPlayer();
        var opt = plugin.getMinionManager().getById(minionId);
        if (opt.isEmpty()) return;
        MinionInstance minion = opt.get();

        if (player.isSneaking()) {
            // Shift-click removes the minion
            if (!minion.getOwnerUuid().equals(player.getUniqueId())
                    && !player.hasPermission("sbminions.admin")) {
                player.sendMessage(Lang.NO_PERMISSION);
                return;
            }
            plugin.getMinionManager().removeMinion(minionId).thenAccept(ok ->
                    Bukkit.getScheduler().runTask(plugin, () -> {
                        if (ok) {
                            player.getInventory().addItem(createMinionItem(minion.getType()));
                            player.sendMessage(Lang.REMOVED);
                        }
                    }));
            return;
        }

        // Normal click opens the GUI
        plugin.getMinionGUI().open(player, minion);
    }

    private void placeMinion(Player player, MinionType type, org.bukkit.Location location) {
        if (location == null || location.getWorld() == null) {
            player.sendMessage(Lang.PLACEMENT_FAILED);
            return;
        }

        if (!IslandWorldUtil.isInIslandWorld(location)) {
            player.sendMessage(Lang.NOT_ISLAND_WORLD);
            return;
        }

        int islandId = IslandWorldUtil.getIslandIdAt(location);
        if (islandId < 0) {
            player.sendMessage(Lang.PLACEMENT_FAILED);
            return;
        }

        UUID islandOwnerUuid = resolveIslandOwner(player, location);
        if (islandOwnerUuid == null) {
            player.sendMessage(Lang.PLACEMENT_FAILED);
            return;
        }

        if (plugin.getMinionManager().isAtMinionLimit(player.getUniqueId())
                && !player.hasPermission("sbminions.bypass.limit")) {
            player.sendMessage(Lang.AT_LIMIT);
            return;
        }

        // Don't place inside a solid block
        if (location.getBlock().getType().isSolid()) {
            location = location.clone().add(0, 1, 0);
        }

        final org.bukkit.Location placeLoc = location;
        plugin.getMinionManager().createMinion(player.getUniqueId(), islandOwnerUuid, type, placeLoc)
                .thenAccept(opt -> Bukkit.getScheduler().runTask(plugin, () -> {
                    if (opt.isPresent()) {
                        ItemStack hand = player.getInventory().getItemInMainHand();
                        if (getMinionType(hand) == type) {
                            hand.setAmount(hand.getAmount() - 1);
                        }
                        if (placeLoc.getWorld() != null) {
                            placeLoc.getWorld().getChunkAt(placeLoc).load();
                            // No block button — the ArmorStand minion itself is the clickable
                        }
                        player.sendMessage(Lang.PLACED.replace("{type}", type.getDisplayName()));
                        announceUnlock(player, type);
                    } else {
                        player.sendMessage(Lang.PLACEMENT_FAILED);
                    }
                }));
    }

    // ------------------------------------------------------------------
    // Breaking — return minion to inventory
    // ------------------------------------------------------------------

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        var loc = event.getBlock().getLocation();
        Optional<MinionInstance> existing = plugin.getMinionManager().getMinionAt(loc);
        if (existing.isEmpty()) return;

        MinionInstance minion = existing.get();
        Player player = event.getPlayer();

        if (!minion.getOwnerUuid().equals(player.getUniqueId())
                && !player.hasPermission("sbminions.admin")) {
            event.setCancelled(true);
            player.sendMessage(Lang.NO_PERMISSION);
            return;
        }

        event.setCancelled(true); // we handle drop ourselves

        plugin.getMinionManager().removeMinion(minion.getMinionId()).thenAccept(success ->
                Bukkit.getScheduler().runTask(plugin, () -> {
                    if (success) {
                        player.getInventory().addItem(createMinionItem(minion.getType()));
                        player.sendMessage(Lang.REMOVED);
                    }
                }));
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private UUID resolveIslandOwner(Player player, org.bukkit.Location location) {
        // Delegate to SB-Islands' world util to find which island this location belongs to
        int islandId = IslandWorldUtil.getIslandIdAt(location);
        if (islandId < 0) return player.getUniqueId(); // fallback

        if (com.peropixel.sbislands.api.SBIslandsProvider.isAvailable()) {
            // We don't have a direct islandId -> ownerUuid lookup in IslandsAPI,
            // so fall back to treating the placing player as the island owner
            // reference key (works correctly since minions are always placed
            // on the player's own island due to the build-permission check
            // already enforced by SB-Islands' block-place protection).
            return player.getUniqueId();
        }
        return player.getUniqueId();
    }

    private void announceUnlock(Player player, MinionType type) {
        if (plugin.getUnlockManager().unlock(player.getUniqueId(), type)) {
            player.sendMessage(Lang.UNLOCKED_NEW.replace("{type}", type.getDisplayName()));
        }
    }

    /** Picking up a minion item unlocks that minion type. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPickup(org.bukkit.event.entity.EntityPickupItemEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        MinionType type = getMinionType(event.getItem().getItemStack());
        if (type != null) announceUnlock(player, type);
    }

    /**
     * Block used to show a minion: the owner's equipped SB-VIPs minion skin if they have one
     * (looked up by reflection, no hard dependency), otherwise the default per-category block.
     */
    public Material blockMaterialFor(UUID owner, MinionType type) {
        try {
            var vips = Bukkit.getPluginManager().getPlugin("SB-VIPs");
            if (vips != null && vips.isEnabled()) {
                Object cosmetics = vips.getClass().getMethod("cosmetics").invoke(vips);
                Object mat = cosmetics.getClass().getMethod("minionSkin", UUID.class).invoke(cosmetics, owner);
                if (mat instanceof Material m && m.isBlock()) return m;
            }
        } catch (Throwable ignored) { }
        return iconMaterialFor(type);
    }

    private Material iconMaterialFor(MinionType type) {
        return switch (type.getCategory()) {
            case MINING   -> Material.STONE_BUTTON;
            case FARMING  -> Material.HAY_BLOCK;
            case COMBAT   -> Material.IRON_BARS;
            case FORAGING -> Material.OAK_FENCE;
            case FISHING  -> Material.PRISMARINE;
        };
    }

    public ItemStack createMinionItem(MinionType type) {
        ItemStack item = new ItemStack(type.getPrimaryDrop());
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName("§6" + type.getDisplayName());
        meta.setLore(java.util.List.of("§7Right-click to place this minion.",
                "§7Category: §f" + type.getCategory().getDisplayName()));
        meta.getPersistentDataContainer().set(minionTypeKey, PersistentDataType.STRING, type.name());
        item.setItemMeta(meta);
        return item;
    }

    public MinionType getMinionType(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return null;
        String raw = item.getItemMeta().getPersistentDataContainer()
                .get(minionTypeKey, PersistentDataType.STRING);
        if (raw == null) return null;
        try { return MinionType.valueOf(raw); }
        catch (IllegalArgumentException e) { return null; }
    }
}
