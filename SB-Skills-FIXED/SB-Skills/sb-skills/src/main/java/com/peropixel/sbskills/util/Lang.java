package com.peropixel.sbskills.util;

/**
 * Central store for all player-facing messages used by SB-Skills.
 * Placeholders use {key} syntax, substituted via String#replace at the call site.
 */
public final class Lang {

    private Lang() {}

    public static final String PREFIX = "§6[§eSkills§6] §r";

    // ------------------------------------------------------------------
    // Generic
    // ------------------------------------------------------------------
    public static final String NO_PERMISSION    = PREFIX + "§cYou don't have permission to do that.";
    public static final String PLAYER_ONLY      = PREFIX + "§cThis command can only be used by players.";
    public static final String DB_UNAVAILABLE   = PREFIX + "§cDatabase is temporarily unavailable. Try again shortly.";
    public static final String PLAYER_NOT_FOUND = PREFIX + "§cPlayer §e{player} §cwas not found.";
    public static final String INVALID_SKILL    = PREFIX + "§cUnknown skill. Valid: mining, farming, combat, foraging, fishing.";

    // ------------------------------------------------------------------
    // XP / Level
    // ------------------------------------------------------------------
    public static final String LEVEL_UP = PREFIX + "§6✦ §e{skill} §6levelled up to §e{level}§6! "
                                         + "§7(+{tokens} skill tokens)";
    public static final String MAX_LEVEL_REACHED = PREFIX + "§6§l✦✦✦ §e{skill} §6§lhas reached the maximum level! §6§l✦✦✦";

    // ------------------------------------------------------------------
    // Path system
    // ------------------------------------------------------------------
    public static final String PATH_CHOICE_AVAILABLE = PREFIX + "§d§l✦ §e{skill} §d§lspecialization unlocked! "
                                                       + "§7Use §e/skill paths {skill} §7to choose your path.";
    public static final String PATH_CHOSEN  = PREFIX + "§aYou chose the §e{path} §apath for §e{skill}§a!";
    public static final String PATH_ALREADY_CHOSEN = PREFIX + "§cYou have already chosen a path for this skill.";
    public static final String PATH_NOT_UNLOCKED = PREFIX + "§cYou need level §e{level} §cin this skill to choose a path.";
    public static final String PATH_UPGRADED = PREFIX + "§a§e{path} §aupgraded to level §e{level}§a!";
    public static final String PATH_UPGRADE_FAILED_TOKENS = PREFIX + "§cYou don't have enough skill tokens. "
                                                            + "Cost: §e{cost} §ctokens.";
    public static final String PATH_UPGRADE_MAXED = PREFIX + "§cThis path is already at maximum upgrade level.";
    public static final String NO_PATH_CHOSEN_YET = PREFIX + "§cYou haven't chosen a path for this skill yet.";

    // ------------------------------------------------------------------
    // Abilities
    // ------------------------------------------------------------------
    public static final String ABILITY_UNLOCKED = PREFIX + "§d§l✦ Ability Unlocked: §e{ability} §7({skill})";
    public static final String ABILITY_NOT_UNLOCKED = PREFIX + "§cYou need level §e{level} §cto unlock this ability.";
    public static final String ABILITY_ON_COOLDOWN  = PREFIX + "§c{ability} §cis on cooldown for §e{seconds}s§c.";
    public static final String ABILITY_USED         = PREFIX + "§d✦ §e{ability} §dactivated!";
    public static final String ABILITY_NO_PATH      = PREFIX + "§cChoose a specialization path first to power up your ability.";

    // ------------------------------------------------------------------
    // Missions
    // ------------------------------------------------------------------
    public static final String MISSION_PROGRESS    = PREFIX + "§7Mission progress: §e{mission} §7({progress}/{target})";
    public static final String MISSION_COMPLETE     = PREFIX + "§6§l✦ Mission Complete! §e{mission}§6. "
                                                      + "Claim your reward with §e/skill missions§6!";
    public static final String MISSION_CLAIMED      = PREFIX + "§aClaimed §e{xp} XP §aand §e{tokens} tokens §afor completing §e{mission}§a!";
    public static final String MISSION_NOT_COMPLETE = PREFIX + "§cThis mission isn't complete yet.";
    public static final String MISSION_ALREADY_CLAIMED = PREFIX + "§cYou already claimed this mission's reward.";
    public static final String MISSION_RESET_DEATH  = PREFIX + "§cYou died! Some mission progress has been reset.";

    // ------------------------------------------------------------------
    // Admin
    // ------------------------------------------------------------------
    public static final String ADMIN_SET_LEVEL = PREFIX + "§aSet §e{player}§a's §e{skill} §ato level §e{level}§a.";
    public static final String ADMIN_ADD_XP    = PREFIX + "§aAdded §e{amount} XP §ato §e{player}§a's §e{skill}§a.";
    public static final String ADMIN_SET_PATH  = PREFIX + "§aSet §e{player}§a's §e{skill} §apath to §e{path}§a.";
    public static final String ADMIN_RESET     = PREFIX + "§aReset all skill data for §e{player}§a.";
    public static final String ADMIN_RELOAD    = PREFIX + "§aConfiguration reloaded.";
}
