package com.peropixel.sbprofiles;

import com.peropixel.sbcore.api.SBCoreProvider;
import com.peropixel.sbcore.database.MySQLManager;
import com.peropixel.sbprofiles.api.ProfilesAPI;
import com.peropixel.sbprofiles.api.ProfilesAPIImpl;
import com.peropixel.sbprofiles.command.ProfileCommand;
import com.peropixel.sbprofiles.database.ProfileRepository;
import com.peropixel.sbprofiles.database.SBCoreDataSourceProxy;
import com.peropixel.sbprofiles.gui.ProfileGUI;
import com.peropixel.sbprofiles.listener.ProfileListener;
import com.peropixel.sbprofiles.manager.ProfileManager;
import org.bukkit.Bukkit;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.java.JavaPlugin;

import java.lang.reflect.Field;
import java.sql.SQLException;

/**
 * SB-Profiles — multiple profile system for Peropixel SkyBlock.
 *
 * <h2>Startup order</h2>
 * <ol>
 *   <li>Verify SB-DatabaseCore is available and connected.</li>
 *   <li>Borrow SB-Core's {@code MySQLManager} via reflection to get a
 *       {@link javax.sql.DataSource} without opening a second pool.</li>
 *   <li>Initialise {@link ProfileRepository} and create the
 *       {@code sb_profiles} table if needed.</li>
 *   <li>Create {@link ProfileManager} and {@link ProfileGUI}.</li>
 *   <li>Register listener and command.</li>
 *   <li>Load profiles for any already-online players (handles
 *       {@code /reload}).</li>
 * </ol>
 */
public final class SBProfiles extends JavaPlugin {

    private ProfileRepository profileRepository;
    private ProfileManager    profileManager;
    private ProfileGUI        profileGUI;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        // ── 1. Check SB-DatabaseCore ───────────────────────────────────
        if (!SBCoreProvider.isAvailable()) {
            getLogger().severe("SB-DatabaseCore is not available or not connected.");
            getLogger().severe("SB-Profiles requires SB-DatabaseCore. Disabling.");
            Bukkit.getPluginManager().disablePlugin(this);
            return;
        }

        // ── 2. Borrow MySQL DataSource from SB-Core ────────────────────
        MySQLManager mySQLManager = extractMySQLManager();
        if (mySQLManager == null) {
            getLogger().severe("Could not access SB-DatabaseCore's MySQL connection. Disabling.");
            Bukkit.getPluginManager().disablePlugin(this);
            return;
        }
        SBCoreDataSourceProxy dataSource = new SBCoreDataSourceProxy(mySQLManager);

        // ── 3. Repository + table ──────────────────────────────────────
        profileRepository = new ProfileRepository(this, dataSource);
        try {
            profileRepository.createTable();
        } catch (SQLException ex) {
            getLogger().severe("Failed to create sb_profiles table: " + ex.getMessage());
            Bukkit.getPluginManager().disablePlugin(this);
            return;
        }

        // ── 4. Manager + GUI ───────────────────────────────────────────
        profileManager = new ProfileManager(this, profileRepository);
        profileGUI     = new ProfileGUI(this);

        // Register the public API for other plugins (SB-Skills, SB-Islands, ...)
        Bukkit.getServicesManager().register(
                ProfilesAPI.class, new ProfilesAPIImpl(profileManager), this, ServicePriority.Normal);

        // ── 5. Listener + command ──────────────────────────────────────
        Bukkit.getPluginManager().registerEvents(new ProfileListener(this), this);
        Bukkit.getPluginManager().registerEvents(profileGUI, this);

        ProfileCommand cmd = new ProfileCommand(this);
        getCommand("profile").setExecutor(cmd);
        getCommand("profile").setTabCompleter(cmd);

        // ── 6. Load profiles for already-online players (/reload) ──────
        for (org.bukkit.entity.Player player : Bukkit.getOnlinePlayers()) {
            profileManager.loadPlayer(player.getUniqueId());
        }

        getLogger().info("SB-Profiles enabled successfully.");
    }

    @Override
    public void onDisable() {
        // Save all online players synchronously before shutdown
        for (org.bukkit.entity.Player player : Bukkit.getOnlinePlayers()) {
            try {
                profileManager.saveAndUnloadPlayer(player).join();
            } catch (Exception ex) {
                getLogger().severe("Failed to save profiles for "
                        + player.getUniqueId() + " on shutdown: " + ex.getMessage());
            }
        }

        if (profileRepository != null) profileRepository.shutdown();
        Bukkit.getServicesManager().unregisterAll(this);
        getLogger().info("SB-Profiles disabled. All profile data saved.");
    }

    // ------------------------------------------------------------------
    // MySQLManager extraction via reflection
    // ------------------------------------------------------------------

    /**
     * Extracts the {@link MySQLManager} from SB-DatabaseCore's
     * {@code DatabaseAPIImpl} via reflection.
     *
     * <p>This is the cleanest way to share a connection pool without
     * adding a getter to SB-Core's public API just for this one consumer.
     * The field name {@code mySQLManager} matches what we wrote in
     * {@code DatabaseAPIImpl}.</p>
     */
    private MySQLManager extractMySQLManager() {
        try {
            Object apiImpl = SBCoreProvider.get();
            if (apiImpl == null) return null;

            // Walk up the class hierarchy to find the field
            Class<?> clazz = apiImpl.getClass();
            while (clazz != null) {
                try {
                    Field field = clazz.getDeclaredField("mySQLManager");
                    field.setAccessible(true);
                    Object value = field.get(apiImpl);
                    if (value instanceof MySQLManager manager) {
                        getLogger().info("Borrowed MySQL connection pool from SB-DatabaseCore.");
                        return manager;
                    }
                } catch (NoSuchFieldException ignored) {
                    clazz = clazz.getSuperclass();
                }
            }
            getLogger().severe("Could not find mySQLManager field in SB-Core implementation.");
        } catch (Exception ex) {
            getLogger().severe("Reflection error accessing SB-Core pool: " + ex.getMessage());
        }
        return null;
    }

    // ------------------------------------------------------------------
    // Accessors
    // ------------------------------------------------------------------

    public ProfileManager    getProfileManager()    { return profileManager; }
    public ProfileRepository getProfileRepository() { return profileRepository; }
    public ProfileGUI        getProfileGUI()        { return profileGUI; }
}
