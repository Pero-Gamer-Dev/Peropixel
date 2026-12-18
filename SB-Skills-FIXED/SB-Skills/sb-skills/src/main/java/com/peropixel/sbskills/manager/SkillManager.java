package com.peropixel.sbskills.manager;

import com.peropixel.sbcore.api.DatabaseAPI;
import com.peropixel.sbcore.api.PlayerData;
import com.peropixel.sbcore.api.SBCoreProvider;
import com.peropixel.sbislands.api.SBIslandsProvider;
import com.peropixel.sbprofiles.api.SBProfilesProvider;
import com.peropixel.sbskills.SBSkills;
import com.peropixel.sbskills.model.SkillCategory;
import com.peropixel.sbskills.model.SkillPath;
import com.peropixel.sbskills.model.SkillProfile;
import com.peropixel.sbskills.model.SkillSynergy;
import com.peropixel.sbskills.util.Lang;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.UUID;

/**
 * Core manager for the skill system. Handles:
 * <ul>
 *   <li>Resolving a player's active virtual UUID via SB-Profiles</li>
 *   <li>Loading/saving {@link SkillProfile} through SB-Core's
 *       {@code skills_data} field</li>
 *   <li>XP granting with level-up / path-choice-prompt / token-grant side effects</li>
 *   <li>Computing the final effective multiplier for any perk: base path
 *       perk × path upgrade bonus × synergy bonus</li>
 * </ul>
 *
 * <h2>Threading</h2>
 * All public methods here must be called from the main server thread —
 * they touch SB-Core's cached convenience API and fire Bukkit messages.
 */
public class SkillManager {

    /** Tokens granted per skill level-up. */
    private static final int TOKENS_PER_LEVEL = 2;

    private final SBSkills plugin;

    public SkillManager(SBSkills plugin) {
        this.plugin = plugin;
    }

    // ------------------------------------------------------------------
    // Virtual UUID resolution (bridges to SB-Profiles)
    // ------------------------------------------------------------------

    /**
     * Resolves the UUID that should be used for SB-Core lookups for this
     * player — the active profile's virtual UUID if SB-Profiles is
     * installed and has loaded state for them, otherwise their real UUID
     * (graceful fallback if SB-Profiles isn't present).
     */
    public UUID resolveDataUuid(Player player) {
        UUID virtual = SBProfilesProvider.isAvailable()
                ? SBProfilesProvider.get().getActiveVirtualUuid(player.getUniqueId())
                : null;
        return virtual != null ? virtual : player.getUniqueId();
    }

    // ------------------------------------------------------------------
    // Profile load/save
    // ------------------------------------------------------------------

    public SkillProfile getProfile(Player player) {
        DatabaseAPI db = SBCoreProvider.get();
        if (db == null) return new SkillProfile();
        UUID dataUuid = resolveDataUuid(player);
        PlayerData data = db.getPlayerData(dataUuid);
        if (data == null) return new SkillProfile();
        return SkillProfile.from(data);
    }

    public void saveProfile(Player player, SkillProfile profile) {
        DatabaseAPI db = SBCoreProvider.get();
        if (db == null) return;
        UUID dataUuid = resolveDataUuid(player);
        PlayerData data = db.getPlayerData(dataUuid);
        if (data == null) return;
        profile.save(data);
        db.savePlayerData(dataUuid);
    }

    // ------------------------------------------------------------------
    // XP granting
    // ------------------------------------------------------------------

    /**
     * Grants XP to a skill, applying path/path-upgrade XP perks, then
     * handles level-up side effects: token grants, path-choice prompts,
     * ability unlock notification.
     */
    public void grantXp(Player player, SkillCategory skill, int baseAmount) {
        if (baseAmount <= 0) return;

        SkillProfile profile = getProfile(player);
        int levelBefore = profile.getLevel(skill);

        // Apply xp_bonus perk if the chosen path has one
        double xpMultiplier = 1.0;
        SkillPath path = profile.getChosenPath(skill);
        if (path != null) {
            double basePerk = path.getPerkBase("xp_bonus");
            if (basePerk > 0) {
                xpMultiplier += basePerk * profile.getPathUpgradeMultiplier(path);
            }
        }

        int amount = (int) Math.round(baseAmount * xpMultiplier);
        profile.addXp(skill, amount);
        int levelAfter = profile.getLevel(skill);

        if (levelAfter > levelBefore) {
            handleLevelUp(player, profile, skill, levelBefore, levelAfter);
        }

        saveProfile(player, profile);
    }

    private void handleLevelUp(Player player, SkillProfile profile, SkillCategory skill,
                                int levelBefore, int levelAfter) {
        int levelsGained = levelAfter - levelBefore;
        int tokensGained = levelsGained * TOKENS_PER_LEVEL;
        profile.addTokens(skill, tokensGained);

        player.sendMessage(Lang.LEVEL_UP
                .replace("{skill}", skill.getIcon() + " " + skill.getDisplayName())
                .replace("{level}", String.valueOf(levelAfter))
                .replace("{tokens}", String.valueOf(tokensGained)));

        // Path / mastery prompt at every crossed checkpoint (10/20/30/40/50)
        boolean crossedCheckpoint = false;
        for (int checkpoint : SkillCategory.MASTERY_CHECKPOINTS) {
            if (levelBefore < checkpoint && levelAfter >= checkpoint) {
                crossedCheckpoint = true;
                break;
            }
        }
        if (crossedCheckpoint || profile.needsPathChoice(skill)) {
            player.sendMessage(Lang.PATH_CHOICE_AVAILABLE
                    .replace("{skill}", skill.getDisplayName()));
            Bukkit.getScheduler().runTask(plugin, () -> plugin.getPathChoiceGUI().open(player, skill));
        }

        // Ability unlock notification
        if (levelBefore < com.peropixel.sbskills.model.SkillAbility.UNLOCK_LEVEL
                && levelAfter >= com.peropixel.sbskills.model.SkillAbility.UNLOCK_LEVEL) {
            var ability = com.peropixel.sbskills.model.SkillAbility.forSkill(skill);
            player.sendMessage(Lang.ABILITY_UNLOCKED
                    .replace("{ability}", ability.getDisplayName())
                    .replace("{skill}", skill.getDisplayName()));
        }

        // Max level fanfare
        if (levelAfter == SkillCategory.MAX_LEVEL) {
            player.sendMessage(Lang.MAX_LEVEL_REACHED.replace("{skill}", skill.getDisplayName()));
        }
    }

    // ------------------------------------------------------------------
    // Perk multiplier resolution (path + path-upgrade + synergy)
    // ------------------------------------------------------------------

    /**
     * Computes the final multiplier bonus for a named perk on the
     * player's currently-chosen path for the given skill.
     *
     * @return the additive bonus (e.g. {@code 0.35} = +35%), or 0.0 if the
     * player hasn't chosen a path or the path doesn't have this perk.
     */
    public double getPerkBonus(Player player, SkillCategory skill, String perkKey) {
        SkillProfile profile = getProfile(player);
        SkillPath path = profile.getChosenPath(skill);
        if (path == null) return 0.0;

        double base = path.getPerkBase(perkKey);
        if (base <= 0) return 0.0;

        return base * profile.getPathUpgradeMultiplier(path);
    }

    /**
     * Computes the synergy bonus between two skills for a player, summed
     * across every {@link SkillSynergy} that connects them.
     *
     * <p>If SB-Islands is installed and the player's island trait's synergy
     * skill matches one of the two skills involved, a small extra bonus
     * (+5% per island trait tier) is layered on top — representing the
     * island itself reinforcing the player's skill synergy.</p>
     */
    public double getSynergyBonus(Player player, SkillCategory a, SkillCategory b) {
        SkillProfile profile = getProfile(player);
        double total = 0.0;
        for (SkillSynergy synergy : SkillSynergy.values()) {
            if ((synergy.getSkillA() == a && synergy.getSkillB() == b)
                    || (synergy.getSkillA() == b && synergy.getSkillB() == a)) {
                total += synergy.computeBonus(profile.getLevel(a), profile.getLevel(b));
            }
        }

        // Island trait layer (optional — only if SB-Islands is installed)
        if (SBIslandsProvider.isAvailable()) {
            var islands = SBIslandsProvider.get();
            int tier = islands.getIslandTraitTier(player.getUniqueId());
            if (tier > 0) {
                total += tier * 0.05; // +5% per trait tier, applies to any synergy pair
            }
        }

        return total;
    }

    // ------------------------------------------------------------------
    // Path selection
    // ------------------------------------------------------------------

    public boolean choosePath(Player player, SkillPath path) {
        SkillProfile profile = getProfile(player);
        SkillCategory skill = path.getSkill();

        if (profile.getLevel(skill) < SkillCategory.PATH_CHOICE_LEVEL) return false;
        if (profile.hasChosenPath(skill)) return false; // already chosen, no re-pick (use reroll item if added later)

        profile.setChosenPath(path);
        saveProfile(player, profile);

        player.sendMessage(Lang.PATH_CHOSEN
                .replace("{path}", path.getIcon() + " " + path.getDisplayName())
                .replace("{skill}", skill.getDisplayName()));
        return true;
    }

    // ------------------------------------------------------------------
    // Token spending — path perk-tree upgrades
    // ------------------------------------------------------------------

    public boolean upgradePathPerk(Player player, SkillPath path) {
        SkillProfile profile = getProfile(player);
        boolean success = profile.upgradePath(path);
        if (success) {
            saveProfile(player, profile);
            player.sendMessage(Lang.PATH_UPGRADED
                    .replace("{path}", path.getDisplayName())
                    .replace("{level}", String.valueOf(profile.getPathUpgradeLevel(path))));
        }
        return success;
    }
}
