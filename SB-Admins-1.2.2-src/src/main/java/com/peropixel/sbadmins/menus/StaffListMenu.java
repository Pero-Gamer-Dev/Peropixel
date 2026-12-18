package com.peropixel.sbadmins.menus;

import com.peropixel.sbadmins.SBAdmins;
import com.peropixel.sbadmins.menu.MenuButton;
import com.peropixel.sbadmins.menu.MenuHolder;
import com.peropixel.sbadmins.rank.StaffRank;
import com.peropixel.sbadmins.staff.StaffProfile;
import com.peropixel.sbadmins.util.ItemUtil;
import com.peropixel.sbadmins.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class StaffListMenu {
    public static final String ID = "staff_list";

    private StaffListMenu() {}

    public static void open(SBAdmins plugin, Player player) {
        openFiltered(plugin, player, null);
    }

    public static void openFiltered(SBAdmins plugin, Player player, String rankId) {
        MenuHolder holder = new MenuHolder(ID);
        Inventory inv = Bukkit.createInventory(holder, 54, Text.component("&8Staff"));
        holder.setInventory(inv);
        for (int i = 0; i < 54; i++) inv.setItem(i, ItemUtil.pane(Material.GRAY_STAINED_GLASS_PANE));

        List<StaffProfile> list = new ArrayList<>(plugin.staff().active());
        list.sort(Comparator.comparingInt((StaffProfile p) -> plugin.staff().weightOf(p.uuid())).reversed());
        int slot = 10;
        for (StaffProfile profile : list) {
            if (rankId != null && !rankId.equalsIgnoreCase(profile.rankId())) continue;
            while (slot % 9 == 8) slot += 2;
            if (slot >= 44) break;
            StaffRank rank = plugin.ranks().get(profile.rankId());
            boolean online = Bukkit.getPlayer(profile.uuid()) != null;
            var icon = ItemUtil.named(online ? Material.LIME_DYE : Material.GRAY_DYE,
                (rank == null ? "&7" : Text.color(rank.nameColor())) + profile.username(),
                "&7Rank: &f" + (rank == null ? profile.rankId() : rank.displayName()),
                "&7Weight: &f" + (rank == null ? 0 : rank.weight()),
                "&7Status: " + (online ? "&aONLINE" : "&8offline"),
                "",
                "&eClick to manage");
            holder.putButton(new MenuButton(slot, icon, p -> PlayerManageMenu.open(plugin, p, profile.uuid())));
            inv.setItem(slot, icon);
            slot++;
        }
        var back = ItemUtil.named(Material.ARROW, "&7Back", "&eReturn to panel");
        holder.putButton(new MenuButton(49, back, p -> StaffPanelMenu.open(plugin, p)));
        inv.setItem(49, back);
        player.openInventory(inv);
    }
}
