package com.peropixel.sbitems.registry;

import com.peropixel.sbitems.SBItems;
import com.peropixel.sbitems.model.*;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Central registry of all SBItem definitions.
 * Loaded from {@link ItemDefinitionLoader} on startup.
 * Items looked up via itemId or by inspecting an ItemStack's PDC.
 */
public class ItemRegistry {

    private final SBItems plugin;
    private final Map<String, SBItem> byId = new ConcurrentHashMap<>();
    private final Map<String, ArmorSetBonus> setBonuses = new ConcurrentHashMap<>();
    private final List<AbilitySynergy> synergies = new ArrayList<>();
    private NamespacedKey idKey;

    public ItemRegistry(SBItems plugin) {
        this.plugin = plugin;
        this.idKey  = new NamespacedKey(plugin, SBItem.PDC_KEY_ID);
    }

    public void load() {
        byId.clear(); setBonuses.clear(); synergies.clear();
        ItemDefinitionLoader.loadAll(this);
        SpecialItemLoader.load(this);
        plugin.getLogger().info("ItemRegistry: loaded " + byId.size() + " items, " + setBonuses.size() + " sets, " + synergies.size() + " synergies.");
    }

    public void register(SBItem item) { byId.put(item.getItemId(), item); }
    public void registerSetBonus(ArmorSetBonus b) { setBonuses.put(b.getSetId(), b); }
    public void registerSynergy(AbilitySynergy s) { synergies.add(s); }

    public Optional<SBItem> get(String id)     { return Optional.ofNullable(byId.get(id)); }
    public Collection<SBItem> getAll()          { return byId.values(); }
    public Optional<ArmorSetBonus> getSetBonus(String setId) { return Optional.ofNullable(setBonuses.get(setId)); }
    public List<AbilitySynergy> getSynergies()  { return Collections.unmodifiableList(synergies); }
    public int size()                           { return byId.size(); }

    /**
     * Read the SBItem definition stored in an ItemStack's PDC.
     * Returns empty Optional if the stack is not a custom SB item.
     */
    public Optional<SBItem> fromItemStack(ItemStack stack) {
        if (stack == null || !stack.hasItemMeta()) return Optional.empty();
        String id = stack.getItemMeta().getPersistentDataContainer().get(idKey, PersistentDataType.STRING);
        if (id == null) return Optional.empty();
        return get(id);
    }

    public int getUpgradeLevel(ItemStack stack) {
        if (stack == null || !stack.hasItemMeta()) return 0;
        NamespacedKey key = new NamespacedKey(plugin, SBItem.PDC_KEY_UPGRADE);
        Integer v = stack.getItemMeta().getPersistentDataContainer().get(key, PersistentDataType.INTEGER);
        return v != null ? v : 0;
    }

    public int getItemXp(ItemStack stack) {
        if (stack == null || !stack.hasItemMeta()) return 0;
        NamespacedKey key = new NamespacedKey(plugin, SBItem.PDC_KEY_XP);
        Integer v = stack.getItemMeta().getPersistentDataContainer().get(key, PersistentDataType.INTEGER);
        return v != null ? v : 0;
    }
}
