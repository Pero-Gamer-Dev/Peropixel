package com.peropixel.sbcore.util;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonSyntaxException;

import java.util.UUID;
import java.util.logging.Logger;

/**
 * Sanitizes values read back from MySQL before they are wrapped in
 * {@link com.peropixel.sbcore.api.PlayerData} / {@link com.peropixel.sbcore.api.IslandData}.
 *
 * <p>Bad data can end up in the database for all sorts of reasons - manual
 * edits, bugs in other plugins, partial writes during a crash, etc. Rather
 * than let that corruption propagate into the cache (and potentially crash
 * dependent plugins), every value is clamped/repaired here, with a warning
 * logged so server owners can investigate.</p>
 */
public final class DataValidator {

    private static final Gson GSON = new Gson();

    private DataValidator() {
    }

    /**
     * Ensures a coins value is a finite, non-negative number.
     */
    public static double sanitizeCoins(double coins, UUID uuid, Logger logger) {
        if (Double.isNaN(coins) || Double.isInfinite(coins)) {
            logger.warning("Player " + uuid + " had a non-finite coins value (" + coins + "); resetting to 0.");
            return 0;
        }
        if (coins < 0) {
            logger.warning("Player " + uuid + " had a negative coins value (" + coins + "); clamping to 0.");
            return 0;
        }
        return coins;
    }

    /**
     * Ensures island_id, if present, is a positive integer.
     */
    public static Integer sanitizeIslandId(Integer islandId, UUID uuid, Logger logger) {
        if (islandId != null && islandId <= 0) {
            logger.warning("Player " + uuid + " had an invalid island_id (" + islandId + "); resetting to null.");
            return null;
        }
        return islandId;
    }

    /**
     * Ensures a JSON field contains a valid JSON object. Falls back to
     * {@code "{}"} (and logs a warning) for null, blank, malformed, or
     * non-object JSON (e.g. an array or primitive).
     */
    public static String sanitizeJsonObject(String json, String fieldName, UUID uuid, Logger logger) {
        if (json == null || json.isBlank()) {
            return "{}";
        }
        try {
            JsonElement element = GSON.fromJson(json, JsonElement.class);
            if (element != null && element.isJsonObject()) {
                return json;
            }
            logger.warning("Player " + uuid + " had a " + fieldName + " value that is not a JSON object; resetting to {}.");
            return "{}";
        } catch (JsonSyntaxException ex) {
            logger.warning("Player " + uuid + " had malformed " + fieldName + " JSON (" + ex.getMessage() + "); resetting to {}.");
            return "{}";
        }
    }

    /**
     * Island-context overload of {@link #sanitizeJsonObject(String, String, UUID, Logger)}
     * for {@code IslandData#extraData}.
     */
    public static String sanitizeJsonObject(String json, String fieldName, int islandId, Logger logger) {
        if (json == null || json.isBlank()) {
            return "{}";
        }
        try {
            JsonElement element = GSON.fromJson(json, JsonElement.class);
            if (element != null && element.isJsonObject()) {
                return json;
            }
            logger.warning("Island " + islandId + " had a " + fieldName + " value that is not a JSON object; resetting to {}.");
            return "{}";
        } catch (JsonSyntaxException ex) {
            logger.warning("Island " + islandId + " had malformed " + fieldName + " JSON (" + ex.getMessage() + "); resetting to {}.");
            return "{}";
        }
    }

    /**
     * Ensures an island's level is at least 1.
     */
    public static int sanitizeLevel(int level, int islandId, Logger logger) {
        if (level < 1) {
            logger.warning("Island " + islandId + " had an invalid level (" + level + "); clamping to 1.");
            return 1;
        }
        return level;
    }

    /**
     * Ensures an island's size is a positive number of blocks.
     */
    public static int sanitizeSize(int size, int islandId, Logger logger) {
        if (size <= 0) {
            logger.warning("Island " + islandId + " had an invalid size (" + size + "); clamping to 100.");
            return 100;
        }
        return size;
    }
}
