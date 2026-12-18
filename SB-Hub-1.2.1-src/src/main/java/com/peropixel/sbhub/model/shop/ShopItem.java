package com.peropixel.sbhub.model.shop;

import org.bukkit.Material;
import java.util.*;

/**
 * One entry in a ShopSection.
 * buyPrice  = coins player pays;  0 = not buyable
 * sellPrice = coins player gets;  0 = not sellable
 * stockLimit = 0 means unlimited
 * customItemId = maps to SB-Items itemId (null = vanilla material)
 */
public class ShopItem {
    private final String itemId;          // unique within parent shop
    private final String displayName;
    private final Material material;
    private final String customItemId;    // null = vanilla
    private double buyPrice;
    private double sellPrice;
    private int stackSize;                // how many given per purchase
    private int stockLimit;               // 0 = unlimited
    private int currentStock;
    private long stockRefreshMs;          // how often stock resets (0 = never)
    private long lastStockRefresh;
    private String permission;            // null = no req
    private String collectionReq;         // null = no req
    private int collectionTierReq;
    private List<String> lore = new ArrayList<>();

    public ShopItem(String id, String name, Material mat, String customItemId,
                    double buyPrice, double sellPrice, int stack) {
        itemId=id; displayName=name; material=mat; this.customItemId=customItemId;
        this.buyPrice=buyPrice; this.sellPrice=sellPrice; stackSize=stack;
        stockLimit=0; currentStock=0;
    }

    // Factories
    public static ShopItem buy(String id, String name, Material mat, double price)
        { return new ShopItem(id,name,mat,null,price,0,1); }
    public static ShopItem sell(String id, String name, Material mat, double price)
        { return new ShopItem(id,name,mat,null,0,price,1); }
    public static ShopItem both(String id, String name, Material mat, double buy, double sell)
        { return new ShopItem(id,name,mat,null,buy,sell,1); }
    public static ShopItem custom(String id, String name, Material mat, String customId, double buy)
        { return new ShopItem(id,name,mat,customId,buy,0,1); }

    // Getters
    public String getItemId()        { return itemId; }
    public String getDisplayName()   { return displayName; }
    public Material getMaterial()    { return material; }
    public String getCustomItemId()  { return customItemId; }
    public boolean isCustomItem()    { return customItemId != null; }
    public double getBuyPrice()      { return buyPrice; }
    public double getSellPrice()     { return sellPrice; }
    public int getStackSize()        { return stackSize; }
    public int getStockLimit()       { return stockLimit; }
    public int getCurrentStock()     { return currentStock; }
    public boolean isBuyable()       { return buyPrice > 0; }
    public boolean isSellable()      { return sellPrice > 0; }
    public String getPermission()    { return permission; }
    public String getCollectionReq() { return collectionReq; }
    public int getCollectionTierReq(){ return collectionTierReq; }
    public List<String> getLore()    { return lore; }

    // Setters / chainable builders
    public ShopItem stock(int limit, long refreshMs){ stockLimit=limit; currentStock=limit; stockRefreshMs=refreshMs; return this; }
    public ShopItem permission(String p){ permission=p; return this; }
    public ShopItem collectionReq(String cat, int tier){ collectionReq=cat; collectionTierReq=tier; return this; }
    public ShopItem lore(String... lines){ lore.addAll(List.of(lines)); return this; }
    public ShopItem stack(int s){ stackSize=s; return this; }

    public boolean hasStock()        { return stockLimit == 0 || currentStock > 0; }
    public void decrementStock(int n){ if(stockLimit > 0) currentStock = Math.max(0, currentStock - n); }

    public void refreshStockIfNeeded() {
        if(stockLimit > 0 && stockRefreshMs > 0 && System.currentTimeMillis() - lastStockRefresh > stockRefreshMs) {
            currentStock = stockLimit; lastStockRefresh = System.currentTimeMillis();
        }
    }
}
