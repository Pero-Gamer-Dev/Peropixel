package com.peropixel.sbadmins.util;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.ChatColor;

public final class Text {
    private static final MiniMessage MM = MiniMessage.miniMessage();
    private static final LegacyComponentSerializer LEGACY = LegacyComponentSerializer.legacySection();

    private Text() {}

    public static String color(String input) {
        if (input == null || input.isEmpty()) return "";
        if (looksLikeMini(input)) {
            try {
                return LEGACY.serialize(MM.deserialize(input));
            } catch (Exception ignored) {}
        }
        return ChatColor.translateAlternateColorCodes('&', input);
    }

    public static Component component(String input) {
        if (input == null || input.isEmpty()) return Component.empty();
        if (looksLikeMini(input)) {
            try {
                return MM.deserialize(input);
            } catch (Exception ignored) {}
        }
        return LEGACY.deserialize(ChatColor.translateAlternateColorCodes('&', input));
    }

    /**
     * A player-written message as plain text. Only the trusted colour codes in {@code colorCodes}
     * are applied; MiniMessage tags and legacy codes inside the message itself are NOT parsed.
     */
    public static Component userMessage(String colorCodes, String message) {
        String safe = message == null ? "" : message.replace('\u00a7', ' ');
        String codes = colorCodes == null || colorCodes.isEmpty() ? "" : color(colorCodes);
        return LEGACY.deserialize(codes + safe);
    }

    public static String strip(String input) {
        return ChatColor.stripColor(color(input));
    }

    private static boolean looksLikeMini(String s) {
        return s.indexOf('<') >= 0 && s.indexOf('>') > s.indexOf('<');
    }
}
