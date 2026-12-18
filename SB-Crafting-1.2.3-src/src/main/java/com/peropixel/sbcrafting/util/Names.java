package com.peropixel.sbcrafting.util;

import org.bukkit.Material;

import java.util.Locale;

/** Small text helpers for GUIs and chat. */
public final class Names {
    private Names() {}

    /** OAK_PLANKS -> "Oak Planks". */
    public static String pretty(Material m) { return pretty(m.name()); }

    public static String pretty(String raw) {
        if (raw == null) return "";
        StringBuilder sb = new StringBuilder();
        for (String part : raw.toLowerCase(Locale.ROOT).split("_")) {
            if (part.isEmpty()) continue;
            if (sb.length() > 0) sb.append(' ');
            sb.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
        }
        return sb.toString();
    }
}
