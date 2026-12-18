package com.peropixel.sbitems.model;
public enum ItemStat {
    DAMAGE("Damage","⚔","§c"),DEFENSE("Defense","🛡","§b"),HEALTH("Health","❤","§a"),
    STRENGTH("Strength","💪","§6"),INTELLIGENCE("Intelligence","✨","§5"),
    ATTACK_SPEED("Attack Speed","⚡","§e"),CRIT_CHANCE("Crit Chance","💥","§d"),
    CRIT_DAMAGE("Crit Damage","🔥","§4"),MINING_POWER("Mining Power","⛏","§7"),
    FARMING_FORTUNE("Farming Fortune","🌾","§2"),LUCK("Luck","🍀","§a"),SPEED("Speed","👟","§f");
    private final String d,i,c; ItemStat(String d,String i,String c){this.d=d;this.i=i;this.c=c;}
    public String getDisplayName(){return d;} public String getIcon(){return i;} public String getColor(){return c;}
    public String formatValue(double v){return c+i+" "+d+": §f"+(v>0?"+":"")+String.format((v==(int)v?"%.0f":"%.1f"),v);}
}
