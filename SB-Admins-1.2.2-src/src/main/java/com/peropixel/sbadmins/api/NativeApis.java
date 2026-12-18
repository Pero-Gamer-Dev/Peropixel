package com.peropixel.sbadmins.api;

import com.peropixel.sbadmins.SBAdmins;
import com.peropixel.sbadmins.perm.PlayerPermission;
import com.peropixel.sbadmins.rank.StaffRank;
import com.peropixel.sbadmins.util.Text;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.UUID;

public final class NativeApis implements StaffAPI, StaffRankAPI, PermissionAPI, ChatAPI {
    private final SBAdmins plugin;

    public NativeApis(SBAdmins plugin) { this.plugin = plugin; }

    @Override public boolean isStaff(UUID uuid) { return plugin.staff().isStaff(uuid); }
    @Override public String getStaffRank(UUID uuid) { return getRank(uuid); }
    @Override public int getStaffLevel(UUID uuid) { return getWeight(uuid); }
    @Override public boolean canModerate(UUID executor, UUID target) {
        OfflinePlayer exec = Bukkit.getOfflinePlayer(executor);
        Player online = exec.getPlayer();
        CommandSender sender = online != null ? online : Bukkit.getConsoleSender();
        return plugin.staff().canManage(sender, Bukkit.getOfflinePlayer(target));
    }
    @Override public boolean canExecute(UUID uuid, String permission) { return plugin.perms().has(uuid, permission); }
    @Override public boolean grantRank(UUID uuid, String rankId) { return setRank(uuid, rankId); }
    @Override public boolean canManage(CommandSender executor, UUID target) {
        return plugin.staff().canManage(executor, Bukkit.getOfflinePlayer(target));
    }

    @Override public String getRank(UUID uuid) {
        StaffRank r = plugin.staff().rankOf(uuid);
        return r == null ? null : r.id();
    }
    @Override public boolean setRank(UUID uuid, String rankId) {
        StaffRank rank = plugin.ranks().resolve(rankId);
        if (rank == null) return false;
        return plugin.staff().assign(Bukkit.getConsoleSender(), Bukkit.getOfflinePlayer(uuid), rank).ok();
    }
    @Override public boolean removeRank(UUID uuid) {
        return plugin.staff().remove(Bukkit.getConsoleSender(), Bukkit.getOfflinePlayer(uuid)).ok();
    }
    @Override public boolean promote(UUID uuid) {
        return plugin.staff().promote(Bukkit.getConsoleSender(), Bukkit.getOfflinePlayer(uuid)).ok();
    }
    @Override public boolean demote(UUID uuid) {
        return plugin.staff().demote(Bukkit.getConsoleSender(), Bukkit.getOfflinePlayer(uuid)).ok();
    }
    @Override public int getWeight(UUID uuid) { return plugin.staff().weightOf(uuid); }
    @Override public String getPrefix(UUID uuid) {
        StaffRank r = plugin.staff().rankOf(uuid);
        return r == null ? "" : Text.color(r.prefix());
    }
    @Override public String getSuffix(UUID uuid) {
        StaffRank r = plugin.staff().rankOf(uuid);
        return r == null ? "" : Text.color(r.suffix());
    }
    @Override public String getNameColor(UUID uuid) {
        StaffRank r = plugin.staff().rankOf(uuid);
        return r == null ? "" : Text.color(r.nameColor());
    }
    @Override public String getChatColor(UUID uuid) {
        StaffRank r = plugin.staff().rankOf(uuid);
        return r == null ? "" : Text.color(r.chatColor());
    }
    @Override public String getTabPrefix(UUID uuid) {
        StaffRank r = plugin.staff().rankOf(uuid);
        return r == null ? "" : Text.color(r.tabPrefix());
    }
    @Override public String getTabSuffix(UUID uuid) {
        StaffRank r = plugin.staff().rankOf(uuid);
        return r == null ? "" : Text.color(r.tabSuffix());
    }

    @Override public boolean hasPermission(UUID uuid, String permission) { return plugin.perms().has(uuid, permission); }
    @Override public void addPermission(UUID uuid, String permission) {
        plugin.perms().grant(uuid, permission, true, 0, "API");
    }
    @Override public void removePermission(UUID uuid, String permission) { plugin.perms().revoke(uuid, permission); }
    @Override public List<String> getPermissions(UUID uuid) { return getEffectivePermissions(uuid); }
    @Override public List<String> getEffectivePermissions(UUID uuid) { return plugin.perms().describe(uuid); }
    @Override public boolean hasTemporaryPermission(UUID uuid, String permission) {
        return getPermissionExpiration(uuid, permission) > 0;
    }
    @Override public long getPermissionExpiration(UUID uuid, String permission) {
        String n = permission == null ? "" : permission.toLowerCase();
        for (PlayerPermission p : plugin.perms().snapshot().getOrDefault(uuid, List.of())) {
            if (p.node().equals(n) && !p.expired()) return p.expiresAt();
        }
        return 0;
    }

    @Override public String getFormat(UUID uuid) {
        return plugin.getConfig().getString("chat.format", "{prefix}{name}{suffix}&7: &f{message}");
    }
    @Override public Component formatMessage(UUID uuid, String message) {
        Player player = Bukkit.getPlayer(uuid);
        if (player == null) return Text.component(message);
        return plugin.chat().formatChat(player, message);
    }
}
