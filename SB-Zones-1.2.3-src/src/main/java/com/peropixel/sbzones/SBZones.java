package com.peropixel.sbzones;

import com.peropixel.sbcore.api.SBCoreProvider;
import com.peropixel.sbzones.api.ZonesAPI;
import com.peropixel.sbzones.command.ZoneCommand;
import com.peropixel.sbzones.database.ZoneRepository;
import com.peropixel.sbzones.engine.protection.ProtectionEngine;
import com.peropixel.sbzones.engine.regen.RegenEngine;
import com.peropixel.sbzones.gui.ZoneGUI;
import com.peropixel.sbzones.listener.*;
import com.peropixel.sbzones.model.flag.ZoneFlag;
import com.peropixel.sbzones.model.zone.*;
import com.peropixel.sbzones.registry.ZoneRegistry;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.java.JavaPlugin;

import javax.sql.DataSource;
import java.sql.SQLException;
import java.util.*;

/**
 * SB-Zones — Zone Protection & Regeneration System for Peropixel SkyBlock.
 *
 * <h2>Architecture</h2>
 * <pre>
 * ZoneRegistry     → in-memory chunk-indexed store of all zones
 * ZoneRepository   → MySQL persistence (sb_zones table via SB-DatabaseCore pool)
 * ProtectionEngine → all protection decisions (break/place/pvp/mob/container/fish)
 * RegenEngine      → block + tree regeneration queues, scheduled restorer
 * ZoneListener     → routes Bukkit events → ProtectionEngine / RegenEngine
 * WandListener     → golden-axe selection wand for /zone create
 * ZoneGUI          → admin zone manager (54-slot GUI)
 * ZoneCommand      → /zone command with all subcommands
 * ZonesAPI         → public API in ServicesManager for other plugins
 * </pre>
 *
 * <h2>Zone Types</h2>
 * MINING   — break configured ores/stone, regen enabled (5 min default)
 * FARMING  — harvest mature crops only, regen enabled (30s default)
 * FORAGING — break logs/leaves, full tree regen (10 min default)
 * FISHING  — fishing only, no block interactions
 * COMBAT   — PvE enabled, environment protected
 * SPAWN    — FULL PROTECTION: no break, no place, no PvP, no mob damage
 * CUSTOM   — admin-defined flags
 *
 * <h2>Integration</h2>
 * SB-Skills      → skill level access requirements on zones
 * SB-Collections → collection tier access requirements on zones
 * SB-Quests      → zone entry tracks DISCOVER_NODE objective
 * SB-Profiles    → per-profile requirement checks
 *
 * <h2>Load order</h2>
 * SB-DatabaseCore → (SB-Skills, SB-Collections, SB-Profiles) → SB-Zones
 */
public final class SBZones extends JavaPlugin {

    private ZoneRepository   repository;
    private ZoneRegistry     zoneRegistry;
    private ProtectionEngine protectionEngine;
    private RegenEngine      regenEngine;
    private ZoneGUI          zoneGUI;
    private ZoneCommand      zoneCommand;
    private ZoneListener     zoneListener;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        // ── 1. SB-DatabaseCore ─────────────────────────────────────────
        if (!SBCoreProvider.isAvailable()) {
            getLogger().severe("SB-DatabaseCore not found! Disabling SB-Zones.");
            Bukkit.getPluginManager().disablePlugin(this); return;
        }

        // ── 2. MySQL pool ──────────────────────────────────────────────
        DataSource ds = ZoneRepository.borrowDataSource(this);
        if (ds == null) {
            getLogger().severe("Could not borrow MySQL pool. Disabling SB-Zones.");
            Bukkit.getPluginManager().disablePlugin(this); return;
        }

        // ── 3. Database ────────────────────────────────────────────────
        repository = new ZoneRepository(this, ds);
        try { repository.createTables(); }
        catch (SQLException ex) {
            getLogger().severe("Table creation failed: " + ex.getMessage());
            Bukkit.getPluginManager().disablePlugin(this); return;
        }

        // ── 4. Registry ────────────────────────────────────────────────
        zoneRegistry = new ZoneRegistry(this);
        zoneRegistry.load();

        // ── 5. Engines ─────────────────────────────────────────────────
        protectionEngine = new ProtectionEngine(this);
        regenEngine      = new RegenEngine(this);
        regenEngine.start();

        // ── 6. GUI ─────────────────────────────────────────────────────
        zoneGUI = new ZoneGUI(this);
        Bukkit.getPluginManager().registerEvents(zoneGUI, this);

        // ── 7. Listeners ───────────────────────────────────────────────
        zoneListener = new ZoneListener(this);
        Bukkit.getPluginManager().registerEvents(zoneListener, this);

        // ── 8. Commands ────────────────────────────────────────────────
        zoneCommand = new ZoneCommand(this);
        getCommand("zone").setExecutor(zoneCommand);
        getCommand("zone").setTabCompleter(zoneCommand);
        getCommand("zones").setExecutor(zoneCommand);
        getCommand("zones").setTabCompleter(zoneCommand);

        // Wand listener wired to command (shares selection state)
        Bukkit.getPluginManager().registerEvents(new WandListener(this, zoneCommand), this);

        // ── 9. Public API ──────────────────────────────────────────────
        ZonesAPI api = new ZonesAPI() {
            public Optional<Zone> getPrimaryZone(Location loc)                        { return zoneRegistry.getPrimaryZone(loc); }
            public List<Zone> getZonesAt(Location loc)                                { return zoneRegistry.getZonesAt(loc); }
            public boolean canBreak(Player p, Location loc, org.bukkit.Material mat) { return protectionEngine.canBreak(p, loc, mat, loc.getBlock().getBlockData()); }
            public boolean canPlace(Player p, Location loc, org.bukkit.Material mat) { return protectionEngine.canPlace(p, loc, mat); }
            public boolean isPvpAllowed(Location loc)                                 { return zoneRegistry.getPrimaryZone(loc).map(Zone::isPvpAllowed).orElse(true); }
            public String getFlag(Location loc, ZoneFlag flag)                        { return zoneRegistry.getPrimaryZone(loc).map(z -> z.getFlag(flag)).orElse(flag.getDefaultValue()); }
            public Collection<Zone> getAllZones()                                      { return zoneRegistry.getAll(); }
            public List<Zone> getByType(ZoneType type)                               { return zoneRegistry.getByType(type); }
            public List<Zone> getByWorld(String world)                               { return zoneRegistry.getByWorld(world); }
            public Optional<Zone> getZone(String id)                                 { return zoneRegistry.get(id); }
            public boolean hasBypass(Player p, Location loc)                         { return zoneRegistry.getPrimaryZone(loc).map(z -> protectionEngine.hasBypass(p, z)).orElse(true); }
        };
        Bukkit.getServicesManager().register(ZonesAPI.class, api, this, ServicePriority.Normal);

        // ── 10. Auto-save zones every 10 min ───────────────────────────
        Bukkit.getScheduler().runTaskTimerAsynchronously(this, () ->
            zoneRegistry.getAll().forEach(z -> repository.save(z)), 12000L, 12000L);

        logIntegrations();
        getLogger().info("SB-Zones enabled — " + zoneRegistry.size() + " zones loaded.");
    }

    @Override
    public void onDisable() {
        if (regenEngine  != null) regenEngine.stop();
        if (zoneRegistry != null) zoneRegistry.getAll().forEach(z -> repository.saveSync(z));
        if (repository   != null) repository.shutdown();
        Bukkit.getServicesManager().unregisterAll(this);
        getLogger().info("SB-Zones disabled. All zones saved.");
    }

    private void logIntegrations() {
        getLogger().info("SB-Skills: "      + (Bukkit.getPluginManager().getPlugin("SB-Skills")      != null ? "ACTIVE (skill level requirements)" : "not installed"));
        getLogger().info("SB-Collections: " + (Bukkit.getPluginManager().getPlugin("SB-Collections") != null ? "ACTIVE (collection tier requirements)" : "not installed"));
        getLogger().info("SB-Quests: "      + (Bukkit.getPluginManager().getPlugin("SB-Quests")      != null ? "ACTIVE (zone discover objectives)" : "not installed"));
        getLogger().info("SB-Profiles: "    + (Bukkit.getPluginManager().getPlugin("SB-Profiles")    != null ? "ACTIVE (per-profile requirement checks)" : "not installed"));
    }

    // Accessors
    public ZoneRepository   getRepository()       { return repository; }
    public ZoneRegistry     getZoneRegistry()     { return zoneRegistry; }
    public ProtectionEngine getProtectionEngine() { return protectionEngine; }
    public RegenEngine      getRegenEngine()      { return regenEngine; }
    public ZoneGUI          getZoneGUI()          { return zoneGUI; }
}
