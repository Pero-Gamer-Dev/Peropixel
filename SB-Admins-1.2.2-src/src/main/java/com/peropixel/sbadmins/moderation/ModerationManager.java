package com.peropixel.sbadmins.moderation;

import com.peropixel.sbadmins.SBAdmins;
import com.peropixel.sbadmins.util.Text;
import com.peropixel.sbadmins.util.TimeUtil;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;

public final class ModerationManager {
    private final SBAdmins plugin;
    private final List<Punishment> punishments = new CopyOnWriteArrayList<>();

    public ModerationManager(SBAdmins plugin) { this.plugin = plugin; }

    public void load(List<Punishment> data) {
        punishments.clear();
        punishments.addAll(data);
    }

    public List<Punishment> all() { return new ArrayList<>(punishments); }

    public List<Punishment> history(UUID target) {
        List<Punishment> out = new ArrayList<>();
        for (Punishment p : punishments) if (p.target().equals(target)) out.add(p);
        return out;
    }

    public Punishment active(UUID target, Punishment.Type type) {
        for (Punishment p : punishments) {
            if (p.active() && p.target().equals(target) && p.type() == type) return p;
        }
        return null;
    }

    public Punishment activeBan(UUID target) {
        Punishment perm = active(target, Punishment.Type.BAN);
        if (perm != null) return perm;
        return active(target, Punishment.Type.TEMPBAN);
    }

    public Punishment activeMute(UUID target) {
        Punishment perm = active(target, Punishment.Type.MUTE);
        if (perm != null) return perm;
        return active(target, Punishment.Type.TEMPMUTE);
    }

    public int warnCount(UUID target) {
        int n = 0;
        for (Punishment p : punishments) if (p.target().equals(target) && p.type() == Punishment.Type.WARN) n++;
        return n;
    }

    public Result kick(CommandSender staff, Player target, String reason) {
        if (!plugin.staff().canManage(staff, target)) return Result.fail("You cannot moderate that player.");
        String r = reason(reason, "moderation.default-kick-reason");
        add(target, Punishment.Type.KICK, r, staff, 0);
        plugin.audit().log(staff, "KICK", target.getName(), r, "");
        target.kick(Text.component("&cKicked&7: &f" + r));
        return Result.ok("Kicked " + target.getName() + ".");
    }

    public Result ban(CommandSender staff, OfflinePlayer target, String reason, long durationMs) {
        if (!plugin.staff().canManage(staff, target)) return Result.fail("You cannot moderate that player.");
        String r = reason(reason, "moderation.default-ban-reason");
        Punishment.Type type = durationMs > 0 ? Punishment.Type.TEMPBAN : Punishment.Type.BAN;
        long exp = durationMs > 0 ? System.currentTimeMillis() + durationMs : 0;
        deactivate(target.getUniqueId(), Punishment.Type.BAN);
        deactivate(target.getUniqueId(), Punishment.Type.TEMPBAN);
        add(target, type, r, staff, exp);
        plugin.audit().log(staff, type.name(), name(target), r,
            durationMs > 0 ? TimeUtil.formatRemaining(exp) : "permanent");
        Player online = target.getPlayer();
        if (online != null) {
            String extra = durationMs > 0 ? "&7Expires: &f" + TimeUtil.formatRemaining(exp) : "&7This ban is permanent.";
            online.kick(Text.component("&cBanned&7: &f" + r + "\n" + extra));
        }
        return Result.ok("Banned " + name(target) + (durationMs > 0 ? " for " + TimeUtil.formatRemaining(exp) : " permanently") + ".");
    }

    public Result unban(CommandSender staff, OfflinePlayer target) {
        boolean any = deactivate(target.getUniqueId(), Punishment.Type.BAN)
            | deactivate(target.getUniqueId(), Punishment.Type.TEMPBAN);
        if (!any) return Result.fail(name(target) + " is not banned.");
        plugin.store().savePunishments();
        plugin.audit().log(staff, "UNBAN", name(target), "", "");
        return Result.ok("Unbanned " + name(target) + ".");
    }

    public Result mute(CommandSender staff, OfflinePlayer target, String reason, long durationMs) {
        if (!plugin.staff().canManage(staff, target)) return Result.fail("You cannot moderate that player.");
        String r = reason(reason, "moderation.default-mute-reason");
        Punishment.Type type = durationMs > 0 ? Punishment.Type.TEMPMUTE : Punishment.Type.MUTE;
        long exp = durationMs > 0 ? System.currentTimeMillis() + durationMs : 0;
        deactivate(target.getUniqueId(), Punishment.Type.MUTE);
        deactivate(target.getUniqueId(), Punishment.Type.TEMPMUTE);
        add(target, type, r, staff, exp);
        plugin.audit().log(staff, type.name(), name(target), r,
            durationMs > 0 ? TimeUtil.formatRemaining(exp) : "permanent");
        Player online = target.getPlayer();
        if (online != null) {
            online.sendMessage(plugin.prefix() + Text.color("&cYou have been muted: &f" + r
                + (durationMs > 0 ? " &7(" + TimeUtil.formatRemaining(exp) + ")" : "")));
        }
        return Result.ok("Muted " + name(target) + (durationMs > 0 ? " for " + TimeUtil.formatRemaining(exp) : "") + ".");
    }

    public Result unmute(CommandSender staff, OfflinePlayer target) {
        boolean any = deactivate(target.getUniqueId(), Punishment.Type.MUTE)
            | deactivate(target.getUniqueId(), Punishment.Type.TEMPMUTE);
        if (!any) return Result.fail(name(target) + " is not muted.");
        plugin.store().savePunishments();
        plugin.audit().log(staff, "UNMUTE", name(target), "", "");
        Player online = target.getPlayer();
        if (online != null) online.sendMessage(plugin.prefix() + Text.color("&aYou have been unmuted."));
        return Result.ok("Unmuted " + name(target) + ".");
    }

    public Result warn(CommandSender staff, OfflinePlayer target, String reason) {
        if (!plugin.staff().canManage(staff, target)) return Result.fail("You cannot moderate that player.");
        String r = reason(reason, "moderation.default-warn-reason");
        add(target, Punishment.Type.WARN, r, staff, 0);
        plugin.audit().log(staff, "WARN", name(target), r, "");
        Player online = target.getPlayer();
        int warns = warnCount(target.getUniqueId());
        if (online != null) {
            online.sendMessage(plugin.prefix() + Text.color("&eYou have been warned: &f" + r
                + " &7(" + warns + " total)"));
        }
        int max = plugin.getConfig().getInt("moderation.max-warns-before-tempban", 5);
        if (max > 0 && warns >= max) {
            long dur = TimeUtil.parseDuration(plugin.getConfig().getString("moderation.auto-tempban-duration", "7d"));
            if (dur > 0) ban(staff, target, "Automatic: reached " + warns + " warnings", dur);
        }
        return Result.ok("Warned " + name(target) + " (" + warns + " total).");
    }

    public void tick() {
        boolean dirty = false;
        for (Punishment p : punishments) {
            if (p.active() && p.expired()) {
                p.setActive(false);
                dirty = true;
            }
        }
        if (dirty) plugin.store().savePunishments();
    }

    private void add(OfflinePlayer target, Punishment.Type type, String reason, CommandSender staff, long expires) {
        punishments.add(new Punishment(
            UUID.randomUUID(),
            target.getUniqueId(),
            name(target),
            type,
            reason,
            staff instanceof Player p ? p.getName() : "CONSOLE",
            System.currentTimeMillis(),
            expires,
            true
        ));
        plugin.store().savePunishments();
    }

    private boolean deactivate(UUID target, Punishment.Type type) {
        boolean any = false;
        for (Punishment p : punishments) {
            if (p.target().equals(target) && p.type() == type && p.active()) {
                p.setActive(false);
                any = true;
            }
        }
        return any;
    }

    private String reason(String given, String cfg) {
        if (given != null && !given.isBlank()) return given;
        return plugin.getConfig().getString(cfg, "No reason specified");
    }

    private static String name(OfflinePlayer p) {
        return p.getName() == null ? p.getUniqueId().toString() : p.getName();
    }

    public record Result(boolean ok, String message) {
        public static Result ok(String m) { return new Result(true, m); }
        public static Result fail(String m) { return new Result(false, m); }
    }
}
