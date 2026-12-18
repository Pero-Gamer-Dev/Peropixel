package com.peropixel.sbeconomy.trade.model;

import org.bukkit.inventory.ItemStack;
import java.util.*;

/** Represents a player-to-player trade offer. */
public class TradeOffer {

    public enum Status { PENDING, ACCEPTED, DECLINED, CANCELLED, EXPIRED }

    private final String offerId;
    private final UUID senderUuid;
    private final UUID receiverUuid;
    private final String senderName;
    private final String receiverName;
    private final List<ItemStack> senderItems = new ArrayList<>();
    private final List<ItemStack> receiverItems = new ArrayList<>();
    private double senderCoins;
    private double receiverCoins;
    private Status status;
    private final long createdAt;
    private long expiresAt;

    public TradeOffer(String id, UUID sender, UUID receiver, String sName, String rName) {
        offerId = id; senderUuid = sender; receiverUuid = receiver;
        senderName = sName; receiverName = rName;
        status = Status.PENDING;
        createdAt = System.currentTimeMillis();
        expiresAt = createdAt + 60_000L; // 60 second timeout
    }

    public String getOfferId()            { return offerId; }
    public UUID getSenderUuid()           { return senderUuid; }
    public UUID getReceiverUuid()         { return receiverUuid; }
    public String getSenderName()         { return senderName; }
    public String getReceiverName()       { return receiverName; }
    public List<ItemStack> getSenderItems() { return senderItems; }
    public List<ItemStack> getReceiverItems(){ return receiverItems; }
    public double getSenderCoins()        { return senderCoins; }
    public double getReceiverCoins()      { return receiverCoins; }
    public void setSenderCoins(double v)  { senderCoins = v; }
    public void setReceiverCoins(double v){ receiverCoins = v; }
    public Status getStatus()             { return status; }
    public void setStatus(Status s)       { status = s; }
    public long getCreatedAt()            { return createdAt; }
    public long getExpiresAt()            { return expiresAt; }
    public boolean isExpired()            { return System.currentTimeMillis() > expiresAt && status == Status.PENDING; }
    public void addSenderItem(ItemStack i) { if (i != null) senderItems.add(i.clone()); }
    public void addReceiverItem(ItemStack i){ if (i != null) receiverItems.add(i.clone()); }
}
