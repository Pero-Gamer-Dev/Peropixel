package com.peropixel.sbquests.api;

import com.peropixel.sbquests.model.*;
import org.bukkit.entity.Player;
import java.util.*;

/** Public API registered in ServicesManager. Other plugins call this to track progress. */
public interface QuestsAPI {
    /** Track objective progress for a player (called by SB-Crafting, SB-Economy, etc.) */
    void trackProgress(Player player, ObjectiveType type, String target, long amount);
    /** Check if player has completed a quest */
    boolean hasCompleted(Player player, String questId);
    /** Get active quests for a player */
    List<PlayerQuestProgress> getActive(Player player);
    /** Force-start a quest (admin) */
    boolean startQuest(Player player, String questId);
    /** Force-complete a quest (admin) */
    void forceComplete(Player player, String questId);
    /** Grant reputation */
    void addReputation(Player player, String group, long amount);
    /** Get player's reputation level */
    int getReputationLevel(Player player, String group);
}
