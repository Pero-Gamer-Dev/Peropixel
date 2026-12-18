package com.peropixel.sbzones.model.flag;

/**
 * All configurable flags for a Zone.
 * Each flag is stored as key=value in the zone's flag map.
 * Defaults vary by ZoneType (set in ZoneDefaults).
 */
public enum ZoneFlag {
    // Block interaction
    BLOCK_BREAK        ("block-break",         "Allow block breaking",            "false"),
    BLOCK_PLACE        ("block-place",          "Allow block placing",             "false"),
    ALLOWED_BREAK      ("allowed-break",        "Comma-separated breakable blocks",""),
    ALLOWED_PLACE      ("allowed-place",        "Comma-separated placeable blocks",""),
    CROP_ONLY_MATURE   ("crop-only-mature",     "Only allow breaking mature crops","true"),

    // PvP / PvE
    PVP                ("pvp",                  "Allow player vs player",          "false"),
    PVE                ("pve",                  "Allow player vs entity",          "true"),
    MOB_SPAWN          ("mob-spawn",            "Allow mob spawning",              "true"),
    MOB_DAMAGE         ("mob-damage",           "Allow mobs to damage players",    "true"),

    // Environment
    FIRE_SPREAD        ("fire-spread",          "Allow fire to spread",            "false"),
    EXPLOSION          ("explosion",            "Allow explosions",                "false"),
    PISTON             ("piston",               "Allow pistons to move blocks",    "false"),
    FLUID_FLOW         ("fluid-flow",           "Allow fluid to flow",             "false"),

    // Containers / interaction
    CONTAINER_ACCESS   ("container-access",     "Allow opening containers",        "false"),
    ITEM_DROP          ("item-drop",            "Allow item drops",                "true"),
    ITEM_PICKUP        ("item-pickup",          "Allow item pickup",               "true"),
    FISHING            ("fishing",              "Allow fishing",                   "false"),

    // Regeneration
    REGEN_ENABLED      ("regen-enabled",        "Enable block regeneration",       "true"),
    REGEN_DELAY_TICKS  ("regen-delay-ticks",    "Ticks before regeneration starts","6000"),
    REGEN_SPEED_TICKS  ("regen-speed-ticks",    "Ticks between regen block restores","20"),
    REGEN_RANDOM       ("regen-random",         "Randomize regen order",           "false"),
    TREE_REGEN         ("tree-regen",           "Restore full tree on log break",  "true"),

    // Player messaging
    ENTRY_MESSAGE      ("entry-message",        "Message on zone entry",           ""),
    EXIT_MESSAGE       ("exit-message",         "Message on zone exit",            ""),
    DENY_MESSAGE       ("deny-message",         "Message when action is denied",   "&cYou cannot do that here."),
    ACTION_BAR         ("action-bar",           "Use action bar for deny message", "true"),
    SHOW_ENTRY_TITLE   ("show-entry-title",     "Show title on zone entry",        "true"),

    // Access
    BYPASS_PERMISSION  ("bypass-permission",    "Permission to bypass all zone rules","sbzones.bypass"),
    MIN_SKILL_LEVEL    ("min-skill-level",      "Minimum skill level required (e.g. MINING:5)",""),
    MIN_COLLECTION_TIER("min-collection-tier",  "Minimum collection tier (e.g. MINING:2)",""),
    WHITELIST          ("whitelist",            "Comma-separated allowed player UUIDs",""),
    BLACKLIST          ("blacklist",            "Comma-separated blocked player UUIDs",""),

    // Zone meta
    PRIORITY           ("priority",             "Zone priority (higher = wins overlap)","0"),
    ENABLED            ("enabled",              "Zone active",                     "true"),
    LOCKED             ("locked",               "Prevent config changes",          "false"),
    LEVEL              ("level",                "Zone level (future progression)", "1"),
    TIER               ("tier",                 "Resource tier: COMMON/UNCOMMON/RARE/EPIC/LEGENDARY/MYTHIC","COMMON");

    private final String key, description, defaultValue;

    ZoneFlag(String k, String d, String def) { key = k; description = d; defaultValue = def; }

    public String getKey()          { return key; }
    public String getDescription()  { return description; }
    public String getDefaultValue() { return defaultValue; }

    public static ZoneFlag fromKey(String key) {
        for (ZoneFlag f : values()) if (f.key.equalsIgnoreCase(key)) return f;
        return null;
    }
}
