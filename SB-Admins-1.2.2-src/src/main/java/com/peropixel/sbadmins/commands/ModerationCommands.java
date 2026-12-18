package com.peropixel.sbadmins.commands;

import com.peropixel.sbadmins.SBAdmins;
import com.peropixel.sbadmins.moderation.ModerationManager;
import com.peropixel.sbadmins.tools.NickManager;
import com.peropixel.sbadmins.util.Text;
import com.peropixel.sbadmins.util.TimeUtil;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

public final class ModerationCommands implements CommandExecutor, TabCompleter {
    private final SBAdmins plugin;

    public ModerationCommands(SBAdmins plugin) { this.plugin = plugin; }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String cmd = command.getName().toLowerCase(Locale.ROOT);
        return switch (cmd) {
            case "kick" -> kick(sender, args);
            case "ban" -> ban(sender, args, 0);
            case "tempban" -> timedBan(sender, args);
            case "unban" -> unban(sender, args);
            case "mute" -> mute(sender, args, 0);
            case "tempmute" -> timedMute(sender, args);
            case "unmute" -> unmute(sender, args);
            case "warn" -> warn(sender, args);
            case "freeze" -> freeze(sender, args);
            case "unfreeze" -> unfreeze(sender, args);
            case "vanish" -> vanish(sender, args);
            case "unvanish" -> unvanish(sender, args);
            case "nick" -> nick(sender, args);
            case "invsee" -> invsee(sender, args);
            case "endersee" -> endersee(sender, args);
            case "staffchat" -> staffchat(sender, args);
            case "report" -> report(sender, args);
            case "reports" -> reports(sender, args);
            default -> true;
        };
    }

    private boolean kick(CommandSender sender, String[] args) {
        if (!perm(sender, "sbadmins.kick")) return true;
        if (args.length < 1) return usage(sender, "/kick <player> [reason]");
        Player target = Bukkit.getPlayerExact(args[0]);
        if (target == null) return msg(sender, false, "Player is not online.");
        return result(sender, plugin.moderation().kick(sender, target, join(args, 1)));
    }

    private boolean ban(CommandSender sender, String[] args, long duration) {
        if (!perm(sender, duration > 0 ? "sbadmins.tempban" : "sbadmins.ban")) return true;
        if (args.length < 1) return usage(sender, "/ban <player> [reason]");
        return result(sender, plugin.moderation().ban(sender, resolve(args[0]), join(args, 1), duration));
    }

    private boolean timedBan(CommandSender sender, String[] args) {
        if (!perm(sender, "sbadmins.tempban")) return true;
        if (args.length < 2) return usage(sender, "/tempban <player> <duration> [reason]");
        long dur = TimeUtil.parseDuration(args[1]);
        if (dur <= 0) return msg(sender, false, "Invalid duration. Example: 7d, 12h, 30m.");
        return result(sender, plugin.moderation().ban(sender, resolve(args[0]), join(args, 2), dur));
    }

    private boolean unban(CommandSender sender, String[] args) {
        if (!has(sender, "sbadmins.unban") && !has(sender, "sbadmins.ban")) {
            return msg(sender, false, "No permission.");
        }
        if (args.length < 1) return usage(sender, "/unban <player>");
        return result(sender, plugin.moderation().unban(sender, resolve(args[0])));
    }

    private boolean mute(CommandSender sender, String[] args, long duration) {
        if (!perm(sender, duration > 0 ? "sbadmins.tempmute" : "sbadmins.mute")) return true;
        if (args.length < 1) return usage(sender, "/mute <player> [reason]");
        return result(sender, plugin.moderation().mute(sender, resolve(args[0]), join(args, 1), duration));
    }

    private boolean timedMute(CommandSender sender, String[] args) {
        if (!perm(sender, "sbadmins.tempmute")) return true;
        if (args.length < 2) return usage(sender, "/tempmute <player> <duration> [reason]");
        long dur = TimeUtil.parseDuration(args[1]);
        if (dur <= 0) return msg(sender, false, "Invalid duration.");
        return result(sender, plugin.moderation().mute(sender, resolve(args[0]), join(args, 2), dur));
    }

    private boolean unmute(CommandSender sender, String[] args) {
        if (!has(sender, "sbadmins.unmute") && !has(sender, "sbadmins.mute")) {
            return msg(sender, false, "No permission.");
        }
        if (args.length < 1) return usage(sender, "/unmute <player>");
        return result(sender, plugin.moderation().unmute(sender, resolve(args[0])));
    }

    private boolean warn(CommandSender sender, String[] args) {
        if (!perm(sender, "sbadmins.warn")) return true;
        if (args.length < 1) return usage(sender, "/warn <player> [reason]");
        return result(sender, plugin.moderation().warn(sender, resolve(args[0]), join(args, 1)));
    }

    private boolean freeze(CommandSender sender, String[] args) {
        if (!perm(sender, "sbadmins.freeze")) return true;
        if (!(sender instanceof Player staff)) return msg(sender, false, "Players only.");
        if (args.length < 1) return usage(sender, "/freeze <player>");
        Player target = Bukkit.getPlayerExact(args[0]);
        if (target == null) return msg(sender, false, "Player is not online.");
        if (!plugin.staff().canManage(staff, target)) return msg(sender, false, "You cannot freeze that player.");
        plugin.freeze().toggle(staff, target);
        return true;
    }

    private boolean unfreeze(CommandSender sender, String[] args) {
        if (!perm(sender, "sbadmins.freeze")) return true;
        if (!(sender instanceof Player staff)) return msg(sender, false, "Players only.");
        if (args.length < 1) return usage(sender, "/unfreeze <player>");
        Player target = Bukkit.getPlayerExact(args[0]);
        if (target == null) return msg(sender, false, "Player is not online.");
        if (!plugin.staff().canManage(staff, target)) return msg(sender, false, "You cannot unfreeze that player.");
        if (!plugin.freeze().isFrozen(target.getUniqueId())) return msg(sender, false, "That player is not frozen.");
        plugin.freeze().unfreeze(staff, target);
        return true;
    }

    private boolean vanish(CommandSender sender, String[] args) {
        if (!perm(sender, "sbadmins.vanish")) return true;
        if (!(sender instanceof Player staff)) return msg(sender, false, "Players only.");
        Player target = staff;
        if (args.length >= 1) {
            target = Bukkit.getPlayerExact(args[0]);
            if (target == null) return msg(sender, false, "Player is not online.");
            if (!plugin.staff().canManage(staff, target)) return msg(sender, false, "You cannot vanish that player.");
        }
        plugin.vanish().toggle(target);
        if (!target.equals(staff)) staff.sendMessage(plugin.prefix() + Text.color("&7Toggled vanish for &f" + target.getName()));
        return true;
    }

    private boolean unvanish(CommandSender sender, String[] args) {
        if (!perm(sender, "sbadmins.vanish")) return true;
        if (!(sender instanceof Player staff)) return msg(sender, false, "Players only.");
        Player target = staff;
        if (args.length >= 1) {
            target = Bukkit.getPlayerExact(args[0]);
            if (target == null) return msg(sender, false, "Player is not online.");
            if (!plugin.staff().canManage(staff, target)) return msg(sender, false, "You cannot unvanish that player.");
        }
        if (!plugin.vanish().isVanished(target.getUniqueId())) return msg(sender, false, "That player is not vanished.");
        plugin.vanish().show(target);
        if (!target.equals(staff)) staff.sendMessage(plugin.prefix() + Text.color("&7Unvanished &f" + target.getName()));
        else staff.sendMessage(plugin.prefix() + Text.color("&7You are no longer vanished."));
        return true;
    }

    private boolean nick(CommandSender sender, String[] args) {
        if (!perm(sender, "sbadmins.nick")) return true;
        if (!(sender instanceof Player staff)) return msg(sender, false, "Players only.");
        if (args.length == 0) return usage(sender, "/nick <name|off>  or  /nick <player> <name|off>");
        Player target;
        String nick;
        if (args.length == 1) {
            if (!plugin.getConfig().getBoolean("nick.allow-self", true) && !staff.isOp()) {
                return msg(sender, false, "Self-nick is disabled.");
            }
            target = staff;
            nick = args[0];
        } else {
            target = Bukkit.getPlayerExact(args[0]);
            if (target == null) return msg(sender, false, "Player is not online.");
            if (!target.equals(staff)) {
                // Changing someone else's nickname is a staff action and follows the rank hierarchy.
                if (!has(sender, "sbadmins.nick.others") && !has(sender, "sbadmins.staff.manage")) {
                    return msg(sender, false, "You can only change your own nickname.");
                }
                if (!plugin.staff().canManage(staff, target)) return msg(sender, false, "You cannot nick that player.");
            }
            nick = args[1];
        }
        NickManager.Result r = plugin.nicks().set(staff, target, nick);
        return msg(sender, r.ok(), r.message());
    }

    private boolean invsee(CommandSender sender, String[] args) {
        if (!perm(sender, "sbadmins.invsee")) return true;
        if (!(sender instanceof Player staff)) return msg(sender, false, "Players only.");
        if (args.length < 1) return usage(sender, "/invsee <player>");
        Player target = Bukkit.getPlayerExact(args[0]);
        if (target == null) return msg(sender, false, "Player is not online.");
        plugin.inspect().invsee(staff, target);
        return true;
    }

    private boolean endersee(CommandSender sender, String[] args) {
        if (!perm(sender, "sbadmins.endersee")) return true;
        if (!(sender instanceof Player staff)) return msg(sender, false, "Players only.");
        if (args.length < 1) return usage(sender, "/endersee <player>");
        Player target = Bukkit.getPlayerExact(args[0]);
        if (target == null) return msg(sender, false, "Player is not online.");
        plugin.inspect().endersee(staff, target);
        return true;
    }

    private boolean staffchat(CommandSender sender, String[] args) {
        if (!perm(sender, "sbadmins.staffchat")) return true;
        if (!(sender instanceof Player staff)) return msg(sender, false, "Players only.");
        if (args.length == 0) {
            plugin.staffChat().toggle(staff);
            return true;
        }
        plugin.staffChat().send(staff, String.join(" ", args));
        return true;
    }

    private boolean report(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) return msg(sender, false, "Players only.");
        if (args.length < 2) return usage(sender, "/report <player> <reason>");
        OfflinePlayer target = resolve(args[0]);
        plugin.reports().file(player, target, join(args, 1));
        for (Player staff : Bukkit.getOnlinePlayers()) {
            if (plugin.perms().has(staff, "sbadmins.reports")) {
                staff.sendMessage(plugin.prefix() + Text.color("&eNew report on &f" + name(target)
                    + " &7by &f" + player.getName() + "&7: &f" + join(args, 1)));
            }
        }
        return msg(sender, true, "Report submitted.");
    }

    private boolean reports(CommandSender sender, String[] args) {
        if (!perm(sender, "sbadmins.reports")) return true;
        if (args.length >= 2 && args[0].equalsIgnoreCase("close")) {
            try {
                int id = Integer.parseInt(args[1]);
                boolean ok = plugin.reports().close(id);
                return msg(sender, ok, ok ? "Closed report #" + id : "No open report with that id.");
            } catch (NumberFormatException e) {
                return msg(sender, false, "Report id must be a number.");
            }
        }
        if (sender instanceof Player player) {
            com.peropixel.sbadmins.menus.ReportsMenu.open(plugin, player);
            return true;
        }
        plugin.reports().open().forEach(r ->
            sender.sendMessage(" #" + r.id() + " " + r.targetName() + " — " + r.reason()));
        return true;
    }

    private boolean has(CommandSender sender, String node) {
        if (!(sender instanceof Player player)) return true;
        return plugin.perms().has(player, node) || plugin.perms().has(player, "sbadmins.*") || player.isOp();
    }

    private boolean perm(CommandSender sender, String node) {
        if (has(sender, node)) return true;
        msg(sender, false, "No permission.");
        return false;
    }

    private boolean result(CommandSender sender, ModerationManager.Result r) {
        return msg(sender, r.ok(), r.message());
    }

    private boolean msg(CommandSender sender, boolean ok, String message) {
        sender.sendMessage(plugin.prefix() + Text.color((ok ? "&a" : "&c") + message));
        return true;
    }

    private boolean usage(CommandSender sender, String u) {
        sender.sendMessage(plugin.prefix() + Text.color("&cUsage: " + u));
        return true;
    }

    @SuppressWarnings("deprecation")
    private OfflinePlayer resolve(String name) {
        Player online = Bukkit.getPlayerExact(name);
        return online != null ? online : Bukkit.getOfflinePlayer(name);
    }

    private static String name(OfflinePlayer p) {
        return p.getName() == null ? p.getUniqueId().toString() : p.getName();
    }

    private static String join(String[] args, int from) {
        if (from >= args.length) return "";
        return String.join(" ", Arrays.copyOfRange(args, from, args.length));
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        String cmd = command.getName().toLowerCase(Locale.ROOT);
        String last = args.length == 0 ? "" : args[args.length - 1].toLowerCase(Locale.ROOT);
        if (cmd.equals("staffchat")) return List.of();
        if (args.length == 1) {
            if (cmd.equals("reports")) return startsWith(last, List.of("close"));
            List<String> names = new java.util.ArrayList<>();
            if (cmd.equals("nick")) names.add("off");
            // Vanished staff must not show up in tab completion for people who cannot see them.
            boolean seesVanished = !(sender instanceof Player p) || plugin.perms().has(p, "sbadmins.vanish");
            for (Player online : Bukkit.getOnlinePlayers()) {
                if (!seesVanished && plugin.vanish().isVanished(online.getUniqueId())) continue;
                names.add(online.getName());
            }
            return startsWith(last, names);
        }
        if (args.length == 2) {
            if (cmd.equals("tempban") || cmd.equals("tempmute")) {
                return startsWith(last, List.of("30m", "1h", "6h", "1d", "3d", "7d", "30d"));
            }
            if (cmd.equals("nick")) return startsWith(last, List.of("off"));
            if (cmd.equals("reports") && args[0].equalsIgnoreCase("close")) {
                List<String> ids = new java.util.ArrayList<>();
                plugin.reports().open().forEach(r -> ids.add(String.valueOf(r.id())));
                return startsWith(last, ids);
            }
        }
        return List.of();
    }

    private static List<String> startsWith(String prefix, List<String> options) {
        return options.stream()
            .filter(o -> o.toLowerCase(Locale.ROOT).startsWith(prefix))
            .collect(Collectors.toList());
    }
}
