package com.peropixel.sbcombat.damage;

/** All damage types supported by the DamageEngine. */
public enum DamageType {
    PHYSICAL   ("Physical",   "§c",  true,  false),
    MAGIC      ("Magic",      "§9",  false, true),
    TRUE       ("True",       "§f",  false, false), // bypasses all defense
    FIRE       ("Fire",       "§6",  true,  false),
    ICE        ("Ice",        "§b",  true,  false),
    LIGHTNING  ("Lightning",  "§e",  true,  false),
    POISON     ("Poison",     "§2",  false, true),
    VOID       ("Void",       "§8",  false, false), // bypasses magic resistance
    CHAOS      ("Chaos",      "§5",  true,  true),  // split physical+magic
    HEAL       ("Heal",       "§a",  false, false); // negative damage (healing)

    private final String displayName, color;
    private final boolean affectedByDefense, affectedByMagicRes;

    DamageType(String d, String c, boolean def, boolean mag) {
        displayName=d; color=c; affectedByDefense=def; affectedByMagicRes=mag;
    }

    public String getDisplayName()        { return displayName; }
    public String getColor()              { return color; }
    public boolean isAffectedByDefense()  { return affectedByDefense; }
    public boolean isAffectedByMagicRes() { return affectedByMagicRes; }
}
