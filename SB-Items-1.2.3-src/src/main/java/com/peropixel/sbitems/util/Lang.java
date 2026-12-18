package com.peropixel.sbitems.util;
public final class Lang {
    private Lang(){}
    public static final String PREFIX     = "§6[§eSBItems§6] §r";
    public static final String NO_PERM    = PREFIX+"§cYou don't have permission.";
    public static final String PLAYER_ONLY= PREFIX+"§cPlayers only.";
    public static final String ITEM_NF    = PREFIX+"§cItem §e{id}§c not found.";
    public static final String GIVEN      = PREFIX+"§aGave §e{item} §ato §e{player}§a.";
    public static final String RELOADED   = PREFIX+"§aItem registry reloaded. §f{count}§a items loaded.";
    public static final String NOT_SB     = PREFIX+"§cHeld item is not an SBItem.";
    public static final String UPGRADE_OK = PREFIX+"§6✦ Upgraded to §e[+{level}]§6!";
}
