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

import java.util.ArrayList;
import java.util.List;

public final class RankEditorMenu {
    public static final String ID = "rank_editor";

    private RankEditorMenu() {}

    public static void open(SBAdmins plugin, Player player, String rankId) {
        StaffRank rank = plugin.ranks().get(rankId);
        if (rank == null) {
            player.sendMessage(plugin.prefix() + Text.color("&cUnknown rank."));
            return;
        }
        MenuHolder holder = new MenuHolder(ID);
        holder.setContext(rankId);
        Inventory inv = Bukkit.createInventory(holder, 54, Text.component("&8Edit: " + rank.displayName()));
        holder.setInventory(inv);
        for (int i = 0; i < 54; i++) inv.setItem(i, ItemUtil.pane(Material.GRAY_STAINED_GLASS_PANE));

        inv.setItem(4, ItemUtil.named(RanksMenu.materialFor(rank.weight()),
            Text.color(rank.nameColor()) + rank.displayName(),
            "&7ID: &f" + rank.id(),
            "&7Weight: &f" + rank.weight(),
            "&7Prefix: " + Text.color(rank.prefix()) + "Preview",
            "&7Suffix: " + (rank.suffix().isBlank() ? "&8None" : Text.color(rank.suffix())),
            "&7Inherits: &f" + (rank.inherits().isEmpty() ? "none" : String.join(", ", rank.inherits()))));

        List<String> permLore = new ArrayList<>();
        permLore.add("&7Click to print nodes");
        for (String p : rank.permissions()) permLore.add("&8- &f" + p);
        put(inv, holder, 20, Material.BOOK, "&ePermissions", p -> {
            p.closeInventory();
            p.sendMessage(plugin.prefix() + Text.color("&ePermissions for " + rank.displayName() + ":"));
            rank.permissions().forEach(n -> p.sendMessage(" §8- §f" + n));
            p.sendMessage(Text.color("&7/admins rank permission add " + rank.id() + " <node>"));
        }, permLore.toArray(String[]::new));

        put(inv, holder, 22, Material.NAME_TAG, "&bPrefix / Suffix", p -> {
            p.closeInventory();
            p.sendMessage(Text.color("&7/admins rank setprefix " + rank.id() + " <prefix>"));
            p.sendMessage(Text.color("&7/admins rank setsuffix " + rank.id() + " <suffix>"));
        }, "&7Prefix: " + Text.color(rank.prefix()) + "Aa",
            "&7Suffix: " + (rank.suffix().isBlank() ? "&8None" : Text.color(rank.suffix())));

        put(inv, holder, 24, Material.HOPPER, "&dInheritance", p -> {
            p.closeInventory();
            p.sendMessage(Text.color("&7/admins rank inherit " + rank.id() + " <parent>"));
        }, "&7Parents: &f" + (rank.inherits().isEmpty() ? "none" : String.join(", ", rank.inherits())));

        put(inv, holder, 30, Material.PLAYER_HEAD, "&aMembers", p -> StaffListMenu.openFiltered(plugin, p, rank.id()),
            "&7Staff assigned this rank");

        put(inv, holder, 32, Material.ANVIL, "&6Set Weight", p -> {
            p.closeInventory();
            p.sendMessage(Text.color("&7/admins rank setweight " + rank.id() + " <number>"));
        }, "&7Current: &f" + rank.weight());

        if (plugin.staff().canManageRank(player, rank) && plugin.perms().has(player, "sbadmins.rank.manage")) {
            put(inv, holder, 40, Material.TNT, "&cDelete Rank", p -> {
                if (plugin.ranks().delete(rank.id())) {
                    p.sendMessage(plugin.prefix() + Text.color("&cDeleted rank " + rank.id()));
                    RanksMenu.open(plugin, p);
                }
            }, "&cThis cannot be undone from the GUI.");
        }

        put(inv, holder, 49, Material.ARROW, "&7Back", p -> RanksMenu.open(plugin, p), "&eReturn");
        player.openInventory(inv);
    }

    private static void put(Inventory inv, MenuHolder holder, int slot, Material mat, String name,
                            java.util.function.Consumer<Player> action, String... lore) {
        var icon = ItemUtil.named(mat, name, lore);
        holder.putButton(new MenuButton(slot, icon, action));
        inv.setItem(slot, icon);
    }
}
