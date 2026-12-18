package com.peropixel.sbislands.model;

/**
 * Build limits applied to one island at its current level and Utility skill.
 *
 * <p>Limits scale automatically — call {@link #forLevel(int, int)} whenever
 * the island levels up or its Utility skill changes.</p>
 *
 * <table border="1">
 *   <caption>Base limits and per-level growth</caption>
 *   <tr><th>Category</th><th>Base</th><th>+per island level</th></tr>
 *   <tr><td>Blocks placed</td><td>5,000</td><td>+500</td></tr>
 *   <tr><td>Entity count</td><td>50</td><td>+5</td></tr>
 *   <tr><td>Hoppers</td><td>10</td><td>+2</td></tr>
 *   <tr><td>Generators</td><td>5</td><td>+1</td></tr>
 *   <tr><td>Storage (chests, etc.)</td><td>30</td><td>+3</td></tr>
 * </table>
 *
 * <p>The Utility skill grants an additional +1% per skill level (capped at
 * level 50, so a max +50%).</p>
 */
public class BuildLimits {

    // ------------------------------------------------------------------
    // Base limits (island level 1)
    // ------------------------------------------------------------------
    private static final int BASE_BLOCKS = 5_000;
    private static final int BASE_ENTITIES = 50;
    private static final int BASE_HOPPERS = 10;
    private static final int BASE_GENERATORS = 5;
    private static final int BASE_STORAGE = 30;

    // ------------------------------------------------------------------
    // Per-level increments
    // ------------------------------------------------------------------
    private static final int BLOCKS_PER_LEVEL = 500;
    private static final int ENTITIES_PER_LEVEL = 5;
    private static final int HOPPERS_PER_LEVEL = 2;
    private static final int GENERATORS_PER_LEVEL = 1;
    private static final int STORAGE_PER_LEVEL = 3;

    private final int maxBlocks;
    private final int maxEntities;
    private final int maxHoppers;
    private final int maxGenerators;
    private final int maxStorage;

    private BuildLimits(int maxBlocks, int maxEntities, int maxHoppers,
                        int maxGenerators, int maxStorage) {
        this.maxBlocks = maxBlocks;
        this.maxEntities = maxEntities;
        this.maxHoppers = maxHoppers;
        this.maxGenerators = maxGenerators;
        this.maxStorage = maxStorage;
    }

    /**
     * Creates limits from raw pre-calculated values (used when trait bonuses
     * have already been applied outside of the normal level/skill formula).
     */
    public static BuildLimits ofRaw(int maxBlocks, int maxEntities, int maxHoppers,
                                    int maxGenerators, int maxStorage) {
        return new BuildLimits(maxBlocks, maxEntities, maxHoppers, maxGenerators, maxStorage);
    }

    /**
     * Computes build limits for an island at the given level and Utility
     * skill level.
     *
     * @param islandLevel  island level (1-based)
     * @param utilityLevel Utility skill level (0–50)
     */
    public static BuildLimits forLevel(int islandLevel, int utilityLevel) {
        double skillBonus = 1.0 + (Math.min(utilityLevel, SkillType.MAX_LEVEL) * 0.01);
        int lvl = Math.max(0, islandLevel - 1); // level 1 → 0 increments

        return new BuildLimits(
                (int) ((BASE_BLOCKS + (long) lvl * BLOCKS_PER_LEVEL) * skillBonus),
                (int) ((BASE_ENTITIES + lvl * ENTITIES_PER_LEVEL) * skillBonus),
                (int) ((BASE_HOPPERS + lvl * HOPPERS_PER_LEVEL) * skillBonus),
                (int) ((BASE_GENERATORS + lvl * GENERATORS_PER_LEVEL) * skillBonus),
                (int) ((BASE_STORAGE + lvl * STORAGE_PER_LEVEL) * skillBonus)
        );
    }

    public int getMaxBlocks() {
        return maxBlocks;
    }

    public int getMaxEntities() {
        return maxEntities;
    }

    public int getMaxHoppers() {
        return maxHoppers;
    }

    public int getMaxGenerators() {
        return maxGenerators;
    }

    public int getMaxStorage() {
        return maxStorage;
    }

    @Override
    public String toString() {
        return "BuildLimits{blocks=" + maxBlocks + ", entities=" + maxEntities +
                ", hoppers=" + maxHoppers + ", generators=" + maxGenerators +
                ", storage=" + maxStorage + '}';
    }
}
