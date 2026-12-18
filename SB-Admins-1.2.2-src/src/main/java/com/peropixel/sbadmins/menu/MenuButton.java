package com.peropixel.sbadmins.menu;

import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.function.Consumer;

public final class MenuButton {
    private final int slot;
    private final ItemStack icon;
    private final Consumer<Player> action;

    public MenuButton(int slot, ItemStack icon, Consumer<Player> action) {
        this.slot = slot;
        this.icon = icon;
        this.action = action;
    }

    public int getSlot() { return slot; }
    public ItemStack getIcon() { return icon; }
    public void click(Player player) { if (action != null) action.accept(player); }
}
