package com.peropixel.sbmenus.item;

import com.peropixel.sbmenus.SBMenus;
import com.peropixel.sbmenus.util.ItemUtil;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.List;

public final class NetherStarManager {

    private final SBMenus plugin;
    private final NamespacedKey flagKey;
    private final NamespacedKey typeKey;

    public NetherStarManager(SBMenus plugin) {
        this.plugin = plugin;
        this.flagKey = new NamespacedKey(plugin, "item");
        this.typeKey = new NamespacedKey(plugin, "item_type");
    }

    public ItemStack create() {
        Material mat = Material.matchMaterial(plugin.getConfig().getString("menu-item.material", "NETHER_STAR"));
        if (mat == null) mat = Material.NETHER_STAR;
        String name = plugin.getConfig().getString("menu-item.name", "&b✦ Skyblock Menu");
        List<String> lore = plugin.getConfig().getStringList("menu-item.lore");
        ItemStack stack = ItemUtil.named(mat, name, lore);
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.getPersistentDataContainer().set(flagKey, PersistentDataType.BYTE, (byte) 1);
            meta.getPersistentDataContainer().set(typeKey, PersistentDataType.STRING, "SKYBLOCK_MENU");
            stack.setItemMeta(meta);
        }
        return stack;
    }

    public boolean isMenuItem(ItemStack stack) {
        if (stack == null || !stack.hasItemMeta()) return false;
        Byte flag = stack.getItemMeta().getPersistentDataContainer().get(flagKey, PersistentDataType.BYTE);
        return flag != null && flag == 1;
    }

    public boolean hasMenuItem(Player player) {
        for (ItemStack s : player.getInventory().getContents()) {
            if (isMenuItem(s)) return true;
        }
        return isMenuItem(player.getInventory().getItemInOffHand());
    }

    public void give(Player player) {
        if (!plugin.getConfig().getBoolean("menu-item.enabled", true)) return;
        if (plugin.getConfig().getBoolean("menu-item.unique", true) && hasMenuItem(player)) return;
        ItemStack item = create();
        String mode = plugin.getConfig().getString("menu-item.slot-mode", "AUTO_RESTORE");
        int slot = plugin.getConfig().getInt("menu-item.slot", 8);
        PlayerInventory inv = player.getInventory();
        if ("FIXED_SLOT".equalsIgnoreCase(mode) || "AUTO_RESTORE".equalsIgnoreCase(mode)) {
            ItemStack existing = inv.getItem(slot);
            if (existing == null || existing.getType().isAir() || isMenuItem(existing)) {
                inv.setItem(slot, item);
                return;
            }
        }
        if (inv.firstEmpty() != -1) inv.addItem(item);
        else player.getWorld().dropItemNaturally(player.getLocation(), item);
    }

    public void remove(Player player) {
        PlayerInventory inv = player.getInventory();
        ItemStack[] contents = inv.getContents();
        for (int i = 0; i < contents.length; i++) {
            if (isMenuItem(contents[i])) inv.setItem(i, null);
        }
        if (isMenuItem(inv.getItemInOffHand())) inv.setItemInOffHand(null);
    }

    public void restoreIfMissing(Player player) {
        if (!plugin.getConfig().getBoolean("menu-item.enabled", true)) return;
        if (!plugin.getConfig().getBoolean("menu-item.give-on-join", true)) return;
        if (hasMenuItem(player)) return;
        give(player);
    }
}
