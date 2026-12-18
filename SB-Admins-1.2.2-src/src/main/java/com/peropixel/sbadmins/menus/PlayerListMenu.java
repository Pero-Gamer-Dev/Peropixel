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

public final class PlayerListMenu {
    public static final String ID = "player_list";

    private PlayerListMenu() {}

    public static void open(SBAdmins plugin, Player player) {
        MenuHolder holder = new MenuHolder(ID);
        Inventory inv = Bukkit.createInventory(holder, 54, Text.component("&8Online Players"));
        holder.setInventory(inv);
        for (int i = 0; i < 54; i++) inv.setItem(i, ItemUtil.pane(Material.GRAY_STAINED_GLASS_PANE));
        int slot = 10;
        for (Player other : Bukkit.getOnlinePlayers()) {
            if (plugin.vanish().isVanished(other.getUniqueId()) && !plugin.perms().has(player, "sbadmins.vanish")) continue;
            while (slot % 9 == 8) slot += 2;
            if (slot >= 44) break;
            StaffRank rank = plugin.staff().rankOf(other.getUniqueId());
            var icon = ItemUtil.named(Material.PLAYER_HEAD,
                (rank == null ? "&f" : Text.color(rank.nameColor())) + other.getName(),
                "&7UUID: &8" + other.getUniqueId(),
                "&7Rank: &f" + (rank == null ? "none" : rank.displayName()),
                plugin.freeze().isFrozen(other.getUniqueId()) ? "&bFROZEN" : "&7Not frozen",
                "",
                "&eClick to manage");
            holder.putButton(new MenuButton(slot, icon, p -> PlayerManageMenu.open(plugin, p, other.getUniqueId())));
            inv.setItem(slot, icon);
            slot++;
        }
        var back = ItemUtil.named(Material.ARROW, "&7Back", "&eReturn to panel");
        holder.putButton(new MenuButton(49, back, p -> StaffPanelMenu.open(plugin, p)));
        inv.setItem(49, back);
        player.openInventory(inv);
    }
}
