package com.peropixel.sbislands.util;

/**
 * Central store for all player-facing messages.
 *
 * <p>In a production plugin you'd load these from {@code messages.yml} at
 * startup. For now they are compile-time constants so the rest of the code
 * doesn't have null-check clutter, and can be replaced with a config-backed
 * version simply by changing how each field is populated.</p>
 *
 * <p>All messages support {@code §} colour codes. Placeholders use
 * {@code {key}} syntax and are replaced via {@code String#replace} at the
 * call site.</p>
 */
public final class Lang {

    private Lang() {}

    // ------------------------------------------------------------------
    // Prefix
    // ------------------------------------------------------------------
    public static String PREFIX = "§6[§eSkyBlock§6] §r";

    // ------------------------------------------------------------------
    // Generic
    // ------------------------------------------------------------------
    public static String DB_UNAVAILABLE   = PREFIX + "§cDatabase is temporarily unavailable. Try again in a moment.";
    public static String NO_PERMISSION    = PREFIX + "§cYou don't have permission to do that.";
    public static String PLAYER_NOT_FOUND = PREFIX + "§cPlayer not found or not online.";
    public static String NO_ISLAND        = PREFIX + "§cYou don't have an island yet. Use §e/is create§c to make one.";
    public static String ISLAND_NOT_FOUND = PREFIX + "§cThat island could not be found.";

    // ------------------------------------------------------------------
    // Island lifecycle
    // ------------------------------------------------------------------
    public static String ISLAND_ALREADY_EXISTS  = PREFIX + "§cYou already have an island!";
    public static String ISLAND_CREATED         = PREFIX + "§aYour §e{type} §aisland has been created! Trait: §b{trait}";
    public static String ISLAND_CREATE_FAILED   = PREFIX + "§cFailed to create island. Please try again.";
    public static String ISLAND_DELETED         = PREFIX + "§aYour island has been deleted.";
    public static String ISLAND_DELETE_FAILED   = PREFIX + "§cFailed to delete island.";
    public static String ISLAND_PRIVATE         = PREFIX + "§cThat island is private.";
    public static String NOT_OWNER              = PREFIX + "§cOnly the island owner can do that.";
    public static String CONFIRM_DELETE         = PREFIX + "§cAre you sure? Type §e/is delete confirm §cto permanently delete your island!";

    // ------------------------------------------------------------------
    // Teleportation
    // ------------------------------------------------------------------
    public static String NO_WARP             = PREFIX + "§cThat island has no warp set.";
    public static String TELEPORTED_TO_WARP  = PREFIX + "§aTeleported to §e{owner}§a's warp.";
    public static String WARP_SET            = PREFIX + "§aIsland warp updated to your current location.";

    // ------------------------------------------------------------------
    // Members & roles
    // ------------------------------------------------------------------
    public static String ALREADY_MEMBER     = PREFIX + "§cThat player is already a member.";
    public static String NOT_A_MEMBER       = PREFIX + "§cThat player is not a member of your island.";
    public static String OWNER_CANNOT_LEAVE = PREFIX + "§cYou are the island owner — use §e/is delete §cto remove the island.";
    public static String CANNOT_CHANGE_ROLE = PREFIX + "§cThat role change is not allowed.";
    public static String INVITE_SENT        = PREFIX + "§aInvite sent to §e{player}§a.";
    public static String INVITE_RECEIVED    = PREFIX + "§e{player} §ahas invited you to their island. Type §e/is accept §ato join.";
    public static String NO_PENDING_INVITE  = PREFIX + "§cYou don't have a pending island invite.";
    public static String JOINED_ISLAND      = PREFIX + "§aYou joined the island!";
    public static String LEFT_ISLAND        = PREFIX + "§aYou left the island.";
    public static String KICKED_PLAYER      = PREFIX + "§aKicked §e{player} §afrom your island.";
    public static String YOU_WERE_KICKED    = PREFIX + "§cYou were kicked from §e{island}§c's island.";
    public static String PROMOTED_PLAYER    = PREFIX + "§aPromoted §e{player} §ato §b{role}§a.";
    public static String DEMOTED_PLAYER     = PREFIX + "§aDemoted §e{player} §ato §b{role}§a.";
    public static String YOUR_ROLE_CHANGED  = PREFIX + "§aYour island role is now §b{role}§a.";
    public static String DENY_INVITE        = PREFIX + "§aYou declined the island invite.";

    // ------------------------------------------------------------------
    // Skills & XP
    // ------------------------------------------------------------------
    public static String SKILL_LEVEL_UP  = PREFIX + "§6★ §e{skill} §6skill levelled up! §aNew level: §e{level}";
    public static String ISLAND_LEVEL_UP = PREFIX + "§6✦ §eYour island reached level §6{level}§e! §aTrait has evolved!";

    // ------------------------------------------------------------------
    // Traits
    // ------------------------------------------------------------------
    public static String TRAIT_REROLLED       = PREFIX + "§aYour island trait has been rerolled to: §b{trait}§a!";
    public static String NO_REROLL_TOKENS     = PREFIX + "§cYou don't have any trait reroll tokens.";
    public static String TRAIT_EVOLVED        = PREFIX + "§6✦ §eYour island trait §b{trait} §ehas evolved to tier §6{tier}§e!";

    // ------------------------------------------------------------------
    // Events
    // ------------------------------------------------------------------
    public static String EVENT_STARTED = PREFIX + "\n§6§l☄ ISLAND EVENT — {event}\n§e{desc}\n§7Duration: §f{duration}s\n";
    public static String EVENT_ENDED   = PREFIX + "§7The §f{event} §7event has ended.";
    public static String NO_ACTIVE_EVENT = PREFIX + "§7Your island has no active event right now.";

    // ------------------------------------------------------------------
    // Build limits
    // ------------------------------------------------------------------
    public static String LIMIT_BLOCKS     = PREFIX + "§cBlock limit reached! (max {max}) Level up your island or upgrade your Utility skill.";
    public static String LIMIT_ENTITIES   = PREFIX + "§cEntity limit reached! (max {max})";
    public static String LIMIT_HOPPERS    = PREFIX + "§cHopper limit reached! (max {max})";
    public static String LIMIT_GENERATORS = PREFIX + "§cGenerator limit reached! (max {max})";
    public static String LIMIT_STORAGE    = PREFIX + "§cStorage limit reached! (max {max})";

    // ------------------------------------------------------------------
    // Reviews
    // ------------------------------------------------------------------
    public static String CANNOT_REVIEW_OWN  = PREFIX + "§cYou cannot review your own island.";
    public static String REVIEW_TEXT_INVALID = PREFIX + "§cReview text must be between 1 and 200 characters.";
    public static String REVIEW_RATING_INVALID = PREFIX + "§cRating must be a number from 1 to 5.";
    public static String REVIEW_POSTED      = PREFIX + "§aReview posted! ({stars})";
    public static String REVIEW_NOT_FOUND   = PREFIX + "§cReview not found.";
    public static String REVIEW_LIKED       = PREFIX + "§a👍 Review liked!";
    public static String REVIEW_UNLIKED     = PREFIX + "§7Review unliked.";
    public static String REVIEW_REMOVED     = PREFIX + "§aReview removed.";
    public static String REVIEWS_CLEARED    = PREFIX + "§aAll reviews cleared.";

    // ------------------------------------------------------------------
    // Admin
    // ------------------------------------------------------------------
    public static String ADMIN_ISLAND_CREATED = PREFIX + "§aCreated island for §e{player}§a.";
    public static String ADMIN_ISLAND_DELETED = PREFIX + "§aDeleted island for §e{player}§a.";
    public static String ADMIN_ISLAND_RESET   = PREFIX + "§aIsland reset for §e{player}§a.";
    public static String ADMIN_SET_LEVEL      = PREFIX + "§aSet island level to §e{level} §afor §e{player}§a.";
    public static String ADMIN_SET_TRAIT      = PREFIX + "§aSet island trait to §e{trait} §afor §e{player}§a.";
    public static String ADMIN_ADD_XP         = PREFIX + "§aAdded §e{amount} §aXP to §e{player}§a's island.";
    public static String ADMIN_RELOAD         = PREFIX + "§aConfiguration reloaded.";
    public static String ADMIN_FIX_DATA       = PREFIX + "§aData fix attempted for §e{player}§a.";

    // ------------------------------------------------------------------
    // Top / leaderboard
    // ------------------------------------------------------------------
    public static String TOP_HEADER = PREFIX + "§6--- §eTop Islands §6---";
    public static String TOP_ENTRY  = "§7#{rank} §e{owner} §7| Level §a{level} §7| Trait §b{trait}";

    public static String colored(String msg) {
        return msg.replace("&", "§");
    }
}
