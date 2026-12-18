package com.peropixel.sbcombat.mobs;

/** Difficulty layer on top of tier — can be set per zone or per spawn group. */
public enum MobDifficulty {
    EASY    ("Easy",    0.6,  0.6,  0.8,  0.8),
    NORMAL  ("Normal",  1.0,  1.0,  1.0,  1.0),
    HARD    ("Hard",    1.5,  1.4,  1.2,  1.1),
    EXTREME ("Extreme", 2.5,  2.0,  1.5,  1.3),
    ENDGAME ("Endgame", 5.0,  4.0,  2.5,  1.5);

    private final String displayName;
    private final double healthMult, damageMult, defenseMult, speedMult;

    MobDifficulty(String d, double hp, double dmg, double def, double spd) {
        displayName=d; healthMult=hp; damageMult=dmg; defenseMult=def; speedMult=spd;
    }

    public String getDisplayName() { return displayName; }
    public double getHealthMult()  { return healthMult; }
    public double getDamageMult()  { return damageMult; }
    public double getDefenseMult() { return defenseMult; }
    public double getSpeedMult()   { return speedMult; }
}
