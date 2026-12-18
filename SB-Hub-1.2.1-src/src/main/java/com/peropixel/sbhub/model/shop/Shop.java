package com.peropixel.sbhub.model.shop;

import java.util.*;

/**
 * A shop that can be opened by a ShopNPC or /shop command.
 * SB-Hub owns the shop definition + UI.
 * Actual coin transactions go to SB-Economy (EconomyAPI).
 * Actual item giving goes to SB-Items (ItemManager).
 */
public class Shop {
    public enum ShopType { STATIC, ROTATING, ADMIN }

    private final String shopId;
    private String displayName;
    private final ShopType type;
    private final List<ShopSection> sections = new ArrayList<>();
    private long rotationIntervalMs;  // for ROTATING shops; 0 = no rotation
    private long lastRotation;
    private String permission;        // null = open to all
    private String description;
    private org.bukkit.Material guiIcon = org.bukkit.Material.CHEST;

    public Shop(String id, String name, ShopType type){ shopId=id; displayName=name; this.type=type; }

    public Shop section(ShopSection s){ sections.add(s); return this; }
    public Shop rotation(long ms){ rotationIntervalMs=ms; return this; }
    public Shop permission(String p){ permission=p; return this; }
    public Shop desc(String d){ description=d; return this; }
    public Shop icon(org.bukkit.Material m){ guiIcon=m; return this; }
    public Shop name(String n){ displayName=n; return this; }

    public String getShopId()            { return shopId; }
    public String getDisplayName()       { return displayName; }
    public ShopType getType()            { return type; }
    public List<ShopSection> getSections(){ return Collections.unmodifiableList(sections); }
    public long getRotationIntervalMs()  { return rotationIntervalMs; }
    public String getPermission()        { return permission; }
    public String getDescription()       { return description; }
    public org.bukkit.Material getGuiIcon(){ return guiIcon; }

    public Optional<ShopSection> getSection(String id){
        return sections.stream().filter(s->s.getSectionId().equals(id)).findFirst();
    }

    public boolean needsRotation(){
        return type == ShopType.ROTATING && rotationIntervalMs > 0
            && System.currentTimeMillis() - lastRotation > rotationIntervalMs;
    }
    public void markRotated(){ lastRotation = System.currentTimeMillis(); }
}
