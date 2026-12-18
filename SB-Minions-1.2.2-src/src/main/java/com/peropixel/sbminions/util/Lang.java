package com.peropixel.sbminions.util;

public final class Lang {
    private Lang() {}

    public static final String PREFIX = "§6[§eMinions§6] §r";

    public static final String NO_PERMISSION    = PREFIX + "§cYou don't have permission to do that.";
    public static final String PLAYER_ONLY      = PREFIX + "§cThis command can only be used by players.";
    public static final String MINION_NOT_FOUND = PREFIX + "§cMinion not found.";
    public static final String AT_LIMIT         = PREFIX + "§cYou have reached your island's minion limit! Upgrade your island level to place more.";
    public static final String PLACEMENT_FAILED = PREFIX + "§cMinion placement failed. Try a different location.";
    public static final String NOT_ISLAND_WORLD = PREFIX + "§cMinions can only be placed on your island.";
    public static final String INVALID_TYPE     = PREFIX + "§cUnknown minion type. Use /minion types for a list.";
    public static final String INVALID_MODULE   = PREFIX + "§cUnknown module. Use /minion modules for a list.";
    public static final String NO_MINION_ITEM   = PREFIX + "§cYou need a valid minion item in your hand to place one.";
    public static final String CANT_AFFORD      = PREFIX + "§cYou cannot afford this upgrade.";
    public static final String MODULE_NO_SLOT   = PREFIX + "§cNo free module slots! Unlock a slot first with §e/minion slot <id>§c.";
    public static final String MODULE_INSTALLED = PREFIX + "§aModule installed successfully!";
    public static final String SLOT_UNLOCKED    = PREFIX + "§aNew module slot unlocked!";
    public static final String TIER_UPGRADED    = PREFIX + "§a✦ Minion upgraded to tier §e{tier}§a!";
    public static final String MODE_CHANGED     = PREFIX + "§aMinion behavior mode set to §e{mode}§a.";
    public static final String ENERGY_ADDED     = PREFIX + "§aAdded §e{amount} §aenergy. New total: §e{total}§a.";
    public static final String PLACED           = PREFIX + "§aMinion placed! Type: §e{type} §a| Use §e/minion info §afor details.";
    public static final String REMOVED          = PREFIX + "§aMinion removed and returned to your inventory.";
    public static final String DB_UNAVAILABLE   = PREFIX + "§cDatabase unavailable. Try again shortly.";
    public static final String ADMIN_SPAWNED    = PREFIX + "§aSpawned §e{type} §aminion for §e{player}§a.";
    public static final String ADMIN_REMOVED    = PREFIX + "§aRemoved minion §e{id}§a.";
    public static final String ADMIN_RELOAD     = PREFIX + "§aConfiguration reloaded.";

    public static final String COLLECTED        = PREFIX + "§aCollected §e{items} §aitems from §e{minions} §aminion(s).";
    public static final String COLLECT_PARTIAL  = PREFIX + "§eYour inventory is full - §6{left} §eitems are still stored in your minions.";
    public static final String NOTHING_TO_COLLECT = PREFIX + "§7Nothing to collect - your minion storage is empty.";
    public static final String NO_MINIONS       = PREFIX + "§7You have no placed minions.";
    public static final String UNLOCKED_NEW     = PREFIX + "§a✔ Unlocked a new minion: §e{type}§a! §7(/minion overview)";
}
