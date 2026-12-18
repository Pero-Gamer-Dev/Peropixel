package com.peropixel.sbvips.shop;

import org.bukkit.Material;

public final class ShopEntry {
    public enum Rarity { RARE, EPIC, LEGENDARY }
    public enum StockType { UNLIMITED, PLAYER, GLOBAL, ROTATION }
    public enum RewardType { ITEM, COINS, BOOST, ISLAND_EXPAND, ENTITLEMENT }

    public final String id;
    public final String name;
    public final String description;
    public final Rarity rarity;
    public final RewardType rewardType;
    public final String rewardId;
    public final long price;
    public final StockType stockType;
    public int stock;
    public final int purchaseLimit;
    public final int weight;
    public final Material material;
    public final boolean enabled;

    public ShopEntry(String id, String name, String description, Rarity rarity, RewardType rewardType,
                     String rewardId, long price, StockType stockType, int stock, int purchaseLimit,
                     int weight, Material material, boolean enabled) {
        this.id = id; this.name = name; this.description = description; this.rarity = rarity;
        this.rewardType = rewardType; this.rewardId = rewardId; this.price = price;
        this.stockType = stockType; this.stock = stock; this.purchaseLimit = purchaseLimit;
        this.weight = weight; this.material = material; this.enabled = enabled;
    }

    public ShopEntry copy() {
        return new ShopEntry(id, name, description, rarity, rewardType, rewardId, price,
            stockType, stock, purchaseLimit, weight, material, enabled);
    }

    public String rarityColor() {
        return switch (rarity) {
            case LEGENDARY -> "§6";
            case EPIC -> "§5";
            case RARE -> "§9";
        };
    }
}
