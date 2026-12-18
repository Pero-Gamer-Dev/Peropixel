package com.peropixel.sbitems;

import com.peropixel.sbcore.api.SBCoreProvider;
import com.peropixel.sbitems.ability.AbilityEngine;
import com.peropixel.sbitems.api.ItemsAPI;
import com.peropixel.sbitems.command.ItemCommand;
import com.peropixel.sbitems.database.ItemRepository;
import com.peropixel.sbitems.engine.*;
import com.peropixel.sbitems.gui.*;
import com.peropixel.sbitems.listener.ItemListener;
import com.peropixel.sbitems.manager.ItemManager;
import com.peropixel.sbitems.model.*;
import com.peropixel.sbitems.registry.ItemRegistry;
import com.peropixel.sbitems.registry.ItemRecipeRegistrar;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.java.JavaPlugin;

import javax.sql.DataSource;
import java.sql.SQLException;
import java.util.Optional;

/**
 * SB-Items — Stat-driven Custom Item Ecosystem for Peropixel SkyBlock.
 *
 * <h2>Architecture</h2>
 * <pre>
 * ItemDefinitionLoader → ItemRegistry (all 62 items)
 *          ↓
 * ItemManager (give/upgrade/XP/smart/RNG)
 *          ↓
 * StatEngine  ← equip events   → Bukkit attributes (HP, Speed)
 * CombatEngine ← damage events → stat-based damage + crit + abilities
 * ToolEngine   ← block events  → mining/farming/foraging abilities
 * AbilityEngine← all triggers  → per-ability dispatch + cooldowns
 *          ↓
 * GUIs: ItemMenuGUI, ItemInfoGUI
 * Commands: /item
 * </pre>
 *
 * <h2>Soft integrations</h2>
 * SB-Skills   → skill XP grants on kill/harvest, stat scaling per skill level<br>
 * SB-Economy  → item coin values (used by SB-Crafting auto-sell)<br>
 * SB-Profiles → per-profile item XP + upgrade data<br>
 * SB-Minions  → Energy Orb artifact charges nearby minions<br>
 * SB-Crafting → items obtainable via crafting system (external recipes)<br>
 */
public final class SBItems extends JavaPlugin {

    private ItemRepository  repository;
    private ItemRegistry    itemRegistry;
    private ItemManager     itemManager;
    private StatEngine      statEngine;
    private CombatEngine    combatEngine;
    private ToolEngine      toolEngine;
    private AbilityEngine   abilityEngine;
    private ItemMenuGUI     itemMenuGUI;
    private ItemInfoGUI     itemInfoGUI;
    private ItemListener    itemListener;
    private ItemRecipeRegistrar recipeRegistrar;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        // ── 1. SB-DatabaseCore ─────────────────────────────────────────
        if (!SBCoreProvider.isAvailable()) {
            getLogger().severe("SB-DatabaseCore not available. SB-Items requires it. Disabling.");
            Bukkit.getPluginManager().disablePlugin(this); return;
        }

        // ── 2. Borrow pool ─────────────────────────────────────────────
        DataSource ds = ItemRepository.borrowDataSource(this);
        if (ds == null) {
            getLogger().severe("Could not borrow MySQL pool. Disabling.");
            Bukkit.getPluginManager().disablePlugin(this); return;
        }

        // ── 3. Database ────────────────────────────────────────────────
        repository = new ItemRepository(this, ds);
        try { repository.createTables(); }
        catch (SQLException ex) {
            getLogger().severe("Failed to create tables: " + ex.getMessage());
            Bukkit.getPluginManager().disablePlugin(this); return;
        }

        // ── 4. Registry (all 62 items + set bonuses + synergies) ──────
        itemRegistry = new ItemRegistry(this);
        itemRegistry.load();

        // ── 5. Engines ─────────────────────────────────────────────────
        abilityEngine = new AbilityEngine(this);
        statEngine    = new StatEngine(this);
        combatEngine  = new CombatEngine(this);
        toolEngine    = new ToolEngine(this);
        itemManager   = new ItemManager(this);

        // ── 6. Public API ──────────────────────────────────────────────
        ItemsAPI api = new ItemsAPI() {
            public ItemStack createItem(String id)            { return itemManager.createItem(id); }
            public ItemStack createItem(String id, int lvl)   { return itemManager.createItem(id, lvl); }
            public void giveItem(Player p, String id)         { itemManager.giveItem(p, id); }
            public Optional<SBItem> getItem(ItemStack s)      { return itemRegistry.fromItemStack(s); }
            public ItemStats getPlayerStats(Player p)          { return statEngine.getCachedStats(p); }
            public boolean upgradeItem(Player p, ItemStack s)  { return itemManager.upgradeItem(p, s); }
            public void addItemXp(Player p, ItemStack s, int x){ itemManager.addItemXp(p, s, x); }
            public void rollRng(Player p, ItemStack s)         { itemManager.rollRng(p, s); }
        };
        Bukkit.getServicesManager().register(ItemsAPI.class, api, this, ServicePriority.Normal);

        // ── 7. GUIs ────────────────────────────────────────────────────
        itemMenuGUI = new ItemMenuGUI(this);
        itemInfoGUI = new ItemInfoGUI(this);
        Bukkit.getPluginManager().registerEvents(itemMenuGUI, this);
        Bukkit.getPluginManager().registerEvents(itemInfoGUI, this);

        // ── 8. Listener ────────────────────────────────────────────────
        itemListener = new ItemListener(this);
        Bukkit.getPluginManager().registerEvents(itemListener, this);

        // ── 9. Command ─────────────────────────────────────────────────
        ItemCommand cmd = new ItemCommand(this);
        getCommand("item").setExecutor(cmd);
        getCommand("item").setTabCompleter(cmd);

        // ── 10. Register item crafting recipes into SB-Crafting ───────
        recipeRegistrar = new ItemRecipeRegistrar(this);
        // Delay by 1 tick to ensure SB-Crafting is fully started
        Bukkit.getScheduler().runTaskLater(this, () -> recipeRegistrar.registerAll(), 1L);

        // ── 11. Schedulers ─────────────────────────────────────────────
        // Bleed tick every 20 ticks (1s)
        Bukkit.getScheduler().runTaskTimer(this, () -> combatEngine.tickBleed(), 20L, 20L);

        // Stat refresh for online players every 5s (catches passive smart-item changes)
        Bukkit.getScheduler().runTaskTimer(this, () -> {
            for (Player p : Bukkit.getOnlinePlayers()) statEngine.recalculate(p);
        }, 100L, 100L);

        // ── 12. Load online players (hot-reload safety) ─────────────────
        for (Player p : Bukkit.getOnlinePlayers()) statEngine.recalculate(p);

        logIntegrations();
        getLogger().info("SB-Items enabled — " + itemRegistry.size() + " items registered ("
                + itemRegistry.getSynergies().size() + " synergies).");
    }

    @Override
    public void onDisable() {
        for (Player p : Bukkit.getOnlinePlayers()) itemManager.onPlayerQuit(p);
        if (repository != null) repository.shutdown();
        Bukkit.getServicesManager().unregisterAll(this);
        getLogger().info("SB-Items disabled.");
    }

    private void logIntegrations() {
        getLogger().info("SB-Skills: "   + (Bukkit.getPluginManager().getPlugin("SB-Skills")   != null ? "ACTIVE (XP grants + stat scaling)" : "not installed"));
        getLogger().info("SB-Profiles: " + (Bukkit.getPluginManager().getPlugin("SB-Profiles") != null ? "ACTIVE (per-profile item data)" : "not installed"));
        getLogger().info("SB-Minions: "  + (Bukkit.getPluginManager().getPlugin("SB-Minions")  != null ? "ACTIVE (Energy Orb can charge minions)" : "not installed"));
        getLogger().info("SB-Economy: "  + (Bukkit.getServicesManager().load(com.peropixel.sbeconomy.api.EconomyAPI.class) != null ? "ACTIVE" : "not installed"));
    }

    // Accessors
    public ItemRepository  getRepository()    { return repository; }
    public ItemRegistry    getItemRegistry()  { return itemRegistry; }
    public ItemManager     getItemManager()   { return itemManager; }
    public StatEngine      getStatEngine()    { return statEngine; }
    public CombatEngine    getCombatEngine()  { return combatEngine; }
    public ToolEngine      getToolEngine()    { return toolEngine; }
    public AbilityEngine   getAbilityEngine() { return abilityEngine; }
    public ItemMenuGUI     getItemMenuGUI()   { return itemMenuGUI; }
    public ItemInfoGUI     getItemInfoGUI()   { return itemInfoGUI; }
}
