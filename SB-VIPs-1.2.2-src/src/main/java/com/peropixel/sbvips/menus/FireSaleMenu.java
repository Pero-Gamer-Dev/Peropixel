package com.peropixel.sbvips.menus;

import com.peropixel.sbvips.SBVIPs;
import com.peropixel.sbvips.firesale.FireSaleManager;
import com.peropixel.sbvips.util.Text;
import com.peropixel.sbvips.vip.EntitlementManager;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;

import java.util.ArrayList;
import java.util.List;

public final class FireSaleMenu {
    public static final String ID = "firesale";
    private static final int[] SLOTS = {11, 12, 13, 14, 15, 20, 21, 22, 23, 24};

    public static void open(SBVIPs plugin, Player player) {
        List<FireSaleManager.Offer> offers = plugin.fireSale().activeOffers();
        MenuHolder holder = new MenuHolder(ID);
        Inventory inv = Bukkit.createInventory(holder, 45, Text.color("&c🔥 Fire Sale"));
        holder.setInventory(inv);
        for (int i = 0; i < 45; i++) inv.setItem(i, Text.pane(Material.RED_STAINED_GLASS_PANE));

        inv.setItem(4, Text.named(Material.BLAZE_POWDER, "&c🔥 Fire Sale",
            List.of("&7Balance: &f" + plugin.gems().format(plugin.gems().getGems(player.getUniqueId())))));

        if (offers.isEmpty()) {
            inv.setItem(22, Text.named(Material.BARRIER, "&cNo active Fire Sale offers.",
                List.of("&7Check back later.")));
        } else {
            for (int i = 0; i < Math.min(offers.size(), SLOTS.length); i++) {
                FireSaleManager.Offer o = offers.get(i);
                List<String> lore = new ArrayList<>();
                lore.add("&7Original: &8§m" + plugin.gems().format(o.originalPrice));
                lore.add("&cSALE: &f" + plugin.gems().format(o.salePrice) + " &7(" + o.discountPct + "% off)");
                lore.add("&7Stock: &f" + o.stock);
                lore.add("&7Limit: &f" + o.maxPerPlayer + " / player");
                lore.add("&7Ends in: &e" + EntitlementManager.format(Math.max(0, o.end - System.currentTimeMillis())));
                lore.add("");
                lore.add("&eClick to buy");
                inv.setItem(SLOTS[i], Text.named(o.material, "&6✦ " + o.name, lore));
            }
        }
        inv.setItem(40, Text.named(Material.ARROW, "&e← Paid Shop", List.of()));
        player.openInventory(inv);
    }

    public static void click(SBVIPs plugin, Player player, int slot) {
        if (slot == 40) { PaidShopMenu.open(plugin, player); return; }
        List<FireSaleManager.Offer> offers = plugin.fireSale().activeOffers();
        for (int i = 0; i < Math.min(offers.size(), SLOTS.length); i++) {
            if (SLOTS[i] == slot) {
                plugin.fireSale().buy(player, offers.get(i).id);
                open(plugin, player);
                return;
            }
        }
    }
}
