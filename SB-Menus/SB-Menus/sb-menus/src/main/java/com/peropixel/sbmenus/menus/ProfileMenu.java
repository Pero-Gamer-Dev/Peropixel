package com.peropixel.sbmenus.menus;

import com.peropixel.sbmenus.SBMenus;
import com.peropixel.sbmenus.menu.MenuHolder;
import com.peropixel.sbmenus.util.ItemUtil;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.List;

public final class ProfileMenu {
    public static final String ID = "profile";
    private final SBMenus plugin;
    public ProfileMenu(SBMenus plugin) { this.plugin = plugin; }

    public void open(Player player) {
        MenuHolder holder = new MenuHolder(ID);
        Inventory inv = Bukkit.createInventory(holder, 27, ItemUtil.color("&b✦ Profile"));
        holder.setInventory(inv);
        for (int i = 0; i < 27; i++) inv.setItem(i, ItemUtil.pane(Material.CYAN_STAINED_GLASS_PANE));

        ItemStack head = new ItemStack(Material.PLAYER_HEAD);
        SkullMeta meta = (SkullMeta) head.getItemMeta();
        if (meta != null) {
            meta.setOwningPlayer(player);
            meta.setDisplayName(ItemUtil.color("&b" + player.getName()));
            meta.setLore(ItemUtil.color(List.of(
                "&7Profile: &f" + plugin.getIntegrations().activeProfileName(player),
                "&7Coins: &6" + plugin.getIntegrations().formatCoins(player),
                "&7Collection level: &e" + plugin.getIntegrations().getCollectionLevel(player),
                "&7Armor vault slots: &f" + plugin.getVaultManager().unlockedSlots(player)
                    + "&7/&f" + plugin.getVaultManager().maxSlots(),
                "",
                "&eClick to open /profile if available."
            )));
            head.setItemMeta(meta);
        }
        inv.setItem(13, head);
        inv.setItem(22, ItemUtil.named(Material.ARROW, "&e← Back", List.of("&7Return to Skyblock Menu")));
        player.openInventory(inv);
    }

    public void click(Player player, int slot) {
        if (slot == 22) { plugin.getMenuManager().open(player, "main"); return; }
        if (slot == 13) plugin.getIntegrations().openOrCommand(player, "SB-Profiles", "profile");
    }
}
