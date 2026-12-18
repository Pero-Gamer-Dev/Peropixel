package com.peropixel.sbmenus.armorvault;

import com.peropixel.sbmenus.SBMenus;
import com.peropixel.sbmenus.util.ItemUtil;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class ArmorVaultManager {

    private final SBMenus plugin;
    private final ArmorVaultRepository repository;
    private final Map<UUID, ArmorVault> cache = new ConcurrentHashMap<>();

    public ArmorVaultManager(SBMenus plugin) {
        this.plugin = plugin;
        this.repository = new ArmorVaultRepository(plugin);
    }

    public int maxSlots() {
        return Math.max(1, plugin.getConfig().getInt("armor-vault.maximum-slots", 5));
    }

    public int requiredLevel(int slotIndex) {
        return plugin.getConfig().getInt("armor-vault.slots." + (slotIndex + 1) + ".required-collection-level", slotIndex * 10);
    }

    public int unlockedSlots(Player player) {
        int level = plugin.getIntegrations().getCollectionLevel(player);
        int unlocked = 0;
        for (int i = 0; i < maxSlots(); i++) {
            if (level >= requiredLevel(i)) unlocked++;
        }
        return Math.max(1, unlocked);
    }

    public boolean isUnlocked(Player player, int slotIndex) {
        return slotIndex >= 0 && slotIndex < unlockedSlots(player);
    }

    public ArmorVault get(Player player) {
        return cache.computeIfAbsent(player.getUniqueId(), id -> repository.load(id, maxSlots()));
    }

    public void save(Player player) {
        ArmorVault vault = cache.get(player.getUniqueId());
        if (vault != null) repository.save(vault);
    }

    public void saveAll() {
        cache.values().forEach(repository::save);
    }

    public void evict(UUID id) {
        ArmorVault vault = cache.remove(id);
        if (vault != null) repository.save(vault);
    }

    /**
     * Swap the player's currently worn armor with the stored set.
     * Never deletes items.
     */
    public boolean equip(Player player, int slotIndex) {
        if (!isUnlocked(player, slotIndex)) return false;
        ArmorVault vault = get(player);
        ArmorSet stored = vault.getSlot(slotIndex);
        if (stored == null) return false;

        PlayerInventory inv = player.getInventory();
        ItemStack[] worn = {
            inv.getHelmet(), inv.getChestplate(), inv.getLeggings(), inv.getBoots()
        };
        ItemStack[] next = stored.pieces();

        // Count how many extra inventory slots we need if vault pieces go onto empty armor slots
        // and worn pieces need to go somewhere.
        ArmorSet replacement = new ArmorSet();
        replacement.setName(stored.getName());

        for (int i = 0; i < 4; i++) {
            ItemStack incoming = cloneOrNull(next[i]);
            ItemStack current = cloneOrNull(worn[i]);
            if (ArmorSet.isAir(incoming)) {
                replacement.setPiece(i, current);
                continue;
            }
            if (!ArmorSet.isAir(current)) {
                if (!giveOrFail(player, current)) {
                    player.sendMessage("§cNot enough inventory space to swap armor safely.");
                    return false;
                }
            }
            replacement.setPiece(i, null);
            switch (i) {
                case 0 -> inv.setHelmet(incoming);
                case 1 -> inv.setChestplate(incoming);
                case 2 -> inv.setLeggings(incoming);
                case 3 -> inv.setBoots(incoming);
            }
        }
        vault.setSlot(slotIndex, replacement);
        repository.save(vault);
        player.sendMessage("§aEquipped armor set " + (slotIndex + 1) + ".");
        return true;
    }

    public boolean storeWorn(Player player, int slotIndex) {
        if (!isUnlocked(player, slotIndex)) return false;
        ArmorVault vault = get(player);
        ArmorSet existing = vault.getSlot(slotIndex);
        if (existing != null && !existing.isEmpty()) {
            player.sendMessage("§cThat slot already holds a set. Equip or clear it first.");
            return false;
        }
        PlayerInventory inv = player.getInventory();
        ArmorSet set = new ArmorSet();
        set.setHelmet(cloneOrNull(inv.getHelmet()));
        set.setChestplate(cloneOrNull(inv.getChestplate()));
        set.setLeggings(cloneOrNull(inv.getLeggings()));
        set.setBoots(cloneOrNull(inv.getBoots()));
        if (set.isEmpty()) {
            player.sendMessage("§cYou are not wearing any armor.");
            return false;
        }
        if (!plugin.getConfig().getBoolean("armor-vault.allow-partial-sets", true) && set.pieceCount() < 4) {
            player.sendMessage("§cYou must wear a full armor set to store it.");
            return false;
        }
        inv.setHelmet(null);
        inv.setChestplate(null);
        inv.setLeggings(null);
        inv.setBoots(null);
        vault.setSlot(slotIndex, set);
        repository.save(vault);
        player.sendMessage("§aStored armor set in slot " + (slotIndex + 1) + ".");
        return true;
    }

    public boolean storePiece(Player player, int slotIndex, ItemStack piece) {
        if (!isUnlocked(player, slotIndex)) return false;
        int idx = ItemUtil.armorSlotIndex(piece);
        if (idx < 0) {
            player.sendMessage("§cOnly armor can be stored in the vault.");
            return false;
        }
        ArmorVault vault = get(player);
        ArmorSet set = vault.getSlot(slotIndex);
        if (set == null) set = new ArmorSet();
        ItemStack previous = set.pieces()[idx];
        set.setPiece(idx, piece.clone());
        vault.setSlot(slotIndex, set);
        repository.save(vault);
        if (!ArmorSet.isAir(previous)) {
            giveOrFail(player, previous);
        }
        return true;
    }

    public boolean clear(Player player, int slotIndex) {
        if (!isUnlocked(player, slotIndex)) return false;
        ArmorVault vault = get(player);
        ArmorSet set = vault.getSlot(slotIndex);
        if (set == null || set.isEmpty()) return true;
        for (ItemStack piece : set.pieces()) {
            if (!ArmorSet.isAir(piece) && !giveOrFail(player, piece)) {
                player.sendMessage("§cInventory full — cannot withdraw the set.");
                return false;
            }
        }
        vault.clearSlot(slotIndex);
        repository.save(vault);
        player.sendMessage("§aWithdrawn armor set " + (slotIndex + 1) + ".");
        return true;
    }

    private boolean giveOrFail(Player player, ItemStack stack) {
        if (ArmorSet.isAir(stack)) return true;
        Map<Integer, ItemStack> overflow = player.getInventory().addItem(stack.clone());
        if (!overflow.isEmpty()) {
            overflow.values().forEach(s -> player.getWorld().dropItemNaturally(player.getLocation(), s));
        }
        return true;
    }

    private static ItemStack cloneOrNull(ItemStack s) {
        return ArmorSet.isAir(s) ? null : s.clone();
    }
}
