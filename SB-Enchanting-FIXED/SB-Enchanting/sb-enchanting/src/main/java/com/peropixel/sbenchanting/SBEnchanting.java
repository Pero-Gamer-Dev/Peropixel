package com.peropixel.sbenchanting;

import com.peropixel.sbcore.api.SBCoreProvider;
import com.peropixel.sbenchanting.api.EnchantingAPI;
import com.peropixel.sbenchanting.command.EnchantCommand;
import com.peropixel.sbenchanting.database.EnchantRepository;
import com.peropixel.sbenchanting.engine.EnchantingEngine;
import com.peropixel.sbenchanting.gui.EnchantingTableGUI;
import com.peropixel.sbenchanting.listener.EnchantListener;
import com.peropixel.sbenchanting.model.*;
import com.peropixel.sbenchanting.registry.EnchantRegistry;
import com.peropixel.sbenchanting.session.EnchantingSession;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.java.JavaPlugin;

import javax.sql.DataSource;
import java.sql.SQLException;
import java.util.Optional;

public final class SBEnchanting extends JavaPlugin {

    private EnchantRepository    repository;
    private EnchantRegistry      enchantRegistry;
    private EnchantingEngine     enchantingEngine;
    private EnchantingTableGUI   enchantingTableGUI;
    private EnchantListener      enchantListener;
    private EnchantingAPI        enchantingAPI;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        if (!SBCoreProvider.isAvailable()) {
            getLogger().severe("SB-DatabaseCore not available. Disabling.");
            Bukkit.getPluginManager().disablePlugin(this); return;
        }

        DataSource ds = EnchantRepository.borrowDataSource(this);
        if (ds == null) {
            getLogger().severe("Could not borrow MySQL pool. Disabling.");
            Bukkit.getPluginManager().disablePlugin(this); return;
        }

        repository = new EnchantRepository(this, ds);
        try { repository.createTables(); }
        catch (SQLException ex) {
            getLogger().severe("Table creation failed: " + ex.getMessage());
            Bukkit.getPluginManager().disablePlugin(this); return;
        }

        enchantRegistry    = new EnchantRegistry(this);
        enchantRegistry.load();

        enchantingEngine   = new EnchantingEngine(this);
        enchantingTableGUI = new EnchantingTableGUI(this);
        enchantListener    = new EnchantListener(this);

        Bukkit.getPluginManager().registerEvents(enchantingTableGUI, this);
        Bukkit.getPluginManager().registerEvents(enchantListener, this);

        // Register public API
        enchantingAPI = new EnchantingAPI() {
            public EnchantOutcome applyEnchant(Player p, ItemStack i, String id) { return applyEnchant(p, i, id, false); }
            public EnchantOutcome applyEnchant(Player p, ItemStack item, String id, boolean over) {
                return enchantRegistry.get(id).map(def -> {
                    EnchantingSession s = new EnchantingSession(p, item);
                    s.setSelectedEnchant(def); s.setOverEnchantMode(over);
                    return enchantingEngine.applyEnchant(s);
                }).orElse(EnchantOutcome.FAIL);
            }
            public void removeEnchant(ItemStack item, String id) {
                ItemEnchantData d = ItemEnchantData.fromItemStack(item, SBEnchanting.this);
                d.remove(id); ItemEnchantData.saveToItemStack(item, d, SBEnchanting.this);
            }
            public ItemEnchantData getEnchants(ItemStack item) { return ItemEnchantData.fromItemStack(item, SBEnchanting.this); }
            public double calculateSuccess(Player p, String id, ItemStack item) {
                return enchantRegistry.get(id).map(def -> enchantingEngine.calculateSuccess(p, def, item, false)).orElse(0.0);
            }
            public Optional<EnchantDefinition> getEnchant(String id) { return enchantRegistry.get(id); }
        };
        Bukkit.getServicesManager().register(EnchantingAPI.class, enchantingAPI, this, ServicePriority.Normal);

        // Commands
        EnchantCommand cmd = new EnchantCommand(this);
        getCommand("enchant").setExecutor(cmd);
        getCommand("enchant").setTabCompleter(cmd);

        // Abyss drain tick (every 40 ticks = 2s)
        Bukkit.getScheduler().runTaskTimer(this, () -> {
            for (Player p : Bukkit.getOnlinePlayers()) {
                ItemStack[] armor = p.getInventory().getArmorContents();
                for (ItemStack piece : armor) {
                    if (piece == null) continue;
                    ItemEnchantData ench = ItemEnchantData.fromItemStack(piece, this);
                    int abyss = ench.getLevel("abyss_drain");
                    if (abyss > 0) {
                        for (var e : p.getNearbyEntities(4 + abyss, 4 + abyss, 4 + abyss)) {
                            if (e instanceof org.bukkit.entity.LivingEntity le && le != p) {
                                double dmg = 0.5 + abyss * 0.3;
                                le.damage(dmg, p);
                                p.setHealth(Math.min(p.getAttribute(org.bukkit.attribute.Attribute.MAX_HEALTH).getValue(), p.getHealth() + dmg * 0.5));
                            }
                        }
                    }
                }
            }
        }, 40L, 40L);

        getLogger().info("SB-Enchanting enabled — " + enchantRegistry.size() + " enchants registered.");
        getLogger().info("SB-Items: " + (Bukkit.getPluginManager().getPlugin("SB-Items") != null ? "ACTIVE" : "not installed"));
        getLogger().info("SB-Skills: " + (Bukkit.getPluginManager().getPlugin("SB-Skills") != null ? "ACTIVE" : "not installed"));
    }

    @Override
    public void onDisable() {
        if (repository != null) repository.shutdown();
        Bukkit.getServicesManager().unregisterAll(this);
        getLogger().info("SB-Enchanting disabled.");
    }

    public EnchantRepository    getRepository()         { return repository; }
    public EnchantRegistry      getEnchantRegistry()    { return enchantRegistry; }
    public EnchantingEngine     getEnchantingEngine()   { return enchantingEngine; }
    public EnchantingTableGUI   getEnchantingTableGUI() { return enchantingTableGUI; }
    public EnchantingAPI        getEnchantingAPI()      { return enchantingAPI; }
}
