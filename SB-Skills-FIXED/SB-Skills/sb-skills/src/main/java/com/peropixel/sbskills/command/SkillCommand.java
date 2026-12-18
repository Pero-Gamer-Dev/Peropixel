package com.peropixel.sbskills.command;

import com.peropixel.sbskills.SBSkills;
import com.peropixel.sbskills.model.SkillCategory;
import com.peropixel.sbskills.model.SkillMissionType;
import com.peropixel.sbskills.model.SkillPath;
import com.peropixel.sbskills.model.SkillProfile;
import com.peropixel.sbskills.util.Lang;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

/**
 * Handles {@code /skill} (aliases: skills, sk) and all subcommands.
 *
 * <pre>
 * /skill menu                 - open main skill GUI
 * /skill info [skill]         - show skill levels/XP in chat
 * /skill paths <skill>        - open path-choice GUI (or shows current path if chosen)
 * /skill ability <skill>      - trigger the skill's active ability
 * /skill missions [claim id]  - open mission GUI, or claim from chat
 * /skill synergy              - show all synergy bonuses
 * /skill help                 - show help
 * </pre>
 */
public class SkillCommand implements CommandExecutor, TabCompleter {

    private static final List<String> SUBCOMMANDS = List.of(
            "menu", "info", "paths", "ability", "missions", "synergy", "help"
    );

    private final SBSkills plugin;

    public SkillCommand(SBSkills plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(Lang.PLAYER_ONLY);
            return true;
        }
        if (!player.hasPermission("sbskills.use")) {
            player.sendMessage(Lang.NO_PERMISSION);
            return true;
        }

        String sub = args.length > 0 ? args[0].toLowerCase() : "menu";

        switch (sub) {
            case "menu"     -> plugin.getSkillMenuGUI().open(player);
            case "info"     -> handleInfo(player, args);
            case "paths"    -> handlePaths(player, args);
            case "ability"  -> handleAbility(player, args);
            case "missions" -> handleMissions(player, args);
            case "synergy"  -> handleSynergy(player);
            default         -> sendHelp(player);
        }
        return true;
    }

    // ------------------------------------------------------------------
    // /skill info [skill]
    // ------------------------------------------------------------------

    private void handleInfo(Player player, String[] args) {
        SkillProfile profile = plugin.getSkillManager().getProfile(player);

        if (args.length >= 2) {
            SkillCategory skill = parseSkill(player, args[1]);
            if (skill == null) return;
            printSkillInfo(player, profile, skill);
        } else {
            player.sendMessage(Lang.PREFIX + "§6--- §eAll Skills §6---");
            for (SkillCategory skill : SkillCategory.values()) {
                int level = profile.getLevel(skill);
                SkillPath path = profile.getChosenPath(skill);
                player.sendMessage("  " + skill.getIcon() + " §e" + skill.getDisplayName()
                        + " §7- Lv §f" + level
                        + (path != null ? " §7| " + path.getIcon() + " §b" + path.getDisplayName() : ""));
            }
        }
    }

    private void printSkillInfo(Player player, SkillProfile profile, SkillCategory skill) {
        int level  = profile.getLevel(skill);
        int xp     = profile.getXp(skill);
        int nextXp = SkillCategory.xpForNextLevel(xp);
        SkillPath path = profile.getChosenPath(skill);

        player.sendMessage(Lang.PREFIX + "§6--- " + skill.getIcon() + " §e" + skill.getDisplayName() + " §6---");
        player.sendMessage("  §7Level: §f" + level + " / " + SkillCategory.MAX_LEVEL);
        player.sendMessage("  §7XP: §f" + xp + (nextXp > 0 ? " / " + nextXp : " §6MAX"));
        player.sendMessage("  §7Tokens: §6" + profile.getTokens(skill));
        if (path != null) {
            player.sendMessage("  §7Path: " + path.getIcon() + " §b" + path.getDisplayName()
                    + " §7(upgrade " + profile.getPathUpgradeLevel(path) + "/" + SkillProfile.MAX_PATH_UPGRADE + ")");
        } else if (level >= SkillCategory.PATH_CHOICE_LEVEL) {
            player.sendMessage("  §6⚠ Choose a path with §e/skill paths " + skill.name().toLowerCase());
        } else {
            player.sendMessage("  §7Path unlocks at level " + SkillCategory.PATH_CHOICE_LEVEL);
        }
    }

    // ------------------------------------------------------------------
    // /skill paths <skill>
    // ------------------------------------------------------------------

    private void handlePaths(Player player, String[] args) {
        if (args.length < 2) {
            player.sendMessage(Lang.PREFIX + "§cUsage: /skill paths <skill>");
            return;
        }
        SkillCategory skill = parseSkill(player, args[1]);
        if (skill == null) return;

        SkillProfile profile = plugin.getSkillManager().getProfile(player);
        if (profile.hasChosenPath(skill)) {
            SkillPath path = profile.getChosenPath(skill);
            player.sendMessage(Lang.PREFIX + "§7You already chose: " + path.getIcon() + " §b" + path.getDisplayName());
            return;
        }

        plugin.getPathChoiceGUI().open(player, skill);
    }

    // ------------------------------------------------------------------
    // /skill ability <skill>
    // ------------------------------------------------------------------

    private void handleAbility(Player player, String[] args) {
        if (args.length < 2) {
            player.sendMessage(Lang.PREFIX + "§cUsage: /skill ability <skill>");
            return;
        }
        SkillCategory skill = parseSkill(player, args[1]);
        if (skill == null) return;

        plugin.getAbilityManager().triggerAbility(player, skill);
    }

    // ------------------------------------------------------------------
    // /skill missions [claim <mission>]
    // ------------------------------------------------------------------

    private void handleMissions(Player player, String[] args) {
        if (args.length >= 3 && args[1].equalsIgnoreCase("claim")) {
            SkillMissionType mission = parseMission(player, args[2]);
            if (mission == null) return;
            plugin.getMissionManager().claimReward(player, mission);
            return;
        }
        plugin.getMissionGUI().open(player);
    }

    // ------------------------------------------------------------------
    // /skill synergy
    // ------------------------------------------------------------------

    private void handleSynergy(Player player) {
        player.sendMessage(Lang.PREFIX + "§6--- §eYour Synergy Bonuses §6---");
        for (var synergy : com.peropixel.sbskills.model.SkillSynergy.values()) {
            double bonus = plugin.getSkillManager().getSynergyBonus(player, synergy.getSkillA(), synergy.getSkillB());
            player.sendMessage("  §b" + synergy.getDisplayName() + " §7(" + synergy.getSkillA().getDisplayName()
                    + " + " + synergy.getSkillB().getDisplayName() + ")");
            player.sendMessage("    §7" + synergy.getDescription());
            player.sendMessage("    §7Current bonus: §a+" + String.format("%.0f%%", bonus * 100));
        }
    }

    // ------------------------------------------------------------------
    // Help
    // ------------------------------------------------------------------

    private void sendHelp(Player player) {
        player.sendMessage(Lang.PREFIX + "§6--- §eSkill Commands §6---");
        player.sendMessage("§e/skill menu §7- Open the skill overview GUI");
        player.sendMessage("§e/skill info [skill] §7- View skill info in chat");
        player.sendMessage("§e/skill paths <skill> §7- Choose a specialization path");
        player.sendMessage("§e/skill ability <skill> §7- Use the skill's active ability");
        player.sendMessage("§e/skill missions §7- View and claim missions");
        player.sendMessage("§e/skill synergy §7- View your cross-skill synergy bonuses");
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private SkillCategory parseSkill(Player player, String raw) {
        try {
            return SkillCategory.valueOf(raw.toUpperCase());
        } catch (IllegalArgumentException ex) {
            player.sendMessage(Lang.INVALID_SKILL);
            return null;
        }
    }

    private SkillMissionType parseMission(Player player, String raw) {
        try {
            return SkillMissionType.valueOf(raw.toUpperCase());
        } catch (IllegalArgumentException ex) {
            player.sendMessage(Lang.PREFIX + "§cUnknown mission.");
            return null;
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            return SUBCOMMANDS.stream().filter(s -> s.startsWith(args[0].toLowerCase())).toList();
        }
        if (args.length == 2 && List.of("info", "paths", "ability").contains(args[0].toLowerCase())) {
            List<String> names = new ArrayList<>();
            for (SkillCategory skill : SkillCategory.values()) {
                String name = skill.name().toLowerCase();
                if (name.startsWith(args[1].toLowerCase())) names.add(name);
            }
            return names;
        }
        return List.of();
    }
}
