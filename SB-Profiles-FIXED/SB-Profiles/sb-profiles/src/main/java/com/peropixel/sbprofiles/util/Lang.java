package com.peropixel.sbprofiles.util;

/**
 * Central store for all player-facing messages used by SB-Profiles.
 * Every constant is a plain {@code String} with {@code §} colour codes.
 * Placeholders use {@code {key}} syntax and are substituted via
 * {@link String#replace(CharSequence, CharSequence)} at the call site.
 */
public final class Lang {

    private Lang() {}

    public static final String PREFIX = "§6[§eProfiles§6] §r";

    // ------------------------------------------------------------------
    // Generic
    // ------------------------------------------------------------------
    public static final String NO_PERMISSION    = PREFIX + "§cYou don't have permission to do that.";
    public static final String PLAYER_ONLY      = PREFIX + "§cThis command can only be used by players.";
    public static final String DB_UNAVAILABLE   = PREFIX + "§cDatabase is temporarily unavailable. Try again shortly.";
    public static final String CORE_UNAVAILABLE = PREFIX + "§cSB-DatabaseCore is not available. Contact an admin.";

    // ------------------------------------------------------------------
    // Profile creation
    // ------------------------------------------------------------------
    public static final String PROFILE_CREATED        = PREFIX + "§aProfile §e{name} §acreated! Use §e/profile switch {slot} §ato activate it.";
    public static final String PROFILE_ALREADY_EXISTS = PREFIX + "§cYou already have a profile in that slot.";
    public static final String PROFILE_LIMIT_REACHED  = PREFIX + "§cYou have reached your profile limit §7(§f{max}§7). Delete one first.";
    public static final String PROFILE_NAME_TOO_LONG  = PREFIX + "§cProfile name is too long. Maximum §e{max} §ccharacters.";
    public static final String PROFILE_NAME_INVALID   = PREFIX + "§cProfile name can only contain letters, numbers, spaces and underscores.";
    public static final String CREATING_PROFILE       = PREFIX + "§7Creating profile §e{name}§7...";

    // ------------------------------------------------------------------
    // Profile switching
    // ------------------------------------------------------------------
    public static final String SWITCHING_PROFILE    = PREFIX + "§7Switching to §e{name}§7... Please wait.";
    public static final String SWITCHED_PROFILE     = PREFIX + "§aSwitched to profile §e{name}§a!";
    public static final String ALREADY_ACTIVE       = PREFIX + "§eProfile §f{name} §eis already active.";
    public static final String SWITCH_COOLDOWN      = PREFIX + "§cPlease wait §e{seconds}s §cbefore switching again.";
    public static final String SWITCH_IN_PROGRESS   = PREFIX + "§cA profile switch is already in progress. Please wait.";

    // ------------------------------------------------------------------
    // Profile deletion
    // ------------------------------------------------------------------
    public static final String CONFIRM_DELETE        = PREFIX + "§cAre you sure you want to delete §e{name}§c? " +
                                                       "Type §e/profile delete {slot} confirm §cto confirm. §7This cannot be undone!";
    public static final String PROFILE_DELETED       = PREFIX + "§aProfile §e{name} §adeleted.";
    public static final String CANNOT_DELETE_ACTIVE  = PREFIX + "§cYou cannot delete your active profile. Switch to another first.";
    public static final String CANNOT_DELETE_ONLY    = PREFIX + "§cYou cannot delete your only profile.";

    // ------------------------------------------------------------------
    // Profile not found / invalid
    // ------------------------------------------------------------------
    public static final String PROFILE_NOT_FOUND  = PREFIX + "§cProfile not found. Use §e/profile menu §cto see your profiles.";
    public static final String INVALID_SLOT       = PREFIX + "§cInvalid slot number.";
    public static final String NO_PROFILES        = PREFIX + "§cYou have no profiles yet. Use §e/profile create §cto make one.";

    // ------------------------------------------------------------------
    // Admin
    // ------------------------------------------------------------------
    public static final String ADMIN_DELETED_ALL  = PREFIX + "§aDeleted all profiles for §e{player}§a.";
    public static final String ADMIN_SWITCHED     = PREFIX + "§aForce-switched §e{player} §ato slot §e{slot}§a.";
    public static final String ADMIN_RELOAD       = PREFIX + "§aConfiguration reloaded.";

    // ------------------------------------------------------------------
    // Help
    // ------------------------------------------------------------------
    public static final String HELP_HEADER  = PREFIX + "§6--- §eProfile Commands §6---";
    public static final String HELP_CREATE  = "§e/profile create [name] §7— Create a new profile";
    public static final String HELP_SWITCH  = "§e/profile switch <slot> §7— Switch to a profile";
    public static final String HELP_DELETE  = "§e/profile delete <slot> §7— Delete a profile";
    public static final String HELP_MENU    = "§e/profile menu §7— Open profile GUI";
    public static final String HELP_LIST    = "§e/profile list §7— List all your profiles";
    public static final String HELP_INFO    = "§e/profile info [slot] §7— View profile details";
    public static final String HELP_RENAME  = "§e/profile rename <slot> <name> §7— Rename a profile";
}
