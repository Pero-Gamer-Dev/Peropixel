package com.peropixel.sbcrafting;

import com.peropixel.sbcore.api.SBCoreProvider;
import com.peropixel.sbcrafting.api.CraftingAPI;
import com.peropixel.sbcrafting.command.CraftCommand;
import com.peropixel.sbcrafting.command.RecipeCommand;
import com.peropixel.sbcrafting.database.CraftingRepository;
import com.peropixel.sbcrafting.gui.CraftingGUI;
import com.peropixel.sbcrafting.gui.QueueGUI;
import com.peropixel.sbcrafting.gui.RecipeDetailGUI;
import com.peropixel.sbcrafting.listener.CraftingListener;
import com.peropixel.sbcrafting.manager.CraftingManager;
import com.peropixel.sbcrafting.manager.PlayerCraftingManager;
import com.peropixel.sbcrafting.manager.RecipeRegistry;
import org.bukkit.Bukkit;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.java.JavaPlugin;

import javax.sql.DataSource;
import java.sql.SQLException;

/**
 * SB-Crafting — Advanced Crafting Ecosystem for Peropixel SkyBlock.
 *
 * <h2>Startup order</h2>
 * <ol>
 *   <li>Verify SB-DatabaseCore available + connected</li>
 *   <li>Borrow HikariCP pool from SB-Core via reflection</li>
 *   <li>Create 4 DB tables</li>
 *   <li>RecipeRegistry → load() (vanilla + SkyBlock + minion + station recipes, built in memory)</li>
 *   <li>CraftingManager → start() (loads stations, starts queue processor)</li>
 *   <li>PlayerCraftingManager</li>
 *   <li>Register CraftingAPI in ServicesManager</li>
 *   <li>Register GUIs + Listener + Commands</li>
 *   <li>Load profiles for already-online players (/reload safety)</li>
 * </ol>
 *
 * <h2>Vanilla recipes</h2>
 * All 260+ vanilla 1.8 crafting recipes are seeded on first run and
 * auto-unlocked for every player on join — no grinding required.
 * SkyBlock-specific station recipes (Forge, Compression, Alchemy, Assembly)
 * require skill levels and nearby stations to craft.
 *
 * <h2>Soft dependencies</h2>
 * SB-Economy (auto-sell), SB-Skills (time reduction, unlock requirements),
 * SB-Profiles (per-profile progress isolation), SB-Minions (future: minion
 * crafting mode). All degrade gracefully if absent.
 */
public final class SBCrafting extends JavaPlugin {

    private CraftingRepository    repository;
    private RecipeRegistry        recipeRegistry;
    private CraftingManager       craftingManager;
    private PlayerCraftingManager playerCraftingManager;
    private CraftingGUI           craftingGUI;
    private RecipeDetailGUI       recipeDetailGUI;
    private QueueGUI              queueGUI;
    private CraftingListener      craftingListener;
    private com.peropixel.sbcrafting.util.ResultFactory resultFactory;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        // ── 1. Verify SB-DatabaseCore ──────────────────────────────────
        if (!SBCoreProvider.isAvailable()) {
            getLogger().severe("SB-DatabaseCore is not available. SB-Crafting requires it. Disabling.");
            Bukkit.getPluginManager().disablePlugin(this);
            return;
        }

        // ── 2. Borrow MySQL pool ────────────────────────────────────────
        DataSource ds = CraftingRepository.borrowDataSource(this);
        if (ds == null) {
            getLogger().severe("Could not borrow MySQL pool from SB-DatabaseCore. Disabling.");
            Bukkit.getPluginManager().disablePlugin(this);
            return;
        }

        // ── 3. Repository + tables ──────────────────────────────────────
        repository = new CraftingRepository(this, ds);
        try {
            repository.createTables();
        } catch (SQLException ex) {
            getLogger().severe("Failed to create crafting tables: " + ex.getMessage());
            Bukkit.getPluginManager().disablePlugin(this);
            return;
        }

        // ── 4. RecipeRegistry ───────────────────────────────────────────
        resultFactory  = new com.peropixel.sbcrafting.util.ResultFactory(this);
        recipeRegistry = new RecipeRegistry(this);
        recipeRegistry.load();

        // ── 5. Managers ─────────────────────────────────────────────────
        craftingManager       = new CraftingManager(this);
        craftingManager.start();
        playerCraftingManager = new PlayerCraftingManager(this);

        // ── 6. Register public API ──────────────────────────────────────
        Bukkit.getServicesManager().register(CraftingAPI.class, craftingManager, this, ServicePriority.Normal);

        // ── 7. GUIs ─────────────────────────────────────────────────────
        craftingGUI     = new CraftingGUI(this);
        recipeDetailGUI = new RecipeDetailGUI(this);
        queueGUI        = new QueueGUI(this);
        Bukkit.getPluginManager().registerEvents(craftingGUI,     this);
        Bukkit.getPluginManager().registerEvents(recipeDetailGUI, this);
        Bukkit.getPluginManager().registerEvents(queueGUI,        this);

        // ── 8. Listener ─────────────────────────────────────────────────
        craftingListener = new CraftingListener(this);
        Bukkit.getPluginManager().registerEvents(craftingListener, this);

        // ── 9. Commands ──────────────────────────────────────────────────
        CraftCommand  craftCmd  = new CraftCommand(this);
        RecipeCommand recipeCmd = new RecipeCommand(this);
        getCommand("craft").setExecutor(craftCmd);
        getCommand("craft").setTabCompleter(craftCmd);
        getCommand("recipe").setExecutor(recipeCmd);
        getCommand("recipe").setTabCompleter(recipeCmd);

        // ── 10. Load profiles for already-online players (/reload) ──────
        for (var player : Bukkit.getOnlinePlayers()) {
            playerCraftingManager.onPlayerJoin(player);
        }

        logIntegrations();
        getLogger().info("SB-Crafting enabled — " + recipeRegistry.size() + " recipes loaded.");
    }

    @Override
    public void onDisable() {
        if (craftingManager != null) craftingManager.stop();
        if (repository       != null) repository.shutdown();
        Bukkit.getServicesManager().unregisterAll(this);
        getLogger().info("SB-Crafting disabled.");
    }

    private void logIntegrations() {
        getLogger().info("SB-Economy: "  + (com.peropixel.sbeconomy.api.EconomyProvider.isAvailable() ? "ACTIVE (auto-sell enabled)" : "not installed"));
        getLogger().info("SB-Skills: "   + (Bukkit.getPluginManager().getPlugin("SB-Skills")   != null ? "ACTIVE (skill bonuses + unlock requirements)" : "not installed"));
        getLogger().info("SB-Profiles: " + (Bukkit.getPluginManager().getPlugin("SB-Profiles") != null ? "ACTIVE (per-profile progress)" : "not installed"));
        getLogger().info("SB-Minions: "  + (Bukkit.getPluginManager().getPlugin("SB-Minions")  != null ? "ACTIVE (minion crafting ready)" : "not installed"));
    }

    // ------------------------------------------------------------------
    // Accessors
    // ------------------------------------------------------------------
    public CraftingRepository    getRepository()            { return repository; }
    public RecipeRegistry        getRecipeRegistry()        { return recipeRegistry; }
    public CraftingManager       getCraftingManager()       { return craftingManager; }
    public PlayerCraftingManager getPlayerCraftingManager() { return playerCraftingManager; }
    public CraftingGUI           getCraftingGUI()           { return craftingGUI; }
    public RecipeDetailGUI       getRecipeDetailGUI()       { return recipeDetailGUI; }
    public QueueGUI              getQueueGUI()              { return queueGUI; }
    public CraftingListener      getCraftingListener()      { return craftingListener; }
    public com.peropixel.sbcrafting.engine.RecipeEngine getRecipeEngine() { return craftingManager.getEngine(); }
    public com.peropixel.sbcrafting.util.ResultFactory getResultFactory() { return resultFactory; }
}
