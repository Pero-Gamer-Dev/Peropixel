package com.peropixel.sbadmins.util;

import java.util.Locale;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class TimeUtil {
    private static final Pattern TOKEN = Pattern.compile("(\\d+)([smhdw])", Pattern.CASE_INSENSITIVE);

    private TimeUtil() {}

    /** Parse durations like 30s, 10m, 2h, 7d, 1w or combinations 1d12h. Returns millis, or -1 if invalid. */
    public static long parseDuration(String raw) {
        if (raw == null || raw.isBlank()) return -1;
        String s = raw.trim().toLowerCase(Locale.ROOT);
        if (s.equals("perm") || s.equals("permanent") || s.equals("forever")) return 0;
        Matcher m = TOKEN.matcher(s);
        long total = 0;
        int consumed = 0;
        while (m.find()) {
            consumed += m.group().length();
            long n = Long.parseLong(m.group(1));
            total += switch (m.group(2).charAt(0)) {
                case 's' -> TimeUnit.SECONDS.toMillis(n);
                case 'm' -> TimeUnit.MINUTES.toMillis(n);
                case 'h' -> TimeUnit.HOURS.toMillis(n);
                case 'd' -> TimeUnit.DAYS.toMillis(n);
                case 'w' -> TimeUnit.DAYS.toMillis(n * 7);
                default -> 0;
            };
        }
        if (consumed == 0 || consumed != s.replace(" ", "").length()) return -1;
        return total;
    }

    public static String formatRemaining(long expiresAt) {
        if (expiresAt <= 0) return "permanent";
        long rem = expiresAt - System.currentTimeMillis();
        if (rem <= 0) return "expired";
        long days = TimeUnit.MILLISECONDS.toDays(rem);
        rem -= TimeUnit.DAYS.toMillis(days);
        long hours = TimeUnit.MILLISECONDS.toHours(rem);
        rem -= TimeUnit.HOURS.toMillis(hours);
        long mins = TimeUnit.MILLISECONDS.toMinutes(rem);
        if (days > 0) return days + "d " + hours + "h";
        if (hours > 0) return hours + "h " + mins + "m";
        long secs = Math.max(1, TimeUnit.MILLISECONDS.toSeconds(rem));
        if (mins > 0) return mins + "m " + secs + "s";
        return secs + "s";
    }

    public static String formatInstant(long epochMs) {
        if (epochMs <= 0) return "-";
        return java.time.Instant.ofEpochMilli(epochMs).toString().replace('T', ' ').replace("Z", " UTC");
    }
}
