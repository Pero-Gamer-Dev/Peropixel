package com.peropixel.sbmenus.integrations;

import com.peropixel.sbmenus.SBMenus;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.lang.reflect.Method;
import java.util.UUID;

/**
 * Soft integrations. APIs first, commands as fallback. Never throws to callers.
 */
public final class Integrations {

    private final SBMenus plugin;

    public Integrations(SBMenus plugin) { this.plugin = plugin; }

    public boolean isPresent(String pluginName) {
        return Bukkit.getPluginManager().getPlugin(pluginName) != null;
    }

    public void openOrCommand(Player player, String pluginName, String command) {
        if (pluginName != null && !pluginName.isBlank() && !isPresent(pluginName)) {
            player.sendMessage("§cThis feature is currently unavailable.");
            if (plugin.getConfig().getBoolean("debug")) {
                plugin.getLogger().info(pluginName + " not installed — blocked " + command);
            }
            return;
        }
        try {
            if (tryApiOpen(player, pluginName)) return;
        } catch (Exception e) {
            plugin.getLogger().warning("API open failed for " + pluginName + ": " + e.getMessage());
        }
        if (command != null && !command.isBlank()) {
            Bukkit.dispatchCommand(player, command);
        } else {
            player.sendMessage("§cThis feature is currently unavailable.");
        }
    }

    private boolean tryApiOpen(Player player, String pluginName) {
        if (pluginName == null) return false;
        Plugin p = Bukkit.getPluginManager().getPlugin(pluginName);
        if (p == null) return false;
        // Common method names used across the suite
        String[] methods = {"openMenu", "openGui", "openGUI", "open", "openMain"};
        for (String name : methods) {
            try {
                Method m = p.getClass().getMethod(name, Player.class);
                m.invoke(p, player);
                return true;
            } catch (NoSuchMethodException ignored) {
            } catch (Exception e) {
                return false;
            }
        }
        return false;
    }

    public String formatCoins(Player player) {
        try {
            Class<?> cl = Class.forName("com.peropixel.sbeconomy.api.EconomyAPI");
            Object api = Bukkit.getServicesManager().load(cl);
            if (api == null) return "—";
            double bal = ((Number) cl.getMethod("getBalance", UUID.class).invoke(api, player.getUniqueId())).doubleValue();
            try {
                return (String) cl.getMethod("format", double.class).invoke(api, bal);
            } catch (NoSuchMethodException e) {
                return String.format("%,.0f", bal);
            }
        } catch (Exception e) {
            return "—";
        }
    }

    public int getCollectionLevel(Player player) {
        try {
            Class<?> apiCl = Class.forName("com.peropixel.sbcollections.api.CollectionsAPI");
            Object api = Bukkit.getServicesManager().load(apiCl);
            if (api == null) return 0;
            UUID pid = resolveProfileId(player);
            // Prefer a global level if present
            for (String name : new String[]{"getLevel", "getCollectionLevel", "getHighestTier"}) {
                try {
                    Object v = apiCl.getMethod(name, UUID.class).invoke(api, pid);
                    if (v instanceof Number n) return n.intValue();
                } catch (NoSuchMethodException ignored) {}
            }
            // Sum / max tiers across known categories
            try {
                Class<?> catCl = Class.forName("com.peropixel.sbcollections.model.CollectionCategory");
                Object[] cats = catCl.getEnumConstants();
                Method getTier = apiCl.getMethod("getTier", UUID.class, catCl);
                int max = 0;
                if (cats != null) {
                    for (Object cat : cats) {
                        Object v = getTier.invoke(api, pid, cat);
                        if (v instanceof Number n) max = Math.max(max, n.intValue());
                    }
                }
                return max;
            } catch (Exception ignored) {}
        } catch (Exception ignored) {}
        return 0;
    }

    public UUID resolveProfileId(Player player) {
        try {
            Class<?> cl = Class.forName("com.peropixel.sbprofiles.api.ProfilesAPI");
            Object api = Bukkit.getServicesManager().load(cl);
            if (api != null) {
                UUID v = (UUID) cl.getMethod("getActiveVirtualUuid", UUID.class).invoke(api, player.getUniqueId());
                if (v != null) return v;
            }
        } catch (Exception ignored) {}
        return player.getUniqueId();
    }

    public String activeProfileName(Player player) {
        try {
            Class<?> cl = Class.forName("com.peropixel.sbprofiles.api.ProfilesAPI");
            Object api = Bukkit.getServicesManager().load(cl);
            if (api != null) {
                Object name = cl.getMethod("getActiveProfileName", UUID.class).invoke(api, player.getUniqueId());
                if (name instanceof String s && !s.isBlank()) return s;
            }
        } catch (Exception ignored) {}
        return player.getName();
    }
}
