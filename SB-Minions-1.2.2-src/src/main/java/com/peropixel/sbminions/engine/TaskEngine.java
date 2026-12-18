package com.peropixel.sbminions.engine;

import com.peropixel.sbminions.brain.MinionBrain;
import com.peropixel.sbminions.model.BehaviorMode;
import com.peropixel.sbminions.model.EnergyState;
import com.peropixel.sbminions.model.MinionInstance;
import com.peropixel.sbminions.model.MinionType;
import com.peropixel.sbminions.model.MinionUpgradeModule;
import com.peropixel.sbminions.model.TaskResult;
import org.bukkit.Material;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Random;

/**
 * Executes the action chosen by {@link MinionBrain} and returns a
 * {@link TaskResult} for the {@link ProductionPipeline} to process.
 */
public class TaskEngine {

    private final Random random = new Random();

    public TaskResult executeProduction(MinionInstance minion,
                                        MinionBrain.EnvironmentContext ctx,
                                        int energyMax, int baseEnergyPerAction) {
        if (minion.getEnergyState() == EnergyState.EMPTY) return TaskResult.noEnergy();

        MinionType type = minion.getType();
        Map<Material, Integer> drops = new LinkedHashMap<>();

        int quantity = computeBaseQuantity(minion, type);

        if (minion.hasModule(MinionUpgradeModule.FORTUNE_MODULE))
            quantity += random.nextInt((int) MinionUpgradeModule.FORTUNE_MODULE.getEffectValue() + 1);

        if (minion.hasModule(MinionUpgradeModule.LUCK_MODULE)
                && random.nextDouble() < MinionUpgradeModule.LUCK_MODULE.getEffectValue())
            quantity *= 2;

        if (minion.getBehaviorMode() == BehaviorMode.TARGETED)
            quantity = (int) Math.ceil(quantity * 1.10);

        double envMult = Math.max(0.5, ctx.environmentMultiplier());
        quantity = Math.max(1, (int) Math.round(quantity * envMult));

        drops.put(type.getPrimaryDrop(), quantity);

        if (minion.getBehaviorMode() != BehaviorMode.PROFIT
                && minion.getBehaviorMode() != BehaviorMode.TARGETED) {
            addSecondaryDrops(minion, type, drops);
        }

        double energyMult = minion.getBehaviorMode().getEnergyMultiplier()
                * minion.getEnergyState().getDrainMultiplier();
        int energyCost = (int) Math.round(baseEnergyPerAction * energyMult);
        minion.consumeEnergy(energyCost);

        double xpMult = 1.0 + (minion.getLevel() * 0.01)
                + (minion.getIntelligence() * 0.002)
                + ctx.skillEfficiencyBonus();
        int xp = (int) Math.round(type.getBaseXpPerAction() * xpMult);

        return TaskResult.success(drops, xp, energyCost);
    }

    public TaskResult executeCompress(MinionInstance minion, int baseEnergyPerAction) {
        if (!minion.hasModule(MinionUpgradeModule.COMPACTOR))
            return TaskResult.failure("No compactor installed", 0);
        minion.getStorage().compress();
        int energyCost = Math.max(1, baseEnergyPerAction / 4);
        minion.consumeEnergy(energyCost);
        return TaskResult.success(Map.of(), 0, energyCost);
    }

    private int computeBaseQuantity(MinionInstance minion, MinionType type) {
        double q = 1.0;
        q += (minion.getTier() - 1) * 0.10;
        q += (minion.getLevel() - 1) * 0.005;
        q += minion.getIntelligence() * 0.002;
        return Math.max(1, (int) Math.round(q));
    }

    private void addSecondaryDrops(MinionInstance minion, MinionType type,
                                   Map<Material, Integer> drops) {
        // Inferno special tables (2x base speed already via low tick interval)
        if (type.isInferno()) {
            addInfernoDrops(type, drops);
            return;
        }
        switch (type.getCategory()) {
            case MINING   -> { if (isStoneType(type) && random.nextDouble() < 0.05) drops.merge(Material.FLINT, 1, Integer::sum); }
            case FARMING  -> { Material seed = seedFor(type); if (seed != null && random.nextDouble() < 0.10) drops.merge(seed, 1, Integer::sum); }
            case COMBAT   -> { if (random.nextDouble() < 0.05) drops.merge(Material.EXPERIENCE_BOTTLE, 1, Integer::sum); }
            case FORAGING -> { Material sapling = saplingFor(type); if (sapling != null && random.nextDouble() < 0.08) drops.merge(sapling, 1, Integer::sum); }
            case FISHING  -> { if (random.nextDouble() < 0.15) drops.merge(Material.BOOK, 1, Integer::sum); }
        }
    }

    /** Inferno minion special outputs. Rare items use high-value materials as stand-ins for SB-Items ids. */
    private void addInfernoDrops(MinionType type, Map<Material, Integer> drops) {
        switch (type) {
            case FIRESTORM -> {
                // common: blaze rod already primary; rare hyper blaze rod / flame armor pieces
                if (random.nextDouble() < 0.08) drops.merge(Material.BLAZE_ROD, 2, Integer::sum); // hyper blaze rod proxy (2x value via coin)
                if (random.nextDouble() < 0.03) drops.merge(Material.NETHERITE_HELMET, 1, Integer::sum); // flame armor proxy
                if (random.nextDouble() < 0.03) drops.merge(Material.NETHERITE_CHESTPLATE, 1, Integer::sum);
            }
            case FORESTRY -> {
                // all foraging logs + enchanted wood
                for (Material m : new Material[]{Material.OAK_LOG, Material.SPRUCE_LOG, Material.BIRCH_LOG,
                        Material.DARK_OAK_LOG, Material.ACACIA_LOG, Material.JUNGLE_LOG}) {
                    if (random.nextDouble() < 0.25) drops.merge(m, 1 + random.nextInt(2), Integer::sum);
                }
                if (random.nextDouble() < 0.10) drops.merge(Material.STRIPPED_OAK_LOG, 1, Integer::sum); // enchanted wood proxy
            }
            case DRILLBLASTER -> {
                drops.merge(Material.COAL_BLOCK, 1, Integer::sum);
                if (random.nextDouble() < 0.40) drops.merge(Material.IRON_BLOCK, 1, Integer::sum);
                if (random.nextDouble() < 0.25) drops.merge(Material.GOLD_BLOCK, 1, Integer::sum);
                if (random.nextDouble() < 0.10) drops.merge(Material.DIAMOND_BLOCK, 1, Integer::sum);
                if (random.nextDouble() < 0.04) drops.merge(Material.IRON_PICKAXE, 1, Integer::sum); // iron drill proxy
            }
            case FISHERCLOD -> {
                for (Material m : new Material[]{Material.COD, Material.SALMON, Material.TROPICAL_FISH, Material.PUFFERFISH}) {
                    if (random.nextDouble() < 0.35) drops.merge(m, 1 + random.nextInt(2), Integer::sum);
                }
            }
            default -> {}
        }
    }

    private boolean isStoneType(MinionType type) {
        return type == MinionType.COBBLESTONE || type == MinionType.SAND
                || type == MinionType.END_STONE || type == MinionType.OBSIDIAN;
    }

    private Material seedFor(MinionType type) {
        return switch (type) {
            case WHEAT   -> Material.WHEAT_SEEDS;
            case CARROT  -> Material.CARROT;
            case POTATO  -> Material.POTATO;
            case MELON   -> Material.MELON_SEEDS;
            case PUMPKIN -> Material.PUMPKIN_SEEDS;
            default      -> null;
        };
    }

    private Material saplingFor(MinionType type) {
        return switch (type) {
            case OAK         -> Material.OAK_SAPLING;
            case SPRUCE      -> Material.SPRUCE_SAPLING;
            case BIRCH       -> Material.BIRCH_SAPLING;
            case DARK_OAK    -> Material.DARK_OAK_SAPLING;
            case ACACIA      -> Material.ACACIA_SAPLING;
            case JUNGLE_WOOD -> Material.JUNGLE_SAPLING;
            default          -> null;
        };
    }
}
