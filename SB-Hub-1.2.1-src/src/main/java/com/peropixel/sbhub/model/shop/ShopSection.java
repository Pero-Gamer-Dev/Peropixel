package com.peropixel.sbhub.model.shop;

import java.util.*;

/** A named tab/section within a Shop (e.g. "Tools", "Weapons", "Materials"). */
public class ShopSection {
    private final String sectionId;
    private final String displayName;
    private final org.bukkit.Material iconMaterial;
    private final List<ShopItem> items = new ArrayList<>();
    private int guiRows = 6; // 6-row inventory

    public ShopSection(String id, String name, org.bukkit.Material icon){ sectionId=id; displayName=name; iconMaterial=icon; }
    public ShopSection add(ShopItem item){ items.add(item); return this; }
    public String getSectionId()          { return sectionId; }
    public String getDisplayName()        { return displayName; }
    public org.bukkit.Material getIcon()  { return iconMaterial; }
    public List<ShopItem> getItems()      { return Collections.unmodifiableList(items); }
    public int getGuiRows()               { return guiRows; }
    public ShopSection rows(int r)        { guiRows=r; return this; }
}
