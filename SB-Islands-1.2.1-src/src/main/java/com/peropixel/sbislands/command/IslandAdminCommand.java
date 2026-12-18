package com.peropixel.sbislands.command;

import com.peropixel.sbcore.api.IslandData;
import com.peropixel.sbislands.SBIslands;
import com.peropixel.sbislands.model.IslandEventType;
import com.peropixel.sbislands.model.IslandProfile;
import com.peropixel.sbislands.model.IslandTrait;
import com.peropixel.sbislands.model.IslandType;
import com.peropixel.sbislands.util.IslandWorldUtil;
import com.peropixel.sbislands.util.Lang;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

/**
 * Handles the {@code /isadmin} command. All subcommands require the
 * {@code sbislands.admin} permission.
 *
 * <pre>
 * /isadmin create <player>
 * /isadmin delete <player>
 * /isadmin reset  <player>
 * /isadmin tp     <player>
 * /isadmin setlevel <player> <level>
 * /isadmin addxp    <player> <amount>
 * /isadmin settrait <player> <traitName>
 * /isadmin removereview <ownerPlayer> <reviewId>
 * /isadmin clearreviews <player>
 * /isadmin reload
 * /isadmin template <save [radius]|reload|info>
 * /isadmin fixdata <player>
 * /isadmin forceevent <player> [eventType]
 * </pre>
 */
public class IslandAdminCommand implements CommandExecutor, TabCompleter {

    private final SBIslands plugin;

    private static final List<String> SUBCOMMANDS = List.of(
            "create", "delete", "reset", "tp",
            "setlevel", "addxp", "settrait",
            "removereview", "clearreviews",
            "reload", "fixdata", "forceevent", "template"
    );

    public IslandAdminCommand(SBIslands plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("sbislands.admin")) {
            sender.sendMessage(Lang.NO_PERMISSION);
            return true;
        }

        if (args.length == 0) {
            sender.sendMessage("§6[IslandAdmin] §eUsage: /isadmin <subcommand>");
            return true;
        }

        String sub = args[0].toLowerCase();

        switch (sub) {
            case "create" -> {
                Player target = resolvePlayer(sender, args, 1); if (target == null) return true;
                plugin.getIslandManager()
                        .createIsland(target, IslandType.NORMAL)
                        .thenRun(() -> sender.sendMessage(
                                Lang.ADMIN_ISLAND_CREATED.replace("{player}", target.getName())));
            }
            case "delete" -> {
                Player target = resolvePlayer(sender, args, 1); if (target == null) return true;
                plugin.getIslandManager().deleteIsland(target);
                sender.sendMessage(Lang.ADMIN_ISLAND_DELETED.replace("{player}", target.getName()));
            }
            case "reset" -> {
                Player target = resolvePlayer(sender, args, 1); if (target == null) return true;
                plugin.getIslandManager().deleteIsland(target).thenRun(() ->
                        plugin.getIslandManager().createIsland(target, IslandType.NORMAL));
                sender.sendMessage(Lang.ADMIN_ISLAND_RESET.replace("{player}", target.getName()));
            }
            case "tp" -> {
                if (!(sender instanceof Player adminPlayer)) {
                    sender.sendMessage("§cMust be a player."); return true;
                }
                Player target = resolvePlayer(sender, args, 1); if (target == null) return true;
                IslandData island = plugin.getIslandManager().getIslandDataForPlayer(target.getUniqueId());
                if (island == null) { sender.sendMessage(Lang.ISLAND_NOT_FOUND); return true; }
                Location loc = IslandWorldUtil.getIslandSpawn(plugin, island);
                if (loc != null) adminPlayer.teleport(loc);
            }
            case "setlevel" -> {
                if (args.length < 3) { sender.sendMessage("§cUsage: /isadmin setlevel <player> <level>"); return true; }
                Player target = resolvePlayer(sender, args, 1); if (target == null) return true;
                int level;
                try { level = Integer.parseInt(args[2]); }
                catch (NumberFormatException e) { sender.sendMessage("§cInvalid level."); return true; }
                setLevel(sender, target, level);
            }
            case "addxp" -> {
                if (args.length < 3) { sender.sendMessage("§cUsage: /isadmin addxp <player> <amount>"); return true; }
                Player target = resolvePlayer(sender, args, 1); if (target == null) return true;
                int amount;
                try { amount = Integer.parseInt(args[2]); }
                catch (NumberFormatException e) { sender.sendMessage("§cInvalid amount."); return true; }
                addXp(sender, target, amount);
            }
            case "settrait" -> {
                if (args.length < 3) { sender.sendMessage("§cUsage: /isadmin settrait <player> <trait>"); return true; }
                Player target = resolvePlayer(sender, args, 1); if (target == null) return true;
                IslandTrait trait = resolveTrait(sender, args[2]); if (trait == null) return true;
                setTrait(sender, target, trait);
            }
            case "removereview" -> {
                if (args.length < 3) { sender.sendMessage("§cUsage: /isadmin removereview <ownerPlayer> <reviewId>"); return true; }
                Player owner = resolvePlayer(sender, args, 1); if (owner == null) return true;
                boolean removed = plugin.getReviewManager().removeReview(owner.getUniqueId(), args[2]);
                sender.sendMessage(removed ? Lang.REVIEW_REMOVED : Lang.REVIEW_NOT_FOUND);
            }
            case "clearreviews" -> {
                Player target = resolvePlayer(sender, args, 1); if (target == null) return true;
                plugin.getReviewManager().clearReviews(target.getUniqueId());
                sender.sendMessage(Lang.REVIEWS_CLEARED);
            }
            case "reload" -> {
                plugin.reloadConfig();
                IslandWorldUtil.reloadTemplate(plugin);
                sender.sendMessage(Lang.ADMIN_RELOAD);
            }
            case "template" -> handleTemplate(sender, args);
            case "fixdata" -> {
                Player target = resolvePlayer(sender, args, 1); if (target == null) return true;
                fixData(sender, target);
            }
            case "forceevent" -> {
                Player target = resolvePlayer(sender, args, 1); if (target == null) return true;
                IslandData island = plugin.getIslandManager().getIslandDataForPlayer(target.getUniqueId());
                if (island == null) { sender.sendMessage(Lang.ISLAND_NOT_FOUND); return true; }

                if (args.length >= 3) {
                    IslandEventType eventType;
                    try {
                        eventType = IslandEventType.valueOf(args[2].toUpperCase());
                    } catch (IllegalArgumentException e) {
                        sender.sendMessage("§cUnknown event type. Valid: "
                                + Arrays.toString(IslandEventType.values()));
                        return true;
                    }
                    plugin.getEventManager().fireEvent(island, eventType);
                } else {
                    plugin.getEventManager().fireEvent(island);
                }
                sender.sendMessage(Lang.PREFIX + "§aEvent fired on " + target.getName() + "'s island.");
            }
            default -> sender.sendMessage("§cUnknown subcommand. Use /isadmin for help.");
        }
        return true;
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private void setLevel(CommandSender sender, Player target, int targetLevel) {
        IslandData island = plugin.getIslandManager().getIslandDataForPlayer(target.getUniqueId());
        if (island == null) { sender.sendMessage(Lang.ISLAND_NOT_FOUND); return; }
        IslandProfile profile = IslandProfile.from(island);
        // Back-calculate XP needed for the desired level: level = sqrt(xp/100) → xp = 100*level^2
        int xp = 100 * targetLevel * targetLevel;
        // Reset total XP to exactly hit the target level
        while (profile.getIslandLevel() > 0) profile.addTotalXp(-profile.getTotalXp()); // reset
        profile.addTotalXp(xp);
        profile.save(island);
        plugin.getIslandManager().saveIsland(island);
        sender.sendMessage(Lang.ADMIN_SET_LEVEL
                .replace("{player}", target.getName())
                .replace("{level}", String.valueOf(targetLevel)));
    }

    private void addXp(CommandSender sender, Player target, int amount) {
        IslandData island = plugin.getIslandManager().getIslandDataForPlayer(target.getUniqueId());
        if (island == null) { sender.sendMessage(Lang.ISLAND_NOT_FOUND); return; }
        IslandProfile profile = IslandProfile.from(island);
        profile.addTotalXp(amount);
        profile.save(island);
        plugin.getIslandManager().saveIsland(island);
        sender.sendMessage(Lang.ADMIN_ADD_XP
                .replace("{player}", target.getName())
                .replace("{amount}", String.valueOf(amount)));
    }

    private void setTrait(CommandSender sender, Player target, IslandTrait trait) {
        IslandData island = plugin.getIslandManager().getIslandDataForPlayer(target.getUniqueId());
        if (island == null) { sender.sendMessage(Lang.ISLAND_NOT_FOUND); return; }
        IslandProfile profile = IslandProfile.from(island);
        profile.setTrait(trait);
        profile.save(island);
        plugin.getIslandManager().saveIsland(island);
        sender.sendMessage(Lang.ADMIN_SET_TRAIT
                .replace("{player}", target.getName())
                .replace("{trait}", trait.getDisplayName()));
    }

    private void fixData(CommandSender sender, Player target) {
        // Reload from DB and re-index
        plugin.getIslandManager().loadIslandForPlayer(target.getUniqueId())
                .thenRun(() -> sender.sendMessage(
                        Lang.ADMIN_FIX_DATA.replace("{player}", target.getName())));
    }

    private Player resolvePlayer(CommandSender sender, String[] args, int index) {
        if (args.length <= index) {
            sender.sendMessage("§cPlease specify a player name.");
            return null;
        }
        Player player = Bukkit.getPlayer(args[index]);
        if (player == null) {
            sender.sendMessage(Lang.PLAYER_NOT_FOUND);
            return null;
        }
        return player;
    }

    private IslandTrait resolveTrait(CommandSender sender, String name) {
        for (IslandTrait t : IslandTrait.values()) {
            if (t.name().equalsIgnoreCase(name) || t.getDisplayName().equalsIgnoreCase(name)) return t;
        }
        sender.sendMessage("§cUnknown trait. Valid: " + Arrays.toString(IslandTrait.values()));
        return null;
    }

    /** /isadmin template save [radius] | reload | info */
    private void handleTemplate(CommandSender sender, String[] args) {
        String action = args.length > 1 ? args[1].toLowerCase() : "info";
        switch (action) {
            case "reload" -> {
                var t = IslandWorldUtil.reloadTemplate(plugin);
                sender.sendMessage(t == null
                        ? "§6[IslandAdmin] §cNo usable island template found - new islands use the plain platform."
                        : "§6[IslandAdmin] §aIsland template reloaded: §f" + t.getName() + " §7(" + t.size() + " blocks)");
            }
            case "save" -> {
                if (!(sender instanceof Player p)) { sender.sendMessage("§cMust be a player."); return; }
                int radius = 24;
                if (args.length > 2) {
                    try { radius = Integer.parseInt(args[2]); }
                    catch (NumberFormatException e) { sender.sendMessage("§cInvalid radius."); return; }
                }
                radius = Math.max(4, Math.min(48, radius));
                // The block the admin stands on is the surface layer (dy = 0).
                Location centre = p.getLocation().getBlock().getLocation().subtract(0, 1, 0);
                String fileName = plugin.getConfig().getString("island.template.file", "default.sbisland");
                java.io.File target = new java.io.File(new java.io.File(plugin.getDataFolder(), "templates"), fileName);
                try {
                    int n = com.peropixel.sbislands.util.IslandTemplate.capture(centre, radius, 16, 24, target);
                    IslandWorldUtil.reloadTemplate(plugin);
                    sender.sendMessage("§6[IslandAdmin] §aSaved " + n + " blocks (radius " + radius
                            + ") to §ftemplates/" + fileName + "§a. New islands will use it.");
                } catch (java.io.IOException e) {
                    sender.sendMessage("§cCould not save the template: " + e.getMessage());
                }
            }
            default -> {
                var t = IslandWorldUtil.template(plugin);
                sender.sendMessage("§6[IslandAdmin] §eTemplate: §f" + (t == null ? "none (plain platform)" : t.getName() + " (" + t.size() + " blocks)"));
                sender.sendMessage("§7Stand on the surface at the centre of your build, then §f/isadmin template save [radius]§7.");
            }
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!sender.hasPermission("sbislands.admin")) return List.of();
        if (args.length == 1) {
            List<String> matches = new ArrayList<>();
            for (String sub : SUBCOMMANDS) if (sub.startsWith(args[0].toLowerCase())) matches.add(sub);
            return matches;
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("template")) {
            return Stream.of("save", "reload", "info")
                    .filter(n -> n.startsWith(args[1].toLowerCase())).toList();
        }
        if (args.length == 3 && args[0].equalsIgnoreCase("settrait")) {
            return Stream.of(IslandTrait.values()).map(Enum::name).filter(
                    n -> n.toLowerCase().startsWith(args[2].toLowerCase())).toList();
        }
        if (args.length == 3 && args[0].equalsIgnoreCase("forceevent")) {
            return Stream.of(IslandEventType.values())
                    .map(Enum::name)
                    .filter(n -> n.toLowerCase().startsWith(args[2].toLowerCase()))
                    .toList();
        }
        return List.of();
    }
}
