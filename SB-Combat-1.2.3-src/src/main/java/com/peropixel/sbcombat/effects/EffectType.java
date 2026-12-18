package com.peropixel.sbcombat.effects;

/** Status effects applied by abilities or damage types. */
public enum EffectType {
    BURNING    ("Burning",    "§6🔥", true),
    FROZEN     ("Frozen",     "§b❄",  true),
    POISONED   ("Poisoned",   "§2☠",  true),
    STUNNED    ("Stunned",    "§e★",  false),
    SLOWED     ("Slowed",     "§9❄",  false),
    WEAKENED   ("Weakened",   "§7▼",  false),
    VULNERABLE ("Vulnerable", "§c▼",  false),
    BLEEDING   ("Bleeding",   "§4♥",  true),
    CURSED     ("Cursed",     "§5⚡",  false),
    MARKED     ("Marked",     "§c◉",  false),  // increased damage taken
    SHIELDED   ("Shielded",   "§f🛡",  false),
    ENRAGED_E  ("Enraged",    "§4⚡",  false);  // mob enrage buff

    private final String displayName, icon;
    private final boolean dealsDamageOverTime;

    EffectType(String d, String i, boolean dot) { displayName=d; icon=i; dealsDamageOverTime=dot; }

    public String getDisplayName()        { return displayName; }
    public String getIcon()               { return icon; }
    public boolean dealsDamageOverTime()  { return dealsDamageOverTime; }
}
