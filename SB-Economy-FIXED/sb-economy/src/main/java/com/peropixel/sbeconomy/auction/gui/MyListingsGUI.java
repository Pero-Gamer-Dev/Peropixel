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

public class MyListingsGUI implements Listener {
    private static final String TITLE = ChatColor.GOLD + "✦ My Listings";
    private final SBEconomy plugin;
    public MyListingsGUI(SBEconomy plugin) { this.plugin = plugin; }

    public void open(Player p) {
        Inventory inv = Bukkit.createInventory(null, 54, TITLE);
        List<AuctionListing> myListings = plugin.getAuctionManager().getPlayerListings(p.getUniqueId());
        for (int i = 0; i < Math.min(45, myListings.size()); i++) {
            AuctionListing l = myListings.get(i);
            ItemStack icon = l.getItem().clone();
            ItemMeta meta = icon.getItemMeta();
            List<String> lore = meta.getLore() != null ? new ArrayList<>(meta.getLore()) : new ArrayList<>();
            lore.add(""); lore.add("§6Price: §f" + String.format("%.2f", l.getEffectivePrice()) + " coins");
            lore.add("§7Status: " + (l.isActive() ? "§aActive" : l.isSold() ? "§6Sold" : "§cExpired/Cancelled"));
            if (l.isActive()) { lore.add(""); lore.add("§cRight-click to cancel listing"); }
            meta.setLore(lore); icon.setItemMeta(meta);
            inv.setItem(i, icon);
        }
        ItemStack back = new ItemStack(Material.ARROW); ItemMeta m = back.getItemMeta(); m.setDisplayName("§eBack to Auction House"); back.setItemMeta(m);
        inv.setItem(49, back);
        p.openInventory(inv);
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player p)) return;
        if (!TITLE.equals(event.getView().getTitle())) return;
        event.setCancelled(true);
        int slot = event.getRawSlot();
        if (slot == 49) { p.closeInventory(); plugin.getAuctionHouseGUI().open(p); return; }
        if (!event.isRightClick()) return;
        List<AuctionListing> listings = plugin.getAuctionManager().getPlayerListings(p.getUniqueId());
        if (slot < listings.size()) { plugin.getAuctionManager().cancelListing(p, listings.get(slot).getListingId()); open(p); }
    }
}
