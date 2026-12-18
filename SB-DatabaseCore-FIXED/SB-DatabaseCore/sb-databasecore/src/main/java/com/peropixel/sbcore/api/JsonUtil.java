package com.peropixel.sbcore.api;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;

import java.util.HashMap;
import java.util.Map;

/**
 * Small helper around Gson for plugins that store their per-player data
 * (e.g. {@code skills_data}, {@code inventory_data}) as a JSON object.
 *
 * <p>SB-DatabaseCore treats these fields as opaque strings - it never reads
 * or writes their contents itself. This class is provided purely as a
 * convenience so every dependent plugin doesn't need to bring its own Gson
 * setup (Gson is already on the classpath via Paper).</p>
 */
public final class JsonUtil {

    public static final Gson GSON = new GsonBuilder().disableHtmlEscaping().create();

    private JsonUtil() {
    }

    /**
     * Parses a JSON object string into a {@code Map<String, Object>}.
     * Returns an empty map if the input is null, blank, or invalid.
     */
    @SuppressWarnings("unchecked")
    public static Map<String, Object> toMap(String json) {
        if (json == null || json.isBlank()) {
            return new HashMap<>();
        }
        try {
            Map<String, Object> map = GSON.fromJson(json, new TypeToken<Map<String, Object>>() {
            }.getType());
            return map != null ? map : new HashMap<>();
        } catch (Exception ex) {
            return new HashMap<>();
        }
    }

    /**
     * Serializes a map back into a JSON object string.
     */
    public static String toJson(Map<String, Object> map) {
        return GSON.toJson(map == null ? new HashMap<>() : map);
    }
}
