package com.peropixel.sbadmins.tools;

import com.peropixel.sbadmins.SBAdmins;
import com.peropixel.sbadmins.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class FreezeManager {
    private final SBAdmins plugin;
    private final Set<UUID> frozen = ConcurrentHashMap.newKeySet();

    public FreezeManager(SBAdmins plugin) { this.plugin = plugin; }

    public boolean isFrozen(UUID uuid) { return frozen.contains(uuid); }

    public Set<UUID> frozen() { return Collections.unmodifiableSet(frozen); }

    public void mark(UUID uuid) { frozen.add(uuid); }

    public boolean toggle(Player staff, Player target) {
        if (isFrozen(target.getUniqueId())) {
            unfreeze(staff, target);
            return false;
        }
        freeze(staff, target);
        return true;
    }

    public void freeze(Player staff, Player target) {
        frozen.add(target.getUniqueId());
        plugin.store().saveState();
        target.setWalkSpeed(0f);
        target.setFlySpeed(0f);
        target.sendMessage(plugin.prefix() + Text.color("&cYou have been frozen by staff. Do not log out."));
        if (staff != null) {
            staff.sendMessage(plugin.prefix() + Text.color("&eFroze &f" + target.getName() + "&e."));
            plugin.audit().log(staff, "FREEZE", target.getName(), "", "");
        }
    }

    public void unfreeze(Player staff, Player target) {
        frozen.remove(target.getUniqueId());
        plugin.store().saveState();
        target.setWalkSpeed(0.2f);
        target.setFlySpeed(0.1f);
        target.sendMessage(plugin.prefix() + Text.color("&aYou have been unfrozen."));
        if (staff != null) {
            staff.sendMessage(plugin.prefix() + Text.color("&eUnfroze &f" + target.getName() + "&e."));
            plugin.audit().log(staff, "UNFREEZE", target.getName(), "", "");
        }
    }

    public boolean commandAllowed(Player player, String commandRoot) {
        if (!isFrozen(player.getUniqueId())) return true;
        if (!plugin.getConfig().getBoolean("moderation.freeze-deny-commands", true)) return true;
        String root = commandRoot.toLowerCase(Locale.ROOT);
        for (String allow : plugin.getConfig().getStringList("moderation.freeze-allowed-commands")) {
            if (root.equalsIgnoreCase(allow)) return true;
        }
        return false;
    }

    public void reapply(Player player) {
        if (!isFrozen(player.getUniqueId())) return;
        player.setWalkSpeed(0f);
        player.setFlySpeed(0f);
        player.sendMessage(plugin.prefix() + Text.color("&cYou are still frozen."));
    }

    public void quit(Player player) {
        if (isFrozen(player.getUniqueId())) {
            plugin.getLogger().warning(player.getName() + " logged out while frozen.");
            for (Player staff : Bukkit.getOnlinePlayers()) {
                if (plugin.perms().has(staff, "sbadmins.freeze")) {
                    staff.sendMessage(plugin.prefix() + Text.color("&c" + player.getName() + " logged out while frozen."));
                }
            }
        }
    }
}
