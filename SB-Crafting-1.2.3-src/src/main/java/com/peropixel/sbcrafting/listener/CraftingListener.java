package com.peropixel.sbcrafting.listener;

import com.peropixel.sbcrafting.SBCrafting;
import com.peropixel.sbcrafting.model.CraftingStation;
import com.peropixel.sbcrafting.model.StationType;
import com.peropixel.sbcrafting.util.Lang;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.List;
import java.util.Optional;

public class CraftingListener implements Listener {

    private final SBCrafting plugin;
    private final NamespacedKey stationKey;

    public CraftingListener(SBCrafting plugin) {
        this.plugin     = plugin;
        this.stationKey = new NamespacedKey(plugin, "station_type");
    }

    // ------------------------------------------------------------------
    // Join / Quit
    // ------------------------------------------------------------------

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        plugin.getPlayerCraftingManager().onPlayerJoin(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        plugin.getPlayerCraftingManager().onPlayerQuit(event.getPlayer());
    }

    // ------------------------------------------------------------------
    // Station placement
    // ------------------------------------------------------------------

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        ItemStack hand = event.getItemInHand();
        if (!hand.hasItemMeta()) return;
        String raw = hand.getItemMeta().getPersistentDataContainer().get(stationKey, PersistentDataType.STRING);
        if (raw == null) return;
        StationType type;
        try { type = StationType.valueOf(raw); } catch (IllegalArgumentException e) { return; }
        plugin.getCraftingManager().placeStation(event.getPlayer().getUniqueId(), type, event.getBlockPlaced().getLocation());
        event.getPlayer().sendMessage(Lang.STATION_PLACED.replace("{station}", type.getIcon() + " " + type.getDisplayName()));
    }

    // ------------------------------------------------------------------
    // Station breaking
    // ------------------------------------------------------------------

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        Optional<CraftingStation> opt = plugin.getCraftingManager().getStationAt(event.getBlock().getLocation());
        if (opt.isEmpty()) return;
        CraftingStation station = opt.get();
        Player player = event.getPlayer();
        if (!station.getOwnerUuid().equals(player.getUniqueId()) && !player.hasPermission("sbcrafting.admin")) {
            event.setCancelled(true); player.sendMessage(Lang.NO_PERMISSION); return;
        }
        event.setCancelled(true);
        plugin.getCraftingManager().removeStation(station.locationKey());
        event.getBlock().setType(Material.AIR);
        event.getBlock().getWorld().dropItemNaturally(event.getBlock().getLocation(), createStationItem(station.getType()));
        player.sendMessage(Lang.PREFIX + "§7" + station.getType().getDisplayName() + " removed.");
    }

    // ------------------------------------------------------------------
    // Right-click: vanilla crafting table → open GUI; station → open GUI
    // ------------------------------------------------------------------

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = false)
    public void onInteract(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        if (event.getHand() != EquipmentSlot.HAND) return;
        if (event.getClickedBlock() == null) return;
        Player player = event.getPlayer();
        Block block   = event.getClickedBlock();

        // Custom station first (the Tech Assembler is a crafting-table block too)
        Optional<CraftingStation> opt = plugin.getCraftingManager().getStationAt(block.getLocation());
        if (opt.isPresent()) {
            event.setCancelled(true);
            plugin.getCraftingGUI().open(player, opt.get().getType().getCategory());
            return;
        }

        // Vanilla crafting table → intercept and open our GUI
        if (block.getType() == Material.CRAFTING_TABLE) {
            event.setCancelled(true);
            plugin.getCraftingGUI().open(player);
        }
    }

    // ------------------------------------------------------------------
    // Helper: create a placeable station item
    // ------------------------------------------------------------------

    public ItemStack createStationItem(StationType type) {
        ItemStack item = new ItemStack(type.getBlockMaterial());
        ItemMeta meta  = item.getItemMeta();
        meta.setDisplayName("§6" + type.getIcon() + " " + type.getDisplayName());
        meta.setLore(List.of(
                "§7" + type.getDescription(),
                "§7Crafts: §e" + type.getCompatibleType().getDisplayName() + " recipes",
                "",
                "§eRight-click to place as station"
        ));
        meta.getPersistentDataContainer().set(stationKey, PersistentDataType.STRING, type.name());
        item.setItemMeta(meta);
        return item;
    }
}
