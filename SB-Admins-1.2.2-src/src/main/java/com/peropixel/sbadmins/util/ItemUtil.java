package com.peropixel.sbadmins.util;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public final class ItemUtil {
    private ItemUtil() {}

    public static ItemStack named(Material mat, String name, String... lore) {
        return named(mat, name, Arrays.asList(lore));
    }

    public static ItemStack named(Material mat, String name, List<String> lore) {
        ItemStack stack = new ItemStack(mat == null ? Material.BARRIER : mat);
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(Text.color(name));
            if (lore != null && !lore.isEmpty()) {
                List<String> out = new ArrayList<>();
                for (String l : lore) {
                    if (l != null) out.add(Text.color(l));
                }
                meta.setLore(out);
            }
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
}
