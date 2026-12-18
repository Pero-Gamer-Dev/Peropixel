package com.peropixel.sbmenus.listeners;

import com.peropixel.sbmenus.SBMenus;
import com.peropixel.sbmenus.menu.MenuButton;
import com.peropixel.sbmenus.menu.MenuHolder;
import com.peropixel.sbmenus.menus.*;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

public final class MenuListener implements Listener {

    private final SBMenus plugin;

    public MenuListener(SBMenus plugin) { this.plugin = plugin; }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        plugin.getServer().getScheduler().runTaskLater(plugin, () ->
            plugin.getStarManager().restoreIfMissing(player), 20L);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        plugin.getVaultManager().evict(event.getPlayer().getUniqueId());
        plugin.getMenuManager().clear(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onInteract(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) return;
        Action a = event.getAction();
        if (a != Action.RIGHT_CLICK_AIR && a != Action.RIGHT_CLICK_BLOCK) return;
        ItemStack item = event.getItem();
        if (!plugin.getStarManager().isMenuItem(item)) return;
        event.setCancelled(true);
        if (!event.getPlayer().hasPermission("sbmenus.use")) {
            event.getPlayer().sendMessage("§cNo permission.");
            return;
        }
        plugin.getMenuManager().open(event.getPlayer(), "main");
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDrop(PlayerDropItemEvent event) {
        if (!plugin.getConfig().getBoolean("menu-item.prevent-drop", true)) return;
        if (plugin.getStarManager().isMenuItem(event.getItemDrop().getItemStack())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onSwap(PlayerSwapHandItemsEvent event) {
        if (!plugin.getConfig().getBoolean("menu-item.prevent-move", false)) return;
        if (plugin.getStarManager().isMenuItem(event.getMainHandItem())
            || plugin.getStarManager().isMenuItem(event.getOffHandItem())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        event.getDrops().removeIf(s -> plugin.getStarManager().isMenuItem(s));
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent event) {
        plugin.getServer().getScheduler().runTaskLater(plugin, () ->
            plugin.getStarManager().restoreIfMissing(event.getPlayer()), 5L);
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        ItemStack current = event.getCurrentItem();
        ItemStack cursor = event.getCursor();

        if (plugin.getConfig().getBoolean("menu-item.prevent-store", true)
            && event.getView().getTopInventory().getHolder() != null
            && !(event.getView().getTopInventory().getHolder() instanceof MenuHolder)
            && event.getView().getTopInventory().getHolder() != player) {
            if (plugin.getStarManager().isMenuItem(current) || plugin.getStarManager().isMenuItem(cursor)) {
                event.setCancelled(true);
                return;
            }
        }

        if (plugin.getConfig().getBoolean("menu-item.prevent-move", false)
            && plugin.getStarManager().isMenuItem(current)) {
            event.setCancelled(true);
            return;
        }

        Inventory top = event.getView().getTopInventory();
        if (!(top.getHolder() instanceof MenuHolder holder)) return;

        event.setCancelled(true);
        if (event.getClickedInventory() != top) return;
        int slot = event.getRawSlot();
        String id = holder.getMenuId();

        MenuButton bound = holder.button(slot);
        if (bound != null) {
            bound.click(player);
            return;
        }
        switch (id) {
            case TimeMenu.ID -> new TimeMenu(plugin).click(player, slot);
            case HelpMenu.ID -> new HelpMenu(plugin).click(player, slot);
            case SettingsMenu.ID -> new SettingsMenu(plugin).click(player, slot);
            case ProfileMenu.ID -> new ProfileMenu(plugin).click(player, slot);
            case ArmorVaultMenu.ID -> new ArmorVaultMenu(plugin).click(player, slot, event.getClick(), cursor);
            default -> {}
        }
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        if (event.getInventory().getHolder() instanceof MenuHolder) {
            event.setCancelled(true);
        }
        if (plugin.getConfig().getBoolean("menu-item.prevent-store", true)
            && plugin.getStarManager().isMenuItem(event.getOldCursor())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        if (!(event.getPlayer() instanceof Player player)) return;
        if (event.getInventory().getHolder() instanceof MenuHolder) {
            plugin.getVaultManager().save(player);
        }
    }
}
