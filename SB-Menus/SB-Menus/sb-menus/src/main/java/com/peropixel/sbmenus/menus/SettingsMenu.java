package com.peropixel.sbmenus.menus;

import com.peropixel.sbmenus.SBMenus;
import com.peropixel.sbmenus.menu.MenuHolder;
import com.peropixel.sbmenus.util.ItemUtil;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;

import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.UUID;

public final class SettingsMenu {
    public static final String ID = "settings";
    private final SBMenus plugin;
    private final File file;
    private YamlConfiguration yaml;

    public SettingsMenu(SBMenus plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "player-settings.yml");
        if (!file.exists()) {
            plugin.getDataFolder().mkdirs();
            try { file.createNewFile(); } catch (IOException ignored) {}
        }
        this.yaml = YamlConfiguration.loadConfiguration(file);
    }

    public void open(Player player) {
        MenuHolder holder = new MenuHolder(ID);
        Inventory inv = Bukkit.createInventory(holder, 27, ItemUtil.color("&7✦ Settings"));
        holder.setInventory(inv);
        for (int i = 0; i < 27; i++) inv.setItem(i, ItemUtil.pane(Material.GRAY_STAINED_GLASS_PANE));
        boolean sounds = get(player, "sounds", true);
        inv.setItem(11, ItemUtil.named(sounds ? Material.LIME_DYE : Material.GRAY_DYE,
            sounds ? "&aMenu Sounds: ON" : "&7Menu Sounds: OFF",
            List.of("&7Click to toggle.")));
        inv.setItem(13, ItemUtil.named(Material.HOPPER,
            "&eMenu item slot: &f" + plugin.getConfig().getInt("menu-item.slot", 8),
            List.of("&7Configured in config.yml", "&7Default is last hotbar slot.")));
        inv.setItem(15, ItemUtil.named(Material.PAPER, "&fNotifications",
            List.of("&7Kept lightweight — more toggles later.")));
        inv.setItem(22, ItemUtil.named(Material.ARROW, "&e← Back", List.of("&7Return to Skyblock Menu")));
        player.openInventory(inv);
    }

    public void click(Player player, int slot) {
        if (slot == 22) { plugin.getMenuManager().open(player, "main"); return; }
        if (slot == 11) {
            boolean next = !get(player, "sounds", true);
            set(player, "sounds", next);
            player.sendMessage(next ? "§aMenu sounds enabled." : "§7Menu sounds disabled.");
            open(player);
        }
    }

    public boolean get(Player player, String key, boolean def) {
        return yaml.getBoolean(player.getUniqueId() + "." + key, def);
    }

    private void set(Player player, String key, boolean value) {
        yaml.set(player.getUniqueId() + "." + key, value);
        try { yaml.save(file); } catch (IOException ignored) {}
    }

    public static boolean soundsEnabled(SBMenus plugin, UUID uuid) {
        File f = new File(plugin.getDataFolder(), "player-settings.yml");
        if (!f.exists()) return true;
        return YamlConfiguration.loadConfiguration(f).getBoolean(uuid + ".sounds", true);
    }
}
