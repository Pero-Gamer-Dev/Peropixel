package com.peropixel.sbmenus.menus;

import com.peropixel.sbmenus.SBMenus;
import com.peropixel.sbmenus.armorvault.ArmorSet;
import com.peropixel.sbmenus.armorvault.ArmorVault;
import com.peropixel.sbmenus.armorvault.ArmorVaultManager;
import com.peropixel.sbmenus.menu.MenuHolder;
import com.peropixel.sbmenus.util.ItemUtil;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

public final class ArmorVaultMenu {
    public static final String ID = "vault";
    private static final int[] SLOTS = {11, 12, 13, 14, 15};

    private final SBMenus plugin;
    public ArmorVaultMenu(SBMenus plugin) { this.plugin = plugin; }

    public void open(Player player) {
        MenuHolder holder = new MenuHolder(ID);
        Inventory inv = Bukkit.createInventory(holder, 27, ItemUtil.color("&6✦ Armor Vault"));
        holder.setInventory(inv);
        for (int i = 0; i < 27; i++) inv.setItem(i, ItemUtil.pane(Material.ORANGE_STAINED_GLASS_PANE));

        ArmorVaultManager mgr = plugin.getVaultManager();
        ArmorVault vault = mgr.get(player);
        int level = plugin.getIntegrations().getCollectionLevel(player);
        int max = mgr.maxSlots();

        for (int i = 0; i < Math.min(max, SLOTS.length); i++) {
            boolean unlocked = mgr.isUnlocked(player, i);
            int req = mgr.requiredLevel(i);
            ArmorSet set = vault.getSlot(i);
            if (!unlocked) {
                inv.setItem(SLOTS[i], ItemUtil.named(Material.IRON_BARS, "&cLOCKED",
                    List.of(
                        "&7Requires Collection Level &e" + req,
                        "&7Your Collection Level: &f" + level,
                        "&e" + Math.min(level, req) + " / " + req
                    )));
                continue;
            }
            if (set == null || set.isEmpty()) {
                inv.setItem(SLOTS[i], ItemUtil.named(Material.ARMOR_STAND, "&aEmpty Armor Slot",
                    List.of(
                        "&7Slot " + (i + 1),
                        "",
                        "&eLeft-click &7while wearing armor to store",
                        "&eShift-click &7does the same"
                    )));
            } else {
                Material icon = firstArmorIcon(set);
                List<String> lore = new ArrayList<>();
                lore.add("&7Slot " + (i + 1) + (set.getName() == null || set.getName().isBlank() ? "" : " &8- &f" + set.getName()));
                lore.add("&7Pieces: &f" + set.pieceCount() + "/4");
                lore.add("");
                lore.add("&eLeft-click &7to equip (swap safely)");
                lore.add("&cRight-click &7to withdraw to inventory");
                inv.setItem(SLOTS[i], ItemUtil.named(icon, "&6Set " + (i + 1), lore));
            }
        }
        inv.setItem(22, ItemUtil.named(Material.ARROW, "&e← Back", List.of("&7Return to Skyblock Menu")));
        player.openInventory(inv);
    }

    public void click(Player player, int rawSlot, ClickType type, ItemStack cursor) {
        if (rawSlot == 22) { plugin.getMenuManager().open(player, "main"); return; }
        int index = -1;
        for (int i = 0; i < SLOTS.length; i++) if (SLOTS[i] == rawSlot) { index = i; break; }
        if (index < 0) return;

        ArmorVaultManager mgr = plugin.getVaultManager();
        if (!mgr.isUnlocked(player, index)) {
            int req = mgr.requiredLevel(index);
            int level = plugin.getIntegrations().getCollectionLevel(player);
            player.sendMessage("§cArmor Slot Locked");
            player.sendMessage("§7Reach Collection Level §e" + req + " §7to unlock this slot.");
            player.sendMessage("§7Your Collection Level: §f" + level + " §8(§e" + Math.min(level, req) + " / " + req + "§8)");
            return;
        }
        ArmorSet set = mgr.get(player).getSlot(index);
        boolean empty = set == null || set.isEmpty();
        if (empty) {
            mgr.storeWorn(player, index);
        } else if (type.isRightClick()) {
            mgr.clear(player, index);
        } else {
            mgr.equip(player, index);
        }
        open(player);
    }

    private static Material firstArmorIcon(ArmorSet set) {
        for (ItemStack s : set.pieces()) {
            if (!ArmorSet.isAir(s)) return s.getType();
        }
        return Material.IRON_CHESTPLATE;
    }
}
