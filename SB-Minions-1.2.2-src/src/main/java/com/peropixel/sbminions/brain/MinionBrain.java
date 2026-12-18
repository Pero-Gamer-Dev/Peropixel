package com.peropixel.sbminions.brain;

import com.peropixel.sbminions.model.BehaviorMode;
import com.peropixel.sbminions.model.EnergyState;
import com.peropixel.sbminions.model.MinionInstance;
import com.peropixel.sbminions.model.MinionUpgradeModule;

/**
 * The AI decision engine for one {@link MinionInstance}.
 *
 * <h2>State machine</h2>
 * <pre>
 * IDLE ──► SCANNING ──► EVALUATING ──► DECIDING ──► EXECUTING ──► IDLE
 *                                         │
 *                                    (no energy)
 *                                         ▼
 *                                      SLEEPING
 * </pre>
 */
public class MinionBrain {

    public enum Action { PRODUCE, COMPRESS, SLEEP, RECHARGE }

    public record EnvironmentContext(
            boolean ownerOnline,
            double environmentMultiplier,
            double skillEfficiencyBonus,
            double islandLevelBonus
    ) {}

    private final MinionInstance minion;
    private int actionCount = 0;

    public MinionBrain(MinionInstance minion) {
        this.minion = minion;
    }

    public Action decide(EnvironmentContext ctx) {
        if (minion.getEnergyState() == EnergyState.EMPTY) return Action.SLEEP;
        if (minion.getStorage().isFull() && !minion.hasModule(MinionUpgradeModule.AUTO_SELL_MODULE))
            return Action.SLEEP;

        BehaviorMode mode = minion.getBehaviorMode();
        if (mode == BehaviorMode.SPEED && minion.getEnergy() < 100) return Action.SLEEP;

        if (minion.hasModule(MinionUpgradeModule.COMPACTOR)
                && minion.getStorage().getTotalStacks() >= minion.getStorage().getMaxStacks() * 0.60) {
            actionCount++;
            applyAdaptiveLearning();
            return Action.COMPRESS;
        }

        actionCount++;
        applyAdaptiveLearning();
        return Action.PRODUCE;
    }

    public long computeEffectiveIntervalMs(EnvironmentContext ctx, boolean ownerOnline,
                                           double offlineMultiplier) {
        int baseSeconds = minion.getType().getTickIntervalForTier(minion.getTier());

        double multiplier = minion.getBehaviorMode().getSpeedMultiplier()
                * minion.getEnergyState().getSpeedMultiplier()
                / minion.getIntelligenceMultiplier();

        if (minion.hasModule(MinionUpgradeModule.SPEED_MODULE)) multiplier *= 0.85;

        double efficiencyFactor = 1.0 - Math.min(0.50, ctx.skillEfficiencyBonus() + ctx.islandLevelBonus());
        multiplier *= Math.max(0.30, efficiencyFactor * ctx.environmentMultiplier());

        if (!ownerOnline) multiplier *= offlineMultiplier;

        return Math.max(500L, (long)(baseSeconds * 1000L * multiplier));
    }

    private void applyAdaptiveLearning() {
        if (minion.getIntelligence() >= 100) return;
        double rate = minion.hasModule(MinionUpgradeModule.AI_ENHANCEMENT) ? 0.004 : 0.002;
        if (Math.random() < rate) minion.addIntelligence(1);
    }

    public int getActionCount() { return actionCount; }
}
