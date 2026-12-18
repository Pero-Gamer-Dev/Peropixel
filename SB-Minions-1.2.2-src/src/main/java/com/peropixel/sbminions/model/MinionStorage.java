package com.peropixel.sbminions.model;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import org.bukkit.Material;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Internal storage for one minion. Items tracked as {@code Map<Material, Integer>},
 * serialized to JSON for the {@code storage_data} DB column.
 */
public class MinionStorage {

    private static final Gson GSON = new Gson();
    private static final int STACK_SIZE = 64;

    private final Map<Material, Integer> items = new LinkedHashMap<>();
    private int maxStacks;

    public MinionStorage(int maxStacks) { this.maxStacks = maxStacks; }

    public int  getMaxStacks()          { return maxStacks; }
    public void setMaxStacks(int n)     { this.maxStacks = Math.max(1, n); }

    public int getTotalStacks() {
        int total = 0;
        for (int count : items.values()) total += (int) Math.ceil(count / (double) STACK_SIZE);
        return total;
    }

    public boolean isFull()             { return getTotalStacks() >= maxStacks; }
    public int getRemainingStacks()     { return Math.max(0, maxStacks - getTotalStacks()); }

    public int add(Material material, int amount) {
        if (amount <= 0) return 0;
        int toStore = Math.min(amount, getRemainingStacks() * STACK_SIZE);
        if (toStore > 0) items.merge(material, toStore, Integer::sum);
        return toStore;
    }

    public int remove(Material material, int amount) {
        int current = items.getOrDefault(material, 0);
        int removed = Math.min(current, amount);
        if (removed > 0) {
            int remaining = current - removed;
            if (remaining <= 0) items.remove(material);
            else items.put(material, remaining);
        }
        return removed;
    }

    public void clear()                                     { items.clear(); }
    public Map<Material, Integer> getItems()               { return Collections.unmodifiableMap(items); }
    public int getCount(Material material)                 { return items.getOrDefault(material, 0); }
    public boolean isEmpty()                               { return items.isEmpty(); }

    public void compress() {
        Map<Material, Material> map = new LinkedHashMap<>();
        map.put(Material.COAL,         Material.COAL_BLOCK);
        map.put(Material.IRON_INGOT,   Material.IRON_BLOCK);
        map.put(Material.GOLD_INGOT,   Material.GOLD_BLOCK);
        map.put(Material.DIAMOND,      Material.DIAMOND_BLOCK);
        map.put(Material.LAPIS_LAZULI, Material.LAPIS_BLOCK);
        map.put(Material.EMERALD,      Material.EMERALD_BLOCK);
        map.put(Material.REDSTONE,     Material.REDSTONE_BLOCK);
        map.put(Material.SNOWBALL,     Material.SNOW_BLOCK);
        map.put(Material.WHEAT,        Material.HAY_BLOCK);
        map.put(Material.SLIME_BALL,   Material.SLIME_BLOCK);
        map.put(Material.GLOWSTONE_DUST, Material.GLOWSTONE);

        for (Map.Entry<Material, Material> e : map.entrySet()) {
            int count = items.getOrDefault(e.getKey(), 0);
            if (count >= 9) {
                int blocks = count / 9;
                int leftover = count % 9;
                if (leftover == 0) items.remove(e.getKey());
                else items.put(e.getKey(), leftover);
                items.merge(e.getValue(), blocks, Integer::sum);
            }
        }
    }

    public String toJson() {
        Map<String, Integer> out = new LinkedHashMap<>();
        for (Map.Entry<Material, Integer> e : items.entrySet()) out.put(e.getKey().name(), e.getValue());
        return GSON.toJson(out);
    }

    public static MinionStorage fromJson(String json, int maxStacks) {
        MinionStorage s = new MinionStorage(maxStacks);
        if (json == null || json.isBlank() || json.equals("{}")) return s;
        try {
            Map<String, Integer> map = GSON.fromJson(json, new TypeToken<Map<String, Integer>>(){}.getType());
            if (map != null) {
                for (Map.Entry<String, Integer> e : map.entrySet()) {
                    try { s.items.put(Material.valueOf(e.getKey()), e.getValue()); }
                    catch (IllegalArgumentException ignored) {}
                }
            }
        } catch (Exception ignored) {}
        return s;
    }
}
