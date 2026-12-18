package com.peropixel.sbmenus.menus;

import com.peropixel.sbmenus.SBMenus;
import com.peropixel.sbmenus.menu.MenuHolder;
import com.peropixel.sbmenus.util.ItemUtil;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

public final class TimeMenu {
    public static final String ID = "time";
    private final SBMenus plugin;

    public TimeMenu(SBMenus plugin) { this.plugin = plugin; }

    public void open(Player player) {
        MenuHolder holder = new MenuHolder(ID);
        Inventory inv = Bukkit.createInventory(holder, 27, ItemUtil.color("&e✦ Skyblock Time"));
        holder.setInventory(inv);
        for (int i = 0; i < 27; i++) inv.setItem(i, ItemUtil.pane(Material.YELLOW_STAINED_GLASS_PANE));

        World world = Bukkit.getWorld(plugin.getConfig().getString("time.world", "world"));
        if (world == null) world = player.getWorld();
        long ticks = world.getTime();
        int hours24 = (int) ((ticks / 1000L + 6) % 24);
        int minutes = (int) ((ticks % 1000L) * 60 / 1000);
        boolean fmt24 = plugin.getConfig().getBoolean("time.format-24h", false);
        String clock = fmt24
            ? String.format("%02d:%02d", hours24, minutes)
            : format12(hours24, minutes);
        String period = periodName(hours24);
        long day = world.getFullTime() / 24000L;

        inv.setItem(13, ItemUtil.named(Material.CLOCK, "&e" + clock,
            List.of(
                "&7Period: &f" + period,
                "&7Day: &f" + day,
                "&7World: &f" + world.getName() + " &8(" + ticks + " ticks)",
                "&7Server: &f" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")),
                "",
                "&eSkyblock time follows the configured world."
            )));
        inv.setItem(22, ItemUtil.named(Material.ARROW, "&e← Back", List.of("&7Return to Skyblock Menu")));
        player.openInventory(inv);
    }

    public void click(Player player, int slot) {
        if (slot == 22) plugin.getMenuManager().open(player, "main");
    }

    private static String format12(int h24, int min) {
        String ampm = h24 >= 12 ? "PM" : "AM";
        int h = h24 % 12;
        if (h == 0) h = 12;
        return String.format("%d:%02d %s", h, min, ampm);
    }

    private static String periodName(int h) {
        if (h >= 5 && h < 12) return "Morning";
        if (h >= 12 && h < 17) return "Afternoon";
        if (h >= 17 && h < 21) return "Evening";
        return "Night";
    }
}
