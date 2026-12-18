package com.peropixel.sbitems.model;
public enum ItemType {
    WEAPON("Weapon","⚔"),TOOL("Tool","⛏"),ARMOR("Armor","🛡"),
    MATERIAL("Material","📦"),ARTIFACT("Artifact","🌌"),CONSUMABLE("Consumable","🍶"),SPECIAL("Special","✨");
    private final String d,i; ItemType(String d,String i){this.d=d;this.i=i;}
    public String getDisplayName(){return d;} public String getIcon(){return i;}
}
