package com.peropixel.sbsentinel.commands;

import com.peropixel.sbsentinel.SBSentinel;
import com.peropixel.sbsentinel.detection.DetectionCheck;
import com.peropixel.sbsentinel.evidence.EvidenceRecord;
import com.peropixel.sbsentinel.exemption.ExemptionReason;
import com.peropixel.sbsentinel.gui.SentinelMenu;
import com.peropixel.sbsentinel.player.PlayerState;
import com.peropixel.sbsentinel.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

public final class SentinelCommand implements CommandExecutor, TabCompleter {
    private final SBSentinel plugin;

    public SentinelCommand(SBSentinel plugin) { this.plugin = plugin; }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            if (sender instanceof Player p && perm(sender, "sentinel.admin")) {
                SentinelMenu.openPanel(plugin, p);
                return true;
            }
            return status(sender);
        }
        return switch (args[0].toLowerCase(Locale.ROOT)) {
            case "status" -> status(sender);
            case "panel" -> panel(sender);
            case "alerts" -> alerts(sender, args);
            case "inspect" -> inspect(sender, args);
            case "violations" -> violations(sender, args);
            case "evidence" -> evidence(sender, args);
            case "history" -> evidence(sender, args);
            case "checks" -> checks(sender);
            case "enable" -> toggleCheck(sender, args, true);
            case "disable" -> toggleCheck(sender, args, false);
            case "exempt" -> exempt(sender, args);
            case "unexempt" -> unexempt(sender, args);
            case "debug" -> debug(sender, args);
            case "statistics", "stats" -> stats(sender);
            case "reload" -> reload(sender);
            default -> status(sender);
        };
    }

    private boolean status(CommandSender sender) {
        sender.sendMessage(Text.color("&8[&cSentinel&8] &fSB-Sentinel &7v1.0.0"));
        sender.sendMessage(Text.color("&7Safe mode: " + yn(plugin.getConfig().getBoolean("safe-mode", true))));
        sender.sendMessage(Text.color("&7Analysis: " + yn(plugin.getConfig().getBoolean("analysis.enabled", true))));
        sender.sendMessage(Text.color("&7Auto punish: " + yn(plugin.getConfig().getBoolean("automatic_punishment.enabled", false))));
        sender.sendMessage(Text.color("&7Checks: &f" + plugin.checks().all().size()));
        sender.sendMessage(Text.color("&7Tracked players: &f" + plugin.players().all().size()));
        sender.sendMessage(Text.color("&7SB-Admins: " + (plugin.integrations().present("SB-Admins") ? "&aACTIVE" : "&7not installed")));
        sender.sendMessage(Text.color("&7SB-DatabaseCore: " + (plugin.integrations().present("SB-DatabaseCore") ? "&apresent" : "&7YAML storage")));
        return true;
    }

    private boolean panel(CommandSender sender) {
        if (!(sender instanceof Player player)) return msg(sender, false, "Players only.");
        if (!perm(sender, "sentinel.admin")) return true;
        SentinelMenu.openPanel(plugin, player);
        return true;
    }

    private boolean alerts(CommandSender sender, String[] args) {
        if (!perm(sender, "sentinel.alerts")) return true;
        if (!(sender instanceof Player player)) {
            plugin.alerts().recent().forEach(sender::sendMessage);
            return true;
        }
        if (args.length >= 2 && args[1].equalsIgnoreCase("off")) {
            if (!plugin.alerts().muted(player.getUniqueId())) plugin.alerts().toggle(player.getUniqueId());
            return msg(sender, true, "Alerts muted.");
        }
        if (args.length >= 2 && args[1].equalsIgnoreCase("on")) {
            if (plugin.alerts().muted(player.getUniqueId())) plugin.alerts().toggle(player.getUniqueId());
            return msg(sender, true, "Alerts enabled.");
        }
        sender.sendMessage(Text.color("&8[&cSentinel&8] &eRecent alerts"));
        plugin.alerts().recent().forEach(sender::sendMessage);
        return true;
    }

    private boolean inspect(CommandSender sender, String[] args) {
        if (!perm(sender, "sentinel.inspect")) return true;
        if (args.length < 2) return msg(sender, false, "Usage: /sentinel inspect <player>");
        OfflinePlayer target = resolve(args[1]);
        PlayerState state = plugin.players().get(target.getUniqueId());
        sender.sendMessage(Text.color("&8[&cSentinel&8] &e" + name(target)));
        sender.sendMessage(Text.color("&7VL: &f" + (state == null ? 0 : state.violationLevel())
            + "  &7Confidence: &f" + (state == null ? "NORMAL" : state.confidence())));
        if (state != null) {
            sender.sendMessage(Text.color("&7Zone: &f" + (state.zone().isBlank() ? "-" : state.zone())));
            sender.sendMessage(Text.color("&7Ping/TPS: &f" + state.ping() + " / " + String.format("%.1f", state.tps())));
            sender.sendMessage(Text.color("&7Detections: &f" + String.join(", ", state.recentDetections())));
        }
        if (sender instanceof Player viewer) SentinelMenu.openInspect(plugin, viewer, target.getUniqueId(), name(target));
        return true;
    }

    private boolean violations(CommandSender sender, String[] args) {
        if (!perm(sender, "sentinel.inspect")) return true;
        if (args.length < 2) return msg(sender, false, "Usage: /sentinel violations <player>");
        OfflinePlayer target = resolve(args[1]);
        PlayerState state = plugin.players().get(target.getUniqueId());
        sender.sendMessage(Text.color("&8[&cSentinel&8] &eViolations for " + name(target)
            + " &7VL=" + (state == null ? 0 : state.violationLevel())));
        return true;
    }

    private boolean evidence(CommandSender sender, String[] args) {
        if (!perm(sender, "sentinel.evidence")) return true;
        if (args.length < 2) return msg(sender, false, "Usage: /sentinel evidence <player>");
        OfflinePlayer target = resolve(args[1]);
        List<EvidenceRecord> list = plugin.evidence().of(target.getUniqueId());
        sender.sendMessage(Text.color("&8[&cSentinel&8] &eEvidence &f" + name(target) + " &8(" + list.size() + ")"));
        int n = 0;
        for (int i = list.size() - 1; i >= 0 && n < 12; i--, n++) {
            EvidenceRecord r = list.get(i);
            sender.sendMessage(Text.color(" &8- &f" + r.checkId() + " &7" + r.confidence() + " &8" + r.summary()));
        }
        return true;
    }

    private boolean checks(CommandSender sender) {
        if (!perm(sender, "sentinel.admin")) return true;
        sender.sendMessage(Text.color("&8[&cSentinel&8] &eRegistered checks"));
        for (DetectionCheck c : plugin.checks().all()) {
            sender.sendMessage(Text.color(" &8- " + (c.isEnabled() ? "&a" : "&c") + c.getId()
                + " &7" + c.getCategory() + " &8v" + c.getVersion()));
        }
        return true;
    }

    private boolean toggleCheck(CommandSender sender, String[] args, boolean on) {
        if (!perm(sender, "sentinel.check.manage")) return true;
        if (args.length < 2) return msg(sender, false, "Usage: /sentinel " + (on ? "enable" : "disable") + " <check>");
        boolean ok = plugin.checks().enable(args[1], on);
        return msg(sender, ok, ok ? (on ? "Enabled " : "Disabled ") + args[1] : "Unknown check.");
    }

    private boolean exempt(CommandSender sender, String[] args) {
        if (!perm(sender, "sentinel.exempt")) return true;
        if (args.length < 3) return msg(sender, false, "Usage: /sentinel exempt <player> <reason> [ms]");
        OfflinePlayer target = resolve(args[1]);
        ExemptionReason reason;
        try { reason = ExemptionReason.valueOf(args[2].toUpperCase(Locale.ROOT)); }
        catch (Exception e) { return msg(sender, false, "Unknown reason."); }
        long dur = args.length >= 4 ? parseLong(args[3], 60000) : 60_000;
        plugin.exemptions().add(target.getUniqueId(), reason, dur, sender.getName());
        return msg(sender, true, "Exempted " + name(target) + " for " + reason + ".");
    }

    private boolean unexempt(CommandSender sender, String[] args) {
        if (!perm(sender, "sentinel.exempt")) return true;
        if (args.length < 2) return msg(sender, false, "Usage: /sentinel unexempt <player>");
        plugin.exemptions().clear(resolve(args[1]).getUniqueId());
        return msg(sender, true, "Cleared exemptions.");
    }

    private boolean debug(CommandSender sender, String[] args) {
        if (!perm(sender, "sentinel.debug")) return true;
        if (args.length < 2) return msg(sender, false, "Usage: /sentinel debug <player>");
        Player target = Bukkit.getPlayerExact(args[1]);
        if (target == null) return msg(sender, false, "Player offline.");
        PlayerState s = plugin.players().of(target);
        sender.sendMessage(Text.color("&8[&cSentinel&8] &eDebug " + target.getName()));
        sender.sendMessage(Text.color("&7GM=" + s.gameMode() + " zone=" + s.zone() + " ping=" + s.ping()));
        sender.sendMessage(Text.color("&7VL=" + s.violationLevel() + " conf=" + s.confidence()));
        sender.sendMessage(Text.color("&7Exemptions: &f" + plugin.exemptions().list(target.getUniqueId()).size()));
        return true;
    }

    private boolean stats(CommandSender sender) {
        if (!perm(sender, "sentinel.statistics")) return true;
        sender.sendMessage(Text.color("&8[&cSentinel&8] &eStatistics"));
        sender.sendMessage(Text.color("&7Checks: &f" + plugin.checks().all().size()));
        sender.sendMessage(Text.color("&7Live players: &f" + plugin.players().all().size()));
        sender.sendMessage(Text.color("&7Recent alerts: &f" + plugin.alerts().recent().size()));
        return true;
    }

    private boolean reload(CommandSender sender) {
        if (!perm(sender, "sentinel.config")) return true;
        plugin.reloadAll();
        return msg(sender, true, "Reloaded Sentinel config and checks.yml.");
    }

    private boolean perm(CommandSender sender, String node) {
        if (!(sender instanceof Player player)) return true;
        if (player.hasPermission(node) || player.hasPermission("sentinel.*") || player.isOp()) return true;
        msg(sender, false, "No permission.");
        return false;
    }

    private boolean msg(CommandSender sender, boolean ok, String m) {
        sender.sendMessage(Text.color("&8[&cSentinel&8] " + (ok ? "&a" : "&c") + m));
        return true;
    }

    private static String yn(boolean v) { return v ? "&aON" : "&cOFF"; }

    @SuppressWarnings("deprecation")
    private OfflinePlayer resolve(String name) {
        Player on = Bukkit.getPlayerExact(name);
        return on != null ? on : Bukkit.getOfflinePlayer(name);
    }

    private static String name(OfflinePlayer p) {
        return p.getName() == null ? p.getUniqueId().toString() : p.getName();
    }

    private static long parseLong(String s, long d) {
        try { return Long.parseLong(s); } catch (Exception e) { return d; }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            return filter(args[0], "status", "panel", "alerts", "inspect", "violations", "evidence",
                "checks", "enable", "disable", "exempt", "unexempt", "debug", "statistics", "reload");
        }
        if (args.length == 2 && List.of("inspect", "violations", "evidence", "exempt", "unexempt", "debug")
            .contains(args[0].toLowerCase(Locale.ROOT))) {
            return Bukkit.getOnlinePlayers().stream().map(Player::getName)
                .filter(n -> n.toLowerCase(Locale.ROOT).startsWith(args[1].toLowerCase(Locale.ROOT)))
                .collect(Collectors.toList());
        }
        if (args.length == 2 && (args[0].equalsIgnoreCase("enable") || args[0].equalsIgnoreCase("disable"))) {
            return plugin.checks().all().stream().map(DetectionCheck::getId)
                .filter(id -> id.toLowerCase(Locale.ROOT).startsWith(args[1].toLowerCase(Locale.ROOT)))
                .toList();
        }
        return List.of();
    }

    private List<String> filter(String prefix, String... opts) {
        String p = prefix.toLowerCase(Locale.ROOT);
        List<String> out = new ArrayList<>();
        for (String o : opts) if (o.toLowerCase(Locale.ROOT).startsWith(p)) out.add(o);
        return out;
    }
}
