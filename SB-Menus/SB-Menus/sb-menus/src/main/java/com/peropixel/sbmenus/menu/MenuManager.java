package com.peropixel.sbmenus.menu;

import com.peropixel.sbmenus.SBMenus;
import com.peropixel.sbmenus.menus.*;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class MenuManager {

    private final SBMenus plugin;
    private final Map<UUID, MenuSession> sessions = new ConcurrentHashMap<>();

    public MenuManager(SBMenus plugin) { this.plugin = plugin; }

    public MenuSession session(Player player) {
        return sessions.computeIfAbsent(player.getUniqueId(), MenuSession::new);
    }

    public void clear(Player player) {
        MenuSession s = sessions.remove(player.getUniqueId());
        if (s != null) s.clear();
    }

    public void open(Player player, String menuId) {
        session(player).push(menuId);
        switch (menuId.toLowerCase()) {
            case "main" -> new MainMenu(plugin).open(player);
            case "time" -> new TimeMenu(plugin).open(player);
            case "vault", "armorvault" -> new ArmorVaultMenu(plugin).open(player);
            case "settings" -> new SettingsMenu(plugin).open(player);
            case "help" -> new HelpMenu(plugin).open(player);
            case "profile" -> new ProfileMenu(plugin).open(player);
            default -> {
                player.sendMessage("§cUnknown menu: " + menuId);
                session(player).pop();
            }
        }
        if (plugin.getConfig().getBoolean("menu.sounds", true)) {
            player.playSound(player.getLocation(), org.bukkit.Sound.UI_BUTTON_CLICK, 0.4f, 1.2f);
        }
    }

    public void back(Player player) {
        String prev = session(player).pop();
        if (prev == null) {
            player.closeInventory();
            return;
        }
        // pop() already moved current to previous; open without pushing again
        String current = session(player).getCurrentMenu();
        session(player).clear();
        open(player, current == null ? "main" : current);
    }

    public boolean isOurInventory(Inventory inv) {
        return inv != null && inv.getHolder() instanceof MenuHolder;
    }

    public String menuId(Inventory inv) {
        if (inv != null && inv.getHolder() instanceof MenuHolder h) return h.getMenuId();
        return null;
    }
}
