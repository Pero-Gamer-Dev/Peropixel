package com.peropixel.sbadmins.tools;

import com.peropixel.sbadmins.SBAdmins;
import com.peropixel.sbadmins.staff.StaffProfile;
import com.peropixel.sbadmins.util.Text;
import org.bukkit.entity.Player;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

public final class NickManager {
    private static final Pattern VALID = Pattern.compile("^[A-Za-z0-9_]{3,16}$");
    private final SBAdmins plugin;
    private final Map<UUID, String> nicks = new ConcurrentHashMap<>();

    public NickManager(SBAdmins plugin) { this.plugin = plugin; }

    public void load(UUID uuid, String nick) {
        if (nick != null && !nick.isBlank()) nicks.put(uuid, nick);
    }

    public Map<UUID, String> snapshot() { return new ConcurrentHashMap<>(nicks); }

    public String get(UUID uuid) { return nicks.get(uuid); }

    public String displayName(Player player) {
        String nick = nicks.get(player.getUniqueId());
        return nick == null ? player.getName() : nick;
    }

    public Result set(Player staff, Player target, String nick) {
        if (nick == null || nick.equalsIgnoreCase("off") || nick.equalsIgnoreCase("reset") || nick.equalsIgnoreCase("clear")) {
            nicks.remove(target.getUniqueId());
            StaffProfile profile = plugin.staff().get(target.getUniqueId());
            if (profile != null) profile.setNick(null);
            plugin.store().saveState();
            plugin.store().saveStaff();
            plugin.chat().applyTab(target);
            target.displayName(Text.component(target.getName()));
            return Result.ok("Cleared nickname for " + target.getName() + ".");
        }
        if (!VALID.matcher(nick).matches()) {
            return Result.fail("Nickname must be 3-16 letters, digits, or underscore.");
        }
        int min = plugin.getConfig().getInt("nick.min-length", 3);
        int max = plugin.getConfig().getInt("nick.max-length", 16);
        if (nick.length() < min || nick.length() > max) {
            return Result.fail("Nickname length must be " + min + "-" + max + ".");
        }
        for (String blocked : plugin.getConfig().getStringList("nick.blocked")) {
            if (nick.equalsIgnoreCase(blocked)) return Result.fail("That nickname is blocked.");
        }
        Player holder = org.bukkit.Bukkit.getPlayerExact(nick);
        if (holder != null && !holder.getUniqueId().equals(target.getUniqueId())) {
            return Result.fail("That name belongs to a real player.");
        }
        nicks.put(target.getUniqueId(), nick);
        StaffProfile profile = plugin.staff().get(target.getUniqueId());
        if (profile != null) profile.setNick(nick);
        plugin.store().saveState();
        plugin.store().saveStaff();
        plugin.chat().applyTab(target);
        plugin.audit().log(staff, "NICK", target.getName(), nick, "");
        return Result.ok("Set nickname of " + target.getName() + " to " + nick + ".");
    }

    public void apply(Player player) {
        String nick = nicks.get(player.getUniqueId());
        if (nick != null) player.displayName(Text.component(nick));
    }

    public record Result(boolean ok, String message) {
        public static Result ok(String m) { return new Result(true, m); }
        public static Result fail(String m) { return new Result(false, m); }
    }
}
