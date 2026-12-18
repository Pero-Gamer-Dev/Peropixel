package com.peropixel.sbadmins.chat;

import com.peropixel.sbadmins.SBAdmins;
import com.peropixel.sbadmins.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class StaffChat {
    private final SBAdmins plugin;
    private final Set<UUID> toggled = ConcurrentHashMap.newKeySet();

    public StaffChat(SBAdmins plugin) { this.plugin = plugin; }

    public boolean isToggled(UUID uuid) { return toggled.contains(uuid); }

    public boolean toggle(Player player) {
        if (toggled.remove(player.getUniqueId())) {
            player.sendMessage(plugin.prefix() + Text.color("&7Staff chat &cdisabled&7."));
            return false;
        }
        toggled.add(player.getUniqueId());
        player.sendMessage(plugin.prefix() + Text.color("&7Staff chat &aenabled&7."));
        return true;
    }

    public void send(Player player, String message) {
        var component = plugin.chat().formatStaffChat(player, message);
        for (Player other : Bukkit.getOnlinePlayers()) {
            if (plugin.perms().has(other, "sbadmins.staffchat") || plugin.staff().isStaff(other.getUniqueId())) {
                other.sendMessage(component);
            }
        }
        plugin.getLogger().info("[SC] " + player.getName() + ": " + message);
    }

    public void quit(UUID uuid) { toggled.remove(uuid); }
}
