package com.peropixel.sbadmins.chat;

import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;

import java.util.UUID;

/**
 * Optional bridge to SB-VIPs' cosmetic shop (reflection, no compile dependency).
 * Every method returns "" when SB-VIPs is missing or the player has nothing equipped.
 */
final class CosmeticsBridge {
    private CosmeticsBridge() {}

    /** Colour code (e.g. "&b") that replaces the rank's name colour, or "". */
    static String nameColor(UUID uuid) { return call("nameColor", uuid); }

    /** Colour code for the chat message text, or "". */
    static String chatColor(UUID uuid) { return call("chatColor", uuid); }

    /** Badge text shown before the name (e.g. "&6🔥"), or "". */
    static String badge(UUID uuid) { return call("badge", uuid); }

    private static String call(String method, UUID uuid) {
        try {
            Plugin vips = Bukkit.getPluginManager().getPlugin("SB-VIPs");
            if (vips == null || !vips.isEnabled()) return "";
            Object cosmetics = vips.getClass().getMethod("cosmetics").invoke(vips);
            Object out = cosmetics.getClass().getMethod(method, UUID.class).invoke(cosmetics, uuid);
            return out instanceof String s ? s : "";
        } catch (Throwable t) {
            return "";
        }
    }
}
