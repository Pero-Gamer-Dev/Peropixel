package com.peropixel.sbvips.integrations;

import com.peropixel.sbvips.SBVIPs;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.Material;

import java.lang.reflect.Method;
import java.util.List;
import java.util.UUID;

public final class Integrations {
    private final SBVIPs plugin;
    public Integrations(SBVIPs plugin) { this.plugin = plugin; }

    public boolean present(String name) {
        return Bukkit.getPluginManager().getPlugin(name) != null;
    }

    public boolean depositCoins(Player player, double amount, String note) {
        try {
            Class<?> cl = Class.forName("com.peropixel.sbeconomy.api.EconomyAPI");
            Object api = Bukkit.getServicesManager().load(cl);
            if (api == null) return false;
            Object res = cl.getMethod("deposit", UUID.class, double.class, String.class)
                .invoke(api, player.getUniqueId(), amount, note);
            if (res instanceof Boolean b) return b;
            try {
                return (Boolean) res.getClass().getMethod("isSuccess").invoke(res);
            } catch (Exception e) {
                return res != null;
            }
        } catch (Exception e) {
            plugin.getLogger().fine("Economy deposit: " + e.getMessage());
            return false;
        }
    }

    public ItemStack createItem(String itemId, Material fallback, String displayName) {
        try {
            Object ip = Bukkit.getPluginManager().getPlugin("SB-Items");
            if (ip != null) {
                Object mgr = ip.getClass().getMethod("getItemManager").invoke(ip);
                Object stack = mgr.getClass().getMethod("createItem", String.class).invoke(mgr, itemId);
                if (stack instanceof ItemStack is && !is.getType().isAir() && is.getType() != Material.BARRIER) {
                    return is;
                }
            }
        } catch (Exception ignored) {}
        ItemStack vanilla = new ItemStack(fallback == null ? Material.CHEST : fallback);
        ItemMeta meta = vanilla.getItemMeta();
        if (meta != null) {
            meta.setDisplayName("§e" + displayName);
            meta.setLore(List.of("§7Premium reward", "§8id: " + itemId));
            vanilla.setItemMeta(meta);
        }
        return vanilla;
    }

    public boolean expandIsland(Player player) {
        try {
            Object p = Bukkit.getPluginManager().getPlugin("SB-Islands");
            if (p == null) return false;
            for (String name : new String[]{"expandIsland", "upgradeIsland", "expand"}) {
                try {
                    Method m = p.getClass().getMethod(name, Player.class);
                    Object r = m.invoke(p, player);
                    if (r instanceof Boolean b) return b;
                    return true;
                } catch (NoSuchMethodException ignored) {}
            }
            // fallback command — islands owns the implementation
            return Bukkit.dispatchCommand(player, "is upgrade");
        } catch (Exception e) {
            return false;
        }
    }
}
