package com.peropixel.sbcollections.engine;

import com.peropixel.sbcollections.SBCollections;
import com.peropixel.sbcollections.model.*;
import org.bukkit.*;
import org.bukkit.entity.Player;
import java.util.*;

/**
 * Core engine: grants XP, checks tier-ups, applies rewards, dispatches to other plugins.
 *
 * XP sources:
 *   MINING   → ore/stone break           (CollectionListener)
 *   FARMING  → crop harvest              (CollectionListener)
 *   COMBAT   → mob kill                  (CollectionListener)
 *   FORAGING → log break                 (CollectionListener)
 *   FISHING  → fish catch                (CollectionListener)
 *   ARMOR    → equipped armor damage     (CollectionListener)
 *   ARTIFACT → artifact right-click use  (CollectionListener)
 *   UTILITY  → station usage / craft     (CollectionListener)
 *   MAGIC    → enchanting use            (CollectionListener)
 *   SPECIAL  → rare material craft       (CollectionListener)
 *
 * Reward dispatch:
 *   RECIPE_UNLOCK        → CraftingAPI.forceUnlock(profileId, recipeId)  [SB-Crafting]
 *   ITEM_UNLOCK          → notification; recipe auto-unlocked             [SB-Items]
 *   STAT_BONUS           → stored; StatEngine reads via CollectionsAPI    [SB-Items]
 *   CRAFTING_SPEED_BONUS → stored; RecipeEngine reads via CollectionsAPI  [SB-Crafting]
 *   MINION_BONUS         → stored; MinionBrain reads via CollectionsAPI   [SB-Minions]
 *   SKILL_XP_BONUS       → stored; SkillManager reads via CollectionsAPI  [SB-Skills]
 *   ENCHANT_UNLOCK       → notification; auto-available in Enchanting GUI [SB-Enchanting]
 */
public class CollectionEngine {

    private final SBCollections plugin;

    public CollectionEngine(SBCollections plugin) { this.plugin = plugin; }

    // ------------------------------------------------------------------
    // Grant XP
    // ------------------------------------------------------------------

    public void grantXp(Player player, CollectionCategory category, long amount) {
        UUID profileId = resolveProfileIdPublic(player);
        CollectionProgress p = plugin.getProgressManager().getProgress(profileId, category);
        long before = p.getXp();
        p.addXp(amount);

        // Check every tier in order
        for (CollectionTier tier : plugin.getCollectionRegistry().getTiers(category)) {
            if (p.getTier() >= tier.getTier()) continue;
            if (p.getXp() >= tier.getXpRequired()) tierUp(player, p, tier, profileId);
        }

        // Throttled save: every 50 XP
        if (p.getXp() / 50 != before / 50) plugin.getRepository().save(p);
    }

    // ------------------------------------------------------------------
    // Tier up
    // ------------------------------------------------------------------

    private void tierUp(Player player, CollectionProgress progress, CollectionTier tier, UUID profileId) {
        progress.setTier(tier.getTier());

        player.sendMessage("");
        player.sendMessage("§6§l✦ COLLECTION TIER UP! §e"
            + progress.getCategory().getIcon() + " "
            + progress.getCategory().getDisplayName()
            + " §6→ §eTier " + tier.getRomanTier()
            + " §8— §7" + tier.getTierTitle());

        // Unlock all non-choice rewards immediately
        for (CollectionReward reward : tier.getRewards()) {
            if (reward.getType() == RewardType.CHOICE_REWARD) continue;
            applyReward(player, profileId, progress, reward);
            player.sendMessage("  §a✔ §f" + reward.getDisplayName());
        }

        // Unlock SB-Crafting recipes
        for (String recipeId : tier.getRecipeUnlocks()) {
            unlockRecipe(profileId, recipeId);
            String niceName = recipeId.replace("sbitem_","").replace("_"," ");
            player.sendMessage("  §b📖 §fRecipe unlocked: §e" + niceName);
        }

        // Prompt choice
        if (tier.hasChoiceReward()) {
            player.sendMessage("§d§l✦ CHOICE REWARD! §dOpen §e/collection " + progress.getCategory().name().toLowerCase() + " §dto choose!");
        }

        // Visuals
        player.getWorld().spawnParticle(Particle.TOTEM_OF_UNDYING, player.getLocation().add(0,1,0), 50, 0.5,1,0.5,0.3);
        player.playSound(player.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 1.0f, 1.0f);
        player.sendMessage("");

        // Save immediately
        plugin.getRepository().save(progress);

        // Server-wide broadcast for Tier 4+
        if (tier.getTier() >= 4) {
            Bukkit.broadcastMessage("§6✦ §e" + player.getName()
                + " §6reached §e" + progress.getCategory().getDisplayName()
                + " Tier " + tier.getRomanTier() + "§6! §8— §7" + tier.getTierTitle());
        }
    }

    // ------------------------------------------------------------------
    // Apply reward
    // ------------------------------------------------------------------

    public void applyReward(Player player, UUID profileId, CollectionProgress progress, CollectionReward reward) {
        if (progress.hasClaimed(reward.getRewardId())) return;
        progress.claim(reward.getRewardId());

        switch (reward.getType()) {
            case RECIPE_UNLOCK -> {
                String rid = reward.getString("recipeId");
                if (rid != null) unlockRecipe(profileId, rid);
            }
            case ITEM_UNLOCK -> {
                // Auto-unlock the crafting recipe for this item too
                String itemId = reward.getString("itemId");
                if (itemId != null) {
                    unlockRecipe(profileId, "sbitem_" + itemId);
                    if (player != null)
                        player.sendMessage("§6[§eCollection§6] §aItem recipe available: §e"
                            + itemId.replace("_"," ") + "§a — craft it via SB-Crafting!");
                }
            }
            case STAT_BONUS -> {
                // Trigger stat recalculation in SB-Items
                if (player != null) {
                    try {
                        var ip = (com.peropixel.sbitems.SBItems) Bukkit.getPluginManager().getPlugin("SB-Items");
                        if (ip != null) ip.getStatEngine().recalculate(player);
                    } catch (Exception ignored) {}
                }
            }
            case ENCHANT_UNLOCK -> {
                String eid = reward.getString("enchantId");
                if (eid != null && player != null)
                    player.sendMessage("§6[§eCollection§6] §5Enchant unlocked: §e"
                        + eid.replace("_"," ") + " §5— available in the Enchanting Table!");
            }
            // CRAFTING_SPEED_BONUS, MINION_BONUS, SKILL_XP_BONUS → stored in progress;
            // other plugins call CollectionsAPI to read these values
            default -> {}
        }
    }

    // ------------------------------------------------------------------
    // Choice reward
    // ------------------------------------------------------------------

    public boolean selectChoiceReward(Player player, CollectionCategory cat, int tierNum, String rewardId) {
        UUID profileId = resolveProfileIdPublic(player);
        CollectionProgress progress = plugin.getProgressManager().getProgress(profileId, cat);

        if (progress.getTier() < tierNum) {
            player.sendMessage("§c✦ You haven't reached Tier " + tierNum + " yet."); return false;
        }
        if (progress.getChoice(tierNum) != null) {
            player.sendMessage("§c✦ You already chose a reward for Tier " + tierNum + "."); return false;
        }

        Optional<CollectionTier> tierDef = plugin.getCollectionRegistry().getTier(cat, tierNum);
        if (tierDef.isEmpty()) return false;

        Optional<CollectionReward> rewardDef = tierDef.get().getRewards().stream()
            .filter(r -> r.getRewardId().equals(rewardId)).findFirst();
        if (rewardDef.isEmpty()) { player.sendMessage("§c✦ Invalid reward choice."); return false; }

        progress.selectChoice(tierNum, rewardId);
        applyReward(player, profileId, progress, rewardDef.get());
        plugin.getRepository().save(progress);

        player.sendMessage("§6[§eCollection§6] §a✦ Choice made: §e" + rewardDef.get().getDisplayName() + "§a!");
        player.getWorld().spawnParticle(Particle.HAPPY_VILLAGER, player.getLocation().add(0,1,0), 20, 0.5,0.5,0.5,0.05);
        return true;
    }

    // ------------------------------------------------------------------
    // Bonus getters (read by other plugins via CollectionsAPI)
    // ------------------------------------------------------------------

    public double getStatBonus(UUID profileId, String stat) {
        double total = 0;
        for (CollectionCategory cat : CollectionCategory.values()) {
            CollectionProgress p = plugin.getProgressManager().getProgress(profileId, cat);
            for (CollectionTier tier : plugin.getCollectionRegistry().getTiers(cat)) {
                if (p.getTier() < tier.getTier()) continue;
                for (CollectionReward r : tier.getRewards())
                    if (r.getType() == RewardType.STAT_BONUS && stat.equals(r.getString("stat")) && p.hasClaimed(r.getRewardId()))
                        total += r.getDouble("value");
            }
        }
        return total;
    }

    public double getCraftingSpeedBonus(UUID profileId) {
        double total = 0;
        for (CollectionCategory cat : CollectionCategory.values()) {
            CollectionProgress p = plugin.getProgressManager().getProgress(profileId, cat);
            for (CollectionTier tier : plugin.getCollectionRegistry().getTiers(cat)) {
                if (p.getTier() < tier.getTier()) continue;
                for (CollectionReward r : tier.getRewards())
                    if (r.getType() == RewardType.CRAFTING_SPEED_BONUS && p.hasClaimed(r.getRewardId()))
                        total += r.getDouble("pct");
            }
        }
        return total;
    }

    public double getMinionBonus(UUID profileId) {
        double total = 0;
        for (CollectionCategory cat : CollectionCategory.values()) {
            CollectionProgress p = plugin.getProgressManager().getProgress(profileId, cat);
            for (CollectionTier tier : plugin.getCollectionRegistry().getTiers(cat)) {
                if (p.getTier() < tier.getTier()) continue;
                for (CollectionReward r : tier.getRewards())
                    if (r.getType() == RewardType.MINION_BONUS && p.hasClaimed(r.getRewardId()))
                        total += r.getDouble("pct");
            }
        }
        return total;
    }

    public double getSkillXpBonus(UUID profileId, String skill) {
        double total = 0;
        for (CollectionCategory cat : CollectionCategory.values()) {
            CollectionProgress p = plugin.getProgressManager().getProgress(profileId, cat);
            for (CollectionTier tier : plugin.getCollectionRegistry().getTiers(cat)) {
                if (p.getTier() < tier.getTier()) continue;
                for (CollectionReward r : tier.getRewards())
                    if (r.getType() == RewardType.SKILL_XP_BONUS && skill.equals(r.getString("skill")) && p.hasClaimed(r.getRewardId()))
                        total += r.getDouble("pct");
            }
        }
        return total;
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private void unlockRecipe(UUID profileId, String recipeId) {
        try {
            var api = Bukkit.getServicesManager().load(com.peropixel.sbcrafting.api.CraftingAPI.class);
            if (api != null) api.forceUnlock(profileId, recipeId);
        } catch (Exception e) {
            plugin.getLogger().warning("Could not unlock recipe " + recipeId + ": " + e.getMessage());
        }
    }

    public UUID resolveProfileIdPublic(Player player) {
        try {
            var api = Bukkit.getServicesManager().load(com.peropixel.sbprofiles.api.ProfilesAPI.class);
            if (api != null) { UUID v = api.getActiveVirtualUuid(player.getUniqueId()); if (v != null) return v; }
        } catch (Exception ignored) {}
        return player.getUniqueId();
    }
}
