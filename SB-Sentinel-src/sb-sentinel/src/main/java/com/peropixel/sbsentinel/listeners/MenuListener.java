package com.peropixel.sbsentinel.listeners;

import com.peropixel.sbsentinel.gui.SentinelMenu;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;

public final class MenuListener implements Listener {
    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (event.getInventory().getHolder() instanceof SentinelMenu) {
            event.setCancelled(true);
        }
    }
}
