package com.peropixel.sbmenus.api;

import com.peropixel.sbmenus.armorvault.ArmorVault;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.Optional;

public interface MenuAPI {
    void openMainMenu(Player player);
    void openMenu(Player player, String menuId);
    void openArmorVault(Player player);
    void openTime(Player player);
    void closeMenu(Player player);
    boolean isMenuItem(ItemStack item);
    void giveMenuItem(Player player);
    void removeMenuItem(Player player);
    boolean hasMenuItem(Player player);
    Optional<String> getCurrentMenu(Player player);
    ArmorVault getArmorVault(Player player);
    int getUnlockedArmorSlots(Player player);
}
