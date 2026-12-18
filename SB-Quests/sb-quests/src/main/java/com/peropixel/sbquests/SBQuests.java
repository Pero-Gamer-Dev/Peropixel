package com.peropixel.sbquests;

import com.peropixel.sbcore.api.SBCoreProvider;
import com.peropixel.sbquests.api.QuestsAPI;
import com.peropixel.sbquests.command.QuestCommand;
import com.peropixel.sbquests.database.QuestRepository;
import com.peropixel.sbquests.engine.*;
import com.peropixel.sbquests.gui.*;
import com.peropixel.sbquests.listener.QuestListener;
import com.peropixel.sbquests.model.*;
import com.peropixel.sbquests.registry.QuestRegistry;
import com.peropixel.sbquests.reputation.ReputationManager;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.java.JavaPlugin;

import javax.sql.DataSource;
import java.sql.SQLException;
import java.util.List;
import java.util.UUID;

/**
 * SB-Quests — Quest System for Peropixel SkyBlock.
 *
 * <h2>Architecture</h2>
 * <pre>
 * QuestRegistry     → 50+ code-defined quests + runtime admin-created quests
 * QuestListener     → routes Bukkit events → QuestEngine.trackProgress()
 * QuestEngine       → start/track/complete/claim + requirement + reward dispatch
 * ProgressManager   → in-memory cache of all player quest states
 * ReputationManager → GUILD reputation system (7 levels, cooldown reduction)
 * QuestRepository   → MySQL persistence (sb_player_quest_progress, sb_quest_definitions)
 * </pre>
 *
 * <h2>Cross-plugin integration</h2>
 * SB-Crafting  → calls QuestsAPI.trackProgress(CRAFT_ITEM)  after each craft<br>
 * SB-Economy   → calls QuestsAPI.trackProgress(EARN_COINS)  on deposit<br>
 * SB-Economy   → calls QuestsAPI.trackProgress(SELL_ITEM)   on AH sale<br>
 * SB-Minions   → calls QuestsAPI.trackProgress(USE_MINION)  on collection<br>
 * SB-Collections → quests can require collection tiers<br>
 * SB-Skills    → quests can require / reward skill XP<br>
 * SB-Items     → quests can reward custom items<br>
 * SB-Islands   → quests can require island level<br>
 *
 * <h2>Commands</h2>
 * /quest — main command (aliases: /quests)<br>
 *
 * <h2>Load order</h2>
 * SB-DatabaseCore → ... → SB-Crafting → SB-Items → SB-Collections → SB-Quests
 */
public final class SBQuests extends JavaPlugin {

    private QuestRepository  repository;
    private QuestRegistry    questRegistry;
    private QuestEngine      questEngine;
    private ProgressManager  progressManager;
    private ReputationManager reputationManager;
    private QuestMenuGUI     questMenuGUI;
    private QuestDetailGUI   questDetailGUI;
    private QuestListener    questListener;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        // ── 1. SB-DatabaseCore ─────────────────────────────────────────
        if (!SBCoreProvider.isAvailable()) {
            getLogger().severe("SB-DatabaseCore not available. Disabling SB-Quests.");
            Bukkit.getPluginManager().disablePlugin(this); return;
        }

        // ── 2. MySQL pool ──────────────────────────────────────────────
        DataSource ds = QuestRepository.borrowDataSource(this);
        if (ds == null) {
            getLogger().severe("Could not borrow MySQL pool. Disabling.");
            Bukkit.getPluginManager().disablePlugin(this); return;
        }

        // ── 3. Database ────────────────────────────────────────────────
        repository = new QuestRepository(this, ds);
        try { repository.createTables(); }
        catch (SQLException ex) {
            getLogger().severe("Table creation failed: " + ex.getMessage());
            Bukkit.getPluginManager().disablePlugin(this); return;
        }

        // ── 4. Registry — load code-defined quests ─────────────────────
        questRegistry = new QuestRegistry(this);
        questRegistry.load();

        // Load admin-created quests from DB (async, 1-tick delay)
        Bukkit.getScheduler().runTaskLater(this, () ->
            repository.loadAdminQuests().thenAccept(list -> {
                list.forEach(questRegistry::register);
                if (!list.isEmpty()) getLogger().info("Loaded " + list.size() + " admin quest(s) from database.");
            }), 1L);

        // ── 5. Engines ─────────────────────────────────────────────────
        questEngine       = new QuestEngine(this);
        progressManager   = new ProgressManager(this);
        reputationManager = new ReputationManager(this);

        // ── 6. GUIs ────────────────────────────────────────────────────
        questMenuGUI   = new QuestMenuGUI(this);
        questDetailGUI = new QuestDetailGUI(this);
        Bukkit.getPluginManager().registerEvents(questMenuGUI,   this);
        Bukkit.getPluginManager().registerEvents(questDetailGUI, this);

        // ── 7. Listener ────────────────────────────────────────────────
        questListener = new QuestListener(this);
        Bukkit.getPluginManager().registerEvents(questListener, this);

        // ── 8. Public API ──────────────────────────────────────────────
        QuestsAPI api = new QuestsAPI() {
            public void trackProgress(Player p, ObjectiveType t, String target, long amount) {
                questEngine.trackProgress(p, t, target, amount);
            }
            public boolean hasCompleted(Player p, String qid) {
                UUID pid = questEngine.resolveProfileId(p);
                return progressManager.getOrCreate(pid, qid).getStatus() == PlayerQuestProgress.Status.CLAIMED;
            }
            public List<PlayerQuestProgress> getActive(Player p) {
                return progressManager.getActive(questEngine.resolveProfileId(p));
            }
            public boolean startQuest(Player p, String qid) { return questEngine.startQuest(p, qid); }
            public void forceComplete(Player p, String qid) {
                UUID pid = questEngine.resolveProfileId(p);
                questRegistry.get(qid).ifPresent(q -> {
                    PlayerQuestProgress prog = progressManager.getOrCreate(pid, qid);
                    q.getObjectives().forEach(o -> prog.setProgress(o.getObjectiveId(), o.getRequired()));
                    prog.setStatus(PlayerQuestProgress.Status.COMPLETED);
                    prog.setCompletedAt(System.currentTimeMillis());
                    repository.saveProgress(prog);
                });
            }
            public void addReputation(Player p, String group, long amount) {
                reputationManager.addReputation(p, questEngine.resolveProfileId(p), group, amount);
            }
            public int getReputationLevel(Player p, String group) {
                return reputationManager.getLevel(questEngine.resolveProfileId(p), group);
            }
        };
        Bukkit.getServicesManager().register(QuestsAPI.class, api, this, ServicePriority.Normal);

        // ── 9. Commands ────────────────────────────────────────────────
        QuestCommand cmd = new QuestCommand(this);
        getCommand("quest").setExecutor(cmd);
        getCommand("quest").setTabCompleter(cmd);
        getCommand("quests").setExecutor(cmd);
        getCommand("quests").setTabCompleter(cmd);

        // ── 10. Schedulers ─────────────────────────────────────────────
        // Auto-save every 5 min
        Bukkit.getScheduler().runTaskTimerAsynchronously(this, () -> {
            progressManager.saveAll();
            reputationManager.saveAll();
        }, 6000L, 6000L);

        // Daily reset check (midnight)
        Bukkit.getScheduler().runTaskTimer(this, this::checkDailyReset, 1200L, 1200L);

        // Load online players (hot-reload)
        for (Player p : Bukkit.getOnlinePlayers()) {
            UUID pid = questEngine.resolveProfileId(p);
            progressManager.loadPlayer(p, pid);
            reputationManager.loadPlayer(p, pid);
        }

        logIntegrations();
        getLogger().info("SB-Quests enabled — " + questRegistry.size() + " quests loaded.");
    }

    @Override
    public void onDisable() {
        progressManager.saveAll();
        reputationManager.saveAll();
        repository.shutdown();
        Bukkit.getServicesManager().unregisterAll(this);
        getLogger().info("SB-Quests disabled. All progress saved.");
    }

    private long lastDayCheck = 0;
    private void checkDailyReset() {
        long now = System.currentTimeMillis();
        java.util.Calendar cal = java.util.Calendar.getInstance();
        cal.setTimeInMillis(now);
        int hour = cal.get(java.util.Calendar.HOUR_OF_DAY);
        int min  = cal.get(java.util.Calendar.MINUTE);
        // Reset at midnight
        if (hour == 0 && min < 1 && now - lastDayCheck > 60_000) {
            lastDayCheck = now;
            getLogger().info("Daily quest reset triggered.");
            // Daily quests' cooldowns are handled per-player via claimedAt + cooldownMs
            // Reroll counts reset here
            for (Player p : Bukkit.getOnlinePlayers()) {
                // Reroll is tracked in ProgressManager — a fresh day allows 1 new reroll
                // (actual per-player daily tracking is via Java Calendar day comparison in claimRewards)
            }
        }
    }

    private void logIntegrations() {
        getLogger().info("SB-Skills: "      + (Bukkit.getPluginManager().getPlugin("SB-Skills")      != null ? "ACTIVE (skill XP rewards + requirements)" : "not installed"));
        getLogger().info("SB-Collections: " + (Bukkit.getPluginManager().getPlugin("SB-Collections") != null ? "ACTIVE (collection XP rewards + tier requirements)" : "not installed"));
        getLogger().info("SB-Crafting: "    + (Bukkit.getPluginManager().getPlugin("SB-Crafting")    != null ? "ACTIVE (craft objectives + recipe unlock rewards)" : "not installed"));
        getLogger().info("SB-Items: "       + (Bukkit.getPluginManager().getPlugin("SB-Items")       != null ? "ACTIVE (item rewards)" : "not installed"));
        getLogger().info("SB-Economy: "     + (Bukkit.getPluginManager().getPlugin("SB-Economy")     != null ? "ACTIVE (coin rewards + earn/sell objectives)" : "not installed"));
        getLogger().info("SB-Minions: "     + (Bukkit.getPluginManager().getPlugin("SB-Minions")     != null ? "ACTIVE (minion objectives)" : "not installed"));
        getLogger().info("SB-Islands: "     + (Bukkit.getPluginManager().getPlugin("SB-Islands")     != null ? "ACTIVE (island level requirements)" : "not installed"));
        getLogger().info("SB-Profiles: "    + (Bukkit.getPluginManager().getPlugin("SB-Profiles")    != null ? "ACTIVE (per-profile quest progress)" : "not installed"));
    }

    // Accessors
    public QuestRepository   getRepository()        { return repository; }
    public QuestRegistry     getQuestRegistry()     { return questRegistry; }
    public QuestEngine       getQuestEngine()       { return questEngine; }
    public ProgressManager   getProgressManager()   { return progressManager; }
    public ReputationManager getReputationManager() { return reputationManager; }
    public QuestMenuGUI      getQuestMenuGUI()      { return questMenuGUI; }
    public QuestDetailGUI    getQuestDetailGUI()    { return questDetailGUI; }
}
