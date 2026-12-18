package com.peropixel.sbminions.engine;

import com.peropixel.sbeconomy.api.EconomyProvider;
import com.peropixel.sbminions.SBMinions;
import com.peropixel.sbminions.model.BehaviorMode;
import com.peropixel.sbminions.model.MinionInstance;
import com.peropixel.sbminions.model.MinionUpgradeModule;
import com.peropixel.sbminions.model.TaskResult;
import org.bukkit.Material;

import java.util.Map;

/**
 * Handles all output from a {@link TaskResult}:
 * drops → storage or auto-sell, coins → EconomyAPI deposit, compactor runs.
 */
public class ProductionPipeline {

    private final SBMinions plugin;

    public ProductionPipeline(SBMinions plugin) {
        this.plugin = plugin;
    }

    public double process(MinionInstance minion, TaskResult result) {
        if (!result.isSuccess() || result.getDrops().isEmpty()) return 0.0;

        double totalCoins = 0.0;
        boolean autoSell  = minion.hasModule(MinionUpgradeModule.AUTO_SELL_MODULE);
        double profitMult  = minion.getBehaviorMode().getProfitMultiplier();
        double sellFrac    = plugin.getConfig().getDouble("auto-sell.price-fraction", 0.85);

        for (Map.Entry<Material, Integer> entry : result.getDrops().entrySet()) {
            int stored   = minion.getStorage().add(entry.getKey(), entry.getValue());
            int overflow = entry.getValue() - stored;

            if (overflow > 0 && autoSell) {
                totalCoins += minion.getType().getBaseCoinValuePerDrop()
                        * overflow * sellFrac * profitMult;
            }
        }

        if (totalCoins > 0 && EconomyProvider.isAvailable()) {
            final double coins = totalCoins;
            EconomyProvider.get().depositAsync(minion.getOwnerUuid(), coins,
                    "Minion auto-sell: " + minion.getType().getDisplayName(), null);
        }

        if (minion.hasModule(MinionUpgradeModule.COMPACTOR)) {
            minion.getStorage().compress();
        }

        return totalCoins;
    }
}
