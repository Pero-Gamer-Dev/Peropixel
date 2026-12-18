package com.peropixel.sbenchanting.model;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

import java.util.*;

/**
 * Holds all enchants applied to one item instance.
 * Stored as JSON in the item's PersistentDataContainer.
 * Key: sbenchanting:enchants
 */
public class ItemEnchantData {

    private static final Gson GSON = new Gson();
    public static final String PDC_KEY = "enchants";

    private final Map<String, EnchantInstance> enchants = new LinkedHashMap<>();

    public Map<String, EnchantInstance> getEnchants()     { return Collections.unmodifiableMap(enchants); }
    public EnchantInstance get(String id)                  { return enchants.get(id); }
    public boolean has(String id)                          { return enchants.containsKey(id); }
    public int getLevel(String id)                         { var e = enchants.get(id); return e != null ? e.getLevel() : 0; }
    public int size()                                      { return enchants.size(); }

    public void apply(String enchantId, int level, boolean over) {
        EnchantInstance e = enchants.computeIfAbsent(enchantId, k -> new EnchantInstance(k, 0));
        e.setLevel(level); e.setOverEnchanted(over);
    }

    public void remove(String enchantId) { enchants.remove(enchantId); }

    public void downgrade(String enchantId) {
        EnchantInstance e = enchants.get(enchantId);
        if (e == null) return;
        if (e.getLevel() <= 1) enchants.remove(enchantId);
        else e.downgrade();
    }

    // --- PDC serialization ---
    public String serialize() {
        Map<String, String> raw = new LinkedHashMap<>();
        enchants.forEach((id, inst) -> raw.put(id, inst.serialize()));
        return GSON.toJson(raw);
    }

    public static ItemEnchantData deserialize(String json) {
        ItemEnchantData data = new ItemEnchantData();
        if (json == null || json.isBlank()) return data;
        try {
            Map<String, String> raw = GSON.fromJson(json, new TypeToken<Map<String, String>>(){}.getType());
            if (raw != null) raw.forEach((id, inst) -> {
                EnchantInstance e = EnchantInstance.deserialize(inst);
                if (e != null) data.enchants.put(id, e);
            });
        } catch (Exception ignored) {}
        return data;
    }

    public static ItemEnchantData fromItemStack(ItemStack stack, Plugin plugin) {
        if (stack == null || !stack.hasItemMeta()) return new ItemEnchantData();
        NamespacedKey key = new NamespacedKey(plugin, PDC_KEY);
        String json = stack.getItemMeta().getPersistentDataContainer().get(key, PersistentDataType.STRING);
        return deserialize(json);
    }

    public static void saveToItemStack(ItemStack stack, ItemEnchantData data, Plugin plugin) {
        if (stack == null || !stack.hasItemMeta()) return;
        var meta = stack.getItemMeta();
        NamespacedKey key = new NamespacedKey(plugin, PDC_KEY);
        meta.getPersistentDataContainer().set(key, PersistentDataType.STRING, data.serialize());
        stack.setItemMeta(meta);
    }
}
