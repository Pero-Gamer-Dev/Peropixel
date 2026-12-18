package com.peropixel.sbminions.engine;

import com.peropixel.sbislands.api.SBIslandsProvider;
import com.peropixel.sbminions.SBMinions;
import com.peropixel.sbminions.brain.MinionBrain.EnvironmentContext;
import com.peropixel.sbminions.model.MinionCategory;
import com.peropixel.sbminions.model.MinionInstance;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;

import java.util.UUID;

/**
 * Builds an {@link EnvironmentContext} snapshot for a minion each brain cycle.
 * Reads island trait bonuses, biome, Y-level, and SB-Skills efficiency.
 */
public class EnvironmentAnalyzer {

    private final SBMinions plugin;

    public EnvironmentAnalyzer(SBMinions plugin) {
        this.plugin = plugin;
    }

    public EnvironmentContext build(MinionInstance minion) {
        UUID ownerUuid    = minion.getOwnerUuid();
        boolean online    = Bukkit.getPlayer(ownerUuid) != null;
        double envMult    = computeEnvironmentMultiplier(minion);
        double skillBonus = computeSkillBonus(minion, ownerUuid);
        double islandBonus = computeIslandLevelBonus(ownerUuid);
        return new EnvironmentContext(online, envMult, skillBonus, islandBonus);
    }

    private double computeEnvironmentMultiplier(MinionInstance minion) {
        double mult = 1.0;
        MinionCategory cat = minion.getType().getCategory();

        if (SBIslandsProvider.isAvailable()) {
            String traitKey = SBIslandsProvider.get().getIslandTraitKey(minion.getOwnerUuid());
            if (traitKey != null) {
                if (traitKey.equals("FARMING_BOOST")  && cat == MinionCategory.FARMING)  mult += 0.30;
                if (traitKey.equals("MINING_HASTE")   && cat == MinionCategory.MINING)   mult += 0.20;
                if (traitKey.equals("AGGRESSIVE_MOBS")&& cat == MinionCategory.COMBAT)   mult += 0.20;
                if (traitKey.equals("LUCKY_DROPS"))                                       mult += 0.10;
            }
        }

        World world = Bukkit.getWorld(minion.getWorldName());
        if (world != null) {
            if (cat == MinionCategory.MINING && minion.getBlockY() < 40) mult += 0.15;

            String biome = world.getBiome(new Location(world,
                    minion.getBlockX(), minion.getBlockY(), minion.getBlockZ())).name();

            if (cat == MinionCategory.FARMING) {
                if (isWarm(biome))  mult += 0.10;
                if (isCold(biome))  mult -= 0.20;
            }
            if (cat == MinionCategory.FORAGING && biome.contains("JUNGLE")) mult += 0.15;

            if (cat == MinionCategory.FISHING) {
                Location check = new Location(world,
                        minion.getBlockX() + 1, minion.getBlockY(), minion.getBlockZ());
                if (check.getBlock().getType() == org.bukkit.Material.WATER) mult += 0.10;
            }
        }

        return Math.max(0.5, Math.min(2.0, mult));
    }

    private boolean isWarm(String b) {
        return b.contains("JUNGLE") || b.contains("DESERT") || b.contains("SAVANNA") || b.contains("BADLANDS");
    }

    private boolean isCold(String b) {
        return b.contains("SNOW") || b.contains("ICE") || b.contains("FROZEN");
    }

    private double computeSkillBonus(MinionInstance minion, UUID ownerUuid) {
        try {
            var skillsPlugin = (com.peropixel.sbskills.SBSkills)
                    Bukkit.getPluginManager().getPlugin("SB-Skills");
            if (skillsPlugin == null) return 0.0;
            Player player = Bukkit.getPlayer(ownerUuid);
            if (player == null) return 0.0;

            com.peropixel.sbskills.model.SkillCategory cat = switch (minion.getType().getCategory()) {
                case MINING   -> com.peropixel.sbskills.model.SkillCategory.MINING;
                case FARMING  -> com.peropixel.sbskills.model.SkillCategory.FARMING;
                case COMBAT   -> com.peropixel.sbskills.model.SkillCategory.COMBAT;
                case FORAGING -> com.peropixel.sbskills.model.SkillCategory.FORAGING;
                case FISHING  -> com.peropixel.sbskills.model.SkillCategory.FISHING;
            };
            int level = skillsPlugin.getSkillManager().getProfile(player).getLevel(cat);
            return Math.min(0.25, level * 0.005);
        } catch (Exception ex) { return 0.0; }
    }

    private double computeIslandLevelBonus(UUID ownerUuid) {
        if (!SBIslandsProvider.isAvailable()) return 0.0;
        int level = SBIslandsProvider.get().getIslandLevel(ownerUuid);
        return Math.min(0.15, level * 0.003);
    }
}
