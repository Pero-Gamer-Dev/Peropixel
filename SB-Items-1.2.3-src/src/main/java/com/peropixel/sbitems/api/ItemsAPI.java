package com.peropixel.sbitems.api;

import com.peropixel.sbitems.model.*;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import java.util.Optional;

/** Public API surface registered in Bukkit ServicesManager. */
public interface ItemsAPI {
    ItemStack createItem(String itemId);
    ItemStack createItem(String itemId, int upgradeLevel);
    void giveItem(Player player, String itemId);
    Optional<SBItem> getItem(ItemStack stack);
    ItemStats getPlayerStats(Player player);
    boolean upgradeItem(Player player, ItemStack stack);
    void addItemXp(Player player, ItemStack stack, int xp);
    void rollRng(Player player, ItemStack stack);
}
