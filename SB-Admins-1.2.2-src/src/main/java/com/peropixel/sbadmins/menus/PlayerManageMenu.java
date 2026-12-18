package com.peropixel.sbadmins.menus;

import com.peropixel.sbadmins.SBAdmins;
import com.peropixel.sbadmins.menu.MenuButton;
import com.peropixel.sbadmins.menu.MenuHolder;
import com.peropixel.sbadmins.moderation.ModerationManager;
import com.peropixel.sbadmins.rank.StaffRank;
import com.peropixel.sbadmins.staff.StaffProfile;
import com.peropixel.sbadmins.util.ItemUtil;
import com.peropixel.sbadmins.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;

import java.util.UUID;

public final class PlayerManageMenu {
    public static final String ID = "player_manage";

    private PlayerManageMenu() {}

    public static void open(SBAdmins plugin, Player staff, UUID targetId) {
        OfflinePlayer target = Bukkit.getOfflinePlayer(targetId);
        StaffRank rank = plugin.staff().rankOf(targetId);
        StaffProfile profile = plugin.staff().get(targetId);
        MenuHolder holder = new MenuHolder(ID);
        holder.setContext(targetId.toString());
        Inventory inv = Bukkit.createInventory(holder, 54, Text.component("&8Manage " + name(target)));
        holder.setInventory(inv);
        for (int i = 0; i < 54; i++) inv.setItem(i, ItemUtil.pane(Material.GRAY_STAINED_GLASS_PANE));

        inv.setItem(4, ItemUtil.named(Material.PLAYER_HEAD, "&f" + name(target),
            "&7Rank: &f" + (rank == null ? "none" : rank.displayName()),
            "&7Weight: &f" + (rank == null ? 0 : rank.weight()),
            "&7Staff since: &f" + (profile == null ? "-" : profile.joinedAt()),
            plugin.freeze().isFrozen(targetId) ? "&bCurrently frozen" : "&7Not frozen"));

        put(inv, holder, 19, Material.EMERALD, "&aPromote", p -> {
            if (!plugin.perms().has(p, "sbadmins.staff.manage")) { deny(plugin, p); return; }
            var r = plugin.staff().promote(p, target);
            msg(plugin, p, r.ok(), r.message());
            open(plugin, p, targetId);
        }, "&7Raise one rank");
        put(inv, holder, 20, Material.REDSTONE, "&cDemote", p -> {
            if (!plugin.perms().has(p, "sbadmins.staff.manage")) { deny(plugin, p); return; }
            var r = plugin.staff().demote(p, target);
            msg(plugin, p, r.ok(), r.message());
            open(plugin, p, targetId);
        }, "&7Lower one rank");
        put(inv, holder, 21, Material.NAME_TAG, "&eChange Rank", p -> {
            p.closeInventory();
            p.sendMessage(Text.color("&7/admins give " + name(target) + " <rank>"));
        }, "&7Use /admins give");
        put(inv, holder, 22, Material.BARRIER, "&4Remove Staff", p -> {
            if (!plugin.perms().has(p, "sbadmins.staff.manage")) { deny(plugin, p); return; }
            var r = plugin.staff().remove(p, target);
            msg(plugin, p, r.ok(), r.message());
            StaffListMenu.open(plugin, p);
        }, "&cStrip staff rank");

        put(inv, holder, 24, Material.BOOK, "&dPermissions", p -> {
            p.closeInventory();
            p.sendMessage(plugin.prefix() + Text.color("&eEffective permissions for " + name(target) + ":"));
            plugin.perms().describe(targetId).forEach(n -> p.sendMessage(" §8- §f" + n));
        }, "&7Print effective nodes");

        Player online = target.getPlayer();
        if (online != null) {
            put(inv, holder, 28, Material.ICE, plugin.freeze().isFrozen(targetId) ? "&bUnfreeze" : "&bFreeze", p -> {
                if (!plugin.perms().has(p, "sbadmins.freeze")) { deny(plugin, p); return; }
                plugin.freeze().toggle(p, online);
                open(plugin, p, targetId);
            });
            put(inv, holder, 29, Material.ENDER_EYE, "&5Invsee", p -> {
                if (!plugin.perms().has(p, "sbadmins.invsee")) { deny(plugin, p); return; }
                plugin.inspect().invsee(p, online);
            });
            put(inv, holder, 30, Material.ENDER_CHEST, "&5Endersee", p -> {
                if (!plugin.perms().has(p, "sbadmins.endersee")) { deny(plugin, p); return; }
                plugin.inspect().endersee(p, online);
            });
            put(inv, holder, 31, Material.LEATHER_BOOTS, "&cKick", p -> {
                if (!plugin.perms().has(p, "sbadmins.kick")) { deny(plugin, p); return; }
                ModerationManager.Result r = plugin.moderation().kick(p, online, "Kicked from panel");
                msg(plugin, p, r.ok(), r.message());
            });
        }
        put(inv, holder, 32, Material.ANVIL, "&cBan", p -> {
            if (!plugin.perms().has(p, "sbadmins.ban")) { deny(plugin, p); return; }
            var r = plugin.moderation().ban(p, target, "Banned from panel", 0);
            msg(plugin, p, r.ok(), r.message());
        });
        put(inv, holder, 33, Material.PAPER, "&eWarn", p -> {
            if (!plugin.perms().has(p, "sbadmins.warn")) { deny(plugin, p); return; }
            var r = plugin.moderation().warn(p, target, "Warned from panel");
            msg(plugin, p, r.ok(), r.message());
        });
        put(inv, holder, 34, Material.MAP, "&7History", p -> {
            p.closeInventory();
            p.sendMessage(plugin.prefix() + Text.color("&ePunishment history for " + name(target) + ":"));
            plugin.moderation().history(targetId).forEach(pun ->
                p.sendMessage(" §8- §f" + pun.type() + " §7" + pun.reason() + " §8by " + pun.staff()));
        });

        put(inv, holder, 49, Material.ARROW, "&7Back", p -> StaffListMenu.open(plugin, p));
        staff.openInventory(inv);
    }

    private static void put(Inventory inv, MenuHolder holder, int slot, Material mat, String name,
                            java.util.function.Consumer<Player> action, String... lore) {
        var icon = ItemUtil.named(mat, name, lore);
        holder.putButton(new MenuButton(slot, icon, action));
        inv.setItem(slot, icon);
    }

    private static void msg(SBAdmins plugin, Player p, boolean ok, String m) {
        p.sendMessage(plugin.prefix() + Text.color((ok ? "&a" : "&c") + m));
    }

    private static void deny(SBAdmins plugin, Player p) {
        p.sendMessage(plugin.prefix() + Text.color("&cNo permission."));
    }

    private static String name(OfflinePlayer p) {
        return p.getName() == null ? p.getUniqueId().toString().substring(0, 8) : p.getName();
    }
}
