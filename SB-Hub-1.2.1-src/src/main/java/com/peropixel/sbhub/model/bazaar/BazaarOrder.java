package com.peropixel.sbhub.model.bazaar;

import java.util.UUID;

/** A player-placed buy or sell order in the Bazaar order book. */
public class BazaarOrder {

    public enum OrderType { BUY, SELL }

    private final String orderId;
    private final UUID playerUuid;
    private final String productId;
    private final OrderType type;
    private final double pricePerUnit;
    private long quantity;         // remaining quantity
    private final long originalQty;
    private final long createdAt;
    private long filledAt;         // 0 = not fully filled

    public BazaarOrder(String id, UUID player, String product, OrderType type, double price, long qty) {
        orderId=id; playerUuid=player; productId=product; this.type=type;
        pricePerUnit=price; quantity=qty; originalQty=qty; createdAt=System.currentTimeMillis();
    }

    public String getOrderId()     { return orderId; }
    public UUID getPlayerUuid()    { return playerUuid; }
    public String getProductId()   { return productId; }
    public OrderType getOrderType(){ return type; }
    public double getPricePerUnit(){ return pricePerUnit; }
    public long getQuantity()      { return quantity; }
    public long getOriginalQty()   { return originalQty; }
    public long getCreatedAt()     { return createdAt; }
    public boolean isFilled()      { return quantity <= 0; }

    public long fill(long amount) {
        long filled = Math.min(amount, quantity);
        quantity -= filled;
        if (quantity <= 0) filledAt = System.currentTimeMillis();
        return filled;
    }
}
