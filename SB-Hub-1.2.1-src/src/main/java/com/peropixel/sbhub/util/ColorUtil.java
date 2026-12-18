package com.peropixel.sbhub.util;

import net.md_5.bungee.api.ChatColor;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Translates color codes for NPC display names and holograms.
 *
 * Supported formats:
 *   &0-&9, &a-&f        → standard Minecraft color codes
 *   &l &o &n &m &k      → bold, italic, underline, strikethrough, obfuscated
 *   &r                  → reset
 *   &#RRGGBB            → full RGB hex (1.16+ servers via BungeeCord ChatColor)
 *
 * Usage:
 *   ColorUtil.translate("&aHello &l&6World")  → colored string
 *   ColorUtil.translate("&#FF5500Fire NPC")   → hex colored string
 *   ColorUtil.strip("&aHello")               → "Hello"
 */
public final class ColorUtil {

    private static final Pattern HEX_PATTERN = Pattern.compile("&#([A-Fa-f0-9]{6})");
    private static final char    COLOR_CHAR   = '&';

    private ColorUtil() {}

    /**
     * Translates &-prefixed color codes (including &#RRGGBB hex) into Minecraft format.
     * Safe to call with null — returns empty string.
     */
    public static String translate(String input) {
        if (input == null || input.isEmpty()) return "";

        // 1. Replace &#RRGGBB hex codes first (before standard codes eat the &)
        Matcher m = HEX_PATTERN.matcher(input);
        StringBuffer sb = new StringBuffer();
        while (m.find()) {
            m.appendReplacement(sb, ChatColor.of("#" + m.group(1)).toString());
        }
        m.appendTail(sb);

        // 2. Translate standard & codes
        return ChatColor.translateAlternateColorCodes(COLOR_CHAR, sb.toString());
    }

    /**
     * Strips all color/format codes from a string.
     */
    public static String strip(String input) {
        if (input == null) return "";
        return ChatColor.stripColor(translate(input));
    }

    /**
     * Translate multiple lines (e.g. hologram lines split by \n).
     */
    public static String[] translateLines(String input) {
        if (input == null || input.isEmpty()) return new String[0];
        String[] lines = input.split("\\\\n|\\n");
        for (int i = 0; i < lines.length; i++) lines[i] = translate(lines[i].trim());
        return lines;
    }

    /**
     * Quick reference shown in /hub npc color help.
     */
    public static String getColorGuide() {
        return """
            §6─── §eColor Code Reference §6───
            §70-9:  §00§r§11§r§22§r§33§r§44§r§55§r§66§r§77§r§88§r§99
            §7a-f:  §aa§r §bb§r §cc§r §dd§r §ee§r §ff
            §7Format: §ll§r=Bold §oo§r=Italic §nn§r=Underline §mm§r=Strike §kk§r=Magic §rr§r=Reset
            §7Hex:   §c&#FF5500§r=custom RGB (&#RRGGBB)
            §7Tip:   use §e& §7prefix. Example: §e&a&lGreen Bold
            """;
    }
}
