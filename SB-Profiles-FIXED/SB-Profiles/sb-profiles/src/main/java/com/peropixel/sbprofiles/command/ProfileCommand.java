package com.peropixel.sbprofiles.command;

import com.peropixel.sbprofiles.SBProfiles;
import com.peropixel.sbprofiles.model.PlayerProfileState;
import com.peropixel.sbprofiles.model.Profile;
import com.peropixel.sbprofiles.util.Lang;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

/**
 * Handles the {@code /profile} command (aliases: {@code /profiles}, {@code /prof}).
 *
 * <h2>Subcommands</h2>
 * <pre>
 * /profile menu                    – open GUI
 * /profile create [name]           – create a new profile
 * /profile switch <slot>           – switch to profile by slot number
 * /profile delete <slot> [confirm] – delete a profile
 * /profile list                    – list all profiles in chat
 * /profile info [slot]             – show detailed info for a slot
 * /profile rename <slot> <name>    – rename a profile
 * /profile help                    – show help
 *
 * Admin subcommands (sbprofiles.admin):
 * /profile admin delete <player>   – delete all profiles for a player
 * /profile admin switch <player> <slot> – force-switch a player's profile
 * /profile admin reload            – reload config
 * </pre>
 */
public class ProfileCommand implements CommandExecutor, TabCompleter {

    private static final Pattern VALID_NAME = Pattern.compile("^[a-zA-Z0-9 _]+$");
    private static final SimpleDateFormat DATE_FMT = new SimpleDateFormat("dd/MM/yyyy HH:mm");

    private final SBProfiles plugin;

    /** Players who typed /profile delete <slot> and are waiting to confirm. */
    private final Set<UUID> pendingDelete = ConcurrentHashMap.newKeySet();

    private static final List<String> SUBCOMMANDS = List.of(
            "menu", "create", "switch", "delete", "list", "info", "rename", "help", "admin"
    );

    public ProfileCommand(SBProfiles plugin) {
        this.plugin = plugin;
    }

    // ------------------------------------------------------------------
    // Command routing
    // ------------------------------------------------------------------

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(Lang.PLAYER_ONLY);
            return true;
        }

        if (!player.hasPermission("sbprofiles.use")) {
            player.sendMessage(Lang.NO_PERMISSION);
            return true;
        }

        String sub = args.length > 0 ? args[0].toLowerCase() : "menu";

        switch (sub) {
            case "menu"   -> plugin.getProfileGUI().open(player);
            case "create" -> handleCreate(player, args);
            case "switch" -> handleSwitch(player, args);
            case "delete" -> handleDelete(player, args);
            case "list"   -> handleList(player);
            case "info"   -> handleInfo(player, args);
            case "rename" -> handleRename(player, args);
            case "admin"  -> handleAdmin(player, args);
            default       -> sendHelp(player);
        }

        return true;
    }

    // ------------------------------------------------------------------
    // /profile create [name]
    // ------------------------------------------------------------------

    private void handleCreate(Player player, String[] args) {
        int maxName = plugin.getConfig().getInt("profiles.max-name-length", 16);
        PlayerProfileState state = plugin.getProfileManager().getState(player.getUniqueId());
        if (state == null) { player.sendMessage(Lang.CORE_UNAVAILABLE); return; }

        String name;
        if (args.length >= 2) {
            // Join remaining args so "/profile create My Island" works
            name = String.join(" ", List.of(args).subList(1, args.length));
        } else {
            // Auto-name: "Profile N"
            name = plugin.getConfig()
                    .getString("profiles.default-name", "Profile {number}")
                    .replace("{number}", String.valueOf(state.getProfileCount() + 1));
        }

        if (name.length() > maxName) {
            player.sendMessage(Lang.PROFILE_NAME_TOO_LONG.replace("{max}", String.valueOf(maxName)));
            return;
        }
        if (!VALID_NAME.matcher(name).matches()) {
            player.sendMessage(Lang.PROFILE_NAME_INVALID);
            return;
        }

        plugin.getProfileManager().createProfile(player, name);
    }

    // ------------------------------------------------------------------
    // /profile switch <slot>
    // ------------------------------------------------------------------

    private void handleSwitch(Player player, String[] args) {
        if (args.length < 2) {
            player.sendMessage(Lang.PREFIX + "§cUsage: /profile switch <slot>");
            return;
        }
        int slot = parseSlot(player, args[1]);
        if (slot < 0) return;
        plugin.getProfileManager().switchProfile(player, slot);
    }

    // ------------------------------------------------------------------
    // /profile delete <slot> [confirm]
    // ------------------------------------------------------------------

    private void handleDelete(Player player, String[] args) {
        if (args.length < 2) {
            player.sendMessage(Lang.PREFIX + "§cUsage: /profile delete <slot>");
            return;
        }
        int slot = parseSlot(player, args[1]);
        if (slot < 0) return;

        PlayerProfileState state = plugin.getProfileManager().getState(player.getUniqueId());
        if (state == null) { player.sendMessage(Lang.CORE_UNAVAILABLE); return; }

        Profile target = state.getProfile(slot);
        if (target == null) { player.sendMessage(Lang.PROFILE_NOT_FOUND); return; }

        boolean confirmed = args.length >= 3 && args[2].equalsIgnoreCase("confirm");

        if (confirmed || pendingDelete.contains(player.getUniqueId())) {
            pendingDelete.remove(player.getUniqueId());
            plugin.getProfileManager().deleteProfile(player, slot);
        } else {
            pendingDelete.add(player.getUniqueId());
            // Auto-expire after 30 seconds
            Bukkit.getScheduler().runTaskLater(plugin,
                    () -> pendingDelete.remove(player.getUniqueId()), 30 * 20L);
            player.sendMessage(Lang.CONFIRM_DELETE
                    .replace("{name}", target.getName())
                    .replace("{slot}", String.valueOf(target.getDisplayNumber())));
        }
    }

    // ------------------------------------------------------------------
    // /profile list
    // ------------------------------------------------------------------

    private void handleList(Player player) {
        PlayerProfileState state = plugin.getProfileManager().getState(player.getUniqueId());
        if (state == null) { player.sendMessage(Lang.CORE_UNAVAILABLE); return; }

        List<Profile> profiles = state.getProfiles();
        if (profiles.isEmpty()) { player.sendMessage(Lang.NO_PROFILES); return; }

        player.sendMessage(Lang.PREFIX + "§6--- §eYour Profiles §6---");
        for (Profile p : profiles) {
            boolean isActive = p.getSlot() == state.getActiveSlot();
            String indicator = isActive ? ChatColor.GREEN + " ✔ [ACTIVE]" : "";
            player.sendMessage(
                    ChatColor.GRAY + "  Slot " + ChatColor.WHITE + p.getDisplayNumber()
                    + ChatColor.GRAY + " — " + ChatColor.YELLOW + p.getName()
                    + indicator
                    + ChatColor.DARK_GRAY + " (last used: "
                    + DATE_FMT.format(new Date(p.getLastUsedAt())) + ")"
            );
        }
        int max = plugin.getProfileManager().getMaxSlots(player);
        player.sendMessage(ChatColor.GRAY + "  " + profiles.size() + "/" + max + " slots used.");
    }

    // ------------------------------------------------------------------
    // /profile info [slot]
    // ------------------------------------------------------------------

    private void handleInfo(Player player, String[] args) {
        PlayerProfileState state = plugin.getProfileManager().getState(player.getUniqueId());
        if (state == null) { player.sendMessage(Lang.CORE_UNAVAILABLE); return; }

        Profile profile;
        if (args.length >= 2) {
            int slot = parseSlot(player, args[1]);
            if (slot < 0) return;
            profile = state.getProfile(slot);
            if (profile == null) { player.sendMessage(Lang.PROFILE_NOT_FOUND); return; }
        } else {
            profile = state.getActiveProfile();
            if (profile == null) { player.sendMessage(Lang.NO_PROFILES); return; }
        }

        boolean isActive = profile.getSlot() == state.getActiveSlot();

        player.sendMessage(Lang.PREFIX + "§6--- §eProfile Info §6---");
        player.sendMessage("  §7Name:      §f" + profile.getName());
        player.sendMessage("  §7Slot:      §f" + profile.getDisplayNumber());
        player.sendMessage("  §7Status:    " + (isActive ? "§aActive" : "§7Inactive"));
        player.sendMessage("  §7Created:   §f" + DATE_FMT.format(new Date(profile.getCreatedAt())));
        player.sendMessage("  §7Last used: §f" + DATE_FMT.format(new Date(profile.getLastUsedAt())));
        if (profile.hasSavedLocation()) {
            player.sendMessage("  §7Saved loc: §f" + profile.getSavedWorld()
                    + " §7(" + String.format("%.0f, %.0f, %.0f",
                    profile.getSavedX(), profile.getSavedY(), profile.getSavedZ()) + ")");
        }

        // SB-Core stats (from cache if active)
        var db = com.peropixel.sbcore.api.SBCoreProvider.get();
        if (db != null && db.isLoaded(profile.getVirtualUuid())) {
            player.sendMessage("  §7Coins:     §6" + String.format("%,.1f", db.getCoins(profile.getVirtualUuid())));
            Integer isl = db.getIslandId(profile.getVirtualUuid());
            player.sendMessage("  §7Island:    " + (isl != null ? "§aID #" + isl : "§cNone"));
        }
    }

    // ------------------------------------------------------------------
    // /profile rename <slot> <name>
    // ------------------------------------------------------------------

    private void handleRename(Player player, String[] args) {
        if (args.length < 3) {
            player.sendMessage(Lang.PREFIX + "§cUsage: /profile rename <slot> <name>");
            return;
        }
        int slot = parseSlot(player, args[1]);
        if (slot < 0) return;

        String name = String.join(" ", List.of(args).subList(2, args.length));
        int maxName = plugin.getConfig().getInt("profiles.max-name-length", 16);
        if (name.length() > maxName) {
            player.sendMessage(Lang.PROFILE_NAME_TOO_LONG.replace("{max}", String.valueOf(maxName)));
            return;
        }
        if (!VALID_NAME.matcher(name).matches()) {
            player.sendMessage(Lang.PROFILE_NAME_INVALID);
            return;
        }

        plugin.getProfileManager().renameProfile(player, slot, name);
    }

    // ------------------------------------------------------------------
    // /profile admin ...
    // ------------------------------------------------------------------

    private void handleAdmin(Player player, String[] args) {
        if (!player.hasPermission("sbprofiles.admin")) {
            player.sendMessage(Lang.NO_PERMISSION);
            return;
        }

        if (args.length < 2) {
            player.sendMessage(Lang.PREFIX + "§cUsage: /profile admin <delete|switch|reload> [args...]");
            return;
        }

        switch (args[1].toLowerCase()) {
            case "delete" -> {
                if (args.length < 3) {
                    player.sendMessage(Lang.PREFIX + "§cUsage: /profile admin delete <player>");
                    return;
                }
                Player target = Bukkit.getPlayer(args[2]);
                if (target == null) {
                    player.sendMessage(Lang.PREFIX + "§cPlayer not found or not online.");
                    return;
                }
                plugin.getProfileManager().adminDeleteAll(target.getUniqueId())
                        .thenRun(() -> Bukkit.getScheduler().runTask(plugin, () ->
                                player.sendMessage(Lang.ADMIN_DELETED_ALL
                                        .replace("{player}", target.getName()))));
            }
            case "switch" -> {
                if (args.length < 4) {
                    player.sendMessage(Lang.PREFIX + "§cUsage: /profile admin switch <player> <slot>");
                    return;
                }
                Player target = Bukkit.getPlayer(args[2]);
                if (target == null) {
                    player.sendMessage(Lang.PREFIX + "§cPlayer not found or not online.");
                    return;
                }
                int slot = parseSlot(player, args[3]);
                if (slot < 0) return;
                plugin.getProfileManager().switchProfile(target, slot);
                player.sendMessage(Lang.ADMIN_SWITCHED
                        .replace("{player}", target.getName())
                        .replace("{slot}", String.valueOf(slot + 1)));
            }
            case "reload" -> {
                plugin.reloadConfig();
                player.sendMessage(Lang.ADMIN_RELOAD);
            }
            default -> player.sendMessage(Lang.PREFIX + "§cUnknown admin subcommand.");
        }
    }

    // ------------------------------------------------------------------
    // Help
    // ------------------------------------------------------------------

    private void sendHelp(Player player) {
        player.sendMessage(Lang.HELP_HEADER);
        player.sendMessage(Lang.HELP_CREATE);
        player.sendMessage(Lang.HELP_SWITCH);
        player.sendMessage(Lang.HELP_DELETE);
        player.sendMessage(Lang.HELP_MENU);
        player.sendMessage(Lang.HELP_LIST);
        player.sendMessage(Lang.HELP_INFO);
        player.sendMessage(Lang.HELP_RENAME);
        if (player.hasPermission("sbprofiles.admin")) {
            player.sendMessage("§c/profile admin delete <player> §7— Delete all player profiles");
            player.sendMessage("§c/profile admin switch <player> <slot> §7— Force-switch profile");
            player.sendMessage("§c/profile admin reload §7— Reload config");
        }
    }

    // ------------------------------------------------------------------
    // Tab completion
    // ------------------------------------------------------------------

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!(sender instanceof Player player)) return List.of();

        if (args.length == 1) {
            return SUBCOMMANDS.stream()
                    .filter(s -> s.startsWith(args[0].toLowerCase()))
                    .toList();
        }

        if (args.length == 2 && args[0].equalsIgnoreCase("switch")) {
            PlayerProfileState state = plugin.getProfileManager().getState(player.getUniqueId());
            if (state != null) {
                return state.getProfiles().stream()
                        .map(p -> String.valueOf(p.getDisplayNumber()))
                        .filter(n -> n.startsWith(args[1]))
                        .toList();
            }
        }

        if (args.length == 2 && args[0].equalsIgnoreCase("delete")) {
            PlayerProfileState state = plugin.getProfileManager().getState(player.getUniqueId());
            if (state != null) {
                return state.getProfiles().stream()
                        .filter(p -> p.getSlot() != state.getActiveSlot())
                        .map(p -> String.valueOf(p.getDisplayNumber()))
                        .filter(n -> n.startsWith(args[1]))
                        .toList();
            }
        }

        if (args.length == 2 && args[0].equalsIgnoreCase("admin")
                && player.hasPermission("sbprofiles.admin")) {
            return List.of("delete", "switch", "reload").stream()
                    .filter(s -> s.startsWith(args[1].toLowerCase()))
                    .toList();
        }

        return List.of();
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    /**
     * Parses a 1-based slot number from a string and converts to 0-based.
     * Returns -1 and sends an error message on failure.
     */
    private int parseSlot(Player player, String raw) {
        try {
            int display = Integer.parseInt(raw);
            if (display < 1) throw new NumberFormatException();
            return display - 1; // convert 1-based display → 0-based slot
        } catch (NumberFormatException ex) {
            player.sendMessage(Lang.INVALID_SLOT);
            return -1;
        }
    }
}
