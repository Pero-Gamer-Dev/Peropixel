package com.peropixel.sbmenus.menu;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

import java.util.HashMap;
import java.util.Map;

public final class MenuHolder implements InventoryHolder {
    private final String menuId;
    private Inventory inventory;
    private final Map<Integer, MenuButton> buttons = new HashMap<>();

    public MenuHolder(String menuId) { this.menuId = menuId; }

    public String getMenuId() { return menuId; }

    public void setInventory(Inventory inventory) { this.inventory = inventory; }

    public void putButton(MenuButton button) { buttons.put(button.getSlot(), button); }

    public MenuButton button(int slot) { return buttons.get(slot); }

    @Override
    public Inventory getInventory() { return inventory; }
}
