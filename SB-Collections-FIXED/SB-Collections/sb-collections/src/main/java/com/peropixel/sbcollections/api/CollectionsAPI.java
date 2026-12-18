package com.peropixel.sbcollections.api;

import com.peropixel.sbcollections.model.*;
import org.bukkit.entity.Player;
import java.util.UUID;

/**
 * Public API registered in Bukkit ServicesManager.
 * Other plugins (SB-Items, SB-Crafting, SB-Minions, SB-Skills) read bonuses from here.
 */
public interface CollectionsAPI {
    /** Grant XP to a player's collection category. */
    void grantXp(Player player, CollectionCategory category, long amount);

    /** Get total stat bonus from all claimed collection rewards. */
    double getStatBonus(UUID profileId, String stat);

    /** Get total crafting speed bonus (0.05 = 5%). */
    double getCraftingSpeedBonus(UUID profileId);

    /** Get total minion output bonus (0.15 = 15%). */
    double getMinionBonus(UUID profileId);

    /** Get total skill XP bonus for a given skill name. */
    double getSkillXpBonus(UUID profileId, String skill);

    /** Get the current tier for a category. */
    int getTier(UUID profileId, CollectionCategory category);

    /** Get current XP for a category. */
    long getXp(UUID profileId, CollectionCategory category);

    /** Check if a specific reward has been claimed. */
    boolean hasClaimed(UUID profileId, String rewardId);
}
