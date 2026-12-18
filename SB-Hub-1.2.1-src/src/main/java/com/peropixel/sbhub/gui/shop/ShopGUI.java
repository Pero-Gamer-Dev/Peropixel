package com.peropixel.sbhub.gui.shop;

import com.peropixel.sbhub.SBHub;
import com.peropixel.sbhub.model.shop.*;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.inventory.*;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.*;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Multi-section shop GUI.
 * Row 0 → section tabs | Rows 1-5 → item grid | Row 5 → nav/info
 */
public class ShopGUI implements Listener {

    private static final String TITLE_PREFIX = ChatColor.GOLD + "✦ Shop: ";
    private static final int[] ITEM_SLOTS = {
        10,11,12,13,14,15,16,
        19,20,21,22,23,24,25,
        28,29,30,31,32,33,34,
        37,38,39,40,41,42,43
    };
    private static final int[] TAB_SLOTS = {1,2,3,4,5,6,7};

    private final SBHub plugin;
    private final Map<UUID,String>  selSection = new ConcurrentHashMap<>();
    private final Map<UUID,Integer> pages      = new ConcurrentHashMap<>();
    private final Map<UUID,String>  selShop    = new ConcurrentHashMap<>();
    private final Map<UUID,Integer> buyQty     = new ConcurrentHashMap<>();
    private final Set<UUID> openSessions = ConcurrentHashMap.newKeySet();

    public ShopGUI(SBHub plugin) { this.plugin = plugin; }

    public void open(Player player, String shopId) {
        Shop shop = plugin.getHubRegistry().getShop(shopId).orElse(null);
        if (shop == null) { player.sendMessage("§c[Hub] Shop not found: " + shopId); return; }
        if (shop.getPermission() != null && !player.hasPermission(shop.getPermission())) {
            player.sendMessage("§c✦ You don't have permission to access this shop."); return;
        }
        if (shop.needsRotation()) { rotateShop(shop); }

        UUID uid = player.getUniqueId();
        selShop.put(uid, shopId);
        String firstSection = shop.getSections().isEmpty() ? null : shop.getSections().get(0).getSectionId();
        selSection.put(uid, firstSection);
        pages.put(uid, 0); buyQty.put(uid, 1);

        Inventory inv = Bukkit.createInventory(null, 54, TITLE_PREFIX + shop.getDisplayName());
        render(player, inv, shop);
        openSessions.add(uid);
        player.openInventory(inv);
    }

    private void render(Player player, Inventory inv, Shop shop) {
        UUID uid = player.getUniqueId();
        String secId = selSection.get(uid);
        int pg = pages.getOrDefault(uid, 0);
        int bq = buyQty.getOrDefault(uid, 1);
        border(inv);

        // Section tabs
        List<ShopSection> sections = shop.getSections();
        for (int i = 0; i < Math.min(sections.size(), TAB_SLOTS.length); i++) {
            ShopSection sec = sections.get(i);
            boolean sel = sec.getSectionId().equals(secId);
            inv.setItem(TAB_SLOTS[i], named(sel ? Material.LIME_DYE : sec.getIcon(),
                (sel ? "§a§l" : "§7") + sec.getDisplayName()));
        }

        // Items
        ShopSection section = sections.stream().filter(s -> s.getSectionId().equals(secId)).findFirst().orElse(null);
        if (section != null) {
            section.getItems().forEach(ShopItem::refreshStockIfNeeded);
            List<ShopItem> items = section.getItems();
            int start = pg * ITEM_SLOTS.length;
            for (int i = 0; i < ITEM_SLOTS.length; i++) {
                int idx = start + i;
                if (idx < items.size()) inv.setItem(ITEM_SLOTS[i], itemIcon(items.get(idx), bq));
                else inv.setItem(ITEM_SLOTS[i], g());
            }
            // Pagination
            inv.setItem(45, pg > 0 ? named(Material.ARROW, "§e← Prev") : g());
            inv.setItem(53, start + ITEM_SLOTS.length < items.size() ? named(Material.ARROW, "§eNext →") : g());
        }

        // Qty controls
        inv.setItem(46, named(Material.RED_DYE,    "§c- 64"));
        inv.setItem(47, named(Material.ORANGE_DYE, "§c- 16"));
        inv.setItem(48, named(Material.YELLOW_DYE, "§c- 1"));
        inv.setItem(50, named(Material.LIME_DYE,   "§a+ 1"));
        inv.setItem(51, named(Material.GREEN_DYE,  "§a+ 16"));
        inv.setItem(52, named(Material.BLUE_DYE,   "§a+ 64"));
        inv.setItem(49, named(Material.GOLD_INGOT, "§6Quantity: §e" + bq));
        inv.setItem(0,  named(Material.BARRIER, "§cClose"));
    }

    private ItemStack itemIcon(ShopItem item, int qty) {
        List<String> lore = new ArrayList<>(item.getLore());
        if (item.isBuyable())  lore.add("§7Buy:  §a" + String.format("%.2f", item.getBuyPrice() * qty)  + " coins §8(×" + qty + ")");
        if (item.isSellable()) lore.add("§7Sell: §c" + String.format("%.2f", item.getSellPrice() * qty) + " coins §8(×" + qty + ")");
        if (item.getStockLimit() > 0) {
            String stockColor = item.getCurrentStock() > 10 ? "§a" : item.getCurrentStock() > 0 ? "§e" : "§c";
            lore.add("§7Stock: " + stockColor + item.getCurrentStock() + "§7/§f" + item.getStockLimit());
        }
        if (item.getCollectionReq() != null) lore.add("§cReq: §f" + item.getCollectionReq() + " Tier " + item.getCollectionTierReq());
        lore.add("");
        if (!item.hasStock()) lore.add("§c✗ Out of stock!");
        else {
            if (item.isBuyable())  lore.add("§eLeft-click §7to buy");
            if (item.isSellable()) lore.add("§eRight-click §7to sell");
        }
        return named(item.getMaterial(), (item.hasStock() ? "§e" : "§8") + item.getDisplayName(), lore.toArray(new String[0]));
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        UUID clickUid = player.getUniqueId();
        // Paper 1.21 Adventure titles break String title matching — track sessions instead
        if (!openSessions.contains(clickUid) && !safeTitle(event).startsWith(TITLE_PREFIX)) return;
        event.setCancelled(true);
        if (event.getClickedInventory() == null) return;
        // Only handle top inventory clicks for shop actions
        if (event.getClickedInventory() != event.getView().getTopInventory()) return;
        if (event.getCurrentItem() == null || event.getCurrentItem().getType() == Material.AIR) return;

        int slot = event.getRawSlot();
        UUID uid  = player.getUniqueId();
        String shopId = selShop.get(uid); if (shopId == null) return;
        Shop shop = plugin.getHubRegistry().getShop(shopId).orElse(null); if (shop == null) return;
        String secId = selSection.get(uid);
        int pg = pages.getOrDefault(uid, 0);
        int bq = buyQty.getOrDefault(uid, 1);

        if (slot == 0)  { player.closeInventory(); return; }
        if (slot == 45) { pages.merge(uid,-1,(a,b)->Math.max(0,a+b)); refresh(player,shop); return; }
        if (slot == 53) { pages.merge(uid, 1,Integer::sum); refresh(player,shop); return; }

        // Qty controls
        if (slot==46) { buyQty.merge(uid,-64,(a,b)->Math.max(1,a+b)); refresh(player,shop); return; }
        if (slot==47) { buyQty.merge(uid,-16,(a,b)->Math.max(1,a+b)); refresh(player,shop); return; }
        if (slot==48) { buyQty.merge(uid,-1, (a,b)->Math.max(1,a+b)); refresh(player,shop); return; }
        if (slot==50) { buyQty.merge(uid, 1, Integer::sum);           refresh(player,shop); return; }
        if (slot==51) { buyQty.merge(uid,16, Integer::sum);           refresh(player,shop); return; }
        if (slot==52) { buyQty.merge(uid,64, Integer::sum);           refresh(player,shop); return; }

        // Section tabs
        List<ShopSection> sections = shop.getSections();
        for (int i = 0; i < Math.min(sections.size(), TAB_SLOTS.length); i++) {
            if (slot == TAB_SLOTS[i]) { selSection.put(uid, sections.get(i).getSectionId()); pages.put(uid,0); refresh(player,shop); return; }
        }

        // Item click
        ShopSection section = sections.stream().filter(s->s.getSectionId().equals(secId)).findFirst().orElse(null);
        if (section == null) return;
        int start = pg * ITEM_SLOTS.length;
        for (int i = 0; i < ITEM_SLOTS.length; i++) {
            if (slot == ITEM_SLOTS[i]) {
                int idx = start + i;
                if (idx < section.getItems().size()) {
                    ShopItem item = section.getItems().get(idx);
                    if (event.isRightClick() && item.isSellable()) handleSell(player, item, bq);
                    else if (item.isBuyable()) handleBuy(player, shopId, item, bq);
                }
                return;
            }
        }
    }

    private static String safeTitle(InventoryClickEvent event) {
        try { return event.getView().getTitle(); } catch (Exception e) { return ""; }
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        if (!(event.getPlayer() instanceof Player p)) return;
        if (!event.getView().getTitle().startsWith(TITLE_PREFIX)) return;
        UUID uid = p.getUniqueId();
        openSessions.remove(uid);
        selShop.remove(uid); selSection.remove(uid); pages.remove(uid); buyQty.remove(uid);
    }

    // ------------------------------------------------------------------
    // Transactions
    // ------------------------------------------------------------------

    private void handleBuy(Player player, String shopId, ShopItem item, int qty) {
        if (!item.hasStock()) { player.sendMessage("§c✦ " + item.getDisplayName() + " is out of stock!"); return; }
        if (!checkCollectionReq(player, item)) return;
        if (item.getPermission() != null && !player.hasPermission(item.getPermission())) {
            player.sendMessage("§c✦ You need permission: §f" + item.getPermission()); return;
        }
        int totalQty = qty * item.getStackSize();
        double cost  = item.getBuyPrice() * qty;

        if (!withdrawCoins(player, cost, "Shop buy: " + item.getItemId())) return;

        if (item.isCustomItem()) {
            boolean ok = true;
            for (int i = 0; i < totalQty; i++) {
                if (!com.peropixel.sbhub.util.Integrations.giveCustomItem(player, item.getCustomItemId())) { ok = false; break; }
            }
            if (!ok) { refundCoins(player, cost); player.sendMessage("§cSB-Items not available."); return; }
        } else {
            giveItem(player, item.getMaterial(), totalQty);
        }

        item.decrementStock(qty);
        player.sendMessage("§a✦ Bought §e" + totalQty + "x " + item.getDisplayName() + " §afor §6" + String.format("%.2f",cost) + " coins§a.");
        plugin.getHubRegistry().getShop(shopId).ifPresent(s -> refresh(player, s));
    }

    private void handleSell(Player player, ShopItem item, int qty) {
        int totalQty = qty * item.getStackSize();
        int held = countInInv(player, item.getMaterial());
        if (held < totalQty) { player.sendMessage("§c✦ You only have §f" + held + "x " + item.getDisplayName() + "§c."); return; }

        player.getInventory().removeItem(new ItemStack(item.getMaterial(), totalQty));
        double gain = item.getSellPrice() * qty;
        depositCoins(player, gain, "Shop sell: " + item.getItemId());
        player.sendMessage("§a✦ Sold §e" + totalQty + "x " + item.getDisplayName() + " §afor §6" + String.format("%.2f",gain) + " coins§a.");
    }

    // ------------------------------------------------------------------
    // Rotating shop
    // ------------------------------------------------------------------

    private void rotateShop(Shop shop) {
        shop.markRotated();
        // Shuffle items in each section for rotating shops
        for (ShopSection sec : shop.getSections()) {
            // Reset stock on all items
            sec.getItems().forEach(i -> { if(i.getStockLimit()>0) i.refreshStockIfNeeded(); });
        }
        Bukkit.getLogger().info("[SB-Hub] Rotating shop '" + shop.getShopId() + "' refreshed.");
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private boolean checkCollectionReq(Player player, ShopItem item) {
        if (item.getCollectionReq() == null) return true;
        int tier = com.peropixel.sbhub.util.Integrations.getCollectionTier(
            com.peropixel.sbhub.util.Integrations.resolveProfileId(player), item.getCollectionReq());
        if (tier < item.getCollectionTierReq()) {
            player.sendMessage("§c✦ Requires §f" + item.getCollectionReq() + " Collection Tier " + item.getCollectionTierReq() + "§c.");
            return false;
        }
        return true;
    }

    private boolean withdrawCoins(Player p, double amount, String reason) {
        if (!com.peropixel.sbhub.util.Integrations.economyAvailable()) {
            p.sendMessage("§cEconomy unavailable."); return false;
        }
        if (!com.peropixel.sbhub.util.Integrations.withdraw(p.getUniqueId(), amount, reason)) {
            p.sendMessage("§c✦ Not enough coins! Need §f" + String.format("%.2f",amount) + "§c."); return false;
        }
        return true;
    }

    private void refundCoins(Player p, double amount) {
        com.peropixel.sbhub.util.Integrations.deposit(p.getUniqueId(), amount, "Shop refund");
    }

    private void depositCoins(Player p, double amount, String reason) {
        com.peropixel.sbhub.util.Integrations.deposit(p.getUniqueId(), amount, reason);
    }

    private void giveItem(Player p, Material mat, int qty) {
        ItemStack s = new ItemStack(mat, qty);
        if (p.getInventory().firstEmpty()==-1) p.getWorld().dropItemNaturally(p.getLocation(),s); else p.getInventory().addItem(s);
    }

    private int countInInv(Player p, Material mat) {
        int c=0; for(ItemStack s:p.getInventory().getContents()) if(s!=null&&s.getType()==mat) c+=s.getAmount(); return c;
    }

    private void refresh(Player p, Shop shop) {
        Inventory top = p.getOpenInventory().getTopInventory();
        if (top != null && openSessions.contains(p.getUniqueId())) render(p, top, shop);
    }

    private void border(Inventory inv) { ItemStack g=g(); for(int i=0;i<inv.getSize();i++) inv.setItem(i,g); }
    private ItemStack g() { return named(Material.GRAY_STAINED_GLASS_PANE," "); }
    private ItemStack named(Material m, String name, String... lore) {
        ItemStack s=new ItemStack(m); ItemMeta meta=s.getItemMeta(); meta.setDisplayName(name);
        if(lore.length>0){List<String>l=new ArrayList<>();for(String x:lore)if(x!=null)l.add(x);meta.setLore(l);}
        s.setItemMeta(meta); return s;
    }
}
