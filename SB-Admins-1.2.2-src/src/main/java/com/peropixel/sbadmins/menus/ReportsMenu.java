package com.peropixel.sbadmins.menus;

import com.peropixel.sbadmins.SBAdmins;
import com.peropixel.sbadmins.menu.MenuButton;
import com.peropixel.sbadmins.menu.MenuHolder;
import com.peropixel.sbadmins.moderation.Report;
import com.peropixel.sbadmins.util.ItemUtil;
import com.peropixel.sbadmins.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;

public final class ReportsMenu {
    public static final String ID = "reports";

    private ReportsMenu() {}

    public static void open(SBAdmins plugin, Player player) {
        MenuHolder holder = new MenuHolder(ID);
        Inventory inv = Bukkit.createInventory(holder, 54, Text.component("&8Reports"));
        holder.setInventory(inv);
        for (int i = 0; i < 54; i++) inv.setItem(i, ItemUtil.pane(Material.GRAY_STAINED_GLASS_PANE));
        int slot = 10;
        for (Report r : plugin.reports().open()) {
            while (slot % 9 == 8) slot += 2;
            if (slot >= 44) break;
            var icon = ItemUtil.named(Material.PAPER, "&e#" + r.id() + " &f" + r.targetName(),
                "&7From: &f" + r.reporterName(),
                "&7Reason: &f" + r.reason(),
                "",
                "&eClick to close");
            int id = r.id();
            holder.putButton(new MenuButton(slot, icon, p -> {
                if (!plugin.perms().has(p, "sbadmins.reports")) {
                    p.sendMessage(plugin.prefix() + Text.color("&cNo permission."));
                    return;
                }
                plugin.reports().close(id);
                plugin.audit().log(p, "REPORT_CLOSE", "#" + id, "", "");
                open(plugin, p);
            }));
            inv.setItem(slot, icon);
            slot++;
        }
        var back = ItemUtil.named(Material.ARROW, "&7Back", "&eReturn to panel");
        holder.putButton(new MenuButton(49, back, p -> StaffPanelMenu.open(plugin, p)));
        inv.setItem(49, back);
        player.openInventory(inv);
    }
}
