package com.peropixel.sbeconomy.trade.manager;

import com.peropixel.sbeconomy.SBEconomy;
import com.peropixel.sbeconomy.trade.model.TradeOffer;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class TradeManager {

    private final SBEconomy plugin;
    // Active offers keyed by offerId
    private final Map<String, TradeOffer> offers = new ConcurrentHashMap<>();
    // Map: receiverUUID → offerId (for quick lookup of pending offer)
    private final Map<UUID, String> pendingForReceiver = new ConcurrentHashMap<>();

    public TradeManager(SBEconomy plugin) { this.plugin = plugin; }

    // ------------------------------------------------------------------
    // Send trade request
    // ------------------------------------------------------------------

    public boolean sendTradeRequest(Player sender, Player receiver) {
        if (sender.equals(receiver)) { sender.sendMessage("§c✦ You can't trade with yourself."); return false; }
        if (pendingForReceiver.containsKey(receiver.getUniqueId())) {
            sender.sendMessage("§c✦ §e" + receiver.getName() + "§c already has a pending trade offer."); return false;
        }
        String id = UUID.randomUUID().toString();
        TradeOffer offer = new TradeOffer(id, sender.getUniqueId(), receiver.getUniqueId(), sender.getName(), receiver.getName());
        offers.put(id, offer);
        pendingForReceiver.put(receiver.getUniqueId(), id);

        sender.sendMessage("§6[§eTrade§6] §a✦ Trade request sent to §e" + receiver.getName() + "§a!");
        receiver.sendMessage("§6[§eTrade§6] §e" + sender.getName() + "§a wants to trade with you!");
        receiver.sendMessage("§7 Type §e/trade accept §7to open the trade GUI, or §c/trade decline§7 to refuse.");

        // Auto-expire after 60s
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (offers.containsKey(id) && offers.get(id).getStatus() == TradeOffer.Status.PENDING) {
                expireTrade(id);
            }
        }, 1200L);

        return true;
    }

    // ------------------------------------------------------------------
    // Accept → open trade GUI
    // ------------------------------------------------------------------

    public boolean acceptTrade(Player receiver) {
        String id = pendingForReceiver.get(receiver.getUniqueId());
        if (id == null) { receiver.sendMessage("§c✦ No pending trade offer."); return false; }
        TradeOffer offer = offers.get(id);
        if (offer == null || offer.isExpired()) {
            receiver.sendMessage("§c✦ Trade offer has expired."); pendingForReceiver.remove(receiver.getUniqueId()); return false;
        }
        Player sender = Bukkit.getPlayer(offer.getSenderUuid());
        if (sender == null) { receiver.sendMessage("§c✦ " + offer.getSenderName() + " has gone offline."); cancelTrade(id); return false; }

        // Open trade GUI for both
        plugin.getTradeGUI().open(sender, receiver, offer);
        return true;
    }

    // ------------------------------------------------------------------
    // Decline
    // ------------------------------------------------------------------

    public void declineTrade(Player receiver) {
        String id = pendingForReceiver.remove(receiver.getUniqueId());
        if (id == null) { receiver.sendMessage("§c✦ No pending trade offer."); return; }
        TradeOffer offer = offers.remove(id);
        if (offer == null) return;
        offer.setStatus(TradeOffer.Status.DECLINED);
        receiver.sendMessage("§6[§eTrade§6] §cTrade declined.");
        Player sender = Bukkit.getPlayer(offer.getSenderUuid());
        if (sender != null) sender.sendMessage("§6[§eTrade§6] §c" + receiver.getName() + " declined your trade.");
    }

    // ------------------------------------------------------------------
    // Confirm trade (both players hit confirm in GUI)
    // ------------------------------------------------------------------

    private final Set<String> confirmedOffers = ConcurrentHashMap.newKeySet(); // "offerId:senderOrReceiver"

    public boolean confirmTrade(Player player, String offerId) {
        TradeOffer offer = offers.get(offerId);
        if (offer == null) return false;

        boolean isSender = player.getUniqueId().equals(offer.getSenderUuid());
        String role = isSender ? "sender" : "receiver";
        confirmedOffers.add(offerId + ":" + role);

        // Notify other party
        UUID otherId = isSender ? offer.getReceiverUuid() : offer.getSenderUuid();
        Player other = Bukkit.getPlayer(otherId);
        if (other != null) other.sendMessage("§6[§eTrade§6] §e" + player.getName() + "§a confirmed the trade!");
        player.sendMessage("§6[§eTrade§6] §aWaiting for §e" + (isSender ? offer.getReceiverName() : offer.getSenderName()) + "§a to confirm...");

        // Check if both confirmed
        if (confirmedOffers.contains(offerId + ":sender") && confirmedOffers.contains(offerId + ":receiver")) {
            executeTrade(offer);
        }
        return true;
    }

    // ------------------------------------------------------------------
    // Execute the trade
    // ------------------------------------------------------------------

    private void executeTrade(TradeOffer offer) {
        Player sender   = Bukkit.getPlayer(offer.getSenderUuid());
        Player receiver = Bukkit.getPlayer(offer.getReceiverUuid());

        if (sender == null || receiver == null) {
            cancelTrade(offer.getOfferId()); return;
        }

        // Validate coins
        if (offer.getSenderCoins() > 0 && !plugin.getEconomyManager().withdraw(offer.getSenderUuid(), offer.getSenderCoins(), "Trade")) {
            sender.sendMessage("§c✦ Trade failed: insufficient coins."); cancelTrade(offer.getOfferId()); return;
        }
        if (offer.getReceiverCoins() > 0 && !plugin.getEconomyManager().withdraw(offer.getReceiverUuid(), offer.getReceiverCoins(), "Trade")) {
            // Refund sender coins
            if (offer.getSenderCoins() > 0) plugin.getEconomyManager().deposit(offer.getSenderUuid(), offer.getSenderCoins(), "Trade refund");
            receiver.sendMessage("§c✦ Trade failed: insufficient coins."); cancelTrade(offer.getOfferId()); return;
        }

        // Exchange coins
        if (offer.getSenderCoins() > 0) plugin.getEconomyManager().deposit(offer.getReceiverUuid(), offer.getSenderCoins(), "Trade received");
        if (offer.getReceiverCoins() > 0) plugin.getEconomyManager().deposit(offer.getSenderUuid(), offer.getReceiverCoins(), "Trade received");

        // Exchange items
        offer.getSenderItems().forEach(item -> giveOrDrop(receiver, item));
        offer.getReceiverItems().forEach(item -> giveOrDrop(sender, item));

        // Clean up
        offer.setStatus(TradeOffer.Status.ACCEPTED);
        offers.remove(offer.getOfferId());
        pendingForReceiver.remove(offer.getReceiverUuid());
        confirmedOffers.removeIf(k -> k.startsWith(offer.getOfferId()));

        // Close GUIs
        if (sender.getOpenInventory().getTitle().contains("Trade")) sender.closeInventory();
        if (receiver.getOpenInventory().getTitle().contains("Trade")) receiver.closeInventory();

        sender.sendMessage("§6[§eTrade§6] §a✦ Trade complete!");
        receiver.sendMessage("§6[§eTrade§6] §a✦ Trade complete!");
    }

    // ------------------------------------------------------------------
    // Cancel
    // ------------------------------------------------------------------

    public void cancelTrade(String offerId) {
        TradeOffer offer = offers.remove(offerId);
        if (offer == null) return;
        pendingForReceiver.remove(offer.getReceiverUuid());
        confirmedOffers.removeIf(k -> k.startsWith(offerId));
        offer.setStatus(TradeOffer.Status.CANCELLED);

        // Return items to slots (they're still in GUI inventories at this point)
        Player sender   = Bukkit.getPlayer(offer.getSenderUuid());
        Player receiver = Bukkit.getPlayer(offer.getReceiverUuid());
        if (sender != null) { offer.getSenderItems().forEach(i -> giveOrDrop(sender, i)); sender.closeInventory(); sender.sendMessage("§6[§eTrade§6] §cTrade cancelled."); }
        if (receiver != null) { offer.getReceiverItems().forEach(i -> giveOrDrop(receiver, i)); receiver.closeInventory(); receiver.sendMessage("§6[§eTrade§6] §cTrade cancelled."); }
    }

    private void expireTrade(String id) {
        offers.remove(id);
        // pendingForReceiver already tracked — cleanup on next lookup
        Player sender = Bukkit.getOnlinePlayers().stream().filter(p -> offers.containsKey(id) && offers.get(id) != null && p.getUniqueId().equals(offers.get(id).getSenderUuid())).findFirst().orElse(null);
        if (sender != null) sender.sendMessage("§6[§eTrade§6] §cTrade offer expired.");
    }

    private void giveOrDrop(Player p, ItemStack item) {
        if (p.getInventory().firstEmpty() == -1) p.getWorld().dropItemNaturally(p.getLocation(), item);
        else p.getInventory().addItem(item);
    }

    public TradeOffer getOffer(String id)                { return offers.get(id); }
    public String getPendingOffer(UUID receiverUuid)     { return pendingForReceiver.get(receiverUuid); }
    public void cancelIfOpen(UUID playerId) {
        offers.values().stream()
            .filter(o -> o.getSenderUuid().equals(playerId) || o.getReceiverUuid().equals(playerId))
            .forEach(o -> cancelTrade(o.getOfferId()));
    }
}
