package com.peropixel.sbeconomy.auction.model;

import org.bukkit.inventory.ItemStack;
import java.util.*;

/** Represents a single item listing on the Auction House. */
public class AuctionListing {

    public enum ListingType { BIN, AUCTION } // BIN = Buy It Now, AUCTION = highest bidder

    private final String listingId;
    private final UUID sellerUuid;
    private final String sellerName;
    private final ItemStack item;
    private final ListingType type;
    private double startPrice;
    private double buyItNowPrice;   // 0 = no BIN option on auctions
    private double currentBid;
    private UUID highestBidder;
    private String highestBidderName;
    private final long listedAt;
    private long expiresAt;
    private boolean sold;
    private boolean cancelled;
    private final String category;

    public AuctionListing(String id, UUID seller, String sellerName, ItemStack item,
                           ListingType type, double price, long durationMs) {
        listingId        = id;
        sellerUuid       = seller;
        this.sellerName  = sellerName;
        this.item        = item.clone();
        this.type        = type;
        startPrice       = price;
        buyItNowPrice    = type == ListingType.BIN ? price : 0;
        currentBid       = 0;
        listedAt         = System.currentTimeMillis();
        expiresAt        = listedAt + durationMs;
        category         = detectCategory(item);
    }

    public String getListingId()         { return listingId; }
    public UUID getSellerUuid()          { return sellerUuid; }
    public String getSellerName()        { return sellerName; }
    public ItemStack getItem()           { return item.clone(); }
    public ListingType getType()         { return type; }
    public double getStartPrice()        { return startPrice; }
    public double getBuyItNowPrice()     { return buyItNowPrice; }
    public void setBuyItNowPrice(double p){ buyItNowPrice = p; }
    public double getCurrentBid()        { return currentBid; }
    public void setCurrentBid(double b)  { currentBid = b; }
    public UUID getHighestBidder()       { return highestBidder; }
    public String getHighestBidderName() { return highestBidderName; }
    public void setHighestBidder(UUID u, String name){ highestBidder = u; highestBidderName = name; }
    public long getListedAt()            { return listedAt; }
    public long getExpiresAt()           { return expiresAt; }
    public boolean isSold()              { return sold; }
    public void setSold(boolean s)       { sold = s; }
    public boolean isCancelled()         { return cancelled; }
    public void setCancelled(boolean c)  { cancelled = c; }
    public boolean isActive()            { return !sold && !cancelled && System.currentTimeMillis() < expiresAt; }
    public boolean isExpired()           { return System.currentTimeMillis() >= expiresAt && !sold && !cancelled; }
    public String getCategory()          { return category; }
    public double getEffectivePrice()    { return type == ListingType.BIN ? startPrice : (currentBid > 0 ? currentBid : startPrice); }

    private String detectCategory(ItemStack item) {
        if (item == null) return "Misc";
        String name = item.getType().name();
        if (name.contains("SWORD") || name.contains("BOW") || name.contains("AXE") || name.contains("TRIDENT")) return "Weapons";
        if (name.contains("HELMET") || name.contains("CHESTPLATE") || name.contains("LEGGINGS") || name.contains("BOOTS")) return "Armor";
        if (name.contains("PICKAXE") || name.contains("SHOVEL") || name.contains("HOE")) return "Tools";
        if (name.contains("ORE") || name.contains("INGOT") || name.contains("BLOCK")) return "Materials";
        if (name.contains("WHEAT") || name.contains("CARROT") || name.contains("POTATO") || name.contains("BREAD")) return "Food";
        return "Misc";
    }
}
