package com.peropixel.sbvips.util;

import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class Text {
    private Text() {}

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
        return named(mat, " ", List.of());
    }

    public static String formatInt(long n) {
        return NumberFormat.getIntegerInstance(Locale.US).format(n);
    }

    public static String formatUsd(double usd) {
        return String.format(Locale.US, "$%,.2f", usd);
    }
}
