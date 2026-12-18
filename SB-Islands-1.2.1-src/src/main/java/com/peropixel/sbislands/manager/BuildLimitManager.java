package com.peropixel.sbislands.manager;

import com.peropixel.sbcore.api.IslandData;
import com.peropixel.sbislands.SBIslands;
import com.peropixel.sbislands.model.BuildLimits;
import com.peropixel.sbislands.model.IslandProfile;
import com.peropixel.sbislands.model.SkillType;
import com.peropixel.sbislands.util.Lang;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;

import java.util.Set;
import java.util.UUID;

/**
 * Enforces per-island build limits. Limits scale with island level and
 * Utility skill, with an extra boost from the {@code GENEROUS_SPAWNS} trait.
 *
 * <p>Every method that can reject a placement sends feedback to the player
 * and returns {@code false}. Listeners should cancel the event on
 * {@code false}.</p>
 */
public class BuildLimitManager {

    private final SBIslands plugin;
    private final IslandManager islandManager;
    private final TraitManager traitManager;
    private final SkillManager skillManager;

    private static final Set<Material> STORAGE_MATERIALS = Set.of(
            Material.CHEST, Material.TRAPPED_CHEST, Material.BARREL,
            Material.SHULKER_BOX, Material.ENDER_CHEST
    );

    public BuildLimitManager(SBIslands plugin, IslandManager islandManager,
                             TraitManager traitManager, SkillManager skillManager) {
        this.plugin = plugin;
        this.islandManager = islandManager;
        this.traitManager = traitManager;
        this.skillManager = skillManager;
    }

    // ------------------------------------------------------------------
    // Effective limits
    // ------------------------------------------------------------------

    public BuildLimits getLimitsFor(UUID playerUuid) {
        IslandProfile profile = islandManager.getProfileForPlayer(playerUuid);
        if (profile == null) return BuildLimits.forLevel(1, 0);

        int islandLevel = profile.getIslandLevel();
        int utilityLevel = skillManager.getSkillLevel(playerUuid, SkillType.UTILITY);
        BuildLimits base = BuildLimits.forLevel(islandLevel, utilityLevel);

        double traitBonus = traitManager.getBuildLimitBonus(playerUuid);
        if (traitBonus == 1.0) return base;

        return BuildLimits.ofRaw(
                (int) (base.getMaxBlocks() * traitBonus),
                (int) (base.getMaxEntities() * traitBonus),
                (int) (base.getMaxHoppers() * traitBonus),
                (int) (base.getMaxGenerators() * traitBonus),
                (int) (base.getMaxStorage() * traitBonus)
        );
    }

    // ------------------------------------------------------------------
    // Block placement checks
    // ------------------------------------------------------------------

    public boolean canPlace(Player player, Block block) {
        IslandData island = islandManager.getIslandDataForPlayer(player.getUniqueId());
        if (island == null) return true;

        IslandProfile profile = IslandProfile.from(island);
        BuildLimits limits = getLimitsFor(player.getUniqueId());

        if (block.getType() == Material.HOPPER) {
            if (profile.getHopperCount() >= limits.getMaxHoppers()) {
                player.sendMessage(Lang.LIMIT_HOPPERS.replace("{max}", String.valueOf(limits.getMaxHoppers())));
                return false;
            }
        }

        if (STORAGE_MATERIALS.contains(block.getType())) {
            if (profile.getStorageCount() >= limits.getMaxStorage()) {
                player.sendMessage(Lang.LIMIT_STORAGE.replace("{max}", String.valueOf(limits.getMaxStorage())));
                return false;
            }
        }

        if (profile.getBlockCount() >= limits.getMaxBlocks()) {
            player.sendMessage(Lang.LIMIT_BLOCKS.replace("{max}", String.valueOf(limits.getMaxBlocks())));
            return false;
        }

        return true;
    }

    // ------------------------------------------------------------------
    // Counter adjustments
    // ------------------------------------------------------------------

    public void onBlockPlaced(Player player, Block block) {
        IslandData island = islandManager.getIslandDataForPlayer(player.getUniqueId());
        if (island == null) return;
        IslandProfile profile = IslandProfile.from(island);
        profile.adjustBlockCount(1);
        if (block.getType() == Material.HOPPER) profile.adjustHopperCount(1);
        if (STORAGE_MATERIALS.contains(block.getType())) profile.adjustStorageCount(1);
        profile.save(island);
        islandManager.saveIsland(island);
    }

    public void onBlockBroken(Player player, Block block) {
        IslandData island = islandManager.getIslandDataForPlayer(player.getUniqueId());
        if (island == null) return;
        IslandProfile profile = IslandProfile.from(island);
        profile.adjustBlockCount(-1);
        if (block.getType() == Material.HOPPER) profile.adjustHopperCount(-1);
        if (STORAGE_MATERIALS.contains(block.getType())) profile.adjustStorageCount(-1);
        profile.save(island);
        islandManager.saveIsland(island);
    }

    public boolean canSpawnEntity(UUID ownerUuid) {
        IslandProfile profile = islandManager.getProfileForPlayer(ownerUuid);
        if (profile == null) return true;
        return profile.getEntityCount() < getLimitsFor(ownerUuid).getMaxEntities();
    }

    public void onEntitySpawned(UUID ownerUuid) {
        IslandData island = islandManager.getIslandDataForPlayer(ownerUuid);
        if (island == null) return;
        IslandProfile profile = IslandProfile.from(island);
        profile.adjustEntityCount(1);
        profile.save(island);
        islandManager.saveIsland(island);
    }

    public void onEntityRemoved(UUID ownerUuid) {
        IslandData island = islandManager.getIslandDataForPlayer(ownerUuid);
        if (island == null) return;
        IslandProfile profile = IslandProfile.from(island);
        profile.adjustEntityCount(-1);
        profile.save(island);
        islandManager.saveIsland(island);
    }
}
