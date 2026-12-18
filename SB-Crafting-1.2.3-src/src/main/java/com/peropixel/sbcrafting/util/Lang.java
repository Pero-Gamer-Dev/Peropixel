package com.peropixel.sbcrafting.util;
public final class Lang {
    private Lang(){}
    public static final String PREFIX="§6[§eCrafting§6] §r";
    public static final String NO_PERMISSION=PREFIX+"§cYou don't have permission.";
    public static final String PLAYER_ONLY=PREFIX+"§cPlayers only.";
    public static final String RECIPE_NOT_FOUND=PREFIX+"§cRecipe §e{id} §cnot found.";
    public static final String INVALID_AMOUNT=PREFIX+"§cInvalid amount.";
    public static final String RECIPE_UNLOCKED=PREFIX+"§a✦ Recipe unlocked: §e{name}§a!";
    public static final String RECIPE_NOT_UNLOCKED=PREFIX+"§cYou haven't unlocked §e{name}§c yet.";
    public static final String REQUIREMENTS_NOT_MET=PREFIX+"§cRequirements not met for §e{name}§c.";
    public static final String NO_INGREDIENTS=PREFIX+"§cYou don't have the required materials.";
    public static final String CRAFTING_DONE=PREFIX+"§a✦ Crafted §e{amount}x {name}§a!";
    public static final String QUEUE_ADDED=PREFIX+"§aAdded §e{amount}x {name} §ato queue.";
    public static final String QUEUE_FULL=PREFIX+"§cQueue full ({max} items max).";
    public static final String AUTO_CRAFT_ON=PREFIX+"§aAuto-craft enabled.";
    public static final String AUTO_CRAFT_OFF=PREFIX+"§cAuto-craft disabled.";
    public static final String INVENTORY_FULL=PREFIX+"§cInventory full! Item dropped at your feet.";
    public static final String MASTERY_UP=PREFIX+"§6✦ §eMastery for §f{name} §eup to level §6{level}§e!";
    public static final String STATION_REQUIRED=PREFIX+"§cThis recipe requires a §e{station}§c station.";
    public static final String STATION_PLACED=PREFIX+"§a{station} §aplaced! Right-click to use.";
    public static final String STATION_UPGRADED=PREFIX+"§a{station} §aupgraded to level §e{level}§a!";
    public static final String STATION_MAX_LEVEL=PREFIX+"§cStation already at max level.";
    public static final String RECIPE_CREATED=PREFIX+"§aRecipe §e{id} §acreated.";
    public static final String RECIPE_DELETED=PREFIX+"§aRecipe §e{id} §adeleted.";
    public static final String RECIPE_GIVEN=PREFIX+"§aGave §e{id} §ato §e{player}§a.";
    public static final String RELOAD_DONE=PREFIX+"§aConfig reloaded.";
}
