package com.peropixel.sbadmins.commands;

import com.peropixel.sbadmins.SBAdmins;
import com.peropixel.sbadmins.menus.PlayerManageMenu;
import com.peropixel.sbadmins.menus.RanksMenu;
import com.peropixel.sbadmins.menus.StaffPanelMenu;
import com.peropixel.sbadmins.rank.StaffRank;
import com.peropixel.sbadmins.staff.StaffManager;
import com.peropixel.sbadmins.staff.StaffProfile;
import com.peropixel.sbadmins.util.Text;
import com.peropixel.sbadmins.util.TimeUtil;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public final class AdminsCommand implements CommandExecutor, TabCompleter {
    private final SBAdmins plugin;

    public AdminsCommand(SBAdmins plugin) { this.plugin = plugin; }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            if (sender instanceof Player player && plugin.perms().has(player, "sbadmins.panel")) {
                StaffPanelMenu.open(plugin, player);
                return true;
            }
            return help(sender);
        }
        String sub = args[0].toLowerCase(Locale.ROOT);
        return switch (sub) {
            case "help" -> help(sender);
            case "panel" -> panel(sender);
            case "list" -> list(sender);
            case "online" -> online(sender);
            case "info" -> info(sender, args);
            case "give" -> give(sender, args);
            case "setup" -> setup(sender, args);
            case "remove" -> remove(sender, args);
            case "promote" -> promote(sender, args);
            case "demote" -> demote(sender, args);
            case "rank" -> rank(sender, args);
            case "permission", "permissions", "perm" -> permission(sender, args);
            case "reload" -> reload(sender);
            case "debug" -> debug(sender);
            case "logs" -> logs(sender);
            default -> help(sender);
        };
    }

    private boolean panel(CommandSender sender) {
        if (!(sender instanceof Player player)) return msg(sender, false, "Players only.");
        if (!check(player, "sbadmins.panel")) return true;
        StaffPanelMenu.open(plugin, player);
        return true;
    }

    private boolean list(CommandSender sender) {
        if (!check(sender, "sbadmins.use")) return true;
        sender.sendMessage(plugin.prefix() + Text.color("&eStaff roster:"));
        for (StaffProfile p : plugin.staff().active()) {
            StaffRank r = plugin.ranks().get(p.rankId());
            boolean on = Bukkit.getPlayer(p.uuid()) != null;
            sender.sendMessage(Text.color(" &8- " + (on ? "&a" : "&7") + p.username()
                + " &8[" + (r == null ? p.rankId() : r.displayName()) + "&8]"));
        }
        return true;
    }

    private boolean online(CommandSender sender) {
        if (!check(sender, "sbadmins.use")) return true;
        sender.sendMessage(plugin.prefix() + Text.color("&eOnline staff:"));
        for (StaffProfile p : plugin.staff().onlineStaff()) {
            if (plugin.vanish().isVanished(p.uuid()) && sender instanceof Player viewer
                && !plugin.perms().has(viewer, "sbadmins.vanish")) continue;
            StaffRank r = plugin.ranks().get(p.rankId());
            sender.sendMessage(Text.color(" &a- " + p.username() + " &8["
                + (r == null ? p.rankId() : r.displayName()) + "&8]"));
        }
        return true;
    }

    private boolean info(CommandSender sender, String[] args) {
        if (!check(sender, "sbadmins.use")) return true;
        if (args.length < 2) return usage(sender, "/admins info <player>");
        OfflinePlayer target = resolve(args[1]);
        StaffProfile profile = plugin.staff().get(target.getUniqueId());
        StaffRank rank = plugin.staff().rankOf(target.getUniqueId());
        sender.sendMessage(plugin.prefix() + Text.color("&eProfile &f" + name(target)));
        sender.sendMessage(Text.color(" &7UUID: &f" + target.getUniqueId()));
        sender.sendMessage(Text.color(" &7Staff: " + (profile != null && profile.active() ? "&ayes" : "&cno")));
        sender.sendMessage(Text.color(" &7Rank: &f" + (rank == null ? "none" : rank.displayName() + " &8(" + rank.weight() + ")")));
        sender.sendMessage(Text.color(" &7Warns: &f" + plugin.moderation().warnCount(target.getUniqueId())));
        PunishmentLine(sender, target);
        if (sender instanceof Player player && plugin.perms().has(player, "sbadmins.panel")) {
            PlayerManageMenu.open(plugin, player, target.getUniqueId());
        }
        return true;
    }

    private void PunishmentLine(CommandSender sender, OfflinePlayer target) {
        var ban = plugin.moderation().activeBan(target.getUniqueId());
        var mute = plugin.moderation().activeMute(target.getUniqueId());
        sender.sendMessage(Text.color(" &7Ban: " + (ban == null ? "&anone" : "&c" + ban.reason())));
        sender.sendMessage(Text.color(" &7Mute: " + (mute == null ? "&anone" : "&c" + mute.reason())));
    }

    private boolean give(CommandSender sender, String[] args) {
        if (!check(sender, "sbadmins.staff.manage") && !checkSilent(sender, "sbadmins.rank.manage")) {
            return msg(sender, false, "No permission (need sbadmins.staff.manage or sbadmins.rank.manage).");
        }
        if (args.length < 3) return usage(sender, "/admins give <player> <rank>");
        OfflinePlayer target = resolve(args[1]);
        if (target == null || (target.getName() == null && !target.hasPlayedBefore())) {
            return msg(sender, false, "Player '" + args[1] + "' not found. They must have joined once.");
        }
        StaffRank rank = plugin.ranks().resolve(args[2]);
        if (rank == null) {
            sender.sendMessage(plugin.prefix() + Text.color("&cUnknown rank '&f" + args[2] + "&c'."));
            sender.sendMessage(plugin.prefix() + Text.color("&7Staff: &fowner, m_admin, dev, head_exe, sr_admin, admin, mod_exe, gm, sr_mod, mod, helper, builder, designer"));
            sender.sendMessage(plugin.prefix() + Text.color("&7Player: &fsss_plus3, ss_plus2, s_plus, s, yt, mvp_plus2, mvp_plus, mvp, vip_plus, vip, member"));
            return true;
        }
        StaffManager.Result r = plugin.staff().assign(sender, target, rank);
        if (r.ok()) {
            Player online = target.getPlayer();
            if (online != null) {
                online.sendMessage(plugin.prefix() + Text.color(
                    "&aYour rank is now " + Text.color(rank.nameColor()) + rank.displayName() + "&a."));
            }
        }
        return msg(sender, r.ok(), r.message());
    }

    private boolean setup(CommandSender sender, String[] args) {
        if (!checkSilent(sender, "sbadmins.setup") && !checkSilent(sender, "sbadmins.staff.manage")) {
            return msg(sender, false, "No permission.");
        }
        if (args.length < 2) {
            return usage(sender, "/admin setup rank <rank> <player>  (see /admins rank list)");
        }
        String mode = args[1].toLowerCase(Locale.ROOT);
        if (!mode.equals("rank") && !mode.equals("set") && !mode.equals("give")) {
            // allow /admin setup <rank> <player>
            if (args.length < 3) {
                return usage(sender, "/admin setup rank <rank> <player>");
            }
            return applySetup(sender, args[1], args[2]);
        }
        if (args.length < 4) {
            return usage(sender, "/admin setup rank <rank> <player>  (see /admins rank list)");
        }
        return applySetup(sender, args[2], args[3]);
    }

    private boolean applySetup(CommandSender sender, String rankToken, String playerName) {
        OfflinePlayer target = resolve(playerName);
        StaffManager.Result r = plugin.staff().setup(sender, target, rankToken);
        if (r.ok()) {
            Player online = target.getPlayer();
            StaffRank rank = plugin.ranks().resolve(rankToken);
            if (online != null && rank != null) {
                online.sendMessage(plugin.prefix() + Text.color(
                    "&7Your rank is now " + Text.color(rank.nameColor()) + rank.displayName()
                        + " &7" + Text.color(rank.prefix()).trim()));
            }
        }
        return msg(sender, r.ok(), r.message());
    }

    private boolean checkSilent(CommandSender sender, String node) {
        if (!(sender instanceof Player player)) return true;
        return plugin.perms().has(player, node) || plugin.perms().has(player, "sbadmins.*") || player.isOp();
    }

    private boolean remove(CommandSender sender, String[] args) {
        if (!check(sender, "sbadmins.staff.manage")) return true;
        if (args.length < 2) return usage(sender, "/admins remove <player>");
        StaffManager.Result r = plugin.staff().remove(sender, resolve(args[1]));
        return msg(sender, r.ok(), r.message());
    }

    private boolean promote(CommandSender sender, String[] args) {
        if (!check(sender, "sbadmins.staff.manage")) return true;
        if (args.length < 2) return usage(sender, "/admins promote <player>");
        StaffManager.Result r = plugin.staff().promote(sender, resolve(args[1]));
        return msg(sender, r.ok(), r.message());
    }

    private boolean demote(CommandSender sender, String[] args) {
        if (!check(sender, "sbadmins.staff.manage")) return true;
        if (args.length < 2) return usage(sender, "/admins demote <player>");
        StaffManager.Result r = plugin.staff().demote(sender, resolve(args[1]));
        return msg(sender, r.ok(), r.message());
    }

    private boolean rank(CommandSender sender, String[] args) {
        if (!check(sender, "sbadmins.use")) return true;
        if (args.length == 1) {
            if (sender instanceof Player player && plugin.perms().has(player, "sbadmins.panel")) RanksMenu.open(plugin, player);
            else listRanks(sender);
            return true;
        }
        String sub = args[1].toLowerCase(Locale.ROOT);
        return switch (sub) {
            case "list" -> { listRanks(sender); yield true; }
            case "create" -> rankCreate(sender, args);
            case "resetdefaults" -> rankResetDefaults(sender);
            case "delete" -> rankDelete(sender, args);
            case "edit" -> rankEdit(sender, args);
            case "setprefix" -> rankSet(sender, args, "prefix");
            case "setsuffix" -> rankSet(sender, args, "suffix");
            case "setweight" -> rankWeight(sender, args);
            case "permission" -> rankPerm(sender, args);
            case "inherit" -> rankInherit(sender, args);
            default -> {
                OfflinePlayer target = resolve(args[1]);
                if (sender instanceof Player player && plugin.perms().has(player, "sbadmins.panel")) {
                    PlayerManageMenu.open(plugin, player, target.getUniqueId());
                } else {
                    info(sender, new String[]{"info", args[1]});
                }
                yield true;
            }
        };
    }

    private void listRanks(CommandSender sender) {
        sender.sendMessage(plugin.prefix() + Text.color("&eConfigured ranks:"));
        for (StaffRank r : plugin.ranks().sorted()) {
            sender.sendMessage(Text.color(" &8- &f" + r.id() + " &7" + r.displayName() + " &8w=" + r.weight()));
        }
    }

    private boolean rankCreate(CommandSender sender, String[] args) {
        if (!check(sender, "sbadmins.rank.manage")) return true;
        if (args.length < 3) return usage(sender, "/admins rank create <id>");
        if (plugin.ranks().get(args[2]) != null) return msg(sender, false, "Rank already exists.");
        StaffRank created = plugin.ranks().requireCreate(args[2]);
        plugin.audit().log(sender, "RANK_CREATE", created.id(), "", "");
        return msg(sender, true, "Created rank " + created.id() + ".");
    }

    private boolean rankDelete(CommandSender sender, String[] args) {
        if (!check(sender, "sbadmins.rank.manage")) return true;
        if (args.length < 3) return usage(sender, "/admins rank delete <id>");
        StaffRank rank = plugin.ranks().get(args[2]);
        if (rank == null) return msg(sender, false, "Unknown rank.");
        if (!plugin.staff().canManageRank(sender, rank)) return msg(sender, false, "You cannot delete that rank.");
        plugin.ranks().delete(rank.id());
        plugin.audit().log(sender, "RANK_DELETE", rank.id(), "", "");
        return msg(sender, true, "Deleted rank " + rank.id() + ".");
    }

    private boolean rankEdit(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) return msg(sender, false, "Players only.");
        if (!check(sender, "sbadmins.panel")) return true;
        if (args.length < 3) return usage(sender, "/admins rank edit <id>");
        com.peropixel.sbadmins.menus.RankEditorMenu.open(plugin, player, args[2]);
        return true;
    }

    private boolean rankSet(CommandSender sender, String[] args, String field) {
        if (!check(sender, "sbadmins.rank.manage")) return true;
        if (args.length < 4) return usage(sender, "/admins rank set" + field + " <rank> <value>");
        StaffRank rank = plugin.ranks().get(args[2]);
        if (rank == null) return msg(sender, false, "Unknown rank.");
        String value = String.join(" ", Arrays.copyOfRange(args, 3, args.length));
        // tab-prefix / tab-suffix are stored separately; keep them in sync when they mirrored the old value
        if ("prefix".equals(field)) {
            boolean tabSame = rank.tabPrefix().equals(rank.prefix());
            rank.setPrefix(value);
            if (tabSame) rank.setTabPrefix(value);
        } else {
            boolean tabSame = rank.tabSuffix().equals(rank.suffix());
            rank.setSuffix(value);
            if (tabSame) rank.setTabSuffix(value);
        }
        plugin.ranks().save();
        Bukkit.getOnlinePlayers().forEach(plugin.chat()::applyTab);
        return msg(sender, true, "Updated " + field + " for " + rank.id() + ".");
    }

    private boolean rankWeight(CommandSender sender, String[] args) {
        if (!check(sender, "sbadmins.rank.manage")) return true;
        if (args.length < 4) return usage(sender, "/admins rank setweight <rank> <weight>");
        StaffRank rank = plugin.ranks().get(args[2]);
        if (rank == null) return msg(sender, false, "Unknown rank.");
        try { rank.setWeight(Integer.parseInt(args[3])); }
        catch (NumberFormatException e) { return msg(sender, false, "Weight must be an integer."); }
        plugin.ranks().save();
        return msg(sender, true, "Weight of " + rank.id() + " is now " + rank.weight() + ".");
    }

    private boolean rankPerm(CommandSender sender, String[] args) {
        if (!check(sender, "sbadmins.rank.manage")) return true;
        if (args.length < 5) return usage(sender, "/admins rank permission <add|remove> <rank> <node>");
        String op = args[2].toLowerCase(Locale.ROOT);
        StaffRank rank = plugin.ranks().get(args[3]);
        if (rank == null) return msg(sender, false, "Unknown rank.");
        String node = args[4];
        if (op.equals("add")) {
            if (!rank.permissions().contains(node)) rank.permissions().add(node);
        } else if (op.equals("remove")) {
            rank.permissions().remove(node);
        } else return usage(sender, "/admins rank permission <add|remove> <rank> <node>");
        plugin.ranks().save();
        Bukkit.getOnlinePlayers().forEach(p -> plugin.perms().applyAttachment(p.getUniqueId()));
        return msg(sender, true, "Updated permissions for " + rank.id() + ".");
    }

    private boolean rankInherit(CommandSender sender, String[] args) {
        if (!check(sender, "sbadmins.rank.manage")) return true;
        if (args.length < 4) return usage(sender, "/admins rank inherit <rank> <parent>");
        StaffRank rank = plugin.ranks().get(args[2]);
        StaffRank parent = plugin.ranks().get(args[3]);
        if (rank == null || parent == null) return msg(sender, false, "Unknown rank.");
        rank.inherits().add(parent.id());
        plugin.ranks().save();
        Bukkit.getOnlinePlayers().forEach(p -> plugin.perms().applyAttachment(p.getUniqueId()));
        return msg(sender, true, rank.id() + " now inherits " + parent.id() + ".");
    }

    private boolean permission(CommandSender sender, String[] args) {
        if (args.length >= 2 && args[1].equalsIgnoreCase("give")) {
            if (!check(sender, "sbadmins.rank.manage")) return true;
            if (args.length < 4) return usage(sender, "/admins permission give <player> <node> [duration]");
            OfflinePlayer target = resolve(args[2]);
            String node = args[3];
            long exp = 0;
            if (args.length >= 5) {
                long dur = TimeUtil.parseDuration(args[4]);
                if (dur < 0) return msg(sender, false, "Invalid duration. Use 30s/10m/2h/7d.");
                exp = dur == 0 ? 0 : System.currentTimeMillis() + dur;
            }
            plugin.perms().grant(target.getUniqueId(), node, true, exp, sender.getName());
            plugin.audit().log(sender, "PERM_GIVE", name(target), node, args.length >= 5 ? args[4] : "perm");
            return msg(sender, true, "Granted " + node + " to " + name(target) + ".");
        }
        if (args.length >= 2 && args[1].equalsIgnoreCase("remove")) {
            if (!check(sender, "sbadmins.rank.manage")) return true;
            if (args.length < 4) return usage(sender, "/admins permission remove <player> <node>");
            OfflinePlayer target = resolve(args[2]);
            boolean ok = plugin.perms().revoke(target.getUniqueId(), args[3]);
            return msg(sender, ok, ok ? "Removed permission." : "That player does not have that extra node.");
        }
        if (args.length >= 2) {
            OfflinePlayer target = resolve(args[1].equalsIgnoreCase("list") && args.length >= 3 ? args[2] : args[1]);
            sender.sendMessage(plugin.prefix() + Text.color("&eEffective permissions for " + name(target) + ":"));
            plugin.perms().describe(target.getUniqueId()).forEach(n -> sender.sendMessage(" §8- §f" + n));
            return true;
        }
        return usage(sender, "/admins permission <give|remove|player>");
    }

    
    private boolean rankResetDefaults(CommandSender sender) {
        if (!check(sender, "sbadmins.rank.manage") && !checkSilent(sender, "sbadmins.server.manage")) {
            return msg(sender, false, "No permission.");
        }
        File ranksFile = new File(plugin.getDataFolder(), "ranks.yml");
        if (ranksFile.exists()) {
            File backup = new File(plugin.getDataFolder(), "ranks.backup-" + System.currentTimeMillis() + ".yml");
            try {
                java.nio.file.Files.copy(ranksFile.toPath(), backup.toPath());
            } catch (java.io.IOException e) {
                return msg(sender, false, "Could not back up ranks.yml: " + e.getMessage());
            }
        }
        plugin.saveResource("ranks.yml", true);
        plugin.ranks().reload();
        Bukkit.getOnlinePlayers().forEach(p -> {
            plugin.perms().applyAttachment(p.getUniqueId());
            plugin.chat().applyTab(p);
        });
        return msg(sender, true, "Re-extracted ranks.yml from jar and reloaded (" + plugin.ranks().all().size() + " ranks).");
    }

    private boolean reload(CommandSender sender) {
        if (!check(sender, "sbadmins.server.manage")) return true;
        plugin.reloadConfig();
        plugin.ranks().reload();
        plugin.store().loadAll();
        Bukkit.getOnlinePlayers().forEach(p -> {
            plugin.perms().applyAttachment(p.getUniqueId());
            plugin.chat().applyTab(p);
        });
        plugin.audit().log(sender, "RELOAD", "-", "", "");
        return msg(sender, true, "Reloaded ranks, config, and stored staff data.");
    }

    private boolean debug(CommandSender sender) {
        if (!check(sender, "sbadmins.server.manage")) return true;
        sender.sendMessage(plugin.prefix() + Text.color("&eSB-Admins debug"));
        sender.sendMessage(Text.color(" &7Ranks: &f" + plugin.ranks().all().size()));
        sender.sendMessage(Text.color(" &7Active staff: &f" + plugin.staff().active().size()));
        sender.sendMessage(Text.color(" &7Punishments: &f" + plugin.moderation().all().size()));
        sender.sendMessage(Text.color(" &7Open reports: &f" + plugin.reports().open().size()));
        sender.sendMessage(Text.color(" &7DatabaseCore: &f"
            + (Bukkit.getPluginManager().getPlugin("SB-DatabaseCore") != null ? "present (yaml primary)" : "not installed")));
        return true;
    }

    private boolean logs(CommandSender sender) {
        if (!check(sender, "sbadmins.use")) return true;
        sender.sendMessage(plugin.prefix() + Text.color("&eAudit log:"));
        plugin.audit().formatRecent(20).forEach(sender::sendMessage);
        return true;
    }

    private boolean help(CommandSender sender) {
        sender.sendMessage(plugin.prefix() + Text.color("&eSB-Admins commands"));
        sender.sendMessage(Text.color("&7/admins panel &8— staff panel"));
        sender.sendMessage(Text.color("&7/admins list|online|info <player>"));
        sender.sendMessage(Text.color("&7/admin setup rank <rank> <player>"));
        sender.sendMessage(Text.color("&8  staff: owner, m_admin, dev, head_exe, sr_admin, admin, mod_exe, gm, sr_mod, mod, helper, builder, designer"));
        sender.sendMessage(Text.color("&8  player: sss_plus3, ss_plus2, s_plus, s, yt, mvp_plus2, mvp_plus, mvp, vip_plus, vip, member"));
        sender.sendMessage(Text.color("&7/admins give|remove|promote|demote <player> [rank]"));
        sender.sendMessage(Text.color("&7/admins rank list|create|delete|edit|setprefix|setsuffix|setweight|permission|inherit|resetdefaults"));
        sender.sendMessage(Text.color("&7/admins permission give|remove <player> <node> [duration]"));
        sender.sendMessage(Text.color("&7/kick /ban /tempban /unban /mute /tempmute /unmute /warn"));
        sender.sendMessage(Text.color("&7/freeze /vanish /nick /invsee /endersee /staffchat /report"));
        return true;
    }

    private boolean check(CommandSender sender, String node) {
        if (sender instanceof Player player) {
            if (plugin.perms().has(player, node) || plugin.perms().has(player, "sbadmins.*") || player.isOp()) return true;
            msg(sender, false, "No permission.");
            return false;
        }
        return true;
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
        if (online != null) return online;
        return Bukkit.getOfflinePlayer(name);
    }

    private static String name(OfflinePlayer p) {
        return p.getName() == null ? p.getUniqueId().toString() : p.getName();
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            return filter(args[0], "help", "panel", "list", "online", "info", "give", "setup", "remove",
                "promote", "demote", "rank", "permission", "reload", "debug", "logs");
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("setup")) {
            return filter(args[1], "rank", "owner", "developer", "admin", "mod", "helper", "builder", "designer",
                "VIP", "VIP+", "MVP", "MVP+", "MVP++", "member");
        }
        if (args.length == 3 && args[0].equalsIgnoreCase("setup")) {
            if (args[1].equalsIgnoreCase("rank")) {
                return filter(args[2], setupRanks());
            }
            return players(args[2]);
        }
        if (args.length == 4 && args[0].equalsIgnoreCase("setup") && args[1].equalsIgnoreCase("rank")) {
            return players(args[3]);
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("rank")) {
            return filter(args[1], Stream.concat(
                Stream.of("list", "create", "delete", "edit", "setprefix", "setsuffix", "setweight", "permission", "inherit", "resetdefaults"),
                plugin.ranks().all().stream().map(StaffRank::id)).toList());
        }
        if (args.length == 2 && List.of("give", "remove", "promote", "demote", "info").contains(args[0].toLowerCase(Locale.ROOT))) {
            return players(args[1]);
        }
        if (args.length == 3 && args[0].equalsIgnoreCase("give")) {
            return filter(args[2], setupRanks());
        }
        return List.of();
    }

    private List<String> setupRanks() {
        return plugin.ranks().sorted().stream().map(StaffRank::id).collect(Collectors.toList());
    }

    private List<String> players(String prefix) {
        return Bukkit.getOnlinePlayers().stream()
            .filter(p -> !plugin.vanish().isVanished(p.getUniqueId()))
            .map(Player::getName)
            .filter(n -> n.toLowerCase(Locale.ROOT).startsWith(prefix.toLowerCase(Locale.ROOT)))
            .collect(Collectors.toList());
    }

    private List<String> filter(String prefix, String... opts) {
        return filter(prefix, Arrays.asList(opts));
    }

    private List<String> filter(String prefix, List<String> opts) {
        String p = prefix.toLowerCase(Locale.ROOT);
        List<String> out = new ArrayList<>();
        for (String o : opts) if (o.toLowerCase(Locale.ROOT).startsWith(p)) out.add(o);
        return out;
    }
}
