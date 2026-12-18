package com.peropixel.sbcombat.damage;

/** Result of damage calculation — contains final damage, crit flag, absorbed amount. */
public class DamageResult {
    private final double finalDamage;
    private final double rawDamage;
    private final double absorbed;
    private final boolean isCritical;
    private final boolean isBlocked;
    private final DamageType damageType;
    private final String indicator;   // display string e.g. "§c-1250 ⚡CRIT"

    public DamageResult(double finalDamage, double rawDamage, double absorbed,
                        boolean isCritical, boolean isBlocked, DamageType type) {
        this.finalDamage=finalDamage; this.rawDamage=rawDamage; this.absorbed=absorbed;
        this.isCritical=isCritical; this.isBlocked=isBlocked; this.damageType=type;
        String col = isCritical ? "§6" : type.getColor();
        String suffix = isCritical ? " §e⚡CRIT" : "";
        indicator = col + "§l-" + (int)finalDamage + suffix;
    }

    public double getFinalDamage() { return finalDamage; }
    public double getRawDamage()   { return rawDamage; }
    public double getAbsorbed()    { return absorbed; }
    public boolean isCritical()    { return isCritical; }
    public boolean isBlocked()     { return isBlocked; }
    public DamageType getDamageType(){ return damageType; }
    public String getIndicator()   { return indicator; }
    public boolean isLethal(double currentHp){ return finalDamage >= currentHp; }
}
