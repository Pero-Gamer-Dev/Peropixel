package com.peropixel.sbhub.engine.bazaar;

import com.peropixel.sbhub.SBHub;
import com.peropixel.sbhub.model.bazaar.BazaarProduct;
import org.bukkit.Bukkit;

/**
 * Recalculates Bazaar prices every N ticks based on supply/demand pressure.
 *
 * Price formula per snapshot:
 *   pressure  = (buyVolume - sellVolume) / max(1, buyVolume + sellVolume)
 *   delta     = basePrice * maxChangePerUpdate * pressure
 *   newBuy    = clamp(currentBuy  + delta, floor*1.02, ceiling*1.02)
 *   newSell   = clamp(currentSell + delta*0.9, floor*0.98, ceiling*0.98)
 *
 * Spread is maintained at ~4% (buy > sell) so the bazaar stays profitable.
 * With no transactions, prices drift slowly back toward basePrice (mean reversion).
 */
public class BazaarPriceEngine {

    private final SBHub plugin;
    private static final double MEAN_REVERSION_RATE = 0.02; // 2% per snapshot toward base
    private static final double SPREAD              = 0.04; // 4% buy/sell spread

    public BazaarPriceEngine(SBHub plugin) { this.plugin = plugin; }

    public void start(long tickInterval) {
        Bukkit.getScheduler().runTaskTimerAsynchronously(plugin, this::runSnapshot, tickInterval, tickInterval);
        plugin.getLogger().info("BazaarPriceEngine: updating every " + (tickInterval / 20) + "s.");
    }

    private void runSnapshot() {
        for (BazaarProduct product : plugin.getHubRegistry().getAllBazaarProducts()) {
            try {
                updatePrice(product);
            } catch (Exception e) {
                plugin.getLogger().warning("PriceEngine error for " + product.getProductId() + ": " + e.getMessage());
            }
        }
        // Persist updated prices async
        plugin.getRepository().saveBazaarPrices(plugin.getHubRegistry().getAllBazaarProducts());
    }

    private void updatePrice(BazaarProduct p) {
        long bought = p.getPendingBuyVolume();
        long sold   = p.getPendingSellVolume();
        long total  = bought + sold;

        double pressure = total == 0 ? 0.0 : (double)(bought - sold) / total;

        // Mean reversion: pull toward base if no activity
        double meanPull = 0;
        if (total == 0) {
            double diff = p.getBasePrice() - p.getCurrentBuyPrice();
            meanPull = diff * MEAN_REVERSION_RATE;
        }

        double delta = p.getBasePrice() * p.getMaxChangePerUpdate() * pressure + meanPull;

        double newMid  = p.getCurrentBuyPrice() + delta;
        double newBuy  = newMid * (1 + SPREAD / 2);
        double newSell = newMid * (1 - SPREAD / 2);

        p.applyPriceUpdate(newBuy, newSell);
    }
}
