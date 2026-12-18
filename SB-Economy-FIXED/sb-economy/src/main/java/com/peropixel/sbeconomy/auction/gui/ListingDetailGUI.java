package com.peropixel.sbeconomy.auction.gui;

import com.peropixel.sbeconomy.SBEconomy;
import com.peropixel.sbeconomy.auction.model.AuctionListing;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.inventory.*;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class ListingDetailGUI implements Listener {
    private static final String TITLE = ChatColor.GOLD + "✦ Listing Detail";
    private final SBEconomy plugin;
    private final Map<UUID, String> viewingId = new ConcurrentHashMap<>();
    private final Map<UUID, Double> bidInput  = new ConcurrentHashMap<>();

    public ListingDetailGUI(SBEconomy plugin) { this.plugin = plugin; }

    public void open(Player p, AuctionListing listing) {
        viewingId.put(p.getUniqueId(), listing.getListingId());
        double minBid = listing.getCurrentBid() > 0 ? listing.getCurrentBid() * 1.05 : listing.getStartPrice();
        bidInput.put(p.getUniqueId(), minBid);
        Inventory inv = Bukkit.createInventory(null, 27, TITLE);
        render(p, inv, listing);
        p.openInventory(inv);
    }

    private void render(Player p, Inventory inv, AuctionListing l) {
        for (int i = 0; i < 27; i++) inv.setItem(i, g());
        inv.setItem(4, l.getItem().clone());
        double bid = bidInput.getOrDefault(p.getUniqueId(), l.getStartPrice());
        long rem = Math.max(0, l.getExpiresAt() - System.currentTimeMillis());
        List<String> info = new ArrayList<>();
        info.add("§6Seller: §f" + l.getSellerName());
        info.add("§6Type: §f" + l.getType().name());
        info.add("§6Start: §f" + String.format("%.2f", l.getStartPrice()) + " coins");
        if (l.getCurrentBid() > 0) info.add("§6Highest Bid: §a" + String.format("%.2f", l.getCurrentBid()) + " coins §7by §f" + l.getHighestBidderName());
        info.add("§7Expires: §f" + formatTime(rem));
        inv.setItem(13, named(Material.BOOK, "§eListing Info", info.toArray(new String[0])));
        // Bid controls
        if (l.getType() == AuctionListing.ListingType.AUCTION) {
            inv.setItem(9,  named(Material.RED_DYE,   "§c-1000")); inv.setItem(10, named(Material.ORANGE_DYE,"§c-100"));
            inv.setItem(11, named(Material.YELLOW_DYE,"§c-10"));   inv.setItem(14, named(Material.LIME_DYE,  "§a+10"));
            inv.setItem(15, named(Material.GREEN_DYE, "§a+100"));  inv.setItem(16, named(Material.BLUE_DYE,  "§a+1000"));
            inv.setItem(12, named(Material.GOLD_INGOT,"§6Bid: §f" + String.format("%.0f", bid) + " coins"));
            inv.setItem(24, named(Material.EMERALD, "§a✦ Place Bid", "§7Bid: §f" + String.format("%.0f", bid) + " coins", "§eClick to bid!"));
        }
        if (l.getBuyItNowPrice() > 0 || l.getType() == AuctionListing.ListingType.BIN) {
            double binPrice = l.getType() == AuctionListing.ListingType.BIN ? l.getStartPrice() : l.getBuyItNowPrice();
            inv.setItem(22, named(Material.NETHER_STAR, "§6Buy It Now: §f" + String.format("%.0f", binPrice) + " coins", "§eClick to buy instantly!"));
        }
        inv.setItem(26, named(Material.ARROW, "§eBack"));
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player p)) return;
        if (!TITLE.equals(event.getView().getTitle())) return;
        event.setCancelled(true);
        int slot = event.getRawSlot(); if (slot >= 27) return;
        String lid = viewingId.get(p.getUniqueId()); if (lid == null) return;
        AuctionListing l = plugin.getAuctionManager().getActiveListings().stream().filter(x -> x.getListingId().equals(lid)).findFirst().orElse(null);
        if (slot == 26) { p.closeInventory(); plugin.getAuctionHouseGUI().open(p); return; }
        if (l == null) { p.closeInventory(); plugin.getAuctionHouseGUI().open(p); return; }
        if (slot == 9)  bidInput.merge(p.getUniqueId(),-1000.0,(a,b)->Math.max(l.getStartPrice(),a+b));
        if (slot == 10) bidInput.merge(p.getUniqueId(),-100.0,(a,b)->Math.max(l.getStartPrice(),a+b));
        if (slot == 11) bidInput.merge(p.getUniqueId(),-10.0,(a,b)->Math.max(l.getStartPrice(),a+b));
        if (slot == 14) bidInput.merge(p.getUniqueId(),10.0,Double::sum);
        if (slot == 15) bidInput.merge(p.getUniqueId(),100.0,Double::sum);
        if (slot == 16) bidInput.merge(p.getUniqueId(),1000.0,Double::sum);
        if (slot == 24) { plugin.getAuctionManager().placeBid(p, lid, bidInput.getOrDefault(p.getUniqueId(), l.getStartPrice())); p.closeInventory(); plugin.getAuctionHouseGUI().open(p); return; }
        if (slot == 22) { plugin.getAuctionManager().buyNow(p, lid); p.closeInventory(); plugin.getAuctionHouseGUI().open(p); return; }
        render(p, event.getView().getTopInventory(), l);
    }

    private String formatTime(long ms) { long s=ms/1000,m=s/60,h=m/60,d=h/24; if(d>0)return d+"d "+(h%24)+"h"; if(h>0)return h+"h "+(m%60)+"m"; if(m>0)return m+"m "+(s%60)+"s"; return s+"s"; }
    private ItemStack g() { ItemStack s=new ItemStack(Material.GRAY_STAINED_GLASS_PANE); ItemMeta m=s.getItemMeta(); m.setDisplayName(" "); s.setItemMeta(m); return s; }
    private ItemStack named(Material m,String name,String... lore){ItemStack s=new ItemStack(m);ItemMeta meta=s.getItemMeta();meta.setDisplayName(name);if(lore.length>0)meta.setLore(Arrays.asList(lore));s.setItemMeta(meta);return s;}
}
