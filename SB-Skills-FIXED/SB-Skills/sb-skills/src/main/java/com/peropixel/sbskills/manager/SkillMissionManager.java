package com.peropixel.sbskills.manager;

import com.peropixel.sbskills.SBSkills;
import com.peropixel.sbskills.model.SkillMissionType;
import com.peropixel.sbskills.model.SkillProfile;
import com.peropixel.sbskills.util.Lang;
import org.bukkit.entity.Player;

/**
 * Tracks objective-based mission progress (as opposed to pure XP grinding)
 * and handles reward claiming.
 *
 * <p>Progress is incremented by gameplay listeners calling
 * {@link #incrementProgress}. When a mission reaches its target count, the
 * player is notified and can claim the reward via
 * {@code /skill missions claim}.</p>
 */
public class SkillMissionManager {

    private final SBSkills plugin;

    public SkillMissionManager(SBSkills plugin) {
        this.plugin = plugin;
    }

    /**
     * Increments progress on a mission by {@code amount}. If this completes
     * the mission, sends a completion notification (but does not
     * auto-claim — the player must claim explicitly).
     */
    public void incrementProgress(Player player, SkillMissionType mission, int amount) {
        SkillManager skillManager = plugin.getSkillManager();
        SkillProfile profile      = skillManager.getProfile(player);

        if (profile.isMissionComplete(mission)) return; // already maxed, nothing to do

        boolean wasComplete = profile.isMissionComplete(mission);
        profile.addMissionProgress(mission, amount);
        boolean nowComplete = profile.isMissionComplete(mission);

        skillManager.saveProfile(player, profile);

        if (!wasComplete && nowComplete) {
            player.sendMessage(Lang.MISSION_COMPLETE.replace("{mission}", mission.getDisplayName()));
        }
    }

    /**
     * Attempts to claim the reward for a completed mission.
     * @return true if successfully claimed
     */
    public boolean claimReward(Player player, SkillMissionType mission) {
        SkillManager skillManager = plugin.getSkillManager();
        SkillProfile profile      = skillManager.getProfile(player);

        if (!profile.isMissionComplete(mission)) {
            player.sendMessage(Lang.MISSION_NOT_COMPLETE);
            return false;
        }
        if (profile.isMissionClaimed(mission)) {
            player.sendMessage(Lang.MISSION_ALREADY_CLAIMED);
            return false;
        }

        profile.claimMission(mission);
        profile.addXp(mission.getSkill(), mission.getXpReward());
        profile.addTokens(mission.getSkill(), mission.getTokenReward());
        skillManager.saveProfile(player, profile);

        player.sendMessage(Lang.MISSION_CLAIMED
                .replace("{xp}", String.valueOf(mission.getXpReward()))
                .replace("{tokens}", String.valueOf(mission.getTokenReward()))
                .replace("{mission}", mission.getDisplayName()));
        return true;
    }

    /**
     * Resets all death-sensitive mission progress for a player. Called from
     * {@code SkillDeathListener} on {@code PlayerDeathEvent}.
     */
    public void onPlayerDeath(Player player) {
        SkillManager skillManager = plugin.getSkillManager();
        SkillProfile profile      = skillManager.getProfile(player);

        boolean hadProgress = false;
        for (SkillMissionType mission : SkillMissionType.values()) {
            if (mission.resetsOnDeath() && profile.getMissionProgress(mission) > 0
                    && !profile.isMissionClaimed(mission)) {
                hadProgress = true;
            }
        }

        if (hadProgress) {
            profile.resetDeathSensitiveMissions();
            skillManager.saveProfile(player, profile);
            player.sendMessage(Lang.MISSION_RESET_DEATH);
        }
    }
}
