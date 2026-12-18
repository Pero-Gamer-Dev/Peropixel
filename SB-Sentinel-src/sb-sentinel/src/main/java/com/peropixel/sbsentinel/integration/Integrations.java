package com.peropixel.sbsentinel.integration;

import com.peropixel.sbsentinel.SBSentinel;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

public final class Integrations {
    private final SBSentinel plugin;

    public Integrations(SBSentinel plugin) { this.plugin = plugin; }

    public boolean present(String name) {
        return Bukkit.getPluginManager().getPlugin(name) != null;
    }

    public String zoneOf(Player player) {
        try {
            Object p = Bukkit.getPluginManager().getPlugin("SB-Zones");
            if (p == null) return "";
            for (String m : new String[]{"getZone", "zoneAt", "getZoneName"}) {
                try {
                    Object r = p.getClass().getMethod(m, Player.class).invoke(p, player);
                    return r == null ? "" : r.toString();
                } catch (NoSuchMethodException ignored) {}
            }
        } catch (Exception ignored) {}
        return "";
    }

    public void adminsAlert(String line) {
        try {
            Object p = Bukkit.getPluginManager().getPlugin("SB-Admins");
            if (p == null) return;
            Object chat = p.getClass().getMethod("staffChat").invoke(p);
            if (chat != null) {
                try {
                    chat.getClass().getMethod("broadcast", String.class).invoke(chat, line);
                } catch (NoSuchMethodException ignored) {}
            }
        } catch (Exception ignored) {}
    }

    public void recommendFreeze(Player player) {
        try {
            Object p = Bukkit.getPluginManager().getPlugin("SB-Admins");
            if (p == null) return;
            Object freeze = p.getClass().getMethod("freeze").invoke(p);
            freeze.getClass().getMethod("toggle", Player.class, Player.class)
                .invoke(freeze, player, player);
        } catch (Exception e) {
            plugin.getLogger().fine("Freeze recommend skipped: " + e.getMessage());
        }
    }

    public boolean freeze(Player staff, Player target) {
        try {
            Object p = Bukkit.getPluginManager().getPlugin("SB-Admins");
            if (p == null) return false;
            Object freeze = p.getClass().getMethod("freeze").invoke(p);
            freeze.getClass().getMethod("toggle", Player.class, Player.class).invoke(freeze, staff, target);
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}
