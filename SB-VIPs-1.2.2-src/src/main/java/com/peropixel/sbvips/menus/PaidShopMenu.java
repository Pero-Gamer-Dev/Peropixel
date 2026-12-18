package com.peropixel.sbvips.menus;

import com.peropixel.sbvips.SBVIPs;
import com.peropixel.sbvips.shop.PaidShopManager;
import com.peropixel.sbvips.shop.ShopEntry;
import com.peropixel.sbvips.util.Text;
import com.peropixel.sbvips.vip.EntitlementManager;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;

import java.util.ArrayList;
import java.util.List;

public final class PaidShopMenu {
    public static final String ID = "paidshop";
    public static final String CONFIRM = "paidshop-confirm";

    private static final int[] SLOTS = {
        10,11,12,13,14,15,16,
        19,20,21,22,23,24,25,
        28,29,30,31,32,33,34
    };

    public static void open(SBVIPs plugin, Player player) {
        PaidShopManager.Rotation rot = plugin.shop().current();
        MenuHolder holder = new MenuHolder(ID);
        Inventory inv = Bukkit.createInventory(holder, 54, Text.color("&6♦ Paid Shop"));
        holder.setInventory(inv);
        for (int i = 0; i < 54; i++) inv.setItem(i, Text.pane(Material.BLACK_STAINED_GLASS_PANE));

        long gems = plugin.gems().getGems(player.getUniqueId());
        inv.setItem(4, Text.named(Material.SUNFLOWER, "&6" + plugin.gems().format(gems),
            List.of("&7Your premium balance", "&8Reference only — store handles real payments.")));

        if (rot != null) {
            List<ShopEntry> entries = rot.entries();
            for (int i = 0; i < Math.min(entries.size(), SLOTS.length); i++) {
                ShopEntry e = entries.get(i);
                inv.setItem(SLOTS[i], icon(plugin, e));
            }
            inv.setItem(49, Text.named(Material.CLOCK, "&eRotation",
                List.of("&7Ends in &f" + EntitlementManager.format(plugin.shop().remainingMs()),
                    "&8Id: " + rot.id().substring(0, 8))));
        }
        inv.setItem(45, Text.named(Material.NETHER_STAR, "&6Boosts", List.of("&7Open boost status.")));
        inv.setItem(53, Text.named(Material.BLAZE_POWDER, "&cFire Sale", List.of("&7Limited-time offers.")));
        player.openInventory(inv);
    }

    public static void openConfirm(SBVIPs plugin, Player player, ShopEntry e) {
        MenuHolder holder = new MenuHolder(CONFIRM);
        holder.extra = e.id;
        Inventory inv = Bukkit.createInventory(holder, 27, Text.color("&6Confirm Purchase"));
        holder.setInventory(inv);
        for (int i = 0; i < 27; i++) inv.setItem(i, Text.pane(Material.GRAY_STAINED_GLASS_PANE));
        long bal = plugin.gems().getGems(player.getUniqueId());
        inv.setItem(13, icon(plugin, e));
        inv.setItem(11, Text.named(Material.LIME_CONCRETE, "&aBUY NOW",
            List.of("&7Pay " + plugin.gems().format(e.price),
                "&7Balance after: " + plugin.gems().format(Math.max(0, bal - e.price)))));
        inv.setItem(15, Text.named(Material.RED_CONCRETE, "&cCancel", List.of("&7Back to shop")));
        player.openInventory(inv);
    }

    public static void click(SBVIPs plugin, Player player, MenuHolder holder, int slot) {
        if (CONFIRM.equals(holder.id)) {
            if (slot == 15) { open(plugin, player); return; }
            if (slot == 11 && holder.extra != null) {
                plugin.shop().purchase(player, holder.extra);
                open(plugin, player);
            }
            return;
        }
        if (slot == 45) { BoostMenu.open(plugin, player); return; }
        if (slot == 53) { FireSaleMenu.open(plugin, player); return; }
        PaidShopManager.Rotation rot = plugin.shop().current();
        if (rot == null) return;
        for (int i = 0; i < Math.min(rot.entries().size(), SLOTS.length); i++) {
            if (SLOTS[i] == slot) {
                openConfirm(plugin, player, rot.entries().get(i));
                return;
            }
        }
    }

    private static org.bukkit.inventory.ItemStack icon(SBVIPs plugin, ShopEntry e) {
        List<String> lore = new ArrayList<>();
        lore.add(e.rarityColor() + e.rarity.name());
        lore.add("&7" + e.description);
        lore.add("");
        lore.add("&6Price: &f" + plugin.gems().format(e.price));
        if (e.stockType == ShopEntry.StockType.UNLIMITED) lore.add("&7Stock: &aUnlimited");
        else lore.add("&7Stock: &f" + e.stock);
        if (e.purchaseLimit > 0) lore.add("&7Limit: &f" + e.purchaseLimit + " / rotation");
        lore.add("");
        lore.add("&eClick to buy");
        return Text.named(e.material, e.rarityColor() + "✦ " + e.name, lore);
    }
}
