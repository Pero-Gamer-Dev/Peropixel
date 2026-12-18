package com.peropixel.sbsentinel.util;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.ChatColor;

public final class Text {
    private static final MiniMessage MM = MiniMessage.miniMessage();
    private Text() {}

    public static String color(String s) {
        if (s == null) return "";
        if (s.indexOf('<') >= 0 && s.indexOf('>') >= 0) {
            try {
                return LegacyComponentSerializer.legacySection().serialize(MM.deserialize(s));
            } catch (Exception ignored) {}
        }
        return ChatColor.translateAlternateColorCodes('&', s);
    }

    public static Component component(String s) {
        return LegacyComponentSerializer.legacySection().deserialize(color(s));
    }
}
