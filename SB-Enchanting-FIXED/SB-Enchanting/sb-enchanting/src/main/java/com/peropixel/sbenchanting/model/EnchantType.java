package com.peropixel.sbenchanting.model;
public enum EnchantType {
    STAT   ("Stat",    "📊","Boosts a stat."),
    ABILITY("Ability", "⚡","Adds an ability."),
    SPECIAL("Special", "✨","Unique mechanic.");
    private final String d,i,desc;
    EnchantType(String d,String i,String desc){this.d=d;this.i=i;this.desc=desc;}
    public String getDisplayName(){return d;} public String getIcon(){return i;} public String getDescription(){return desc;}
}
