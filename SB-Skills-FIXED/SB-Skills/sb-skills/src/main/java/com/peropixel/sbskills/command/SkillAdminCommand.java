package com.peropixel.sbskills.command;

import com.peropixel.sbskills.SBSkills;
import com.peropixel.sbskills.model.SkillCategory;
import com.peropixel.sbskills.model.SkillPath;
import com.peropixel.sbskills.model.SkillProfile;
import com.peropixel.sbskills.util.Lang;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/**
 * Handles {@code /skilladmin} and all admin subcommands.
 *
 * <pre>
 * /skilladmin setlevel <player> <skill> <level>
 * /skilladmin addxp    <player> <skill> <amount>
 * /skilladmin setpath  <player> <skill> <path>
 * /skilladmin addtokens <player> <skill> <amount>
 * /skilladmin reset    <player>
 * /skilladmin reload
 * </pre>
 */
public class SkillAdminCommand implements CommandExecutor, TabCompleter {

    private static final List<String> SUBCOMMANDS = List.of(
            "setlevel", "addxp", "setpath", "addtokens", "reset", "reload"
    );

    private final SBSkills plugin;

    public SkillAdminCommand(SBSkills plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("sbskills.admin")) {
            sender.sendMessage(Lang.NO_PERMISSION);
            return true;
        }
        if (args.length == 0) {
            sender.sendMessage("§6[SkillAdmin] §eUsage: /skilladmin <subcommand>");
            return true;
        }

        String sub = args[0].toLowerCase();

        switch (sub) {
            case "setlevel"  -> handleSetLevel(sender, args);
            case "addxp"     -> handleAddXp(sender, args);
            case "setpath"   -> handleSetPath(sender, args);
            case "addtokens" -> handleAddTokens(sender, args);
            case "reset"     -> handleReset(sender, args);
            case "reload"    -> {
                plugin.reloadConfig();
                sender.sendMessage(Lang.ADMIN_RELOAD);
            }
            default -> sender.sendMessage("§cUnknown subcommand.");
        }
        return true;
    }

    // ------------------------------------------------------------------
    // /skilladmin setlevel <player> <skill> <level>
    // ------------------------------------------------------------------

    private void handleSetLevel(CommandSender sender, String[] args) {
        if (args.length < 4) {
            sender.sendMessage("§cUsage: /skilladmin setlevel <player> <skill> <level>");
            return;
        }
        Player target = resolvePlayer(sender, args[1]);
        if (target == null) return;
        SkillCategory skill = resolveSkill(sender, args[2]);
        if (skill == null) return;

        int level;
        try {
            level = Integer.parseInt(args[3]);
        } catch (NumberFormatException e) {
            sender.sendMessage("§cInvalid level.");
            return;
        }
        level = Math.max(0, Math.min(SkillCategory.MAX_LEVEL, level));

        SkillProfile profile = plugin.getSkillManager().getProfile(target);
        int targetXp = SkillCategory.xpForLevel(level);
        int currentXp = profile.getXp(skill);
        profile.addXp(skill, targetXp - currentXp);
        plugin.getSkillManager().saveProfile(target, profile);

        sender.sendMessage(Lang.ADMIN_SET_LEVEL
                .replace("{player}", target.getName())
                .replace("{skill}", skill.getDisplayName())
                .replace("{level}", String.valueOf(level)));
    }

    // ------------------------------------------------------------------
    // /skilladmin addxp <player> <skill> <amount>
    // ------------------------------------------------------------------

    private void handleAddXp(CommandSender sender, String[] args) {
        if (args.length < 4) {
            sender.sendMessage("§cUsage: /skilladmin addxp <player> <skill> <amount>");
            return;
        }
        Player target = resolvePlayer(sender, args[1]);
        if (target == null) return;
        SkillCategory skill = resolveSkill(sender, args[2]);
        if (skill == null) return;

        int amount;
        try {
            amount = Integer.parseInt(args[3]);
        } catch (NumberFormatException e) {
            sender.sendMessage("§cInvalid amount.");
            return;
        }

        plugin.getSkillManager().grantXp(target, skill, amount);
        sender.sendMessage(Lang.ADMIN_ADD_XP
                .replace("{amount}", String.valueOf(amount))
                .replace("{player}", target.getName())
                .replace("{skill}", skill.getDisplayName()));
    }

    // ------------------------------------------------------------------
    // /skilladmin setpath <player> <skill> <path>
    // ------------------------------------------------------------------

    private void handleSetPath(CommandSender sender, String[] args) {
        if (args.length < 4) {
            sender.sendMessage("§cUsage: /skilladmin setpath <player> <skill> <path>");
            return;
        }
        Player target = resolvePlayer(sender, args[1]);
        if (target == null) return;
        SkillCategory skill = resolveSkill(sender, args[2]);
        if (skill == null) return;

        SkillPath path;
        try {
            path = SkillPath.valueOf(args[3].toUpperCase());
        } catch (IllegalArgumentException e) {
            sender.sendMessage("§cUnknown path. Valid for " + skill.getDisplayName() + ": "
                    + pathNames(skill));
            return;
        }
        if (path.getSkill() != skill) {
            sender.sendMessage("§cThat path does not belong to " + skill.getDisplayName() + ".");
            return;
        }

        SkillProfile profile = plugin.getSkillManager().getProfile(target);
        profile.setChosenPath(path);
        plugin.getSkillManager().saveProfile(target, profile);

        sender.sendMessage(Lang.ADMIN_SET_PATH
                .replace("{player}", target.getName())
                .replace("{path}", path.getDisplayName()));
    }

    // ------------------------------------------------------------------
    // /skilladmin addtokens <player> <skill> <amount>
    // ------------------------------------------------------------------

    private void handleAddTokens(CommandSender sender, String[] args) {
        if (args.length < 4) {
            sender.sendMessage("§cUsage: /skilladmin addtokens <player> <skill> <amount>");
            return;
        }
        Player target = resolvePlayer(sender, args[1]);
        if (target == null) return;
        SkillCategory skill = resolveSkill(sender, args[2]);
        if (skill == null) return;

        int amount;
        try {
            amount = Integer.parseInt(args[3]);
        } catch (NumberFormatException e) {
            sender.sendMessage("§cInvalid amount.");
            return;
        }

        SkillProfile profile = plugin.getSkillManager().getProfile(target);
        profile.addTokens(skill, amount);
        plugin.getSkillManager().saveProfile(target, profile);

        sender.sendMessage("§aAdded §e" + amount + " §atokens to §e" + target.getName()
                + "§a's §e" + skill.getDisplayName() + "§a.");
    }

    // ------------------------------------------------------------------
    // /skilladmin reset <player>
    // ------------------------------------------------------------------

    private void handleReset(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage("§cUsage: /skilladmin reset <player>");
            return;
        }
        Player target = resolvePlayer(sender, args[1]);
        if (target == null) return;

        SkillProfile fresh = new SkillProfile();
        plugin.getSkillManager().saveProfile(target, fresh);

        sender.sendMessage(Lang.ADMIN_RESET.replace("{player}", target.getName()));
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private Player resolvePlayer(CommandSender sender, String name) {
        Player player = Bukkit.getPlayer(name);
        if (player == null) {
            sender.sendMessage(Lang.PLAYER_NOT_FOUND.replace("{player}", name));
        }
        return player;
    }

    private SkillCategory resolveSkill(CommandSender sender, String name) {
        try {
            return SkillCategory.valueOf(name.toUpperCase());
        } catch (IllegalArgumentException e) {
            sender.sendMessage(Lang.INVALID_SKILL);
            return null;
        }
    }

    private String pathNames(SkillCategory skill) {
        StringBuilder sb = new StringBuilder();
        for (SkillPath p : SkillPath.pathsFor(skill)) {
            if (sb.length() > 0) sb.append(", ");
            sb.append(p.name());
        }
        return sb.toString();
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!sender.hasPermission("sbskills.admin")) return List.of();

        if (args.length == 1) {
            return SUBCOMMANDS.stream().filter(s -> s.startsWith(args[0].toLowerCase())).toList();
        }
        if (args.length == 2) {
            List<String> names = new ArrayList<>();
            for (Player p : Bukkit.getOnlinePlayers()) {
                if (p.getName().toLowerCase().startsWith(args[1].toLowerCase())) names.add(p.getName());
            }
            return names;
        }
        if (args.length == 3 && !args[0].equalsIgnoreCase("reset")) {
            return Stream.of(SkillCategory.values())
                    .map(s -> s.name().toLowerCase())
                    .filter(n -> n.startsWith(args[2].toLowerCase()))
                    .toList();
        }
        if (args.length == 4 && args[0].equalsIgnoreCase("setpath")) {
            try {
                SkillCategory skill = SkillCategory.valueOf(args[2].toUpperCase());
                return Stream.of(SkillPath.pathsFor(skill))
                        .map(Enum::name)
                        .filter(n -> n.toLowerCase().startsWith(args[3].toLowerCase()))
                        .toList();
            } catch (IllegalArgumentException ignored) {
                return List.of();
            }
        }
        return List.of();
    }
}
