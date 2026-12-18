package com.peropixel.sbeconomy.auction.manager;

import com.peropixel.sbeconomy.SBEconomy;
import com.peropixel.sbeconomy.auction.model.AuctionListing;
import com.peropixel.sbeconomy.auction.model.AuctionListing.ListingType;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

public class AuctionManager {

    private static final int    MAX_LISTINGS_PER_PLAYER = 10;
    private static final double LISTING_FEE_BIN         = 100.0;  // flat fee
    private static final double LISTING_FEE_AUCTION      = 50.0;
    private static final double SALE_TAX_RATE            = 0.02;   // 2% tax on sale

    private final SBEconomy plugin;
    private final Map<String, AuctionListing> listings = new ConcurrentHashMap<>();

    public AuctionManager(SBEconomy plugin) { this.plugin = plugin; }

    public void loadAll() {
        plugin.getAuctionRepository().loadActiveListings().thenAccept(list -> {
            listings.clear();
            list.forEach(l -> listings.put(l.getListingId(), l));
            plugin.getLogger().info("Auction House: loaded " + listings.size() + " active listings.");
        });
    }

    // ------------------------------------------------------------------
    // List an item
    // ------------------------------------------------------------------

    public boolean listItem(Player seller, ItemStack item, ListingType type, double price, long durationMs) {
        UUID sid = seller.getUniqueId();

        // Check listing cap
        long owned = listings.values().stream()
            .filter(l -> l.getSellerUuid().equals(sid) && l.isActive()).count();
        if (owned >= MAX_LISTINGS_PER_PLAYER) {
            seller.sendMessage("§c✦ You can only have §f" + MAX_LISTINGS_PER_PLAYER + " §cactive listings.");
            return false;
        }

        // Charge listing fee
        double fee = type == ListingType.BIN ? LISTING_FEE_BIN : LISTING_FEE_AUCTION;
        if (!plugin.getEconomyManager().withdraw(sid, fee, "AH listing fee")) {
            seller.sendMessage("§c✦ You need §f" + fee + " coins §cto list an item (listing fee).");
            return false;
        }

        // Take item from player
        seller.getInventory().remove(item);

        AuctionListing listing = new AuctionListing(
            UUID.randomUUID().toString(), sid, seller.getName(), item, type, price, durationMs
        );
        listings.put(listing.getListingId(), listing);
        plugin.getAuctionRepository().saveListing(listing);

        seller.sendMessage("§6[§eAuction§6] §a✦ Listed §e" + item.getType().name()
            + " §afor §e" + (type == ListingType.BIN ? price + " coins" : "starting at " + price + " coins")
            + "§a! §7(Fee: §f" + fee + " coins§7)");
        return true;
    }

    // ------------------------------------------------------------------
    // Buy It Now
    // ------------------------------------------------------------------

    public boolean buyNow(Player buyer, String listingId) {
        AuctionListing listing = listings.get(listingId);
        if (listing == null || !listing.isActive()) {
            buyer.sendMessage("§c✦ Listing not found or expired."); return false;
        }
        if (listing.getSellerUuid().equals(buyer.getUniqueId())) {
            buyer.sendMessage("§c✦ You can't buy your own listing."); return false;
        }
        if (listing.getType() != ListingType.BIN && listing.getBuyItNowPrice() <= 0) {
            buyer.sendMessage("§c✦ This auction has no Buy It Now price."); return false;
        }

        double price = listing.getType() == ListingType.BIN ? listing.getStartPrice() : listing.getBuyItNowPrice();
        if (!plugin.getEconomyManager().withdraw(buyer.getUniqueId(), price, "AH purchase")) {
            buyer.sendMessage("§c✦ You need §f" + price + " coins §cto buy this item."); return false;
        }

        // Pay seller (minus tax)
        double tax      = price * SALE_TAX_RATE;
        double proceeds = price - tax;
        plugin.getEconomyManager().deposit(listing.getSellerUuid(), proceeds, "AH sale: " + item(listing));
        notifySeller(listing, buyer.getName(), price, false);

        // Give item
        giveOrDrop(buyer, listing.getItem());
        listing.setSold(true);
        listings.remove(listingId);
        plugin.getAuctionRepository().saveListing(listing);

        buyer.sendMessage("§6[§eAuction§6] §a✦ Purchased §e" + item(listing)
            + " §afor §e" + price + " coins§a! §7(Tax: §f" + String.format("%.2f", tax) + " coins§7)");
        return true;
    }

    // ------------------------------------------------------------------
    // Place a bid
    // ------------------------------------------------------------------

    public boolean placeBid(Player bidder, String listingId, double bidAmount) {
        AuctionListing listing = listings.get(listingId);
        if (listing == null || !listing.isActive()) {
            bidder.sendMessage("§c✦ Listing not found or expired."); return false;
        }
        if (listing.getType() != ListingType.AUCTION) {
            bidder.sendMessage("§c✦ This is a BIN listing — use Buy It Now."); return false;
        }
        if (listing.getSellerUuid().equals(bidder.getUniqueId())) {
            bidder.sendMessage("§c✦ You can't bid on your own listing."); return false;
        }
        double minBid = listing.getCurrentBid() > 0 ? listing.getCurrentBid() * 1.05 : listing.getStartPrice();
        if (bidAmount < minBid) {
            bidder.sendMessage("§c✦ Minimum bid is §f" + String.format("%.2f", minBid) + " coins§c."); return false;
        }
        if (!plugin.getEconomyManager().withdraw(bidder.getUniqueId(), bidAmount, "AH bid")) {
            bidder.sendMessage("§c✦ You need §f" + bidAmount + " coins §cto place this bid."); return false;
        }

        // Refund previous bidder
        if (listing.getHighestBidder() != null) {
            plugin.getEconomyManager().deposit(listing.getHighestBidder(), listing.getCurrentBid(), "AH bid refund");
            Player prev = Bukkit.getPlayer(listing.getHighestBidder());
            if (prev != null) prev.sendMessage("§e[§6Auction§e] §cYou were outbid on §f" + item(listing) + "§c! §aRefunded §e" + listing.getCurrentBid() + " coins§a.");
        }

        listing.setCurrentBid(bidAmount);
        listing.setHighestBidder(bidder.getUniqueId(), bidder.getName());
        plugin.getAuctionRepository().saveListing(listing);

        bidder.sendMessage("§6[§eAuction§6] §a✦ Bid of §e" + bidAmount + " coins §aplaced on §e" + item(listing) + "§a!");
        return true;
    }

    // ------------------------------------------------------------------
    // Cancel listing
    // ------------------------------------------------------------------

    public boolean cancelListing(Player player, String listingId) {
        AuctionListing listing = listings.get(listingId);
        if (listing == null) { player.sendMessage("§c✦ Listing not found."); return false; }
        if (!listing.getSellerUuid().equals(player.getUniqueId()) && !player.hasPermission("sbeconomy.admin")) {
            player.sendMessage("§c✦ That's not your listing."); return false;
        }
        if (!listing.isActive()) { player.sendMessage("§c✦ Listing already ended."); return false; }

        listing.setCancelled(true);
        listings.remove(listingId);
        plugin.getAuctionRepository().saveListing(listing);
        giveOrDrop(player, listing.getItem());

        // Refund bidder if auction
        if (listing.getHighestBidder() != null && listing.getCurrentBid() > 0) {
            plugin.getEconomyManager().deposit(listing.getHighestBidder(), listing.getCurrentBid(), "AH bid refund (cancelled)");
        }

        player.sendMessage("§6[§eAuction§6] §aListing cancelled. Item returned.");
        return true;
    }

    // ------------------------------------------------------------------
    // Expire check (called every minute by scheduler)
    // ------------------------------------------------------------------

    public void processExpired() {
        List<AuctionListing> expired = listings.values().stream()
            .filter(AuctionListing::isExpired).collect(Collectors.toList());

        for (AuctionListing listing : expired) {
            listings.remove(listing.getListingId());

            if (listing.getType() == ListingType.AUCTION && listing.getHighestBidder() != null) {
                // Auction ended — transfer to winner
                double proceeds = listing.getCurrentBid() * (1 - SALE_TAX_RATE);
                plugin.getEconomyManager().deposit(listing.getSellerUuid(), proceeds, "AH auction win: " + item(listing));
                notifySeller(listing, listing.getHighestBidderName(), listing.getCurrentBid(), true);

                Player winner = Bukkit.getPlayer(listing.getHighestBidder());
                if (winner != null) {
                    giveOrDrop(winner, listing.getItem());
                    winner.sendMessage("§6[§eAuction§6] §a✦ You won §e" + item(listing) + " §afor §e" + listing.getCurrentBid() + " coins§a!");
                } else {
                    // Offline winner — store for pickup (simplified: just drop in their ender chest on next login)
                    plugin.getPendingPickups().computeIfAbsent(listing.getHighestBidder(), k -> new ArrayList<>()).add(listing.getItem().clone());
                }
                listing.setSold(true);
            } else {
                // No bids / BIN expired — return item to seller
                Player seller = Bukkit.getPlayer(listing.getSellerUuid());
                if (seller != null) {
                    giveOrDrop(seller, listing.getItem());
                    seller.sendMessage("§e[§6Auction§e] §7Your listing for §f" + item(listing) + "§7 expired and was returned.");
                } else {
                    plugin.getPendingPickups().computeIfAbsent(listing.getSellerUuid(), k -> new ArrayList<>()).add(listing.getItem().clone());
                }
            }
            plugin.getAuctionRepository().saveListing(listing);
        }
    }

    // ------------------------------------------------------------------
    // Getters
    // ------------------------------------------------------------------

    public Collection<AuctionListing> getActiveListings() { return listings.values(); }

    public List<AuctionListing> getActiveListings(String category) {
        return listings.values().stream()
            .filter(l -> l.isActive() && (category.equals("ALL") || l.getCategory().equals(category)))
            .sorted(Comparator.comparingDouble(AuctionListing::getEffectivePrice))
            .collect(Collectors.toList());
    }

    public List<AuctionListing> getPlayerListings(UUID uuid) {
        return listings.values().stream()
            .filter(l -> l.getSellerUuid().equals(uuid))
            .sorted(Comparator.comparingLong(AuctionListing::getListedAt).reversed())
            .collect(Collectors.toList());
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private String item(AuctionListing l) {
        return l.getItem().getType().name().toLowerCase().replace("_", " ");
    }

    private void giveOrDrop(Player p, ItemStack item) {
        if (p.getInventory().firstEmpty() == -1) p.getWorld().dropItemNaturally(p.getLocation(), item);
        else p.getInventory().addItem(item);
    }

    private void notifySeller(AuctionListing l, String buyerName, double price, boolean expired) {
        Player seller = Bukkit.getPlayer(l.getSellerUuid());
        String msg = expired
            ? "§6[§eAuction§6] §a✦ Your §e" + item(l) + "§a was won by §e" + buyerName + "§a for §e" + price + " coins§a!"
            : "§6[§eAuction§6] §a✦ §e" + buyerName + "§a bought your §e" + item(l) + "§a for §e" + price + " coins§a!";
        if (seller != null) seller.sendMessage(msg);
    }
}
