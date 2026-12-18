package com.peropixel.sbadmins.tools;

import com.peropixel.sbadmins.SBAdmins;
import com.peropixel.sbadmins.staff.StaffProfile;
import com.peropixel.sbadmins.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public final class VanishManager {
    private final SBAdmins plugin;
    private final Set<UUID> vanished = new HashSet<>();

    public VanishManager(SBAdmins plugin) { this.plugin = plugin; }

    public boolean isVanished(UUID uuid) { return vanished.contains(uuid); }

    public boolean toggle(Player player) {
        if (isVanished(player.getUniqueId())) {
            show(player);
            return false;
        }
        hide(player);
        return true;
    }

    public void hide(Player player) {
        vanished.add(player.getUniqueId());
        StaffProfile profile = plugin.staff().get(player.getUniqueId());
        if (profile != null) {
            profile.setVanish(true);
            plugin.store().saveStaff();
        }
        for (Player other : Bukkit.getOnlinePlayers()) {
            if (other.equals(player)) continue;
            if (plugin.staff().isStaff(other.getUniqueId()) && plugin.perms().has(other, "sbadmins.vanish")) continue;
            other.hidePlayer(plugin, player);
        }
        if (plugin.getConfig().getBoolean("vanish.flight", true)) {
            player.setAllowFlight(true);
            player.setFlying(true);
        }
        if (plugin.getConfig().getBoolean("vanish.night-vision", true)) {
            player.addPotionEffect(new PotionEffect(PotionEffectType.NIGHT_VISION, Integer.MAX_VALUE, 0, true, false, false));
        }
        if (plugin.getConfig().getBoolean("vanish.hide-from-tab", true)) {
            player.playerListName(Text.component(""));
        }
        player.sendMessage(plugin.prefix() + Text.color("&7You are now &avanished&7."));
        plugin.audit().log(player, "VANISH_ON", player.getName(), "", "");
    }

    public void show(Player player) {
        vanished.remove(player.getUniqueId());
        StaffProfile profile = plugin.staff().get(player.getUniqueId());
        if (profile != null) {
            profile.setVanish(false);
            plugin.store().saveStaff();
        }
        for (Player other : Bukkit.getOnlinePlayers()) {
            other.showPlayer(plugin, player);
        }
        player.removePotionEffect(PotionEffectType.NIGHT_VISION);
        plugin.chat().applyTab(player);
        player.sendMessage(plugin.prefix() + Text.color("&7You are now &cvisible&7."));
        plugin.audit().log(player, "VANISH_OFF", player.getName(), "", "");
    }

    public void applyForJoiner(Player joiner) {
        for (UUID id : vanished) {
            Player vanishedPlayer = Bukkit.getPlayer(id);
            if (vanishedPlayer == null) continue;
            if (plugin.staff().isStaff(joiner.getUniqueId()) && plugin.perms().has(joiner, "sbadmins.vanish")) {
                joiner.showPlayer(plugin, vanishedPlayer);
            } else {
                joiner.hidePlayer(plugin, vanishedPlayer);
            }
        }
        StaffProfile profile = plugin.staff().get(joiner.getUniqueId());
        if (profile != null && profile.vanish()) hide(joiner);
    }

    public void quit(Player player) {
        vanished.remove(player.getUniqueId());
    }
}
