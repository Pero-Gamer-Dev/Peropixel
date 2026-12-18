package com.peropixel.sbislands.gui;

import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.Arrays;
import java.util.List;

/**
 * Shared helper methods used by all island GUIs.
 */
public final class GUIUtil {

    private GUIUtil() {}

    // ------------------------------------------------------------------
    // Border fill
    // ------------------------------------------------------------------

    /** Fills every slot that is currently null with a gray glass pane. */
    public static void fillBorder(Inventory inv) {
        ItemStack pane = pane(Material.GRAY_STAINED_GLASS_PANE, " ");
        for (int i = 0; i < inv.getSize(); i++) {
            if (inv.getItem(i) == null) {
                inv.setItem(i, pane);
            }
        }
    }

    /** Fills only the first and last row of a 9-wide inventory. */
    public static void fillTopBottom(Inventory inv) {
        ItemStack pane = pane(Material.GRAY_STAINED_GLASS_PANE, " ");
        int size = inv.getSize();
        for (int i = 0; i < 9; i++) {
            inv.setItem(i, pane);
            inv.setItem(size - 9 + i, pane);
        }
    }

    // ------------------------------------------------------------------
    // Named items
    // ------------------------------------------------------------------

    public static ItemStack pane(Material mat, String name) {
        ItemStack stack = new ItemStack(mat);
        ItemMeta meta = stack.getItemMeta();
        meta.setDisplayName(name);
        stack.setItemMeta(meta);
        return stack;
    }

    public static ItemStack named(Material mat, String name, String... loreLines) {
        ItemStack stack = new ItemStack(mat);
        ItemMeta meta = stack.getItemMeta();
        meta.setDisplayName(name);
        if (loreLines.length > 0) {
            meta.setLore(Arrays.asList(loreLines));
        }
        stack.setItemMeta(meta);
        return stack;
    }

    public static ItemStack named(Material mat, String name, List<String> lore) {
        ItemStack stack = new ItemStack(mat);
        ItemMeta meta = stack.getItemMeta();
        meta.setDisplayName(name);
        meta.setLore(lore);
        stack.setItemMeta(meta);
        return stack;
    }

    /** Adds the enchant-glow effect (hidden enchantment) to an item. */
    public static ItemStack glow(ItemStack stack) {
        ItemMeta meta = stack.getItemMeta();
        meta.addEnchant(Enchantment.UNBREAKING, 1, true);
        meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
        stack.setItemMeta(meta);
        return stack;
    }

    // ------------------------------------------------------------------
    // Common buttons
    // ------------------------------------------------------------------

    public static ItemStack closeButton() {
        return named(Material.BARRIER,
                ChatColor.RED + "Close",
                ChatColor.GRAY + "Click to close.");
    }

    public static ItemStack backButton() {
        return named(Material.ARROW,
                ChatColor.YELLOW + "Back",
                ChatColor.GRAY + "Return to the previous menu.");
    }

    public static ItemStack toggleButton(String label, boolean enabled) {
        Material mat = enabled ? Material.LIME_DYE : Material.GRAY_DYE;
        String status = enabled ? ChatColor.GREEN + "ON" : ChatColor.RED + "OFF";
        return named(mat,
                ChatColor.YELLOW + label + ": " + status,
                ChatColor.GRAY + "Click to toggle.");
    }

    // ------------------------------------------------------------------
    // Progress bar
    // ------------------------------------------------------------------

    /** Generates a coloured 10-segment text progress bar. */
    public static String progressBar(int current, int max) {
        if (max <= 0) return ChatColor.GOLD + "[▮▮▮▮▮▮▮▮▮▮] MAX";
        int filled = Math.min(10, (int) ((current / (double) max) * 10));
        return ChatColor.GREEN + "[" +
                "▮".repeat(filled) +
                ChatColor.DARK_GRAY + "▮".repeat(10 - filled) +
                ChatColor.GREEN + "]";
    }
}
