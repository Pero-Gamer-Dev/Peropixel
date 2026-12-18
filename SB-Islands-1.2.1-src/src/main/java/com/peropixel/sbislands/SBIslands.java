package com.peropixel.sbislands;

import com.peropixel.sbcore.api.SBCoreProvider;
import com.peropixel.sbislands.api.IslandsAPI;
import com.peropixel.sbislands.api.IslandsAPIImpl;
import com.peropixel.sbislands.command.IslandAdminCommand;
import com.peropixel.sbislands.command.IslandCommand;
import com.peropixel.sbislands.gui.IslandCreateGUI;
import com.peropixel.sbislands.gui.IslandInfoGUI;
import com.peropixel.sbislands.gui.IslandSettingsGUI;
import com.peropixel.sbislands.gui.IslandSkillGUI;
import com.peropixel.sbislands.listener.IslandListener;
import com.peropixel.sbislands.manager.BuildLimitManager;
import com.peropixel.sbislands.manager.IslandEventManager;
import com.peropixel.sbislands.manager.IslandManager;
import com.peropixel.sbislands.manager.MeteorManager;
import com.peropixel.sbislands.manager.ReviewManager;
import com.peropixel.sbislands.manager.SkillManager;
import com.peropixel.sbislands.manager.TraitManager;
import com.peropixel.sbislands.util.IslandWorldUtil;
import com.peropixel.sbislands.util.VoidChunkGenerator;
import org.bukkit.Bukkit;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * SB-Islands — the SkyBlock island gameplay plugin.
 *
 * <p>All persistent data is stored in SB-DatabaseCore via
 * {@link com.peropixel.sbcore.api.DatabaseAPI}. This plugin never connects
 * to a database directly; it reads and writes {@link com.peropixel.sbcore.api.IslandData#getExtraData()}
 * (as JSON) through {@link com.peropixel.sbislands.model.IslandProfile}.</p>
 *
 * <h2>Startup order</h2>
 * <ol>
 *   <li>Verify SB-DatabaseCore is available and connected.</li>
 *   <li>Instantiate all managers (order matters — later managers depend on
 *       earlier ones).</li>
 *   <li>Register GUI listeners, gameplay listener, commands.</li>
 *   <li>Start the event scheduler.</li>
 *   <li>Load island data for all already-online players (handles
 *       {@code /reload}).</li>
 * </ol>
 */
public final class SBIslands extends JavaPlugin {

    // ------------------------------------------------------------------
    // Managers
    // ------------------------------------------------------------------
    private IslandManager islandManager;
    private TraitManager traitManager;
    private SkillManager skillManager;
    private IslandEventManager eventManager;
    private BuildLimitManager buildLimitManager;
    private ReviewManager reviewManager;
    private MeteorManager meteorManager;

    // ------------------------------------------------------------------
    // GUIs
    // ------------------------------------------------------------------
    private IslandCreateGUI createGUI;
    private IslandInfoGUI infoGUI;
    private IslandSettingsGUI settingsGUI;
    private IslandSkillGUI skillGUI;

    // ------------------------------------------------------------------
    // Lifecycle
    // ------------------------------------------------------------------

    @Override
    public void onEnable() {
        migrateConfig();
        saveDefaultConfig();

        // ── 1. Check SB-DatabaseCore ───────────────────────────────────
        if (!SBCoreProvider.isAvailable()) {
            getLogger().severe("SB-DatabaseCore is not available or not connected to MySQL.");
            getLogger().severe("SB-Islands requires SB-DatabaseCore to run. Disabling.");
            Bukkit.getPluginManager().disablePlugin(this);
            return;
        }

        // ── 1b. Load / create the void island world before anything else
        if (IslandWorldUtil.getIslandWorld(this) == null) {
            getLogger().severe("Failed to create or load the island world. Disabling.");
            Bukkit.getPluginManager().disablePlugin(this);
            return;
        }
        IslandWorldUtil.template(this); // loads the built-in island template (logs how many blocks)

        // ── 2. Managers ────────────────────────────────────────────────
        islandManager     = new IslandManager(this);

        // Register the public read-only API for other plugins (SB-Skills, etc.)
        Bukkit.getServicesManager().register(
                IslandsAPI.class, new IslandsAPIImpl(islandManager), this, ServicePriority.Normal);
        traitManager      = new TraitManager(this, islandManager);
        skillManager      = new SkillManager(this, islandManager, traitManager);
        eventManager      = new IslandEventManager(this, islandManager);
        buildLimitManager = new BuildLimitManager(this, islandManager, traitManager, skillManager);
        reviewManager     = new ReviewManager(this, islandManager);
        meteorManager     = new MeteorManager(this);

        // ── 3. GUIs (also Bukkit listeners for click handling) ─────────
        createGUI   = new IslandCreateGUI(this);
        infoGUI     = new IslandInfoGUI(this);
        settingsGUI = new IslandSettingsGUI(this);
        skillGUI    = new IslandSkillGUI(this);

        Bukkit.getPluginManager().registerEvents(createGUI,   this);
        Bukkit.getPluginManager().registerEvents(infoGUI,     this);
        Bukkit.getPluginManager().registerEvents(settingsGUI, this);
        Bukkit.getPluginManager().registerEvents(skillGUI,    this);

        // ── 4. Gameplay listener ───────────────────────────────────────
        Bukkit.getPluginManager().registerEvents(new IslandListener(this), this);

        // ── 5. Commands ────────────────────────────────────────────────
        IslandCommand isCmd = new IslandCommand(this);
        getCommand("is").setExecutor(isCmd);
        getCommand("is").setTabCompleter(isCmd);

        IslandAdminCommand adminCmd = new IslandAdminCommand(this);
        getCommand("isadmin").setExecutor(adminCmd);
        getCommand("isadmin").setTabCompleter(adminCmd);

        // ── 6. Event scheduler ─────────────────────────────────────────
        eventManager.start();

        // ── 7. Load islands for any players already online (/reload) ───
        for (org.bukkit.entity.Player player : Bukkit.getOnlinePlayers()) {
            islandManager.loadIslandForPlayer(player.getUniqueId());
        }

        getLogger().info("SB-Islands enabled successfully.");
    }

    /** Bump when config.yml changes in a way old files must not keep. */
    private static final int CONFIG_VERSION = 2;

    /**
     * An existing config.yml is never overwritten by saveDefaultConfig(), so old servers would keep
     * the old island settings forever. If the file is older than {@link #CONFIG_VERSION}, back it up
     * and let the new default be written.
     */
    private void migrateConfig() {
        java.io.File file = new java.io.File(getDataFolder(), "config.yml");
        if (!file.isFile()) return;
        int found = org.bukkit.configuration.file.YamlConfiguration.loadConfiguration(file)
                .getInt("config-version", 1);
        if (found >= CONFIG_VERSION) return;
        java.io.File backup = new java.io.File(getDataFolder(),
                "config.old-v" + found + "-" + System.currentTimeMillis() / 1000 + ".yml");
        try {
            java.nio.file.Files.move(file.toPath(), backup.toPath());
            getLogger().info("config.yml was outdated (v" + found + "); backed it up to "
                    + backup.getName() + " and wrote the new default (v" + CONFIG_VERSION + ").");
        } catch (java.io.IOException e) {
            getLogger().warning("Could not back up old config.yml: " + e.getMessage());
        }
    }

    @Override
    public ChunkGenerator getDefaultWorldGenerator(String worldName, String id) {
        return new VoidChunkGenerator();
    }

    @Override
    public void onDisable() {
        if (eventManager != null) eventManager.stop();
        if (islandManager != null) islandManager.saveAll();
        Bukkit.getServicesManager().unregisterAll(this);
        getLogger().info("SB-Islands disabled. All island data saved.");
    }

    // ------------------------------------------------------------------
    // Accessors (used by commands, listeners, GUIs)
    // ------------------------------------------------------------------

    public IslandManager getIslandManager()         { return islandManager; }
    public TraitManager getTraitManager()           { return traitManager; }
    public SkillManager getSkillManager()           { return skillManager; }
    public IslandEventManager getEventManager()     { return eventManager; }
    public BuildLimitManager getBuildLimitManager() { return buildLimitManager; }
    public ReviewManager getReviewManager()         { return reviewManager; }
    public IslandCreateGUI getCreateGUI()           { return createGUI; }
    public IslandInfoGUI getInfoGUI()               { return infoGUI; }
    public IslandSettingsGUI getSettingsGUI()       { return settingsGUI; }
    public IslandSkillGUI getSkillGUI()             { return skillGUI; }
    public MeteorManager getMeteorManager() { return meteorManager; }
}
