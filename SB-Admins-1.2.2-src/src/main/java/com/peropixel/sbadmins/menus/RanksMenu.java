package com.peropixel.sbadmins.menus;

import com.peropixel.sbadmins.SBAdmins;
import com.peropixel.sbadmins.menu.MenuButton;
import com.peropixel.sbadmins.menu.MenuHolder;
import com.peropixel.sbadmins.rank.StaffRank;
import com.peropixel.sbadmins.util.ItemUtil;
import com.peropixel.sbadmins.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;

import java.util.List;

public final class RanksMenu {
    public static final String ID = "ranks";

    private RanksMenu() {}

    public static void open(SBAdmins plugin, Player player) {
        MenuHolder holder = new MenuHolder(ID);
        Inventory inv = Bukkit.createInventory(holder, 54, Text.component("&8Staff Ranks"));
        holder.setInventory(inv);
        for (int i = 0; i < 54; i++) inv.setItem(i, ItemUtil.pane(Material.BLACK_STAINED_GLASS_PANE));

        int slot = 10;
        for (StaffRank rank : plugin.ranks().sorted()) {
            while (slot % 9 == 8) slot += 2;
            if (slot >= 44) break;
            List<String> lore = List.of(
                "&7Weight: &f" + rank.weight(),
                "&7Prefix: " + Text.color(rank.prefix()) + rank.displayName(),
                "&7Inherits: &f" + (rank.inherits().isEmpty() ? "none" : String.join(", ", rank.inherits())),
                "&7Permissions: &f" + rank.permissions().size(),
                "",
                "&eClick to edit"
            );
            var icon = ItemUtil.named(materialFor(rank.weight()), Text.color(rank.nameColor()) + rank.displayName(), lore);
            String id = rank.id();
            holder.putButton(new MenuButton(slot, icon, p -> RankEditorMenu.open(plugin, p, id)));
            inv.setItem(slot, icon);
            slot++;
        }
        var back = ItemUtil.named(Material.ARROW, "&7Back", "&eReturn to panel");
        holder.putButton(new MenuButton(49, back, p -> StaffPanelMenu.open(plugin, p)));
        inv.setItem(49, back);
        player.openInventory(inv);
    }

    static Material materialFor(int weight) {
        if (weight >= 1000) return Material.NETHERITE_BLOCK;
        if (weight >= 800) return Material.DIAMOND_BLOCK;
        if (weight >= 600) return Material.GOLD_BLOCK;
        if (weight >= 400) return Material.IRON_BLOCK;
        if (weight >= 200) return Material.EMERALD_BLOCK;
        return Material.COAL_BLOCK;
    }
}
