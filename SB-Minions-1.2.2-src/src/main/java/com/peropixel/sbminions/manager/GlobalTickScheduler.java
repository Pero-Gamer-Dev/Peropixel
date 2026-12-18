package com.peropixel.sbminions.manager;

import com.peropixel.sbminions.SBMinions;
import com.peropixel.sbminions.api.MinionEventSystem;
import com.peropixel.sbminions.brain.MinionBrain;
import com.peropixel.sbminions.engine.EnvironmentAnalyzer;
import com.peropixel.sbminions.engine.ProductionPipeline;
import com.peropixel.sbminions.engine.TaskEngine;
import com.peropixel.sbminions.model.EnergyState;
import com.peropixel.sbminions.model.MinionInstance;
import com.peropixel.sbminions.model.MinionUpgradeModule;
import com.peropixel.sbminions.model.TaskResult;
import org.bukkit.Bukkit;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * The heart of the Minion Engine. Runs on a repeating timer, collects all
 * minions due for a tick, processes them in batches, and hands results to
 * the production pipeline.
 *
 * <h2>Performance strategy</h2>
 * <ul>
 *   <li>Scheduler runs every {@code minions.global-tick-interval-seconds}</li>
 *   <li>Only minions where {@code isDueForTick()} returns true are processed</li>
 *   <li>Processing is done in {@code batch-size} chunks per server tick to
 *       avoid lag spikes — each batch is scheduled one tick apart</li>
 *   <li>DB saves are fire-and-forget async; only dirty minions are saved</li>
 *   <li>Minions owned by offline players run at 50% speed (configurable)</li>
 * </ul>
 */
public class GlobalTickScheduler {

    private final SBMinions          plugin;
    private final MinionManager      minionManager;
    private final TaskEngine         taskEngine;
    private final ProductionPipeline pipeline;
    private final EnvironmentAnalyzer envAnalyzer;

    private BukkitTask schedulerTask;

    private final int energyMax;
    private final int baseEnergyPerAction;
    private final double offlineMultiplier;
    private final int batchSize;

    public GlobalTickScheduler(SBMinions plugin, MinionManager minionManager) {
        this.plugin        = plugin;
        this.minionManager = minionManager;
        this.taskEngine    = new TaskEngine();
        this.pipeline      = new ProductionPipeline(plugin);
        this.envAnalyzer   = new EnvironmentAnalyzer(plugin);

        this.energyMax         = plugin.getConfig().getInt("minions.energy.max", 1000);
        this.baseEnergyPerAction = plugin.getConfig().getInt("minions.energy.per-action-base", 10);
        this.offlineMultiplier = plugin.getConfig().getDouble("minions.offline-speed-multiplier", 0.5);
        this.batchSize         = plugin.getConfig().getInt("minions.batch-size", 50);
    }

    // ------------------------------------------------------------------
    // Start / stop
    // ------------------------------------------------------------------

    public void start() {
        long intervalTicks = plugin.getConfig()
                .getLong("minions.global-tick-interval-seconds", 4) * 20L;

        schedulerTask = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            // Collect all minions due for a tick this cycle
            List<MinionInstance> due = new ArrayList<>();
            for (MinionInstance m : minionManager.getCache().values()) {
                if (m.isDueForTick()) due.add(m);
            }

            // Process in batches, one batch per server tick
            int totalBatches = (int) Math.ceil(due.size() / (double) batchSize);
            for (int batch = 0; batch < totalBatches; batch++) {
                final int from = batch * batchSize;
                final int to   = Math.min(from + batchSize, due.size());
                final List<MinionInstance> chunk = due.subList(from, to);
                // Stagger batches by 1 tick each to smooth server load
                Bukkit.getScheduler().runTaskLater(plugin,
                        () -> processBatch(chunk), batch);
            }
        }, 20L, intervalTicks);

        plugin.getLogger().info("Global minion tick scheduler started.");
    }

    public void stop() {
        if (schedulerTask != null) schedulerTask.cancel();
    }

    // ------------------------------------------------------------------
    // Batch processing
    // ------------------------------------------------------------------

    private final java.util.Set<String> warned = java.util.concurrent.ConcurrentHashMap.newKeySet();

    private void processBatch(List<MinionInstance> minions) {
        for (MinionInstance minion : minions) {
            try {
                tickMinion(minion);
            } catch (Exception ex) {
                String id = minion.getMinionId();
                if (warned.add(id)) {
                    plugin.getLogger().warning("Error ticking minion " + id + ": " + ex.getMessage());
                }
            }
        }
    }

    private void tickMinion(MinionInstance minion) {
        if (minion == null || minion.getWorldName() == null) return;
        org.bukkit.World world = org.bukkit.Bukkit.getWorld(minion.getWorldName());
        if (world == null) return; // world not loaded

        // Build environment context
        MinionBrain.EnvironmentContext ctx = envAnalyzer.build(minion);

        // Build (or rebuild) the brain for this cycle
        MinionBrain brain = new MinionBrain(minion);

        // Schedule next tick FIRST so it's correct even if processing takes time
        long intervalMs = brain.computeEffectiveIntervalMs(ctx, ctx.ownerOnline(), offlineMultiplier);
        minion.scheduleNextTick(intervalMs);

        // Decide action
        MinionBrain.Action action = brain.decide(ctx);

        TaskResult result = switch (action) {
            case PRODUCE  -> taskEngine.executeProduction(minion, ctx, energyMax, baseEnergyPerAction);
            case COMPRESS -> taskEngine.executeCompress(minion, baseEnergyPerAction);
            case SLEEP    -> null; // no-op
            case RECHARGE -> null; // future
        };

        if (result == null) return;

        // Check for energy-empty transition
        boolean wasEmpty = minion.getEnergyState() == EnergyState.EMPTY;

        if (result.isSuccess()) {
            // Route output through production pipeline
            pipeline.process(minion, result);

            // Fire produce event
            Bukkit.getPluginManager().callEvent(
                    new MinionEventSystem.MinionProduceEvent(minion, result));

            // Check storage-full event
            if (minion.getStorage().isFull()
                    && !minion.hasModule(MinionUpgradeModule.AUTO_SELL_MODULE)) {
                Bukkit.getPluginManager().callEvent(
                        new MinionEventSystem.MinionStorageFullEvent(minion));
            }

            // Grant XP to SB-Skills asynchronously
            if (result.getXpGained() > 0) {
                grantSkillXp(minion, result.getXpGained());
            }
        }

        // Fire energy-empty event once
        if (!wasEmpty && minion.getEnergyState() == EnergyState.EMPTY) {
            Bukkit.getPluginManager().callEvent(
                    new MinionEventSystem.MinionEnergyEmptyEvent(minion));
            notifyOwnerEnergyEmpty(minion);
        }

        // Async save if dirty
        if (minion.isDirty()) {
            plugin.getMinionRepository().save(minion);
        }
    }

    // ------------------------------------------------------------------
    // Cross-plugin hooks
    // ------------------------------------------------------------------

    private void grantSkillXp(MinionInstance minion, int xp) {
        try {
            var skillsPlugin = (com.peropixel.sbskills.SBSkills)
                    Bukkit.getPluginManager().getPlugin("SB-Skills");
            if (skillsPlugin == null) return;

            org.bukkit.entity.Player owner = Bukkit.getPlayer(minion.getOwnerUuid());
            if (owner == null) return; // offline — skip for now

            com.peropixel.sbskills.model.SkillCategory cat = switch (minion.getType().getCategory()) {
                case MINING   -> com.peropixel.sbskills.model.SkillCategory.MINING;
                case FARMING  -> com.peropixel.sbskills.model.SkillCategory.FARMING;
                case COMBAT   -> com.peropixel.sbskills.model.SkillCategory.COMBAT;
                case FORAGING -> com.peropixel.sbskills.model.SkillCategory.FORAGING;
                case FISHING  -> com.peropixel.sbskills.model.SkillCategory.FISHING;
            };
            skillsPlugin.getSkillManager().grantXp(owner, cat, xp);
        } catch (Exception ignored) {}
    }

    private void notifyOwnerEnergyEmpty(MinionInstance minion) {
        org.bukkit.entity.Player owner = Bukkit.getPlayer(minion.getOwnerUuid());
        if (owner != null) {
            owner.sendMessage(com.peropixel.sbminions.util.Lang.PREFIX
                    + "§cYour §e" + minion.getType().getDisplayName()
                    + " §chas run out of energy! Right-click it to recharge.");
        }
    }
}
