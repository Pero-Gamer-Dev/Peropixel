package com.peropixel.sbhub;

import com.peropixel.sbcore.api.SBCoreProvider;
import com.peropixel.sbhub.api.HubAPI;
import com.peropixel.sbhub.command.HubCommand;
import com.peropixel.sbhub.database.HubRepository;
import com.peropixel.sbhub.engine.NpcManager;
import com.peropixel.sbhub.engine.bazaar.*;
import com.peropixel.sbhub.engine.dialogue.DialogueEngine;
import com.peropixel.sbhub.gui.bazaar.BazaarGUI;
import com.peropixel.sbhub.gui.shop.ShopGUI;
import com.peropixel.sbhub.listener.HubListener;
import com.peropixel.sbhub.soul.MagicSoulManager;
import com.peropixel.sbhub.model.bazaar.BazaarProduct;
import com.peropixel.sbhub.model.npc.*;
import com.peropixel.sbhub.model.shop.Shop;
import com.peropixel.sbhub.registry.HubRegistry;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.java.JavaPlugin;

import javax.sql.DataSource;
import java.sql.SQLException;
import java.util.Collection;
import java.util.Optional;

/**
 * SB-Hub — Orchestrator / Interface Layer for Peropixel SkyBlock.
 *
 * <h2>Architecture rule</h2>
 * SB-Hub is an ORCHESTRATOR ONLY. It owns:
 *   - NPC definitions and placement
 *   - Bazaar prices and order book (market interface only)
 *   - Shop definitions (buy/sell UI only)
 *   - Dialogue trees (NPC conversations)
 *
 * SB-Hub NEVER owns:
 *   - Coin balances → SB-Economy EconomyAPI
 *   - Item data → SB-Items ItemManager
 *   - Quest progress → SB-Quests QuestsAPI
 *   - Skill data → SB-Skills
 *   - Collection progress → SB-Collections
 *   - Island data → SB-Islands
 *
 * <h2>NPC system</h2>
 * NPCs use Mannequin (full player body) when available (1.21.9+), otherwise ArmorStand with player-skin head. Entities are persistent and auto-respawned.
 * Right-clicking dispatches the configured command (e.g. /quest, /ah, /bank)
 * as the clicking player, or opens the Bazaar/Shop GUI directly.
 * Skins are fetched from Mojang's API asynchronously on first spawn
 * then cached in sb_hub_npcs.extra_config.
 *
 * <h2>Bazaar</h2>
 * Dynamic supply/demand pricing updated every 60 seconds.
 * Prices persist in sb_hub_bazaar_prices.
 * All coin movements go to SB-Economy.
 *
 * <h2>Load order</h2>
 * SB-DatabaseCore → SB-Profiles → SB-Economy → SB-Items
 *   → SB-Quests → SB-Collections → SB-Hub (last)
 */
public final class SBHub extends JavaPlugin {

    private HubRepository      repository;
    private HubRegistry        hubRegistry;
    private NpcManager         npcManager;
    private BazaarEngine       bazaarEngine;
    private BazaarPriceEngine  bazaarPriceEngine;
    private DialogueEngine     dialogueEngine;
    private BazaarGUI          bazaarGUI;
    private ShopGUI            shopGUI;
    private MagicSoulManager   magicSoulManager;

    @Override
    public void onEnable() {
        ensureConfiguredWorlds();
        saveDefaultConfig();

        // ── 1. SB-DatabaseCore ─────────────────────────────────────────
        if (!SBCoreProvider.isAvailable()) {
            getLogger().severe("SB-DatabaseCore not available! Disabling SB-Hub.");
            Bukkit.getPluginManager().disablePlugin(this); return;
        }

        // ── 2. MySQL pool ──────────────────────────────────────────────
        DataSource ds = HubRepository.borrowDataSource(this);
        if (ds == null) {
            getLogger().severe("Could not borrow MySQL pool. Disabling.");
            Bukkit.getPluginManager().disablePlugin(this); return;
        }

        // ── 3. Database ────────────────────────────────────────────────
        repository = new HubRepository(this, ds);
        try { repository.createTables(); }
        catch (SQLException ex) {
            getLogger().severe("Table creation failed: " + ex.getMessage());
            Bukkit.getPluginManager().disablePlugin(this); return;
        }

        // ── 4. Registry ────────────────────────────────────────────────
        hubRegistry = new HubRegistry(this);
        hubRegistry.load();

        // ── 5. Load persisted bazaar prices AFTER catalogue is in memory ─
        repository.loadBazaarPrices();

        // ── 6. Engines ─────────────────────────────────────────────────
        bazaarEngine      = new BazaarEngine(this);
        bazaarPriceEngine = new BazaarPriceEngine(this);
        dialogueEngine    = new DialogueEngine(this);

        // Price engine ticks every 60 seconds (1200 ticks)
        long priceInterval = getConfig().getLong("bazaar.price-update-ticks", 1200L);
        bazaarPriceEngine.start(priceInterval);

        // ── 7. NPCs (loaded after a 2-tick delay so worlds are ready) ──
        npcManager = new NpcManager(this);
        Bukkit.getPluginManager().registerEvents(npcManager, this);
        Bukkit.getScheduler().runTaskLater(this, () -> npcManager.loadAll(), 2L);

        // ── 8. GUIs ────────────────────────────────────────────────────
        bazaarGUI = new BazaarGUI(this);
        shopGUI   = new ShopGUI(this);
        magicSoulManager = new MagicSoulManager(this);
        Bukkit.getPluginManager().registerEvents(bazaarGUI, this);
        Bukkit.getPluginManager().registerEvents(shopGUI, this);

        // ── 9. Listener ────────────────────────────────────────────────
        Bukkit.getPluginManager().registerEvents(new HubListener(this), this);

        // ── 10. Public API ─────────────────────────────────────────────
        HubAPI api = new HubAPI() {
            public void openBazaar(Player p)                    { bazaarGUI.open(p); }
            public void openShop(Player p, String id)          { shopGUI.open(p, id); }
            public void startDialogue(Player p, String did)    { dialogueEngine.startDialogue(p, did); }
            public Optional<BazaarProduct> getBazaarProduct(String id){ return hubRegistry.getBazaarProduct(id); }
            public Collection<BazaarProduct> getAllBazaarProducts()    { return hubRegistry.getAllBazaarProducts(); }
            public Optional<Shop> getShop(String id)           { return hubRegistry.getShop(id); }
            public NpcDefinition createNpc(String id, NpcType t, Location l, String n){ return npcManager.createNpc(id,t,l,n); }
            public void deleteNpc(String id)                   { npcManager.deleteNpc(id); }
            public Optional<NpcDefinition> getNpc(String id)  { return npcManager.get(id); }
            public Collection<NpcDefinition> getAllNpcs()      { return npcManager.getAll(); }
        };
        Bukkit.getServicesManager().register(HubAPI.class, api, this, ServicePriority.Normal);

        // ── 11. Commands ───────────────────────────────────────────────
        HubCommand cmd = new HubCommand(this);
        bindCommand("hub", cmd);
        bindCommand("bazaar", cmd);
        bindCommand("shop", cmd);

        // ── 12. Auto-save bazaar prices every 5 minutes ─────────────
        Bukkit.getScheduler().runTaskTimerAsynchronously(this, () ->
            repository.saveBazaarPrices(hubRegistry.getAllBazaarProducts()), 6000L, 6000L);

        logIntegrations();
        getLogger().info("SB-Hub enabled — " + hubRegistry.getAllBazaarProducts().size()
            + " bazaar products, " + hubRegistry.getAllShops().size() + " shops.");
    }

    @Override
    public void onDisable() {
        try {
            if (npcManager != null) npcManager.unloadAll();
        } catch (Exception e) {
            getLogger().warning("NPC unload error: " + e.getMessage());
        }
        try {
            if (repository != null && hubRegistry != null) {
                repository.saveBazaarPricesSync(hubRegistry.getAllBazaarProducts());
            }
        } catch (Exception e) {
            getLogger().warning("Bazaar save error: " + e.getMessage());
        }
        if (repository != null) repository.shutdown();
        Bukkit.getServicesManager().unregisterAll(this);
        getLogger().info("SB-Hub disabled.");
    }

    private void bindCommand(String name, HubCommand cmd) {
        var registered = getCommand(name);
        if (registered == null) {
            getLogger().severe("Command '" + name + "' missing from plugin.yml");
            return;
        }
        registered.setExecutor(cmd);
        registered.setTabCompleter(cmd);
    }

    private void logIntegrations() {
        getLogger().info("SB-Economy: "    + (Bukkit.getPluginManager().getPlugin("SB-Economy")    != null ? "ACTIVE (coin transactions)" : "NOT FOUND — transactions disabled"));
        getLogger().info("SB-Items: "      + (Bukkit.getPluginManager().getPlugin("SB-Items")      != null ? "ACTIVE (custom item shop)" : "not installed"));
        getLogger().info("SB-Quests: "     + (Bukkit.getPluginManager().getPlugin("SB-Quests")     != null ? "ACTIVE (dialogue quest triggers)" : "not installed"));
        getLogger().info("SB-Collections: "+ (Bukkit.getPluginManager().getPlugin("SB-Collections")!= null ? "ACTIVE (shop/bazaar unlock requirements)" : "not installed"));
        getLogger().info("SB-Profiles: "   + (Bukkit.getPluginManager().getPlugin("SB-Profiles")   != null ? "ACTIVE (per-profile requirement checking)" : "not installed"));
    }

    // Accessors
    public HubRepository     getRepository()        { return repository; }
    public HubRegistry       getHubRegistry()       { return hubRegistry; }
    public NpcManager        getNpcManager()         { return npcManager; }
    public BazaarEngine      getBazaarEngine()       { return bazaarEngine; }
    public MagicSoulManager  getMagicSoulManager()   { return magicSoulManager; }
    public DialogueEngine    getDialogueEngine()     { return dialogueEngine; }
    public BazaarGUI         getBazaarGUI()          { return bazaarGUI; }
    public ShopGUI           getShopGUI()            { return shopGUI; }

    /** Load hub/barn worlds from disk if present so /hub spawn and /hub barn work. */
    private void ensureConfiguredWorlds() {
        for (String key : new String[]{"spawn", "barn"}) {
            String worldName = getConfig().getString(key + ".world");
            if (worldName == null || worldName.isBlank()) continue;
            if (org.bukkit.Bukkit.getWorld(worldName) != null) continue;
            try {
                org.bukkit.WorldCreator creator = new org.bukkit.WorldCreator(worldName);
                org.bukkit.World w = org.bukkit.Bukkit.createWorld(creator);
                if (w != null) getLogger().info("Loaded world '" + worldName + "' for " + key + ".");
                else getLogger().warning("Could not load world '" + worldName + "'. Place the folder in the server root.");
            } catch (Exception e) {
                getLogger().warning("World load '" + worldName + "': " + e.getMessage());
            }
        }
    }
}
