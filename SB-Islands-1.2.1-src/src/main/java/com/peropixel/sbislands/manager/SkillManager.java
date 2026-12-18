package com.peropixel.sbislands.manager;

import com.peropixel.sbcore.api.IslandData;
import com.peropixel.sbislands.SBIslands;
import com.peropixel.sbislands.model.IslandProfile;
import com.peropixel.sbislands.model.SkillType;
import com.peropixel.sbislands.util.Lang;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.UUID;

/**
 * Manages skill XP, level-up notifications, and returns the effective
 * skill multiplier (base skill curve × island type bonus × trait synergy).
 */
public class SkillManager {

    private final SBIslands plugin;
    private final IslandManager islandManager;
    private final TraitManager traitManager;

    public SkillManager(SBIslands plugin, IslandManager islandManager, TraitManager traitManager) {
        this.plugin = plugin;
        this.islandManager = islandManager;
        this.traitManager = traitManager;
    }

    // ------------------------------------------------------------------
    // XP granting
    // ------------------------------------------------------------------

    /**
     * Awards {@code baseAmount} skill XP to the island that owns
     * {@code playerUuid}, applying the island type XP multiplier. Fires a
     * level-up message to all online island members if the skill levelled up.
     *
     * <p>Must be called on the main server thread (touches Bukkit player API
     * for the level-up broadcast).</p>
     */
    public void grantSkillXp(UUID playerUuid, SkillType skill, int baseAmount) {
        IslandData island = islandManager.getIslandDataForPlayer(playerUuid);
        if (island == null) return;

        IslandProfile profile = IslandProfile.from(island);
        double typeMultiplier = profile.getType().getSkillXpMultiplier(skill);
        int amount = (int) Math.round(baseAmount * typeMultiplier);

        int levelBefore = profile.getSkillLevel(skill);
        profile.addSkillXp(skill, amount);
        int levelAfter = profile.getSkillLevel(skill);

        // Also add to island total XP (quarter of skill XP)
        profile.addTotalXp(amount / 4);

        int islandLevelBefore = profile.getIslandLevel();
        profile.save(island);
        islandManager.saveIsland(island);

        if (levelAfter > levelBefore) {
            broadcastToIsland(island, Lang.SKILL_LEVEL_UP
                    .replace("{skill}", skill.getDisplayName())
                    .replace("{level}", String.valueOf(levelAfter)));
        }

        int islandLevelAfter = profile.getIslandLevel();
        if (islandLevelAfter > islandLevelBefore) {
            broadcastToIsland(island, Lang.ISLAND_LEVEL_UP
                    .replace("{level}", String.valueOf(islandLevelAfter)));
        }
    }

    // ------------------------------------------------------------------
    // Effective multiplier
    // ------------------------------------------------------------------

    /**
     * Returns the full effectiveness multiplier for a skill:
     * <pre>
     *   skill level curve × (1 + trait synergy bonus)
     * </pre>
     *
     * <p>Island type only affects XP gain, not the multiplier itself, so
     * it's intentionally excluded here.</p>
     */
    public double getEffectMultiplier(UUID playerUuid, SkillType skill) {
        IslandProfile profile = islandManager.getProfileForPlayer(playerUuid);
        if (profile == null) return 1.0;

        int level = profile.getSkillLevel(skill);
        double base = SkillType.effectMultiplier(level);
        double synergy = traitManager.getSkillSynergyBonus(playerUuid, skill);
        return base + synergy;
    }

    // ------------------------------------------------------------------
    // Info helpers
    // ------------------------------------------------------------------

    public int getSkillLevel(UUID playerUuid, SkillType skill) {
        IslandProfile profile = islandManager.getProfileForPlayer(playerUuid);
        return profile != null ? profile.getSkillLevel(skill) : 0;
    }

    public int getSkillXp(UUID playerUuid, SkillType skill) {
        IslandProfile profile = islandManager.getProfileForPlayer(playerUuid);
        return profile != null ? profile.getSkillXp(skill) : 0;
    }

    // ------------------------------------------------------------------
    // Broadcast helper
    // ------------------------------------------------------------------

    private void broadcastToIsland(IslandData island, String message) {
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (islandManager.isMember(player.getUniqueId(), island.getId())) {
                player.sendMessage(message);
            }
        }
    }
}
