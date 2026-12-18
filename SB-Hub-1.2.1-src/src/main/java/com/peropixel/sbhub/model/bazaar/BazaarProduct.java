package com.peropixel.sbhub.model.bazaar;

import com.google.gson.*;
import com.google.gson.reflect.TypeToken;
import org.bukkit.Material;
import java.util.*;

/**
 * Represents a single tradeable product in the Bazaar.
 * Prices are DYNAMIC — recalculated by BazaarPriceEngine on each snapshot.
 * SB-Hub owns only the price data; actual item definitions come from SB-Items.
 */
public class BazaarProduct {

    private static final Gson G = new Gson();

    private final String productId;    // mirrors SB-Items itemId (e.g. "jungle_axe") or vanilla mat name
    private final String displayName;
    private final BazaarCategory category;
    private final Material displayMaterial;

    // Price state (updated by PriceEngine)
    private double basePrice;
    private double currentBuyPrice;   // what player pays to buy instantly
    private double currentSellPrice;  // what player receives when selling instantly
    private final double priceFloor;
    private final double priceCeiling;
    private final double maxChangePerUpdate; // max % change per snapshot cycle

    // Market state (accumulated between snapshots)
    private long pendingBuyVolume;     // units bought since last snapshot
    private long pendingSellVolume;    // units sold since last snapshot
    private long totalSupply;          // total units currently available (sell orders)
    private long totalDemand;          // total units currently requested (buy orders)

    // History (last 24 snapshots = ~24h if hourly)
    private final LinkedList<double[]> priceHistory = new LinkedList<>(); // [timestamp, buy, sell]

    // Collection requirement (null = no req)
    private String collectionRequirementCategory;
    private int collectionRequirementTier;

    public BazaarProduct(String id, String name, BazaarCategory cat, Material mat,
                         double basePrice, double floor, double ceiling, double maxChange) {
        productId = id; displayName = name; category = cat; displayMaterial = mat;
        this.basePrice = basePrice;
        currentBuyPrice  = basePrice * 1.02; // 2% spread on start
        currentSellPrice = basePrice * 0.98;
        priceFloor = floor; priceCeiling = ceiling; maxChangePerUpdate = maxChange;
    }

    // ── Getters ──────────────────────────────────────────────────────
    public String getProductId()          { return productId; }
    public String getDisplayName()        { return displayName; }
    public BazaarCategory getCategory()   { return category; }
    public Material getDisplayMaterial()  { return displayMaterial; }
    public double getBasePrice()          { return basePrice; }
    public double getCurrentBuyPrice()    { return currentBuyPrice; }
    public double getCurrentSellPrice()   { return currentSellPrice; }
    public double getPriceFloor()         { return priceFloor; }
    public double getPriceCeiling()       { return priceCeiling; }
    public long getPendingBuyVolume()     { return pendingBuyVolume; }
    public long getPendingSellVolume()    { return pendingSellVolume; }
    public long getTotalSupply()          { return totalSupply; }
    public long getTotalDemand()          { return totalDemand; }
    public List<double[]> getPriceHistory(){ return Collections.unmodifiableList(priceHistory); }
    public String getCollectionCat()      { return collectionRequirementCategory; }
    public int getCollectionTier()        { return collectionRequirementTier; }
    public boolean hasCollectionReq()     { return collectionRequirementCategory != null; }

    // ── Market accumulation (called on each transaction) ─────────────
    public synchronized void recordBuy(long qty)  { pendingBuyVolume += qty; totalDemand = Math.max(0, totalDemand - qty); }
    public synchronized void recordSell(long qty) { pendingSellVolume += qty; totalSupply += qty; }
    public synchronized void recordBuyOrder(long qty)  { totalDemand += qty; }
    public synchronized void recordSellOrder(long qty) { totalSupply += qty; }

    // ── Price update (called by PriceEngine after snapshot) ──────────
    public synchronized void applyPriceUpdate(double newBuy, double newSell) {
        currentBuyPrice  = clamp(newBuy,  priceFloor * 1.02, priceCeiling * 1.02);
        currentSellPrice = clamp(newSell, priceFloor * 0.98, priceCeiling * 0.98);
        // Record history (keep last 24)
        priceHistory.addLast(new double[]{ System.currentTimeMillis(), currentBuyPrice, currentSellPrice });
        if (priceHistory.size() > 24) priceHistory.removeFirst();
        // Reset pending volumes
        pendingBuyVolume = 0; pendingSellVolume = 0;
    }

    public void setCollectionRequirement(String cat, int tier) {
        collectionRequirementCategory = cat; collectionRequirementTier = tier;
    }

    // Price trend: positive = rising, negative = falling
    public double getPriceTrend() {
        if (priceHistory.size() < 2) return 0;
        double oldest = priceHistory.getFirst()[1];
        double newest  = priceHistory.getLast()[1];
        return oldest > 0 ? (newest - oldest) / oldest * 100 : 0;
    }

    public double getMaxChangePerUpdate() { return maxChangePerUpdate; }

    private double clamp(double v, double min, double max) { return Math.max(min, Math.min(max, v)); }

    public String serializeHistory() {
        List<List<Double>> rows = new ArrayList<>();
        priceHistory.forEach(r -> rows.add(List.of(r[0], r[1], r[2])));
        return G.toJson(rows);
    }

    @SuppressWarnings("unchecked")
    public void deserializeHistory(String json) {
        if (json==null||json.isBlank()) return;
        try {
            List<List<Double>> rows = G.fromJson(json, new TypeToken<List<List<Double>>>(){}.getType());
            if (rows != null) rows.forEach(r -> priceHistory.addLast(new double[]{r.get(0),r.get(1),r.get(2)}));
        } catch(Exception ignored){}
    }
}
