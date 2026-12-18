package com.peropixel.sbsentinel;

import com.peropixel.sbsentinel.alert.AlertManager;
import com.peropixel.sbsentinel.api.SentinelAPI;
import com.peropixel.sbsentinel.commands.SentinelCommand;
import com.peropixel.sbsentinel.core.Confidence;
import com.peropixel.sbsentinel.core.DetectionEngine;
import com.peropixel.sbsentinel.core.ViolationManager;
import com.peropixel.sbsentinel.detection.CheckRegistry;
import com.peropixel.sbsentinel.detection.automation.AutomationPatternCheck;
import com.peropixel.sbsentinel.detection.combat.CombatReachCheck;
import com.peropixel.sbsentinel.detection.combat.CombatTimingCheck;
import com.peropixel.sbsentinel.detection.economy.EconomyValidationCheck;
import com.peropixel.sbsentinel.detection.farming.FarmingRateCheck;
import com.peropixel.sbsentinel.detection.fishing.FishingTimingCheck;
import com.peropixel.sbsentinel.detection.interaction.InteractionDistanceCheck;
import com.peropixel.sbsentinel.detection.inventory.InventoryClickCheck;
import com.peropixel.sbsentinel.detection.mining.MiningRateCheck;
import com.peropixel.sbsentinel.detection.movement.MovementSpeedCheck;
import com.peropixel.sbsentinel.detection.network.LatencyCheck;
import com.peropixel.sbsentinel.evidence.EvidenceManager;
import com.peropixel.sbsentinel.exemption.ExemptionManager;
import com.peropixel.sbsentinel.exemption.ExemptionReason;
import com.peropixel.sbsentinel.integration.Integrations;
import com.peropixel.sbsentinel.listeners.MenuListener;
import com.peropixel.sbsentinel.listeners.SentinelListener;
import com.peropixel.sbsentinel.mitigation.MitigationManager;
import com.peropixel.sbsentinel.player.PlayerState;
import com.peropixel.sbsentinel.player.PlayerTracker;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.util.UUID;

/**
 * SB-Sentinel — Skyblock anti-cheat.
 * Detects and records. SB-Admins punishes.
 */
public final class SBSentinel extends JavaPlugin implements SentinelAPI {

    private FileConfiguration checksConfig;
    private PlayerTracker players;
    private CheckRegistry checks;
    private DetectionEngine engine;
    private ViolationManager violations;
    private EvidenceManager evidence;
    private AlertManager alerts;
    private MitigationManager mitigation;
    private ExemptionManager exemptions;
    private Integrations integrations;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        saveResource("checks.yml", false);
        reloadChecksFile();

        players = new PlayerTracker();
        checks = new CheckRegistry();
        violations = new ViolationManager(this);
        evidence = new EvidenceManager(this);
        alerts = new AlertManager(this);
        mitigation = new MitigationManager(this);
        exemptions = new ExemptionManager();
        integrations = new Integrations(this);
        engine = new DetectionEngine(this);

        checks.register(new MovementSpeedCheck(this));
        checks.register(new CombatReachCheck(this));
        checks.register(new CombatTimingCheck(this));
        checks.register(new InteractionDistanceCheck(this));
        checks.register(new AutomationPatternCheck(this));
        checks.register(new InventoryClickCheck(this));
        checks.register(new MiningRateCheck(this));
        checks.register(new FarmingRateCheck(this));
        checks.register(new FishingTimingCheck(this));
        checks.register(new EconomyValidationCheck(this));
        checks.register(new LatencyCheck(this));

        Bukkit.getPluginManager().registerEvents(new SentinelListener(this), this);
        Bukkit.getPluginManager().registerEvents(new MenuListener(), this);

        SentinelCommand cmd = new SentinelCommand(this);
        var bound = getCommand("sentinel");
        if (bound != null) {
            bound.setExecutor(cmd);
            bound.setTabCompleter(cmd);
        }

        Bukkit.getServicesManager().register(SentinelAPI.class, this, this, ServicePriority.Normal);

        long decay = Math.max(10, getConfig().getLong("violations.decay-interval-seconds", 30)) * 20L;
        Bukkit.getScheduler().runTaskTimer(this, () -> {
            violations.decayAll();
            exemptions.tick();
        }, decay, decay);

        getLogger().info("SB-Sentinel enabled — safe-mode=" + getConfig().getBoolean("safe-mode", true)
            + " auto-punish=" + getConfig().getBoolean("automatic_punishment.enabled", false));
        getLogger().info("Checks: " + checks.all().size()
            + " | SB-Admins: " + (integrations.present("SB-Admins") ? "ACTIVE" : "not installed"));
    }

    @Override
    public void onDisable() {
        if (evidence != null) evidence.save();
        Bukkit.getServicesManager().unregisterAll(this);
        getLogger().info("SB-Sentinel disabled. Evidence flushed.");
    }

    public void reloadAll() {
        reloadConfig();
        reloadChecksFile();
    }

    private void reloadChecksFile() {
        File file = new File(getDataFolder(), "checks.yml");
        if (!file.exists()) saveResource("checks.yml", false);
        checksConfig = YamlConfiguration.loadConfiguration(file);
    }

    public FileConfiguration checksConfig() { return checksConfig; }
    public PlayerTracker players() { return players; }
    public CheckRegistry checks() { return checks; }
    public DetectionEngine engine() { return engine; }
    public ViolationManager violations() { return violations; }
    public EvidenceManager evidence() { return evidence; }
    public AlertManager alerts() { return alerts; }
    public MitigationManager mitigation() { return mitigation; }
    public ExemptionManager exemptions() { return exemptions; }
    public Integrations integrations() { return integrations; }

    @Override public boolean analysisEnabled() { return getConfig().getBoolean("analysis.enabled", true); }
    @Override public PlayerState getPlayerState(UUID uuid) { return players.get(uuid); }
    @Override public int getViolationLevel(UUID uuid) {
        PlayerState s = players.get(uuid);
        return s == null ? 0 : s.violationLevel();
    }
    @Override public Confidence getConfidence(UUID uuid) {
        PlayerState s = players.get(uuid);
        return s == null ? Confidence.NORMAL : s.confidence();
    }
    @Override public boolean isExempt(UUID uuid) { return !exemptions.list(uuid).isEmpty(); }
    @Override public void addExemption(UUID uuid, ExemptionReason reason, long durationMs, String source) {
        exemptions.add(uuid, reason, durationMs, source);
    }
    @Override public void removeExemption(UUID uuid) { exemptions.clear(uuid); }
}
