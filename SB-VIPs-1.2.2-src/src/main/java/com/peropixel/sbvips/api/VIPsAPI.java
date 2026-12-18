package com.peropixel.sbvips.api;

import org.bukkit.entity.Player;

public interface VIPsAPI {
    GemsAPI gems();
    BoostAPI boosts();
    void openPaidShop(Player player);
    void openFireSale(Player player);
    boolean hasEntitlement(Player player, String id);
    boolean grantStorePurchase(String purchaseId, java.util.UUID player, String productId, long gems, String signature);
}
