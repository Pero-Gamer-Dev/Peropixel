package com.peropixel.sbvips.listeners;

import com.peropixel.sbvips.SBVIPs;
import com.peropixel.sbvips.menus.BoostMenu;
import com.peropixel.sbvips.menus.FireSaleMenu;
import com.peropixel.sbvips.menus.MenuHolder;
import com.peropixel.sbvips.menus.PaidShopMenu;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;

public final class VipListener implements Listener {
    private final SBVIPs plugin;
    public VipListener(SBVIPs plugin) { this.plugin = plugin; }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (!(event.getView().getTopInventory().getHolder() instanceof MenuHolder holder)) return;
        event.setCancelled(true);
        if (event.getClickedInventory() != event.getView().getTopInventory()) return;
        switch (holder.id) {
            case PaidShopMenu.ID, PaidShopMenu.CONFIRM -> PaidShopMenu.click(plugin, player, holder, event.getRawSlot());
            case FireSaleMenu.ID -> FireSaleMenu.click(plugin, player, event.getRawSlot());
            case BoostMenu.ID -> BoostMenu.click(plugin, player, event.getRawSlot());
            default -> {}
        }
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        if (event.getInventory().getHolder() instanceof MenuHolder) event.setCancelled(true);
    }
}
