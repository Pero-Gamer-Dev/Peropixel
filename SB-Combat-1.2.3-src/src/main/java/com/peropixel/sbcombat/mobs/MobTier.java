package com.peropixel.sbcombat.mobs;

/** Tier controls stat scaling, loot quality, visual presentation, and boss systems. */
public enum MobTier {
    COMMON    ("Common",    "§7",  1.0,  1.0,  1.0,  false, 5),
    UNCOMMON  ("Uncommon",  "§a",  1.5,  1.3,  1.2,  false, 10),
    RARE      ("Rare",      "§9",  2.5,  1.8,  1.5,  false, 20),
    ELITE     ("Elite",     "§5",  5.0,  3.0,  2.0,  true,  40),
    MINI_BOSS ("Mini Boss", "§6",  12.0, 6.0,  3.0,  true,  80),
    BOSS      ("Boss",      "§c",  30.0, 12.0, 5.0,  true,  200),
    WORLD_BOSS("World Boss","§4§l",80.0, 25.0, 10.0, true,  500);

    private final String displayName, color;
    private final double healthMult, damageMult, defenseMult;
    private final boolean usesBossBar;
    private final int lootQuality; // used by LootTable for quality scaling

    MobTier(String d, String c, double hp, double dmg, double def, boolean bb, int lq) {
        displayName=d; color=c; healthMult=hp; damageMult=dmg; defenseMult=def; usesBossBar=bb; lootQuality=lq;
    }

    public String getDisplayName()  { return displayName; }
    public String getColor()        { return color; }
    public double getHealthMult()   { return healthMult; }
    public double getDamageMult()   { return damageMult; }
    public double getDefenseMult()  { return defenseMult; }
    public boolean usesBossBar()    { return usesBossBar; }
    public int getLootQuality()     { return lootQuality; }
    public String getPrefix()       { return color + "[" + displayName + "] §f"; }
}
