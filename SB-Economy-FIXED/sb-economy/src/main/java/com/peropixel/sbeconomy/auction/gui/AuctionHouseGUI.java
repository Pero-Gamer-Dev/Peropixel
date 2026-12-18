package com.peropixel.sbeconomy.auction.gui;

import com.peropixel.sbeconomy.SBEconomy;
import com.peropixel.sbeconomy.auction.model.AuctionListing;
import com.peropixel.sbeconomy.auction.model.AuctionListing.ListingType;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.inventory.*;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 54-slot Auction House GUI.
 * Layout:
 *   Slots 0-8  → category tabs + search/sort buttons
 *   Slots 9-44 → listing grid (paginated, 4 rows × 9)
 *   Slot 45 ← prev page  |  Slot 53 → next page
 *   Slot 46 → My Listings  |  Slot 49 → Sell Item  |  Slot 52 → Sort toggle
 */
public class AuctionHouseGUI implements Listener {

    private static final String TITLE = ChatColor.GOLD + "✦ Auction House";
    private static final int[] LISTING_SLOTS = {
        9,10,11,12,13,14,15,16,17,
        18,19,20,21,22,23,24,25,26,
        27,28,29,30,31,32,33,34,35,
        36,37,38,39,40,41,42,43,44
    };
    private static final List<String> CATEGORIES = List.of("ALL","Weapons","Armor","Tools","Materials","Food","Misc");

    private final SBEconomy plugin;
    private final Map<UUID, String>  selCat  = new ConcurrentHashMap<>();
    private final Map<UUID, Integer> pages   = new ConcurrentHashMap<>();
    private final Map<UUID, String>  sortMode = new ConcurrentHashMap<>(); // "PRICE_ASC","PRICE_DESC","NEWEST"

    public AuctionHouseGUI(SBEconomy plugin) { this.plugin = plugin; }

    public void open(Player p) {
        selCat.putIfAbsent(p.getUniqueId(), "ALL");
        pages.putIfAbsent(p.getUniqueId(), 0);
        sortMode.putIfAbsent(p.getUniqueId(), "PRICE_ASC");
        renderAndOpen(p);
    }

    private void renderAndOpen(Player p) {
        Inventory inv = Bukkit.createInventory(null, 54, TITLE);
        render(p, inv);
        p.openInventory(inv);
    }

    private void render(Player p, Inventory inv) {
        border(inv);
        String cat  = selCat.getOrDefault(p.getUniqueId(), "ALL");
        int    pg   = pages.getOrDefault(p.getUniqueId(), 0);
        String sort = sortMode.getOrDefault(p.getUniqueId(), "PRICE_ASC");

        // Category tabs (top row)
        for (int i = 0; i < Math.min(7, CATEGORIES.size()); i++) {
            String c = CATEGORIES.get(i);
            boolean sel = c.equals(cat);
            inv.setItem(i, named(sel ? Material.LIME_DYE : Material.GRAY_DYE, (sel ? "§a§l" : "§7") + c));
        }
        inv.setItem(7, named(Material.COMPARATOR, "§eSort: §f" + sort.replace("_"," "), "§7Click to toggle sort order"));
        inv.setItem(8, named(Material.BARRIER, ChatColor.RED + "Close"));

        // Listings
        List<AuctionListing> filtered = plugin.getAuctionManager().getActiveListings(cat);
        Comparator<AuctionListing> cmp = switch (sort) {
            case "PRICE_DESC" -> Comparator.comparingDouble(AuctionListing::getEffectivePrice).reversed();
            case "NEWEST"     -> Comparator.comparingLong(AuctionListing::getListedAt).reversed();
            default           -> Comparator.comparingDouble(AuctionListing::getEffectivePrice);
        };
        filtered = filtered.stream().sorted(cmp).toList();

        int start = pg * LISTING_SLOTS.length;
        for (int i = 0; i < LISTING_SLOTS.length; i++) {
            int idx = start + i;
            if (idx < filtered.size()) inv.setItem(LISTING_SLOTS[i], listingIcon(filtered.get(idx), p));
            else inv.setItem(LISTING_SLOTS[i], named(Material.GRAY_STAINED_GLASS_PANE, " "));
        }

        // Navigation
        if (pg > 0) inv.setItem(45, named(Material.ARROW, "§e← Previous Page"));
        else inv.setItem(45, named(Material.GRAY_STAINED_GLASS_PANE, " "));
        if (start + LISTING_SLOTS.length < filtered.size()) inv.setItem(53, named(Material.ARROW, "§eNext Page →"));
        else inv.setItem(53, named(Material.GRAY_STAINED_GLASS_PANE, " "));

        // Action buttons
        inv.setItem(46, named(Material.CHEST, "§6My Listings", "§7View and manage your listings."));
        inv.setItem(49, named(Material.EMERALD, "§a✦ Sell Item", "§7Hold an item and click to list it."));
        inv.setItem(52, named(Material.CLOCK, "§eExpiring Soon", "§7View listings about to expire."));

        // Balance display
        double bal = plugin.getEconomyManager().getBalance(p.getUniqueId());
        inv.setItem(47, named(Material.GOLD_INGOT, "§6Your Balance", "§f" + String.format("%.2f", bal) + " coins"));
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player p)) return;
        if (!TITLE.equals(event.getView().getTitle())) return;
        event.setCancelled(true);

        if (event.getCurrentItem() == null || event.getCurrentItem().getType() == Material.AIR) return;
        int slot = event.getRawSlot();
        String cat  = selCat.getOrDefault(p.getUniqueId(), "ALL");
        int    pg   = pages.getOrDefault(p.getUniqueId(), 0);
        String sort = sortMode.getOrDefault(p.getUniqueId(), "PRICE_ASC");

        if (slot == 8)  { p.closeInventory(); return; }
        if (slot == 45) { pages.put(p.getUniqueId(), Math.max(0, pg-1)); refresh(p); return; }
        if (slot == 53) { pages.put(p.getUniqueId(), pg+1); refresh(p); return; }
        if (slot == 7)  {
            sortMode.put(p.getUniqueId(), switch (sort) {
                case "PRICE_ASC" -> "PRICE_DESC"; case "PRICE_DESC" -> "NEWEST"; default -> "PRICE_ASC";
            }); refresh(p); return;
        }
        if (slot == 46) { p.closeInventory(); openMyListings(p); return; }
        if (slot == 49) { p.closeInventory(); openSellDialog(p); return; }

        // Category tabs
        for (int i = 0; i < CATEGORIES.size() && i < 7; i++) {
            if (slot == i) { selCat.put(p.getUniqueId(), CATEGORIES.get(i)); pages.put(p.getUniqueId(), 0); refresh(p); return; }
        }

        // Listing click
        List<AuctionListing> filtered = plugin.getAuctionManager().getActiveListings(cat).stream()
            .sorted(switch (sort) {
                case "PRICE_DESC" -> Comparator.comparingDouble(AuctionListing::getEffectivePrice).reversed();
                case "NEWEST"     -> Comparator.comparingLong(AuctionListing::getListedAt).reversed();
                default           -> Comparator.comparingDouble(AuctionListing::getEffectivePrice);
            }).toList();
        int start = pg * LISTING_SLOTS.length;
        for (int i = 0; i < LISTING_SLOTS.length; i++) {
            if (slot == LISTING_SLOTS[i]) {
                int idx = start + i;
                if (idx >= filtered.size()) return;
                AuctionListing listing = filtered.get(idx);
                if (event.isRightClick()) openListingDetail(p, listing);
                else plugin.getAuctionManager().buyNow(p, listing.getListingId());
                refresh(p);
                return;
            }
        }
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        if (!(event.getPlayer() instanceof Player p)) return;
        if (!TITLE.equals(event.getView().getTitle())) return;
        selCat.remove(p.getUniqueId());
        pages.remove(p.getUniqueId());
        sortMode.remove(p.getUniqueId());
    }

    private void openSellDialog(Player p) {
        ItemStack hand = p.getInventory().getItemInMainHand();
        if (hand.getType() == Material.AIR) { p.sendMessage("§c✦ Hold the item you want to sell."); open(p); return; }
        // Open a simple 1-slot input GUI
        plugin.getAuctionSellGUI().open(p, hand);
    }

    private void openMyListings(Player p) {
        plugin.getMyListingsGUI().open(p);
    }

    private void openListingDetail(Player p, AuctionListing listing) {
        plugin.getListingDetailGUI().open(p, listing);
    }

    private ItemStack listingIcon(AuctionListing l, Player viewer) {
        ItemStack icon = l.getItem().clone();
        ItemMeta meta  = icon.getItemMeta();
        if (meta == null) return icon;
        List<String> lore = meta.getLore() != null ? new ArrayList<>(meta.getLore()) : new ArrayList<>();
        lore.add("");
        lore.add("§6Seller: §f" + l.getSellerName());
        if (l.getType() == ListingType.BIN) {
            lore.add("§6Price: §a" + String.format("%.2f", l.getStartPrice()) + " coins");
            lore.add("§e[BIN]");
        } else {
            lore.add("§6Current Bid: §a" + (l.getCurrentBid() > 0 ? String.format("%.2f", l.getCurrentBid()) : "No bids") + " coins");
            lore.add("§6Start: §f" + String.format("%.2f", l.getStartPrice()) + " coins §e[AUCTION]");
        }
        long remaining = Math.max(0, l.getExpiresAt() - System.currentTimeMillis());
        lore.add("§7Expires in: §f" + formatTime(remaining));
        lore.add("");
        lore.add("§eLeft-click §7to buy / bid");
        lore.add("§bRight-click §7for details");
        meta.setLore(lore);
        icon.setItemMeta(meta);
        return icon;
    }

    private void refresh(Player p) {
        Inventory top = p.getOpenInventory().getTopInventory();
        if (top != null && TITLE.equals(p.getOpenInventory().getTitle())) render(p, top);
    }

    private String formatTime(long ms) {
        long s = ms/1000, m = s/60, h = m/60, d = h/24;
        if (d > 0) return d + "d " + (h%24) + "h";
        if (h > 0) return h + "h " + (m%60) + "m";
        if (m > 0) return m + "m " + (s%60) + "s";
        return s + "s";
    }

    private void border(Inventory inv) {
        ItemStack g = named(Material.GRAY_STAINED_GLASS_PANE, " ");
        for (int i = 0; i < inv.getSize(); i++) inv.setItem(i, g);
    }

    private ItemStack named(Material m, String name, String... lore) {
        ItemStack s = new ItemStack(m); ItemMeta meta = s.getItemMeta();
        meta.setDisplayName(name);
        if (lore.length > 0) meta.setLore(Arrays.asList(lore));
        s.setItemMeta(meta); return s;
    }
}
