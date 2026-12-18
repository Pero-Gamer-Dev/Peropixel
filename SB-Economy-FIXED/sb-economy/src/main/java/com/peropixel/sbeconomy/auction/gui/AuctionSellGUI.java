package com.peropixel.sbeconomy.auction.gui;

import com.peropixel.sbeconomy.SBEconomy;
import com.peropixel.sbeconomy.auction.model.AuctionListing.ListingType;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.inventory.*;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/** Simple sell dialog: set price, pick BIN vs Auction, pick duration, confirm. */
public class AuctionSellGUI implements Listener {

    private static final String TITLE = ChatColor.GOLD + "✦ Sell Item";
    private final SBEconomy plugin;
    private final Map<UUID, ItemStack>   sellingItem  = new ConcurrentHashMap<>();
    private final Map<UUID, Double>      price        = new ConcurrentHashMap<>();
    private final Map<UUID, ListingType> listingType  = new ConcurrentHashMap<>();
    private final Map<UUID, Long>        duration     = new ConcurrentHashMap<>();

    public AuctionSellGUI(SBEconomy plugin) { this.plugin = plugin; }

    public void open(Player p, ItemStack item) {
        sellingItem.put(p.getUniqueId(), item.clone());
        price.put(p.getUniqueId(), 100.0);
        listingType.put(p.getUniqueId(), ListingType.BIN);
        duration.put(p.getUniqueId(), 86_400_000L); // 24h default

        Inventory inv = Bukkit.createInventory(null, 27, TITLE);
        render(p, inv);
        p.openInventory(inv);
    }

    private void render(Player p, Inventory inv) {
        for (int i = 0; i < 27; i++) inv.setItem(i, g());
        ItemStack item   = sellingItem.get(p.getUniqueId());
        double    pr     = price.get(p.getUniqueId());
        ListingType type = listingType.get(p.getUniqueId());
        long      dur    = duration.get(p.getUniqueId());

        inv.setItem(4, item);
        // Price controls
        inv.setItem(9,  named(Material.RED_DYE,    "§c- 1000"));
        inv.setItem(10, named(Material.ORANGE_DYE,  "§c- 100"));
        inv.setItem(11, named(Material.YELLOW_DYE,  "§c- 10"));
        inv.setItem(12, named(Material.LIME_DYE,    "§a+ 10"));
        inv.setItem(13, named(Material.GREEN_DYE,   "§a+ 100"));
        inv.setItem(14, named(Material.BLUE_DYE,    "§a+ 1000"));
        inv.setItem(15, named(Material.PURPLE_DYE,  "§a+ 10000"));
        inv.setItem(16, named(Material.GOLD_INGOT,  "§6Price: §f" + String.format("%.0f", pr) + " coins"));
        // Type toggle
        inv.setItem(18, named(type == ListingType.BIN ? Material.LIME_CONCRETE : Material.GRAY_CONCRETE,
            type == ListingType.BIN ? "§a✔ BIN §7(Buy It Now)" : "§7BIN", "§7Click to toggle"));
        inv.setItem(19, named(type == ListingType.AUCTION ? Material.LIME_CONCRETE : Material.GRAY_CONCRETE,
            type == ListingType.AUCTION ? "§a✔ Auction" : "§7Auction", "§7Highest bidder wins"));
        // Duration
        inv.setItem(21, named(Material.CLOCK, "§eDuration: §f" + (dur/3_600_000) + "h", "§7Click to cycle: 1h / 6h / 24h / 48h"));
        // Confirm
        inv.setItem(24, named(Material.EMERALD, "§a§l✦ CONFIRM LISTING", "§7Fee: §f" + (type == ListingType.BIN ? "100" : "50") + " coins", "§eClick to list!"));
        inv.setItem(26, named(Material.BARRIER, ChatColor.RED + "Cancel"));
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player p)) return;
        if (!TITLE.equals(event.getView().getTitle())) return;
        event.setCancelled(true);
        int slot = event.getRawSlot();
        if (slot >= 27) return;
        UUID uid = p.getUniqueId();

        if (slot == 26) { p.closeInventory(); plugin.getAuctionHouseGUI().open(p); return; }
        if (slot == 9)  { price.merge(uid, -1000.0, (a,b) -> Math.max(1, a+b)); }
        if (slot == 10) { price.merge(uid,  -100.0, (a,b) -> Math.max(1, a+b)); }
        if (slot == 11) { price.merge(uid,   -10.0, (a,b) -> Math.max(1, a+b)); }
        if (slot == 12) { price.merge(uid,    10.0, Double::sum); }
        if (slot == 13) { price.merge(uid,   100.0, Double::sum); }
        if (slot == 14) { price.merge(uid,  1000.0, Double::sum); }
        if (slot == 15) { price.merge(uid, 10000.0, Double::sum); }
        if (slot == 18) { listingType.put(uid, ListingType.BIN); }
        if (slot == 19) { listingType.put(uid, ListingType.AUCTION); }
        if (slot == 21) {
            long cur = duration.get(uid);
            duration.put(uid, cur == 3_600_000 ? 21_600_000 : cur == 21_600_000 ? 86_400_000 : cur == 86_400_000 ? 172_800_000 : 3_600_000);
        }
        if (slot == 24) {
            ItemStack item = sellingItem.get(uid);
            boolean ok = plugin.getAuctionManager().listItem(p, item, listingType.get(uid), price.get(uid), duration.get(uid));
            p.closeInventory();
            if (ok) plugin.getAuctionHouseGUI().open(p);
            cleanup(uid); return;
        }
        // Re-render
        render(p, event.getView().getTopInventory());
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        if (!(event.getPlayer() instanceof Player p)) return;
        if (!TITLE.equals(event.getView().getTitle())) return;
        cleanup(p.getUniqueId());
    }

    private void cleanup(UUID uid) { sellingItem.remove(uid); price.remove(uid); listingType.remove(uid); duration.remove(uid); }
    private ItemStack g() { ItemStack s = new ItemStack(Material.GRAY_STAINED_GLASS_PANE); ItemMeta m = s.getItemMeta(); m.setDisplayName(" "); s.setItemMeta(m); return s; }
    private ItemStack named(Material m, String name, String... lore) { ItemStack s = new ItemStack(m); ItemMeta meta = s.getItemMeta(); meta.setDisplayName(name); if (lore.length > 0) meta.setLore(Arrays.asList(lore)); s.setItemMeta(meta); return s; }
}
