package com.peropixel.sbhub.gui.bazaar;

import com.peropixel.sbhub.SBHub;
import com.peropixel.sbhub.model.bazaar.*;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;
import org.bukkit.event.EventHandler;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.inventory.*;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 54-slot Bazaar GUI.
 *
 * Main view: category tabs (row 0), product grid (rows 1-4), nav + info (row 5).
 * Product view: price chart, instant buy/sell, order placement.
 */
public class BazaarGUI implements Listener {

    private static final String TITLE_MAIN    = ChatColor.GOLD + "✦ Bazaar";
    private static final String TITLE_PRODUCT = ChatColor.GOLD + "✦ Bazaar: ";
    private static final int[] PRODUCT_SLOTS  = {
        9,10,11,12,13,14,15,16,17,
        18,19,20,21,22,23,24,25,26,
        27,28,29,30,31,32,33,34,35,
        36,37,38,39,40,41,42,43,44
    };
    private static final int[] CAT_SLOTS = {0,1,2,3,4,5,6,7,9}; // 9 top-level categories; slot 8 = search
    private static final BazaarCategory[] CATS = Arrays.stream(BazaarCategory.values())
            .filter(c -> c != BazaarCategory.ENCHANTMENTS).toArray(BazaarCategory[]::new);

    private final SBHub plugin;
    private final Map<UUID, String>  selCat     = new ConcurrentHashMap<>();
    private final Map<UUID, Integer> pages      = new ConcurrentHashMap<>();
    private final Map<UUID, String>  viewingProd= new ConcurrentHashMap<>();
    private final Map<UUID, Integer> buyQty     = new ConcurrentHashMap<>();
    private final Map<UUID, Integer> sellQty    = new ConcurrentHashMap<>();
    private final Map<UUID, String>  searchQuery= new ConcurrentHashMap<>();
    private final Map<UUID, String>  subView    = new ConcurrentHashMap<>(); // "enchant" | "myth" | null

    public BazaarGUI(SBHub plugin) { this.plugin = plugin; }

    // ------------------------------------------------------------------
    // Open main bazaar
    // ------------------------------------------------------------------
    public void open(Player player) {
        if (!selCat.containsKey(player.getUniqueId()))
            selCat.put(player.getUniqueId(), BazaarCategory.FARMING.name());
        pages.putIfAbsent(player.getUniqueId(), 0);
        Inventory inv = Bukkit.createInventory(null, 54, TITLE_MAIN);
        renderMain(player, inv);
        player.openInventory(inv);
    }

    private void renderMain(Player player, Inventory inv) {
        border(inv);
        String cat = selCat.getOrDefault(player.getUniqueId(), BazaarCategory.FARMING.name());
        int pg     = pages.getOrDefault(player.getUniqueId(), 0);
        String search = searchQuery.getOrDefault(player.getUniqueId(), "");

        // Category tabs (no ALL)
        for (int i = 0; i < Math.min(CATS.length, CAT_SLOTS.length); i++) {
            BazaarCategory c = CATS[i];
            boolean sel = c.name().equals(cat);
            inv.setItem(CAT_SLOTS[i], named(sel ? Material.LIME_DYE : c.getGuiIcon(),
                (sel ? "§a§l" : "§7") + c.getIcon() + " " + c.getDisplayName()));
        }

        // Search sign board
        inv.setItem(8, named(Material.OAK_SIGN,
            "§e§lSearch Bazaar",
            "§7Current: §f" + (search.isEmpty() ? "none" : search),
            "§7Click to type a search query.",
            "§8Filters items by name."));

        // Product grid (filtered by category + search + subview)
        String sub = subView.get(player.getUniqueId());
        List<BazaarProduct> products;
        if (BazaarCategory.MATERIALS.name().equals(cat) && sub == null && search.isEmpty()) {
            products = List.of();
        } else if ("enchant".equals(sub)) {
            products = plugin.getHubRegistry().getBazaarByCategory(BazaarCategory.ENCHANTMENTS);
        } else if ("myth".equals(sub)) {
            products = plugin.getHubRegistry().getBazaarByCategory(BazaarCategory.MATERIALS);
        } else {
            products = plugin.getHubRegistry().getBazaarByCategory(BazaarCategory.valueOf(cat));
        }
        if (!search.isEmpty()) {
            String q = search.toLowerCase();
            products = products.stream()
                .filter(p -> p.getDisplayName().toLowerCase().contains(q) || p.getProductId().toLowerCase().contains(q))
                .toList();
        }

        int start = pg * PRODUCT_SLOTS.length;
        for (int i = 0; i < PRODUCT_SLOTS.length; i++) {
            int idx = start + i;
            if (idx < products.size()) inv.setItem(PRODUCT_SLOTS[i], productIcon(products.get(idx)));
            else inv.setItem(PRODUCT_SLOTS[i], g());
        }

        // Materials hub buttons (placed after product fill so they aren't overwritten)
        if (BazaarCategory.MATERIALS.name().equals(cat) && sub == null && search.isEmpty()) {
            inv.setItem(20, named(Material.ENCHANTED_BOOK, "§d§lEnchanted Items",
                "§7Open to browse enchanted books",
                "§7and enchanted materials.",
                "", "§eClick to open"));
            inv.setItem(24, named(Material.NETHER_STAR, "§6§lMythologies",
                "§7Special SB-Items and rare gear.",
                "", "§eClick to open"));
        }

        // Navigation
        inv.setItem(45, pg > 0 ? named(Material.ARROW, "§e← Previous") : g());
        inv.setItem(53, start + PRODUCT_SLOTS.length < products.size() ? named(Material.ARROW, "§eNext →") : g());
        inv.setItem(49, named(Material.GOLD_INGOT, "§6Bazaar", "§7Dynamic player-driven prices.",
            "§7Prices update every minute.", "§eLeft-click item to trade."));
    }

    private ItemStack productIcon(BazaarProduct p) {
        double trend = p.getPriceTrend();
        String trendStr = trend > 1 ? "§a▲ " + String.format("%.1f", trend) + "%" :
                          trend < -1 ? "§c▼ " + String.format("%.1f", Math.abs(trend)) + "%" : "§7→ Stable";
        return named(p.getDisplayMaterial(), "§e" + p.getDisplayName(),
            "§7Buy:  §a" + String.format("%.2f", p.getCurrentBuyPrice()) + " coins",
            "§7Sell: §c" + String.format("%.2f", p.getCurrentSellPrice()) + " coins",
            "§7Trend: " + trendStr,
            "", "§eClick to trade");
    }

    // ------------------------------------------------------------------
    // Product detail view
    // ------------------------------------------------------------------
    private void openProduct(Player player, BazaarProduct product) {
        viewingProd.put(player.getUniqueId(), product.getProductId());
        buyQty.put(player.getUniqueId(), 1);
        sellQty.put(player.getUniqueId(), 1);
        Inventory inv = Bukkit.createInventory(null, 54, TITLE_PRODUCT + product.getDisplayName());
        renderProduct(player, inv, product);
        player.openInventory(inv);
    }

    private void renderProduct(Player player, Inventory inv, BazaarProduct product) {
        border(inv);
        int bq = buyQty.getOrDefault(player.getUniqueId(), 1);
        int sq = sellQty.getOrDefault(player.getUniqueId(), 1);

        // Product info (slot 4)
        double trend = product.getPriceTrend();
        String trendStr = trend > 1 ? "§a▲ Rising" : trend < -1 ? "§c▼ Falling" : "§7→ Stable";
        List<String> histLore = new ArrayList<>();
        histLore.add("§6" + product.getCategory().getIcon() + " " + product.getCategory().getDisplayName());
        histLore.add("");
        histLore.add("§7Buy Price:  §a" + String.format("%.2f", product.getCurrentBuyPrice()) + " coins");
        histLore.add("§7Sell Price: §c" + String.format("%.2f", product.getCurrentSellPrice()) + " coins");
        histLore.add("§7Trend: " + trendStr);
        histLore.add("§7Spread: §f" + String.format("%.1f", (product.getCurrentBuyPrice() - product.getCurrentSellPrice()) / product.getCurrentBuyPrice() * 100) + "%");
        List<double[]> hist = product.getPriceHistory();
        if (!hist.isEmpty()) {
            histLore.add(""); histLore.add("§7Recent prices (last " + hist.size() + " snapshots):");
            int from = Math.max(0, hist.size() - 5);
            for (int i = from; i < hist.size(); i++) {
                double[] h = hist.get(i);
                histLore.add("  §8" + new java.text.SimpleDateFormat("HH:mm").format(new java.util.Date((long)h[0]))
                    + " §7→ §a" + String.format("%.2f", h[1]));
            }
        }
        inv.setItem(4, named(product.getDisplayMaterial(), "§e" + product.getDisplayName(), histLore.toArray(new String[0])));

        // ── INSTANT BUY side (left) ───────────────────────────────
        inv.setItem(19, named(Material.RED_DYE,   "§c- 64"));
        inv.setItem(20, named(Material.ORANGE_DYE,"§c- 16"));
        inv.setItem(21, named(Material.YELLOW_DYE,"§c- 1"));
        inv.setItem(22, named(Material.LIME_DYE,  "§a+ 1"));
        inv.setItem(23, named(Material.GREEN_DYE, "§a+ 16"));
        inv.setItem(24, named(Material.BLUE_DYE,  "§a+ 64"));
        inv.setItem(28, named(Material.GOLD_INGOT, "§6Buy Qty: §e" + bq,
            "§7Total cost: §a" + String.format("%.2f", product.getCurrentBuyPrice() * bq) + " coins"));
        inv.setItem(31, named(Material.EMERALD, "§a§l⬇ INSTANT BUY",
            "§7Qty: §e" + bq,
            "§7Cost: §a" + String.format("%.2f", product.getCurrentBuyPrice() * bq) + " coins",
            "§eClick to buy instantly!"));

        // ── INSTANT SELL side (right) ─────────────────────────────
        inv.setItem(37, named(Material.RED_DYE,   "§c- 64"));
        inv.setItem(38, named(Material.ORANGE_DYE,"§c- 16"));
        inv.setItem(39, named(Material.YELLOW_DYE,"§c- 1"));
        inv.setItem(40, named(Material.LIME_DYE,  "§a+ 1"));
        inv.setItem(41, named(Material.GREEN_DYE, "§a+ 16"));
        inv.setItem(42, named(Material.BLUE_DYE,  "§a+ 64"));
        inv.setItem(46, named(Material.GOLD_INGOT, "§6Sell Qty: §e" + sq,
            "§7Total gain: §a" + String.format("%.2f", product.getCurrentSellPrice() * sq) + " coins"));
        inv.setItem(49, named(Material.REDSTONE, "§c§l⬆ INSTANT SELL",
            "§7Qty: §e" + sq,
            "§7Gain: §a" + String.format("%.2f", product.getCurrentSellPrice() * sq) + " coins",
            "§eClick to sell instantly!"));

        inv.setItem(0,  named(Material.ARROW,   "§eBack to Bazaar"));
        inv.setItem(8,  named(Material.BARRIER, "§cClose"));
    }

    // ------------------------------------------------------------------
    // Click handler
    // ------------------------------------------------------------------
    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        String title = event.getView().getTitle();
        boolean isMain    = TITLE_MAIN.equals(title);
        boolean isProduct = title.startsWith(TITLE_PRODUCT);
        if (!isMain && !isProduct) return;
        event.setCancelled(true);
        if (event.getCurrentItem() == null || event.getCurrentItem().getType() == Material.AIR) return;

        int slot = event.getRawSlot();
        UUID uid = player.getUniqueId();

        // ── MAIN VIEW ─────────────────────────────────────────────
        if (isMain) {
            if (slot == 8)  { openSearchSign(player); return; }
            if (slot == 45) { pages.merge(uid, -1, (a,b)->Math.max(0,a+b)); refresh(player,true); return; }
            if (slot == 53) { pages.merge(uid,  1, Integer::sum); refresh(player,true); return; }

            // Category tab
            for (int i = 0; i < Math.min(CATS.length, CAT_SLOTS.length); i++) {
                if (slot == CAT_SLOTS[i]) {
                    selCat.put(uid, CATS[i].name());
                    pages.put(uid, 0);
                    searchQuery.remove(uid);
                    subView.remove(uid);
                    refresh(player, true);
                    return;
                }
            }

            // Materials sub-buttons
            String cat = selCat.getOrDefault(uid, BazaarCategory.FARMING.name());
            String sub = subView.get(uid);
            if (BazaarCategory.MATERIALS.name().equals(cat) && sub == null) {
                if (slot == 20) { subView.put(uid, "enchant"); pages.put(uid, 0); refresh(player, true); return; }
                if (slot == 24) { subView.put(uid, "myth"); pages.put(uid, 0); refresh(player, true); return; }
            }
            if (slot == 49 && sub != null) { subView.remove(uid); pages.put(uid, 0); refresh(player, true); return; }

            // Product click
            String search = searchQuery.getOrDefault(uid, "");
            int pg = pages.getOrDefault(uid, 0);
            List<BazaarProduct> products;
            if ("enchant".equals(sub)) products = plugin.getHubRegistry().getBazaarByCategory(BazaarCategory.ENCHANTMENTS);
            else if ("myth".equals(sub)) products = plugin.getHubRegistry().getBazaarByCategory(BazaarCategory.MATERIALS);
            else products = plugin.getHubRegistry().getBazaarByCategory(BazaarCategory.valueOf(cat));
            if (!search.isEmpty()) {
                String q = search.toLowerCase();
                products = products.stream()
                    .filter(p -> p.getDisplayName().toLowerCase().contains(q) || p.getProductId().toLowerCase().contains(q))
                    .toList();
            }
            int start = pg * PRODUCT_SLOTS.length;
            for (int i = 0; i < PRODUCT_SLOTS.length; i++) {
                if (slot == PRODUCT_SLOTS[i]) {
                    int idx = start + i;
                    if (idx < products.size()) { player.closeInventory(); openProduct(player, products.get(idx)); }
                    return;
                }
            }
        }

        // ── PRODUCT VIEW ──────────────────────────────────────────
        if (isProduct) {
            String pid = viewingProd.get(uid); if (pid == null) return;
            BazaarProduct product = plugin.getHubRegistry().getBazaarProduct(pid).orElse(null);
            if (product == null) return;

            if (slot == 0) { player.closeInventory(); open(player); return; }
            if (slot == 8) { player.closeInventory(); return; }

            // Buy qty controls
            if (slot==19) buyQty.merge(uid,-64,(a,b)->Math.max(1,a+b));
            if (slot==20) buyQty.merge(uid,-16,(a,b)->Math.max(1,a+b));
            if (slot==21) buyQty.merge(uid,-1, (a,b)->Math.max(1,a+b));
            if (slot==22) buyQty.merge(uid, 1, Integer::sum);
            if (slot==23) buyQty.merge(uid,16, Integer::sum);
            if (slot==24) buyQty.merge(uid,64, Integer::sum);

            // Sell qty controls
            if (slot==37) sellQty.merge(uid,-64,(a,b)->Math.max(1,a+b));
            if (slot==38) sellQty.merge(uid,-16,(a,b)->Math.max(1,a+b));
            if (slot==39) sellQty.merge(uid,-1, (a,b)->Math.max(1,a+b));
            if (slot==40) sellQty.merge(uid, 1, Integer::sum);
            if (slot==41) sellQty.merge(uid,16, Integer::sum);
            if (slot==42) sellQty.merge(uid,64, Integer::sum);

            // Execute
            if (slot == 31) { plugin.getBazaarEngine().instantBuy(player, pid, buyQty.getOrDefault(uid,1)); }
            if (slot == 49) { plugin.getBazaarEngine().instantSell(player, pid, sellQty.getOrDefault(uid,1)); }

            // Re-render if qty changed
            if (slot>=19 && slot<=24 || slot>=37 && slot<=42) refresh(player, false);
            if (slot==31 || slot==49) { player.closeInventory(); open(player); }
        }
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        if (!(event.getPlayer() instanceof Player p)) return;
        String title = event.getView().getTitle();
        if (TITLE_MAIN.equals(title) || title.startsWith(TITLE_PRODUCT)) {
            selCat.remove(p.getUniqueId()); pages.remove(p.getUniqueId());
            viewingProd.remove(p.getUniqueId()); buyQty.remove(p.getUniqueId()); sellQty.remove(p.getUniqueId());
            searchQuery.remove(p.getUniqueId());
        }
    }

    private void openSearchSign(Player player) {
        player.closeInventory();
        player.sendMessage("§e✦ Type your search query in chat (or 'clear' to reset):");
        searchPending.add(player.getUniqueId());
    }

    private final Set<UUID> searchPending = ConcurrentHashMap.newKeySet();

    @EventHandler
    public void onChat(AsyncPlayerChatEvent event) {
        UUID uid = event.getPlayer().getUniqueId();
        if (!searchPending.remove(uid)) return;
        event.setCancelled(true);
        String msg = event.getMessage().trim();
        Player player = event.getPlayer();
        if (msg.equalsIgnoreCase("clear") || msg.isEmpty()) {
            searchQuery.remove(uid);
            player.sendMessage("§aSearch cleared.");
        } else {
            searchQuery.put(uid, msg);
            player.sendMessage("§aSearching for: §f" + msg);
        }
        Bukkit.getScheduler().runTask(plugin, () -> open(player));
    }

    private void refresh(Player p, boolean isMain) {
        Inventory top = p.getOpenInventory().getTopInventory();
        if (top == null) return;
        if (isMain) renderMain(p, top);
        else {
            String pid = viewingProd.get(p.getUniqueId());
            if (pid != null) plugin.getHubRegistry().getBazaarProduct(pid).ifPresent(prod -> renderProduct(p, top, prod));
        }
    }

    private void border(Inventory inv) { ItemStack g=g(); for(int i=0;i<inv.getSize();i++) inv.setItem(i,g); }
    private ItemStack g() { return named(Material.GRAY_STAINED_GLASS_PANE," "); }
    private ItemStack named(Material m, String name, String... lore) {
        ItemStack s=new ItemStack(m); ItemMeta meta=s.getItemMeta(); meta.setDisplayName(name);
        if(lore.length>0){List<String>l=new ArrayList<>();for(String x:lore)if(x!=null)l.add(x);meta.setLore(l);}
        s.setItemMeta(meta); return s;
    }
}
