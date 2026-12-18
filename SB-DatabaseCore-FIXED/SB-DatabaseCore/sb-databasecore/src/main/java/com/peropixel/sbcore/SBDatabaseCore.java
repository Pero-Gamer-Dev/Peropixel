package com.peropixel.sbcore;

import com.peropixel.sbcore.api.DatabaseAPI;
import com.peropixel.sbcore.cache.IslandCache;
import com.peropixel.sbcore.cache.PlayerCache;
import com.peropixel.sbcore.database.DatabaseAPIImpl;
import com.peropixel.sbcore.database.MySQLManager;
import com.peropixel.sbcore.database.QueryExecutor;
import com.peropixel.sbcore.failsafe.FailSafeRecoveryTask;
import com.peropixel.sbcore.failsafe.FailSafeStorage;
import com.peropixel.sbcore.listener.PlayerConnectionListener;
import com.peropixel.sbcore.task.AutoSaveTask;
import org.bukkit.Bukkit;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * SB-DatabaseCore - the heart of the Peropixel SkyBlock network.
 *
 * <p>Responsibilities:</p>
 * <ul>
 *   <li>MySQL connection pooling (HikariCP)</li>
 *   <li>Async loading/saving of player &amp; island data, with automatic
 *       retries and a local disk fail-safe if MySQL is unreachable</li>
 *   <li>In-memory caching of online players' data, with leak-prevention
 *       pruning</li>
 *   <li>Periodic + on-quit + on-shutdown auto-save</li>
 *   <li>Public {@link DatabaseAPI}, registered via Bukkit's ServicesManager
 *       (see {@code com.peropixel.sbcore.api.SBCoreProvider}), for
 *       SB-Islands, SB-Items, SB-Economy, SB-Skills, SB-Dungeons and
 *       SB-Generators to consume</li>
 * </ul>
 */
public final class SBDatabaseCore extends JavaPlugin {

    private static SBDatabaseCore instance;

    private MySQLManager mySQLManager;
    private QueryExecutor queryExecutor;
    private PlayerCache playerCache;
    private IslandCache islandCache;
    private FailSafeStorage failSafeStorage;
    private DatabaseAPIImpl databaseAPI;
    private AutoSaveTask autoSaveTask;
    private FailSafeRecoveryTask failSafeRecoveryTask;

    @Override
    public void onEnable() {
        instance = this;
        saveDefaultConfig();

        this.playerCache = new PlayerCache();
        this.islandCache = new IslandCache();
        this.mySQLManager = new MySQLManager(this);

        if (!mySQLManager.connect()) {
            getLogger().severe("Disabling SB-DatabaseCore: could not establish a MySQL connection. " +
                    "Check the 'mysql' section of config.yml.");
            Bukkit.getPluginManager().disablePlugin(this);
            return;
        }

        mySQLManager.createTables();

        // Local disk fallback for when MySQL becomes unreachable mid-session
        if (getConfig().getBoolean("failsafe.enabled", true)) {
            this.failSafeStorage = new FailSafeStorage(this);
        } else {
            getLogger().warning("Fail-safe storage is disabled (failsafe.enabled = false). " +
                    "If the database becomes unreachable, unsaved changes WILL be lost.");
        }

        this.queryExecutor = new QueryExecutor(this, mySQLManager, failSafeStorage);
        this.databaseAPI = new DatabaseAPIImpl(this, playerCache, islandCache, queryExecutor, mySQLManager);

        // Register the API for other plugins (SB-Islands, SB-Items, SB-Economy, ...)
        Bukkit.getServicesManager().register(DatabaseAPI.class, databaseAPI, this, ServicePriority.Normal);

        getServer().getPluginManager().registerEvents(new PlayerConnectionListener(this, databaseAPI), this);

        this.autoSaveTask = new AutoSaveTask(this, databaseAPI);
        autoSaveTask.start();

        if (failSafeStorage != null) {
            this.failSafeRecoveryTask = new FailSafeRecoveryTask(this, queryExecutor, failSafeStorage);
            failSafeRecoveryTask.start();
        }

        getLogger().info("SB-DatabaseCore enabled - connected and ready.");
    }

    @Override
    public void onDisable() {
        if (autoSaveTask != null) {
            autoSaveTask.stop();
        }

        if (failSafeRecoveryTask != null) {
            failSafeRecoveryTask.stop();
        }

        if (databaseAPI != null) {
            getLogger().info("Saving all cached player data before shutdown...");
            try {
                int saved = databaseAPI.saveAllPlayers().get(15, TimeUnit.SECONDS);
                getLogger().info("Saved " + saved + " player record(s).");
            } catch (TimeoutException ex) {
                getLogger().severe("Timed out saving player data on shutdown - check fail-safe storage for unsaved records!");
            } catch (Exception ex) {
                getLogger().severe("Error while saving player data on shutdown: " + ex.getMessage());
            }
        }

        if (queryExecutor != null) {
            queryExecutor.shutdown();
        }

        if (mySQLManager != null) {
            mySQLManager.close();
        }

        Bukkit.getServicesManager().unregisterAll(this);
        instance = null;
    }

    /**
     * @return the active SB-DatabaseCore instance, or {@code null} if the
     * plugin is not enabled.
     */
    public static SBDatabaseCore getInstance() {
        return instance;
    }

    /**
     * Convenience static accessor for plugins that hard-depend on
     * SB-DatabaseCore. Equivalent to
     * {@code Bukkit.getServicesManager().load(DatabaseAPI.class)}.
     *
     * <p>Most dependent plugins should prefer
     * {@code com.peropixel.sbcore.api.SBCoreProvider}, which doesn't
     * require compiling against this class.</p>
     *
     * @throws IllegalStateException if SB-DatabaseCore is not enabled
     */
    public static DatabaseAPI getAPI() {
        if (instance == null || instance.databaseAPI == null) {
            throw new IllegalStateException("SB-DatabaseCore API is not available (plugin not enabled).");
        }
        return instance.databaseAPI;
    }
}
