package com.peropixel.sbminions;

import com.peropixel.sbcore.api.SBCoreProvider;
import com.peropixel.sbminions.api.MinionAPI;
import com.peropixel.sbminions.command.MinionAdminCommand;
import com.peropixel.sbminions.command.MinionCommand;
import com.peropixel.sbminions.database.MinionRepository;
import com.peropixel.sbminions.gui.MinionGUI;
import com.peropixel.sbminions.listener.MinionListener;
import com.peropixel.sbminions.manager.GlobalTickScheduler;
import com.peropixel.sbminions.npc.MiniNPCManager;
// ... other imports ...
import com.peropixel.sbminions.manager.MinionManager;
import com.peropixel.sbminions.manager.IslandMinionManager;
import com.peropixel.sbminions.manager.RandomEventSystem;
import org.bukkit.Bukkit;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.java.JavaPlugin;

import javax.sql.DataSource;
import java.sql.SQLException;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * SB-Minions — the AI-driven Minion Engine for Peropixel SkyBlock.
 *
 * <h2>Startup order</h2>
 * <ol>
 *   <li>Verify SB-DatabaseCore is available and connected.</li>
 *   <li>Borrow SB-Core's HikariCP pool via {@link MinionRepository#borrowDataSource}.</li>
 *   <li>Create the {@code sb_minions} table.</li>
 *   <li>Create managers: {@link IslandMinionManager}, {@link MinionManager}.</li>
 *   <li>Register {@link MinionAPI} in the ServicesManager.</li>
 *   <li>Register GUI, listeners, commands.</li>
 *   <li>Start {@link GlobalTickScheduler} and {@link RandomEventSystem}.</li>
 *   <li>Load minions for already-online players (handles {@code /reload}).</li>
 * </ol>
 *
 * <h2>Soft dependencies</h2>
 * SB-Economy (auto-sell), SB-Islands (environment/limits), SB-Skills
 * (efficiency bonus + XP grants) are all optional — the engine degrades
 * gracefully (no bonuses, no auto-sell) if any are absent.
 */
public final class SBMinions extends JavaPlugin {

    private MinionRepository     minionRepository;
    private MinionManager        minionManager;
    private IslandMinionManager  islandMinionManager;
    private MiniNPCManager       miniNPCManager;
    private GlobalTickScheduler  tickScheduler;
    private RandomEventSystem    randomEventSystem;
    private MinionGUI            minionGUI;
    private MinionListener       minionListener;
    private com.peropixel.sbminions.manager.UnlockManager unlockManager;
    private com.peropixel.sbminions.gui.MinionOverviewGUI overviewGUI;

    /** Transient map used by MinionGUI to resolve which minion a click session refers to. */
    private final Map<UUID, String> guiSessionMap = new ConcurrentHashMap<>();

    @Override
    public void onEnable() {
        saveDefaultConfig();

        // ── 1. Verify SB-DatabaseCore ──────────────────────────────────
        if (!SBCoreProvider.isAvailable()) {
            getLogger().severe("SB-DatabaseCore is not available or not connected.");
            getLogger().severe("SB-Minions requires SB-DatabaseCore. Disabling.");
            Bukkit.getPluginManager().disablePlugin(this);
            return;
        }

        // ── 2. Borrow MySQL pool ────────────────────────────────────────
        DataSource dataSource = MinionRepository.borrowDataSource(this);
        if (dataSource == null) {
            getLogger().severe("Could not access SB-DatabaseCore's MySQL connection. Disabling.");
            Bukkit.getPluginManager().disablePlugin(this);
            return;
        }

        // ── 3. Repository + table ───────────────────────────────────────
        minionRepository = new MinionRepository(this, dataSource);
        try {
            minionRepository.createTable();
        } catch (SQLException ex) {
            getLogger().severe("Failed to create sb_minions table: " + ex.getMessage());
            Bukkit.getPluginManager().disablePlugin(this);
            return;
        }

        // ── 4. Managers ─────────────────────────────────────────────────
        islandMinionManager = new IslandMinionManager();
        minionManager        = new MinionManager(this, minionRepository, islandMinionManager);
        miniNPCManager       = new MiniNPCManager(this);

        // ── 5. Register public API ──────────────────────────────────────
        Bukkit.getServicesManager().register(MinionAPI.class, minionManager, this, ServicePriority.Normal);

        // ── 6. GUI + listeners ───────────────────────────────────────────
        unlockManager  = new com.peropixel.sbminions.manager.UnlockManager(this);
        minionGUI      = new MinionGUI(this);
        overviewGUI    = new com.peropixel.sbminions.gui.MinionOverviewGUI(this);
        minionListener = new MinionListener(this);

        Bukkit.getPluginManager().registerEvents(minionGUI,      this);
        Bukkit.getPluginManager().registerEvents(overviewGUI,    this);
        Bukkit.getPluginManager().registerEvents(minionListener, this);

        // ── 7. Commands ──────────────────────────────────────────────────
        MinionCommand cmd = new MinionCommand(this);
        getCommand("minion").setExecutor(cmd);
        getCommand("minion").setTabCompleter(cmd);

        MinionAdminCommand adminCmd = new MinionAdminCommand(this);
        getCommand("minionadmin").setExecutor(adminCmd);
        getCommand("minionadmin").setTabCompleter(adminCmd);

        // ── 8. Tick scheduler + random events ────────────────────────────
        tickScheduler     = new GlobalTickScheduler(this, minionManager);
        randomEventSystem = new RandomEventSystem(this, minionManager);
        tickScheduler.start();
        Bukkit.getScheduler().runTaskTimer(this, () -> unlockManager.save(), 1200L, 1200L);
        randomEventSystem.start();

        // ── 9. Load minions for already-online players (/reload) ────────
        for (var player : Bukkit.getOnlinePlayers()) {
            minionManager.loadForPlayer(player.getUniqueId());
        }

        logIntegrationStatus();
        getLogger().info("SB-Minions enabled successfully.");
    }

    @Override
    public void onDisable() {
        if (tickScheduler != null)     tickScheduler.stop();
        if (randomEventSystem != null) randomEventSystem.stop();
        if (minionManager != null)     minionManager.saveAllDirty();
        if (unlockManager != null)     unlockManager.save();
        if (minionRepository != null)  minionRepository.shutdown();
        Bukkit.getServicesManager().unregisterAll(this);
        getLogger().info("SB-Minions disabled. All minion data saved.");
    }

    private void logIntegrationStatus() {
        getLogger().info("SB-Economy integration: "
                + (com.peropixel.sbeconomy.api.EconomyProvider.isAvailable() ? "ACTIVE (auto-sell enabled)" : "not installed"));
        getLogger().info("SB-Islands integration: "
                + (com.peropixel.sbislands.api.SBIslandsProvider.isAvailable() ? "ACTIVE (environment bonuses enabled)" : "not installed"));
        getLogger().info("SB-Skills integration: "
                + (Bukkit.getPluginManager().getPlugin("SB-Skills") != null ? "ACTIVE (XP grants + efficiency bonus enabled)" : "not installed"));
    }

    // ------------------------------------------------------------------
    // Accessors
    // ------------------------------------------------------------------

    public MinionManager       getMinionManager()       { return minionManager; }
    public MinionRepository    getMinionRepository()    { return minionRepository; }
    public IslandMinionManager getIslandMinionManager() { return islandMinionManager; }
    public MiniNPCManager      getMiniNPCManager()      { return miniNPCManager; }
    public MinionGUI           getMinionGUI()           { return minionGUI; }
    public MinionListener      getMinionListener()      { return minionListener; }
    public Map<UUID, String>   getGuiSessionMap()       { return guiSessionMap; }
    public com.peropixel.sbminions.manager.UnlockManager getUnlockManager() { return unlockManager; }
    public com.peropixel.sbminions.gui.MinionOverviewGUI getOverviewGUI()   { return overviewGUI; }

    /**
     * Re-draws the placed blocks of a player's minions with their equipped SB-VIPs minion skin.
     * Called by SB-VIPs (reflection) after a skin is equipped or removed.
     */
    public void refreshSkins(UUID owner) {
        for (var m : minionManager.getMinionsByOwner(owner)) {
            var world = Bukkit.getWorld(m.getWorldName());
            if (world == null || !world.isChunkLoaded(m.getBlockX() >> 4, m.getBlockZ() >> 4)) continue;
            world.getBlockAt(m.getBlockX(), m.getBlockY(), m.getBlockZ())
                    .setType(minionListener.blockMaterialFor(owner, m.getType()), false);
            // Also refresh Mini-NPC visual
            if (miniNPCManager != null) miniNPCManager.spawnOrUpdate(m);
        }
    }
}
