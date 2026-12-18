package com.peropixel.sbitems.model;
import org.bukkit.ChatColor;
public enum ItemRarity {
    COMMON   ("COMMON",    ChatColor.WHITE,      "§f", 1.0, false, 0),
    UNCOMMON ("UNCOMMON",  ChatColor.GREEN,      "§a", 1.2, false, 0),
    RARE     ("RARE",      ChatColor.BLUE,       "§9", 1.5, true,  1),
    EPIC     ("EPIC",      ChatColor.DARK_PURPLE,"§5", 2.0, true,  2),
    LEGENDARY("LEGENDARY", ChatColor.GOLD,       "§6", 3.0, true,  3),
    MYTHIC   ("MYTHIC",    ChatColor.RED,        "§c", 5.0, true,  5);
    private final String name,cc; private final ChatColor color;
    private final double mult; private final boolean glow; private final int pt;
    ItemRarity(String n,ChatColor c,String cc,double m,boolean g,int pt){name=n;color=c;this.cc=cc;mult=m;glow=g;this.pt=pt;}
    public String getName(){return name;} public ChatColor getColor(){return color;} public String getColorCode(){return cc;}
    public double getStatMultiplier(){return mult;} public boolean isGlowing(){return glow;} public int getParticleTier(){return pt;}
    public String formatName(String n){return cc+"§l"+n;}
    public String getDisplay(){return cc+name;}
}
