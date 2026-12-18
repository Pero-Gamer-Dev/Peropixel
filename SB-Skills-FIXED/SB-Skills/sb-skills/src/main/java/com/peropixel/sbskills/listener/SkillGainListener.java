package com.peropixel.sbskills.listener;

import com.peropixel.sbskills.SBSkills;
import com.peropixel.sbskills.model.SkillCategory;
import com.peropixel.sbskills.model.SkillMissionType;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.data.Ageable;
import org.bukkit.entity.Fish;
import org.bukkit.entity.Monster;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.entity.EntityBreedEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.player.PlayerFishEvent;

import java.util.Random;

/**
 * Grants base XP for player actions across all five skills, and feeds
 * progress into the relevant {@link SkillMissionType}s.
 *
 * <p>This listener intentionally keeps XP-granting simple and centralized
 * — path-specific gameplay effects (bonus drops, AOE mining, mutated
 * crops, etc.) live in {@link SkillPerkListener} so this file stays
 * readable.</p>
 */
public class SkillGainListener implements Listener {

    private final SBSkills plugin;
    private final Random random = new Random();

    public SkillGainListener(SBSkills plugin) {
        this.plugin = plugin;
    }

    // ------------------------------------------------------------------
    // Mining / Foraging / Farming — block break
    // ------------------------------------------------------------------

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent event) {
        Player player = event.getPlayer();
        Material type = event.getBlock().getType();

        if (isOre(type)) {
            int xp = plugin.getConfig().getInt("xp.mining.ore-break", 15);
            plugin.getSkillManager().grantXp(player, SkillCategory.MINING, xp);
            if (type.name().contains("IRON")) {
                plugin.getMissionManager().incrementProgress(player, SkillMissionType.MINE_IRON_NO_DEATH, 1);
            }
        } else if (isStoneLike(type)) {
            int xp = plugin.getConfig().getInt("xp.mining.stone-break", 2);
            plugin.getSkillManager().grantXp(player, SkillCategory.MINING, xp);
        } else if (isLog(type)) {
            int xp = plugin.getConfig().getInt("xp.foraging.log-break", 8);
            plugin.getSkillManager().grantXp(player, SkillCategory.FORAGING, xp);
            // Only count "base" log breaks (not every log in a tree) toward
            // the Fell Trees mission — approximate by checking the block
            // below isn't also a log (i.e. this is likely the trunk base).
            if (!isLog(event.getBlock().getRelative(0, -1, 0).getType())) {
                plugin.getMissionManager().incrementProgress(player, SkillMissionType.FELL_TREES, 1);
            }
        } else if (isMatureCrop(event.getBlock())) {
            int xp = plugin.getConfig().getInt("xp.farming.crop-harvest", 5);
            plugin.getSkillManager().grantXp(player, SkillCategory.FARMING, xp);
        }
    }

    // ------------------------------------------------------------------
    // Combat — mob kill
    // ------------------------------------------------------------------

    @EventHandler(priority = EventPriority.MONITOR)
    public void onEntityDeath(EntityDeathEvent event) {
        Player killer = event.getEntity().getKiller();
        if (killer == null) return;
        if (!(event.getEntity() instanceof Monster)) return;

        boolean isBoss = event.getEntity().getMaxHealth() >= 100; // simple boss heuristic
        int xp = isBoss
                ? plugin.getConfig().getInt("xp.combat.boss-kill", 100)
                : plugin.getConfig().getInt("xp.combat.hostile-kill", 20);

        plugin.getSkillManager().grantXp(killer, SkillCategory.COMBAT, xp);
        plugin.getMissionManager().incrementProgress(killer, SkillMissionType.DEFEAT_MOBS_STREAK, 1);
    }

    // ------------------------------------------------------------------
    // Farming — animal breeding
    // ------------------------------------------------------------------

    @EventHandler(priority = EventPriority.MONITOR)
    public void onBreed(EntityBreedEvent event) {
        if (!(event.getBreeder() instanceof Player player)) return;
        int xp = plugin.getConfig().getInt("xp.farming.animal-breed", 10);
        plugin.getSkillManager().grantXp(player, SkillCategory.FARMING, xp);
    }

    // ------------------------------------------------------------------
    // Fishing — catch
    // ------------------------------------------------------------------

    @EventHandler(priority = EventPriority.MONITOR)
    public void onFish(PlayerFishEvent event) {
        if (event.getState() != PlayerFishEvent.State.CAUGHT_FISH) return;
        Player player = event.getPlayer();

        boolean guaranteedTreasure = plugin.getAbilityStateTracker()
                .consumeGuaranteedTreasure(player.getUniqueId());

        boolean isTreasure = guaranteedTreasure
                || (event.getCaught() != null && !(event.getCaught() instanceof Fish) && random.nextDouble() < 0.05);

        int xp = isTreasure
                ? plugin.getConfig().getInt("xp.fishing.treasure-catch", 60)
                : plugin.getConfig().getInt("xp.fishing.normal-catch", 12);

        plugin.getSkillManager().grantXp(player, SkillCategory.FISHING, xp);

        if (isTreasure) {
            plugin.getMissionManager().incrementProgress(player, SkillMissionType.CATCH_TREASURE, 1);
        }
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private boolean isOre(Material mat) {
        return switch (mat) {
            case COAL_ORE, DEEPSLATE_COAL_ORE, IRON_ORE, DEEPSLATE_IRON_ORE,
                    GOLD_ORE, DEEPSLATE_GOLD_ORE, DIAMOND_ORE, DEEPSLATE_DIAMOND_ORE,
                    EMERALD_ORE, DEEPSLATE_EMERALD_ORE, LAPIS_ORE, DEEPSLATE_LAPIS_ORE,
                    REDSTONE_ORE, DEEPSLATE_REDSTONE_ORE, COPPER_ORE, DEEPSLATE_COPPER_ORE,
                    NETHER_GOLD_ORE, NETHER_QUARTZ_ORE, ANCIENT_DEBRIS -> true;
            default -> false;
        };
    }

    private boolean isStoneLike(Material mat) {
        return mat == Material.STONE || mat == Material.COBBLESTONE
                || mat == Material.DEEPSLATE || mat == Material.NETHERRACK
                || mat == Material.ANDESITE || mat == Material.DIORITE || mat == Material.GRANITE;
    }

    private boolean isLog(Material mat) {
        return mat.name().endsWith("_LOG") || mat.name().endsWith("_STEM");
    }

    private boolean isMatureCrop(Block block) {
        if (!(block.getBlockData() instanceof Ageable ageable)) return false;
        return ageable.getAge() >= ageable.getMaximumAge();
    }
}
