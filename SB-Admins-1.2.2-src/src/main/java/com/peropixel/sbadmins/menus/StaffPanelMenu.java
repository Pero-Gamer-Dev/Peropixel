package com.peropixel.sbadmins.menus;

import com.peropixel.sbadmins.SBAdmins;
import com.peropixel.sbadmins.menu.MenuButton;
import com.peropixel.sbadmins.menu.MenuHolder;
import com.peropixel.sbadmins.util.ItemUtil;
import com.peropixel.sbadmins.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;

public final class StaffPanelMenu {
    public static final String ID = "staff_panel";

    private StaffPanelMenu() {}

    public static void open(SBAdmins plugin, Player player) {
        MenuHolder holder = new MenuHolder(ID);
        Inventory inv = Bukkit.createInventory(holder, 54, Text.component("&8🛡 Staff Panel"));
        holder.setInventory(inv);
        for (int i = 0; i < 54; i++) inv.setItem(i, ItemUtil.pane(Material.GRAY_STAINED_GLASS_PANE));

        put(inv, holder, 10, Material.PLAYER_HEAD, "&bStaff",
            player2 -> StaffListMenu.open(plugin, player2),
            "&7Online and stored staff", "&eClick to view");
        put(inv, holder, 12, Material.COMPASS, "&ePlayers",
            player2 -> PlayerListMenu.open(plugin, player2),
            "&7Online player tools", "&eClick to view");
        put(inv, holder, 14, Material.WRITABLE_BOOK, "&cReports",
            player2 -> ReportsMenu.open(plugin, player2),
            "&7Open reports: &f" + plugin.reports().open().size(), "&eClick to view");
        put(inv, holder, 16, Material.IRON_BARS, "&6Punishments",
            player2 -> player2.sendMessage(plugin.prefix() + Text.color("&7Use /admins info <player> or /ban|/mute|/warn.")),
            "&7Kick, ban, mute, warn", "&7Commands: /ban /mute /warn");
        put(inv, holder, 28, Material.PACKED_ICE, "&bModeration Tools",
            player2 -> player2.sendMessage(plugin.prefix() + Text.color("&7/freeze /vanish /invsee /endersee /nick")),
            "&7Freeze, vanish, inspect");
        put(inv, holder, 30, Material.COMMAND_BLOCK, "&dRanks & Permissions",
            player2 -> RanksMenu.open(plugin, player2),
            "&7Edit native ranks", "&eClick to open");
        put(inv, holder, 32, Material.PAPER, "&7Audit Logs",
            player2 -> {
                player2.closeInventory();
                player2.sendMessage(plugin.prefix() + Text.color("&eRecent audit logs:"));
                plugin.audit().formatRecent(15).forEach(player2::sendMessage);
            },
            "&7Last staff actions", "&eClick to print");
        put(inv, holder, 34, Material.REDSTONE, "&cSettings",
            player2 -> player2.sendMessage(plugin.prefix() + Text.color("&7Edit config.yml then /admins reload")),
            "&7Reload with /admins reload");
        put(inv, holder, 49, Material.BARRIER, "&cClose", Player::closeInventory, "&7Close panel");
        player.openInventory(inv);
    }

    private static void put(Inventory inv, MenuHolder holder, int slot, Material mat, String name,
                            java.util.function.Consumer<Player> action, String... lore) {
        var icon = ItemUtil.named(mat, name, lore);
        holder.putButton(new MenuButton(slot, icon, action));
        inv.setItem(slot, icon);
    }
}
