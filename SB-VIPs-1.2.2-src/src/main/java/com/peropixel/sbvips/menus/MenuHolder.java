package com.peropixel.sbvips.menus;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

public final class MenuHolder implements InventoryHolder {
    public final String id;
    public String extra;
    private Inventory inventory;
    public MenuHolder(String id) { this.id = id; }
    public void setInventory(Inventory inventory) { this.inventory = inventory; }
    @Override public Inventory getInventory() { return inventory; }
}
