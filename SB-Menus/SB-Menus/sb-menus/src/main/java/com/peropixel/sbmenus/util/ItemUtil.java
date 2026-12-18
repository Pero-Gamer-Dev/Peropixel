package com.peropixel.sbmenus.util;

import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;

public final class ItemUtil {
    private ItemUtil() {}

    public static String color(String s) {
        return s == null ? "" : ChatColor.translateAlternateColorCodes('&', s);
    }

    public static List<String> color(List<String> lines) {
        List<String> out = new ArrayList<>();
        if (lines == null) return out;
        for (String l : lines) out.add(color(l));
        return out;
    }

    public static ItemStack named(Material mat, String name, List<String> lore) {
        ItemStack stack = new ItemStack(mat == null ? Material.BARRIER : mat);
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(color(name));
            if (lore != null && !lore.isEmpty()) meta.setLore(color(lore));
            stack.setItemMeta(meta);
        }
        return stack;
    }

    public static ItemStack pane(Material mat) {
        ItemStack stack = new ItemStack(mat);
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(" ");
            stack.setItemMeta(meta);
        }
        return stack;
    }

    public static boolean isArmor(ItemStack stack) {
        if (stack == null || stack.getType().isAir()) return false;
        String n = stack.getType().name();
        return n.endsWith("_HELMET") || n.endsWith("_CHESTPLATE")
            || n.endsWith("_LEGGINGS") || n.endsWith("_BOOTS")
            || n.equals("TURTLE_HELMET") || n.equals("ELYTRA")
            || n.equals("CARVED_PUMPKIN") || n.equals("PLAYER_HEAD")
            || n.equals("SKELETON_SKULL") || n.equals("WITHER_SKELETON_SKULL")
            || n.equals("ZOMBIE_HEAD") || n.equals("CREEPER_HEAD")
            || n.equals("DRAGON_HEAD") || n.equals("PIGLIN_HEAD");
    }

    public static int armorSlotIndex(ItemStack stack) {
        if (stack == null) return -1;
        String n = stack.getType().name();
        if (n.endsWith("_HELMET") || n.equals("TURTLE_HELMET") || n.contains("HEAD") || n.contains("SKULL") || n.equals("CARVED_PUMPKIN")) return 0;
        if (n.endsWith("_CHESTPLATE") || n.equals("ELYTRA")) return 1;
        if (n.endsWith("_LEGGINGS")) return 2;
        if (n.endsWith("_BOOTS")) return 3;
        return -1;
    }
}
