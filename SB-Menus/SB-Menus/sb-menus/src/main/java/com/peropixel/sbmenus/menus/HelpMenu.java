package com.peropixel.sbmenus.menus;

import com.peropixel.sbmenus.SBMenus;
import com.peropixel.sbmenus.menu.MenuHolder;
import com.peropixel.sbmenus.util.ItemUtil;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;

import java.util.List;

public final class HelpMenu {
    public static final String ID = "help";
    private final SBMenus plugin;
    public HelpMenu(SBMenus plugin) { this.plugin = plugin; }

    public void open(Player player) {
        MenuHolder holder = new MenuHolder(ID);
        Inventory inv = Bukkit.createInventory(holder, 27, ItemUtil.color("&f✦ Help"));
        holder.setInventory(inv);
        for (int i = 0; i < 27; i++) inv.setItem(i, ItemUtil.pane(Material.LIGHT_BLUE_STAINED_GLASS_PANE));
        inv.setItem(11, ItemUtil.named(Material.NETHER_STAR, "&bSkyblock Menu",
            List.of("&7Right-click your Nether Star", "&7or type &e/sbmenu")));
        inv.setItem(12, ItemUtil.named(Material.CLOCK, "&eTime",
            List.of("&7Command: &e/time")));
        inv.setItem(13, ItemUtil.named(Material.ARMOR_STAND, "&6Armor Vault",
            List.of("&7Command: &e/waldrop", "&7Store armor sets and swap them.")));
        inv.setItem(14, ItemUtil.named(Material.GRASS_BLOCK, "&2Island",
            List.of("&7Command: &e/is")));
        inv.setItem(15, ItemUtil.named(Material.BOOK, "&aUseful commands",
            List.of("&e/skill &7/ &e/collection", "&e/craft &7/ &e/enchant", "&e/minion &7/ &e/trade", "&e/profile &7/ &e/balance")));
        inv.setItem(22, ItemUtil.named(Material.ARROW, "&e← Back", List.of("&7Return to Skyblock Menu")));
        player.openInventory(inv);
    }

    public void click(Player player, int slot) {
        if (slot == 22) plugin.getMenuManager().open(player, "main");
    }
}
