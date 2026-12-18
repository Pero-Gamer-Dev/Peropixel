package com.peropixel.sbmenus;

import com.peropixel.sbmenus.api.MenuAPI;
import com.peropixel.sbmenus.armorvault.ArmorVault;
import com.peropixel.sbmenus.armorvault.ArmorVaultManager;
import com.peropixel.sbmenus.commands.MenuCommand;
import com.peropixel.sbmenus.integrations.Integrations;
import com.peropixel.sbmenus.item.NetherStarManager;
import com.peropixel.sbmenus.listeners.MenuListener;
import com.peropixel.sbmenus.menu.MenuManager;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Optional;

/**
 * SB-Menus — central SkyBlock control-center UI.
 * Owns menus, Nether Star, /time, Armor Vault.
 * Does not own crafting/skills/islands/etc.
 */
public final class SBMenus extends JavaPlugin {

    private MenuManager menuManager;
    private NetherStarManager starManager;
    private ArmorVaultManager vaultManager;
    private Integrations integrations;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        integrations = new Integrations(this);
        menuManager = new MenuManager(this);
        starManager = new NetherStarManager(this);
        vaultManager = new ArmorVaultManager(this);

        Bukkit.getPluginManager().registerEvents(new MenuListener(this), this);

        MenuCommand cmd = new MenuCommand(this);
        bind("sbmenu", cmd);
        bind("time", cmd);
        bind("waldrop", cmd);
        bind("sbmenus", cmd);

        MenuAPI api = new MenuAPI() {
            @Override public void openMainMenu(Player p) { menuManager.open(p, "main"); }
            @Override public void openMenu(Player p, String id) { menuManager.open(p, id); }
            @Override public void openArmorVault(Player p) { menuManager.open(p, "vault"); }
            @Override public void openTime(Player p) { menuManager.open(p, "time"); }
            @Override public void closeMenu(Player p) { p.closeInventory(); menuManager.clear(p); }
            @Override public boolean isMenuItem(ItemStack item) { return starManager.isMenuItem(item); }
            @Override public void giveMenuItem(Player p) { starManager.give(p); }
            @Override public void removeMenuItem(Player p) { starManager.remove(p); }
            @Override public boolean hasMenuItem(Player p) { return starManager.hasMenuItem(p); }
            @Override public Optional<String> getCurrentMenu(Player p) {
                String id = menuManager.session(p).getCurrentMenu();
                return Optional.ofNullable(id);
            }
            @Override public ArmorVault getArmorVault(Player p) { return vaultManager.get(p); }
            @Override public int getUnlockedArmorSlots(Player p) { return vaultManager.unlockedSlots(p); }
        };
        Bukkit.getServicesManager().register(MenuAPI.class, api, this, ServicePriority.Normal);

        getLogger().info("SB-Menus enabled — Skyblock control center ready.");
        getLogger().info("SB-Economy: " + on("SB-Economy"));
        getLogger().info("SB-Skills: " + on("SB-Skills"));
        getLogger().info("SB-Collections: " + on("SB-Collections"));
        getLogger().info("SB-Crafting: " + on("SB-Crafting"));
        getLogger().info("SB-Enchanting: " + on("SB-Enchanting"));
        getLogger().info("SB-Islands: " + on("SB-Islands"));
        getLogger().info("SB-Minions: " + on("SB-Minions"));
        getLogger().info("SB-Profiles: " + on("SB-Profiles"));
    }

    @Override
    public void onDisable() {
        vaultManager.saveAll();
        Bukkit.getServicesManager().unregisterAll(this);
        getLogger().info("SB-Menus disabled. Armor vaults saved.");
    }

    private void bind(String name, MenuCommand cmd) {
        var c = getCommand(name);
        if (c == null) {
            getLogger().severe("Command missing from plugin.yml: " + name);
            return;
        }
        c.setExecutor(cmd);
        c.setTabCompleter(cmd);
    }

    private String on(String name) {
        return Bukkit.getPluginManager().getPlugin(name) != null ? "ACTIVE" : "not installed";
    }

    public MenuManager getMenuManager() { return menuManager; }
    public NetherStarManager getStarManager() { return starManager; }
    public ArmorVaultManager getVaultManager() { return vaultManager; }
    public Integrations getIntegrations() { return integrations; }
}
