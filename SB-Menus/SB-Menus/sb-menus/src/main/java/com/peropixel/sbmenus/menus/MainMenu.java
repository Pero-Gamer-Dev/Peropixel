package com.peropixel.sbmenus.menus;

import com.peropixel.sbmenus.SBMenus;
import com.peropixel.sbmenus.menu.MenuButton;
import com.peropixel.sbmenus.menu.MenuHolder;
import com.peropixel.sbmenus.util.ItemUtil;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class MainMenu {

    public static final String ID = "main";

    private final SBMenus plugin;
    private final Map<Integer, MenuButton> buttons = new HashMap<>();

    public MainMenu(SBMenus plugin) { this.plugin = plugin; }

    public void open(Player player) {
        buttons.clear();
        String title = ItemUtil.color(plugin.getConfig().getString("menu.title", "&6✦ Skyblock Menu"));
        int size = plugin.getConfig().getInt("menu.size", 45);
        MenuHolder holder = new MenuHolder(ID);
        Inventory inv = Bukkit.createInventory(holder, size, title);
        holder.setInventory(inv);

        if (plugin.getConfig().getBoolean("menu.fill-empty", true)) {
            Material fill = Material.matchMaterial(plugin.getConfig().getString("menu.fill-material", "GRAY_STAINED_GLASS_PANE"));
            if (fill == null) fill = Material.GRAY_STAINED_GLASS_PANE;
            for (int i = 0; i < size; i++) inv.setItem(i, ItemUtil.pane(fill));
        }

        ConfigurationSection sec = plugin.getConfig().getConfigurationSection("buttons");
        if (sec != null) {
            for (String key : sec.getKeys(false)) {
                ConfigurationSection b = sec.getConfigurationSection(key);
                if (b == null || !b.getBoolean("enabled", true)) continue;
                int slot = b.getInt("slot", 0);
                if (slot < 0 || slot >= size) continue;
                Material mat = Material.matchMaterial(b.getString("material", "PAPER"));
                if (mat == null) mat = Material.PAPER;
                String name = b.getString("name", key);
                List<String> lore = b.getStringList("lore");
                String action = b.getString("action", "COMMAND");
                String command = b.getString("command", "");
                String dep = b.getString("plugin", "");
                MenuButton btn = new MenuButton(slot, ItemUtil.named(mat, name, lore), p -> handle(p, action, command, dep));
                buttons.put(slot, btn);
                holder.putButton(btn);
                inv.setItem(slot, btn.getIcon());
            }
        }
        player.openInventory(inv);
    }

    public void click(Player player, int slot) {
        MenuButton btn = buttons.get(slot);
        if (btn != null) btn.click(player);
    }

    private void handle(Player player, String action, String command, String dep) {
        switch (action.toUpperCase()) {
            case "PROFILE" -> plugin.getMenuManager().open(player, "profile");
            case "VAULT" -> plugin.getMenuManager().open(player, "vault");
            case "TIME" -> plugin.getMenuManager().open(player, "time");
            case "SETTINGS" -> plugin.getMenuManager().open(player, "settings");
            case "HELP" -> plugin.getMenuManager().open(player, "help");
            case "CLOSE" -> player.closeInventory();
            default -> plugin.getIntegrations().openOrCommand(player, dep, command);
        }
    }
}
