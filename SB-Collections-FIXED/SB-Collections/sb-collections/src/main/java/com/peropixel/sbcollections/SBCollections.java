package com.peropixel.sbcollections;

import com.peropixel.sbcore.api.SBCoreProvider;
import com.peropixel.sbcollections.api.CollectionsAPI;
import com.peropixel.sbcollections.command.CollectionCommand;
import com.peropixel.sbcollections.database.CollectionRepository;
import com.peropixel.sbcollections.engine.CollectionEngine;
import com.peropixel.sbcollections.engine.ProgressManager;
import com.peropixel.sbcollections.gui.*;
import com.peropixel.sbcollections.listener.CollectionListener;
import com.peropixel.sbcollections.model.*;
import com.peropixel.sbcollections.registry.CollectionRegistry;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.java.JavaPlugin;

import javax.sql.DataSource;
import java.sql.SQLException;
import java.util.UUID;

/**
 * SB-Collections — Progression-based Collection System for Peropixel SkyBlock.
 *
 * <h2>Architecture</h2>
 * <pre>
 * CollectionRegistry  → defines 10 categories × 5 tiers × rewards
 * CollectionListener  → routes in-game events → grantXp()
 * CollectionEngine    → processes XP, tier-ups, reward dispatch
 * ProgressManager     → in-memory cache of player progress
 * CollectionRepository→ MySQL persistence
 * </pre>
 *
 * <h2>Integration (recipes + crafting flow)</h2>
 * ALL item recipes come from SB-Crafting.
 * On tier-up, CollectionEngine calls CraftingAPI.forceUnlock() for each recipe.
 * Stations are crafted in the Tech Assembler (via SB-Crafting).
 * New stations (Cooking, Refinery, Arcane Forge, Enchanting Station) are defined
 * in SB-Crafting's StationType and RecipeRegistry.
 *
 * <h2>Bonus API</h2>
 * SB-Items  → reads getStatBonus()         via CollectionsAPI
 * SB-Crafting → reads getCraftingSpeedBonus() via CollectionsAPI
 * SB-Minions  → reads getMinionBonus()       via CollectionsAPI
 * SB-Skills   → reads getSkillXpBonus()      via CollectionsAPI
 *
 * <h2>Load order</h2>
 * SB-DatabaseCore → SB-Profiles → SB-Crafting → SB-Items → SB-Collections
 */
public final class SBCollections extends JavaPlugin {

    private CollectionRepository repository;
    private CollectionRegistry   collectionRegistry;
    private CollectionEngine     collectionEngine;
    private ProgressManager      progressManager;
    private CollectionMenuGUI    collectionMenuGUI;
    private CollectionDetailGUI  collectionDetailGUI;
    private CollectionListener   collectionListener;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        // ── 1. SB-DatabaseCore ─────────────────────────────────────────
        if (!SBCoreProvider.isAvailable()) {
            getLogger().severe("SB-DatabaseCore not available. Disabling.");
            Bukkit.getPluginManager().disablePlugin(this); return;
        }

        // ── 2. MySQL pool ──────────────────────────────────────────────
        DataSource ds = CollectionRepository.borrowDataSource(this);
        if (ds == null) {
            getLogger().severe("Could not borrow MySQL pool. Disabling.");
            Bukkit.getPluginManager().disablePlugin(this); return;
        }

        // ── 3. Database ────────────────────────────────────────────────
        repository = new CollectionRepository(this, ds);
        try { repository.createTables(); }
        catch (SQLException ex) {
            getLogger().severe("Table creation failed: " + ex.getMessage());
            Bukkit.getPluginManager().disablePlugin(this); return;
        }

        // ── 4. Registry ────────────────────────────────────────────────
        collectionRegistry = new CollectionRegistry(this);
        collectionRegistry.load();

        // ── 5. Engines ─────────────────────────────────────────────────
        collectionEngine = new CollectionEngine(this);
        progressManager  = new ProgressManager(this);

        // ── 6. GUIs ────────────────────────────────────────────────────
        collectionMenuGUI   = new CollectionMenuGUI(this);
        collectionDetailGUI = new CollectionDetailGUI(this);
        Bukkit.getPluginManager().registerEvents(collectionMenuGUI,   this);
        Bukkit.getPluginManager().registerEvents(collectionDetailGUI, this);

        // ── 7. Listener ────────────────────────────────────────────────
        collectionListener = new CollectionListener(this);
        Bukkit.getPluginManager().registerEvents(collectionListener, this);

        // ── 8. Public API ──────────────────────────────────────────────
        CollectionsAPI api = new CollectionsAPI() {
            public void grantXp(Player p, CollectionCategory cat, long xp) { collectionEngine.grantXp(p, cat, xp); }
            public double getStatBonus(UUID pid, String stat)               { return collectionEngine.getStatBonus(pid, stat); }
            public double getCraftingSpeedBonus(UUID pid)                   { return collectionEngine.getCraftingSpeedBonus(pid); }
            public double getMinionBonus(UUID pid)                          { return collectionEngine.getMinionBonus(pid); }
            public double getSkillXpBonus(UUID pid, String skill)          { return collectionEngine.getSkillXpBonus(pid, skill); }
            public int getTier(UUID pid, CollectionCategory cat)            { return progressManager.getProgress(pid, cat).getTier(); }
            public long getXp(UUID pid, CollectionCategory cat)            { return progressManager.getProgress(pid, cat).getXp(); }
            public boolean hasClaimed(UUID pid, String rewardId)           { return progressManager.getProgress(pid, CollectionCategory.MINING).hasClaimed(rewardId); }
        };
        Bukkit.getServicesManager().register(CollectionsAPI.class, api, this, ServicePriority.Normal);

        // ── 9. Command ─────────────────────────────────────────────────
        CollectionCommand cmd = new CollectionCommand(this);
        getCommand("collection").setExecutor(cmd);
        getCommand("collection").setTabCompleter(cmd);

        // ── 10. Auto-save every 5 minutes ──────────────────────────────
        Bukkit.getScheduler().runTaskTimerAsynchronously(this,
            () -> progressManager.saveAll(), 6000L, 6000L);

        // ── 11. Hook into SB-Crafting utility XP on craft ───────────────
        // SB-Crafting's CraftingManager calls CollectionsAPI.grantXp() after craft
        Bukkit.getScheduler().runTaskLater(this, () -> {
            if (Bukkit.getPluginManager().getPlugin("SB-Crafting") != null)
                getLogger().info("SB-Crafting detected — UTILITY collection XP will be granted on craft.");
        }, 20L);

        // ── 12. Load already-online players (hot-reload) ────────────────
        for (Player p : Bukkit.getOnlinePlayers()) progressManager.loadPlayer(p);

        logIntegrations();
        getLogger().info("SB-Collections enabled — "
            + collectionRegistry.getAll().values().stream().mapToInt(java.util.List::size).sum()
            + " tiers across " + collectionRegistry.getAll().size() + " categories.");
    }

    @Override
    public void onDisable() {
        progressManager.saveAll();
        repository.shutdown();
        Bukkit.getServicesManager().unregisterAll(this);
        getLogger().info("SB-Collections disabled.");
    }

    private void logIntegrations() {
        getLogger().info("SB-Crafting: " + (Bukkit.getPluginManager().getPlugin("SB-Crafting") != null
            ? "ACTIVE (recipe unlocks + station crafting)" : "NOT FOUND — recipe unlocks disabled"));
        getLogger().info("SB-Items: "    + (Bukkit.getPluginManager().getPlugin("SB-Items")    != null
            ? "ACTIVE (stat bonus integration)" : "not installed"));
        getLogger().info("SB-Minions: "  + (Bukkit.getPluginManager().getPlugin("SB-Minions")  != null
            ? "ACTIVE (minion output bonus)" : "not installed"));
        getLogger().info("SB-Skills: "   + (Bukkit.getPluginManager().getPlugin("SB-Skills")   != null
            ? "ACTIVE (skill XP bonus)" : "not installed"));
        getLogger().info("SB-Profiles: " + (Bukkit.getPluginManager().getPlugin("SB-Profiles") != null
            ? "ACTIVE (per-profile progress)" : "not installed"));
    }

    // Accessors
    public CollectionRepository getRepository()         { return repository; }
    public CollectionRegistry   getCollectionRegistry() { return collectionRegistry; }
    public CollectionEngine     getCollectionEngine()   { return collectionEngine; }
    public ProgressManager      getProgressManager()    { return progressManager; }
    public CollectionMenuGUI    getCollectionMenuGUI()  { return collectionMenuGUI; }
    public CollectionDetailGUI  getCollectionDetailGUI(){ return collectionDetailGUI; }
}
