package com.peropixel.sbhub.engine.bazaar;

import com.peropixel.sbhub.SBHub;
import com.peropixel.sbhub.model.bazaar.*;
import com.peropixel.sbhub.util.Integrations;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.NamespacedKey;

import java.util.*;

/**
 * Handles all Bazaar transactions.
 * Coins → SB-Economy EconomyAPI (SB-Hub never owns coin data)
 * Items → vanilla ItemStack (Bazaar deals in vanilla mats; SB-Items for custom)
 *
 * Instant buy/sell: immediate price, no waiting.
 * Buy/sell orders: placed in order book, matched by PriceEngine snapshot.
 */
public class BazaarEngine {

    private final SBHub plugin;
    private final Map<String, List<BazaarOrder>> buyOrders  = new LinkedHashMap<>();
    private final Map<String, List<BazaarOrder>> sellOrders = new LinkedHashMap<>();

    public BazaarEngine(SBHub plugin) { this.plugin = plugin; }

    // ------------------------------------------------------------------
    // Instant transactions
    // ------------------------------------------------------------------

    public boolean instantBuy(Player player, String productId, int quantity) {
        BazaarProduct product = plugin.getHubRegistry().getBazaarProduct(productId).orElse(null);
        if (product == null) { msg(player, "§cProduct not found."); return false; }

        if (!checkCollectionReq(player, product)) return false;

        double totalCost = product.getCurrentBuyPrice() * quantity;
        if (!withdrawCoins(player, totalCost, "Bazaar buy: " + productId)) return false;

        // Give item (special handling for enchant books)
        if (productId.startsWith("enchant_")) {
            giveEnchantBook(player, productId, quantity);
        } else {
            giveItem(player, product.getDisplayMaterial(), quantity);
        }
        product.recordBuy(quantity);
        plugin.getRepository().logBazaarTransaction(player.getUniqueId(), productId, quantity, totalCost, true);

        msg(player, "§a✦ Bought §e" + quantity + "x " + product.getDisplayName()
            + " §afor §6" + String.format("%.2f", totalCost) + " coins§a.");
        return true;
    }

    public boolean instantSell(Player player, String productId, int quantity) {
        BazaarProduct product = plugin.getHubRegistry().getBazaarProduct(productId).orElse(null);
        if (product == null) { msg(player, "§cProduct not found."); return false; }

        if (product.getCurrentSellPrice() <= 0) { msg(player, "§c" + product.getDisplayName() + " cannot be sold here."); return false; }

        // Check player has items
        Material mat = product.getDisplayMaterial();
        int held = countInInventory(player, mat);
        if (held < quantity) {
            msg(player, "§c✦ You only have §f" + held + "x " + product.getDisplayName() + "§c."); return false;
        }

        removeFromInventory(player, mat, quantity);
        double totalGain = product.getCurrentSellPrice() * quantity;
        depositCoins(player, totalGain, "Bazaar sell: " + productId);
        product.recordSell(quantity);
        plugin.getRepository().logBazaarTransaction(player.getUniqueId(), productId, quantity, totalGain, false);

        msg(player, "§a✦ Sold §e" + quantity + "x " + product.getDisplayName()
            + " §afor §6" + String.format("%.2f", totalGain) + " coins§a.");
        return true;
    }

    // ------------------------------------------------------------------
    // Order book
    // ------------------------------------------------------------------

    public boolean placeBuyOrder(Player player, String productId, int quantity, double pricePerUnit) {
        BazaarProduct product = plugin.getHubRegistry().getBazaarProduct(productId).orElse(null);
        if (product == null) { msg(player, "§cProduct not found."); return false; }

        double totalCost = pricePerUnit * quantity;
        if (!withdrawCoins(player, totalCost, "Bazaar buy order: " + productId)) return false;

        BazaarOrder order = new BazaarOrder(UUID.randomUUID().toString(), player.getUniqueId(),
            productId, BazaarOrder.OrderType.BUY, pricePerUnit, quantity);
        buyOrders.computeIfAbsent(productId, k -> new ArrayList<>()).add(order);
        product.recordBuyOrder(quantity);
        plugin.getRepository().saveOrder(order);

        msg(player, "§6✦ Buy order placed: §e" + quantity + "x " + product.getDisplayName()
            + " §6@ §e" + String.format("%.2f", pricePerUnit) + " coins each.");
        matchOrders(productId);
        return true;
    }

    public boolean placeSellOrder(Player player, String productId, int quantity, double pricePerUnit) {
        BazaarProduct product = plugin.getHubRegistry().getBazaarProduct(productId).orElse(null);
        if (product == null) { msg(player, "§cProduct not found."); return false; }

        Material mat = product.getDisplayMaterial();
        if (countInInventory(player, mat) < quantity) {
            msg(player, "§c✦ Not enough §f" + product.getDisplayName() + "§c in inventory."); return false;
        }

        removeFromInventory(player, mat, quantity);
        BazaarOrder order = new BazaarOrder(UUID.randomUUID().toString(), player.getUniqueId(),
            productId, BazaarOrder.OrderType.SELL, pricePerUnit, quantity);
        sellOrders.computeIfAbsent(productId, k -> new ArrayList<>()).add(order);
        product.recordSellOrder(quantity);
        plugin.getRepository().saveOrder(order);

        msg(player, "§6✦ Sell order placed: §e" + quantity + "x " + product.getDisplayName()
            + " §6@ §e" + String.format("%.2f", pricePerUnit) + " coins each.");
        matchOrders(productId);
        return true;
    }

    private void matchOrders(String productId) {
        List<BazaarOrder> buys  = buyOrders.getOrDefault(productId, new ArrayList<>());
        List<BazaarOrder> sells = sellOrders.getOrDefault(productId, new ArrayList<>());

        buys.sort(Comparator.comparingDouble(BazaarOrder::getPricePerUnit).reversed());
        sells.sort(Comparator.comparingDouble(BazaarOrder::getPricePerUnit));

        Iterator<BazaarOrder> bi = buys.iterator();
        while (bi.hasNext()) {
            BazaarOrder buy = bi.next();
            Iterator<BazaarOrder> si = sells.iterator();
            while (si.hasNext() && !buy.isFilled()) {
                BazaarOrder sell = si.next();
                if (sell.getPricePerUnit() > buy.getPricePerUnit()) break;
                long fillQty = Math.min(buy.getQuantity(), sell.getQuantity());
                double price = sell.getPricePerUnit();

                buy.fill(fillQty); sell.fill(fillQty);

                // Pay seller
                Player seller = Bukkit.getPlayer(sell.getPlayerUuid());
                if (seller != null) {
                    depositCoins(seller, price * fillQty, "Bazaar order filled");
                    msg(seller, "§a✦ Your sell order for §e" + product(productId) + " §awas filled! +§6" + String.format("%.2f", price * fillQty) + " coins");
                } else {
                    plugin.getRepository().savePendingPayout(sell.getPlayerUuid(), price * fillQty, "Bazaar sell order: " + productId);
                }

                // Give items to buyer
                Player buyer = Bukkit.getPlayer(buy.getPlayerUuid());
                if (buyer != null) {
                    giveItem(buyer, plugin.getHubRegistry().getBazaarProduct(productId).map(BazaarProduct::getDisplayMaterial).orElse(Material.PAPER), (int)fillQty);
                    msg(buyer, "§a✦ Your buy order for §e" + product(productId) + " §awas filled! +" + fillQty);
                } else {
                    plugin.getRepository().savePendingItem(buy.getPlayerUuid(), productId, (int)fillQty);
                }

                if (sell.isFilled()) si.remove();
            }
            if (buy.isFilled()) bi.remove();
        }
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private boolean withdrawCoins(Player p, double amount, String reason) {
        if (!Integrations.economyAvailable()) { msg(p, "§cEconomy system unavailable."); return false; }
        if (!Integrations.withdraw(p.getUniqueId(), amount, reason)) {
            msg(p, "§c✦ Not enough coins! Need §f" + String.format("%.2f", amount) + "§c."); return false;
        }
        return true;
    }

    private void depositCoins(Player p, double amount, String reason) {
        Integrations.deposit(p.getUniqueId(), amount, reason);
    }

    private void giveItem(Player p, Material mat, int qty) {
        ItemStack item = new ItemStack(mat, qty);
        if (p.getInventory().firstEmpty() == -1) p.getWorld().dropItemNaturally(p.getLocation(), item);
        else p.getInventory().addItem(item);
    }

    /** Creates a properly NBT-tagged Enchanted Book that SB-Enchanting Anvil can apply. */
    private void giveEnchantBook(Player p, String productId, int qty) {
        String enchantId = productId.replace("enchant_", "");
        for (int i = 0; i < qty; i++) {
            ItemStack book = new ItemStack(Material.ENCHANTED_BOOK);
            ItemMeta meta = book.getItemMeta();
            if (meta != null) {
                meta.setDisplayName("§5✦ " + enchantId.replace('_', ' ') + " Book");
                meta.setLore(List.of(
                    "§7Custom Enchantment",
                    "§7ID: §f" + enchantId,
                    "§7Level: §a1",
                    "",
                    "§eApply with an Anvil"
                ));
                // Store enchant ID in PersistentDataContainer so Anvil can read it
                meta.getPersistentDataContainer().set(
                    new NamespacedKey(plugin, "sb_enchant_id"),
                    org.bukkit.persistence.PersistentDataType.STRING,
                    enchantId
                );
                meta.getPersistentDataContainer().set(
                    new NamespacedKey(plugin, "sb_enchant_level"),
                    org.bukkit.persistence.PersistentDataType.INTEGER,
                    1
                );
                book.setItemMeta(meta);
            }
            if (p.getInventory().firstEmpty() == -1)
                p.getWorld().dropItemNaturally(p.getLocation(), book);
            else
                p.getInventory().addItem(book);
        }
    }

    private int countInInventory(Player p, Material mat) {
        int count = 0;
        for (ItemStack s : p.getInventory().getContents())
            if (s != null && s.getType() == mat) count += s.getAmount();
        return count;
    }

    private void removeFromInventory(Player p, Material mat, int qty) {
        p.getInventory().removeItem(new ItemStack(mat, qty));
    }

    private boolean checkCollectionReq(Player player, BazaarProduct p) {
        if (!p.hasCollectionReq()) return true;
        int tier = Integrations.getCollectionTier(Integrations.resolveProfileId(player), p.getCollectionCat());
        if (tier < p.getCollectionTier()) {
            msg(player, "§c✦ Requires §f" + p.getCollectionCat() + " Collection Tier " + p.getCollectionTier() + "§c.");
            return false;
        }
        return true;
    }

    private String product(String id) { return plugin.getHubRegistry().getBazaarProduct(id).map(BazaarProduct::getDisplayName).orElse(id); }
    private void msg(Player p, String m) { p.sendMessage("§6[§eBazaar§6] §r" + m); }
}
