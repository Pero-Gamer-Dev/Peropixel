package com.peropixel.sbvips.menus;

import com.peropixel.sbvips.SBVIPs;
import com.peropixel.sbvips.boosts.BoostManager;
import com.peropixel.sbvips.boosts.BoostType;
import com.peropixel.sbvips.util.Text;
import com.peropixel.sbvips.vip.EntitlementManager;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;

import java.util.EnumMap;
import java.util.List;

public final class BoostMenu {
    public static final String ID = "boosts";

    public static void open(SBVIPs plugin, Player player) {
        MenuHolder holder = new MenuHolder(ID);
        Inventory inv = Bukkit.createInventory(holder, 27, Text.color("&6✦ Boosts"));
        holder.setInventory(inv);
        for (int i = 0; i < 27; i++) inv.setItem(i, Text.pane(Material.ORANGE_STAINED_GLASS_PANE));
        EnumMap<BoostType, BoostManager.ActiveBoost> map = plugin.boosts().all(player.getUniqueId());
        int slot = 10;
        for (BoostType type : BoostType.values()) {
            boolean on = map.containsKey(type);
            long rem = on ? map.get(type).remainingMs() : 0;
            Material mat = switch (type) {
                case FARMING -> Material.WHEAT;
                case MINING -> Material.IRON_PICKAXE;
                case COMBAT -> Material.IRON_SWORD;
                case FISHING -> Material.FISHING_ROD;
                case FORAGING -> Material.OAK_LOG;
                case MONEY -> Material.GOLD_INGOT;
            };
            inv.setItem(slot++, Text.named(mat, (on ? "&a" : "&7") + type.name(),
                List.of(
                    on ? "&7Active &ax" + map.get(type).multiplier() : "&7Inactive",
                    on ? "&7Remaining: &f" + EntitlementManager.format(rem) : "&7Buy from Paid Shop",
                    "&8Same type extends duration, never 4x."
                )));
        }
        inv.setItem(22, Text.named(Material.ARROW, "&e← Paid Shop", List.of()));
        player.openInventory(inv);
    }

    public static void click(SBVIPs plugin, Player player, int slot) {
        if (slot == 22) PaidShopMenu.open(plugin, player);
    }
}
