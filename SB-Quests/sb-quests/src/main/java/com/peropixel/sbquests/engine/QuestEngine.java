package com.peropixel.sbquests.engine;

import com.peropixel.sbquests.SBQuests;
import com.peropixel.sbquests.event.*;
import com.peropixel.sbquests.model.*;
import org.bukkit.*;
import org.bukkit.entity.Player;

import java.util.*;

/**
 * Core quest processor.
 *
 * Flow: start → track progress → complete → claim rewards → chain
 *
 * Reward dispatch:
 *   COINS            → EconomyAPI.deposit()
 *   SKILL_XP         → SB-Skills SkillManager.grantXp()
 *   COLLECTION_XP    → SB-Collections CollectionsAPI.grantXp()
 *   ITEM             → SB-Items ItemManager.giveItem()
 *   RECIPE_UNLOCK    → SB-Crafting CraftingAPI.forceUnlock()
 *   REPUTATION       → ReputationManager.addReputation()
 *   CRATE_KEY        → give a named key item
 */
public class QuestEngine {

    private final SBQuests plugin;

    public QuestEngine(SBQuests plugin) { this.plugin = plugin; }

    // ------------------------------------------------------------------
    // Start
    // ------------------------------------------------------------------

    public boolean startQuest(Player player, String questId) {
        Optional<Quest> opt = plugin.getQuestRegistry().get(questId);
        if (opt.isEmpty()) { player.sendMessage("§c✦ Quest not found: " + questId); return false; }
        Quest quest = opt.get();
        UUID pid = resolveProfileId(player);
        PlayerQuestProgress prog = plugin.getProgressManager().getOrCreate(pid, questId);

        // Already active or claimed (non-repeatable)
        if (prog.getStatus() == PlayerQuestProgress.Status.ACTIVE) {
            player.sendMessage("§c✦ Quest already active: " + quest.getName()); return false;
        }
        if (prog.getStatus() == PlayerQuestProgress.Status.CLAIMED && !quest.isRepeatable()) {
            player.sendMessage("§c✦ Quest already completed: " + quest.getName()); return false;
        }
        // Cooldown check for repeatable
        if (quest.isRepeatable() && prog.getClaimedAt() > 0) {
            long cooldown = (long)(quest.getCooldownMs() * plugin.getReputationManager().getCooldownMultiplier(pid));
            long remaining = (prog.getClaimedAt() + cooldown) - System.currentTimeMillis();
            if (remaining > 0) {
                player.sendMessage("§c✦ Quest on cooldown — §f" + formatTime(remaining) + "§c remaining."); return false;
            }
        }
        // Requirements
        if (!meetsRequirements(player, pid, quest)) return false;

        // Fire event
        QuestStartEvent ev = new QuestStartEvent(player, quest, prog);
        Bukkit.getPluginManager().callEvent(ev);
        if (ev.isCancelled()) return false;

        prog.setStatus(PlayerQuestProgress.Status.ACTIVE);
        prog.setStartedAt(System.currentTimeMillis());
        plugin.getRepository().saveProgress(prog);

        player.sendMessage("");
        player.sendMessage("§6§l✦ Quest Started! §e" + quest.getType().getColor() + quest.getName());
        player.sendMessage("§7" + quest.getDescription());
        player.sendMessage("");
        quest.getObjectives().forEach(o ->
            player.sendMessage("  §7▸ §f" + o.getDisplayName() + " §8[0/" + o.getRequired() + "]"));
        player.sendMessage("");
        player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.5f, 1.5f);
        return true;
    }

    // ------------------------------------------------------------------
    // Progress tracking
    // ------------------------------------------------------------------

    public void trackProgress(Player player, ObjectiveType type, String target, long amount) {
        UUID pid = resolveProfileId(player);
        List<PlayerQuestProgress> active = plugin.getProgressManager().getActive(pid);

        for (PlayerQuestProgress prog : active) {
            Quest quest = plugin.getQuestRegistry().get(prog.getQuestId()).orElse(null);
            if (quest == null) continue;

            boolean changed = false;
            for (QuestObjective obj : quest.getObjectives()) {
                if (!matchesObjective(obj, type, target)) continue;
                if (prog.isObjectiveComplete(obj)) continue;

                long before = prog.getProgress(obj.getObjectiveId());
                prog.addProgress(obj.getObjectiveId(), amount);
                long after = Math.min(prog.getProgress(obj.getObjectiveId()), obj.getRequired());
                prog.setProgress(obj.getObjectiveId(), after);
                changed = true;

                // Objective just completed
                if (before < obj.getRequired() && after >= obj.getRequired()) {
                    player.sendMessage("§a✔ §f" + obj.getDisplayName() + " §a— Objective complete!");
                    player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 0.8f, 1.2f);
                }

                // Fire progress event
                Bukkit.getPluginManager().callEvent(new QuestProgressEvent(player, quest, prog));
            }

            if (!changed) continue;

            // Check full completion
            if (prog.isAllComplete(quest)) {
                completeQuest(player, quest, prog, pid);
            } else {
                // Throttled save every 10% progress change
                plugin.getRepository().saveProgress(prog);
            }
        }
    }

    // ------------------------------------------------------------------
    // Complete
    // ------------------------------------------------------------------

    private void completeQuest(Player player, Quest quest, PlayerQuestProgress prog, UUID pid) {
        prog.setStatus(PlayerQuestProgress.Status.COMPLETED);
        prog.setCompletedAt(System.currentTimeMillis());

        QuestCompleteEvent ev = new QuestCompleteEvent(player, quest, prog);
        Bukkit.getPluginManager().callEvent(ev);
        if (ev.isCancelled()) { prog.setStatus(PlayerQuestProgress.Status.ACTIVE); return; }

        plugin.getRepository().saveProgress(prog);

        player.sendMessage("");
        player.sendMessage("§6§l✦ QUEST COMPLETE! §e" + quest.getName());
        if (quest.hasChoiceRewards()) {
            player.sendMessage("§d§l✦ CHOICE REWARD! §dOpen §e/quest claim " + quest.getQuestId() + " §dto choose!");
        } else {
            player.sendMessage("§7Rewards: " + quest.getRewards().stream()
                .map(QuestReward::getDisplayName).reduce((a,b)->a+", "+b).orElse("None"));
            player.sendMessage("§eType §f/quest claim " + quest.getQuestId() + " §eto collect!");
        }
        player.sendMessage("");
        player.getWorld().spawnParticle(Particle.TOTEM_OF_UNDYING, player.getLocation().add(0,1,0), 30, 0.5,1,0.5,0.2);
        player.playSound(player.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 1.0f, 1.0f);

        // Broadcast for legendary difficulty
        if (quest.getDifficultyScale() >= 5) {
            Bukkit.broadcastMessage("§6✦ §e" + player.getName() + "§6 completed §d" + quest.getName() + "§6!");
        }
    }

    // ------------------------------------------------------------------
    // Claim rewards
    // ------------------------------------------------------------------

    public boolean claimRewards(Player player, String questId, String chosenRewardId) {
        Optional<Quest> opt = plugin.getQuestRegistry().get(questId);
        if (opt.isEmpty()) { player.sendMessage("§c✦ Quest not found."); return false; }
        Quest quest = opt.get();
        UUID pid = resolveProfileId(player);
        PlayerQuestProgress prog = plugin.getProgressManager().getOrCreate(pid, questId);

        if (prog.getStatus() != PlayerQuestProgress.Status.COMPLETED) {
            player.sendMessage("§c✦ Quest not yet completed."); return false;
        }

        QuestClaimEvent ev = new QuestClaimEvent(player, quest, prog);
        Bukkit.getPluginManager().callEvent(ev);
        if (ev.isCancelled()) return false;

        // Apply all standard rewards
        quest.getRewards().forEach(r -> applyReward(player, pid, quest, r));

        // Apply chosen reward if applicable
        if (quest.hasChoiceRewards() && chosenRewardId != null) {
            quest.getChoiceRewards().stream()
                .filter(r -> r.getRewardId().equals(chosenRewardId)).findFirst()
                .ifPresent(r -> { applyReward(player, pid, quest, r); prog.setChosenRewardId(chosenRewardId); });
        }

        // Mark claimed
        prog.setStatus(PlayerQuestProgress.Status.CLAIMED);
        prog.setClaimedAt(System.currentTimeMillis());
        prog.incrementCompletionCount();
        plugin.getRepository().saveProgress(prog);

        // Chain to next quest
        if (quest.getChainNextQuestId() != null) {
            plugin.getQuestRegistry().get(quest.getChainNextQuestId()).ifPresent(next -> {
                if (meetsRequirements(player, pid, next))
                    startQuest(player, next.getQuestId());
                else
                    player.sendMessage("§e✦ Next quest unlocked: §f" + next.getName() + " §7— meet requirements to start!");
            });
        }

        player.sendMessage("§6✦ Rewards claimed for §e" + quest.getName() + "§6!");
        player.playSound(player.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1.0f, 1.2f);
        return true;
    }

    // ------------------------------------------------------------------
    // Abandon
    // ------------------------------------------------------------------

    public boolean abandonQuest(Player player, String questId) {
        UUID pid = resolveProfileId(player);
        PlayerQuestProgress prog = plugin.getProgressManager().getOrCreate(pid, questId);
        if (prog.getStatus() != PlayerQuestProgress.Status.ACTIVE) {
            player.sendMessage("§c✦ Quest is not active."); return false;
        }
        prog.setStatus(PlayerQuestProgress.Status.AVAILABLE);
        plugin.getRepository().saveProgress(prog);
        player.sendMessage("§c✦ Abandoned quest: §f" + plugin.getQuestRegistry().get(questId).map(Quest::getName).orElse(questId));
        return true;
    }

    // ------------------------------------------------------------------
    // Reward dispatch
    // ------------------------------------------------------------------

    private void applyReward(Player player, UUID pid, Quest quest, QuestReward reward) {
        try {
            switch (reward.getType()) {
                case COINS -> {
                    var econ = Bukkit.getServicesManager().load(com.peropixel.sbeconomy.api.EconomyAPI.class);
                    if (econ != null) econ.deposit(pid, reward.getAmount(), "Quest reward: " + quest.getQuestId());
                    player.sendMessage("  §a✔ §6+" + (long)reward.getAmount() + " coins");
                }
                case SKILL_XP -> {
                    var sp = (com.peropixel.sbskills.SBSkills) Bukkit.getPluginManager().getPlugin("SB-Skills");
                    if (sp != null) sp.getSkillManager().grantXp(player,
                        com.peropixel.sbskills.model.SkillCategory.valueOf(reward.getTarget()), (int)reward.getAmount());
                    player.sendMessage("  §a✔ §b+" + (long)reward.getAmount() + " " + reward.getTarget() + " XP");
                }
                case COLLECTION_XP -> {
                    var col = Bukkit.getServicesManager().load(com.peropixel.sbcollections.api.CollectionsAPI.class);
                    if (col != null) col.grantXp(player,
                        com.peropixel.sbcollections.model.CollectionCategory.valueOf(reward.getTarget()), (long)reward.getAmount());
                    player.sendMessage("  §a✔ §a+" + (long)reward.getAmount() + " " + reward.getTarget() + " Collection XP");
                }
                case ITEM, ENCHANTED_MATERIAL -> {
                    var items = (com.peropixel.sbitems.SBItems) Bukkit.getPluginManager().getPlugin("SB-Items");
                    if (items != null) for (int i=0;i<(int)reward.getAmount();i++) items.getItemManager().giveItem(player, reward.getTarget());
                    player.sendMessage("  §a✔ §e+" + (int)reward.getAmount() + "x " + reward.getTarget().replace("_"," "));
                }
                case RECIPE_UNLOCK -> {
                    var craft = Bukkit.getServicesManager().load(com.peropixel.sbcrafting.api.CraftingAPI.class);
                    if (craft != null) craft.forceUnlock(pid, reward.getTarget());
                    player.sendMessage("  §a✔ §dRecipe unlocked: §f" + reward.getTarget().replace("_"," "));
                }
                case REPUTATION -> {
                    plugin.getReputationManager().addReputation(player, pid,
                        quest.getReputationGroup() != null ? quest.getReputationGroup() : "GUILD", (long)reward.getAmount());
                    player.sendMessage("  §a✔ §6+" + (long)reward.getAmount() + " Reputation");
                }
                case CRATE_KEY -> {
                    var items = (com.peropixel.sbitems.SBItems) Bukkit.getPluginManager().getPlugin("SB-Items");
                    String keyId = reward.getTarget().toLowerCase() + "_key";
                    if (items != null && items.getItemRegistry().get(keyId).isPresent())
                        items.getItemManager().giveItem(player, keyId);
                    else {
                        // Fallback: give a named paper
                        org.bukkit.inventory.ItemStack key = new org.bukkit.inventory.ItemStack(org.bukkit.Material.TRIPWIRE_HOOK);
                        org.bukkit.inventory.meta.ItemMeta meta = key.getItemMeta();
                        meta.setDisplayName("§5" + reward.getTarget() + " Crate Key");
                        meta.setLore(List.of("§7Use at the crate area to open a " + reward.getTarget() + " crate."));
                        key.setItemMeta(meta);
                        player.getInventory().addItem(key);
                    }
                    player.sendMessage("  §a✔ §5" + reward.getTarget() + " Crate Key");
                }
                default -> {}
            }
        } catch (Exception e) {
            plugin.getLogger().warning("Failed to apply reward " + reward.getRewardId() + ": " + e.getMessage());
        }
    }

    // ------------------------------------------------------------------
    // Requirement checking
    // ------------------------------------------------------------------

    public boolean meetsRequirements(Player player, UUID pid, Quest quest) {
        for (QuestRequirement req : quest.getRequirements()) {
            if (!checkRequirement(player, pid, req)) {
                player.sendMessage("§c✦ Requirement not met: §f" + req.getDisplayName());
                return false;
            }
        }
        return true;
    }

    private boolean checkRequirement(Player player, UUID pid, QuestRequirement req) {
        try {
            return switch (req.getType()) {
                case SKILL_LEVEL -> {
                    String skill = req.getTarget().replace("SKILL_","");
                    var sp = (com.peropixel.sbskills.SBSkills) Bukkit.getPluginManager().getPlugin("SB-Skills");
                    yield sp == null || sp.getSkillManager().getProfile(player)
                        .getLevel(com.peropixel.sbskills.model.SkillCategory.valueOf(skill)) >= (int)req.getValue();
                }
                case COLLECTION_TIER -> {
                    String cat = req.getTarget().replace("COL_","");
                    var col = Bukkit.getServicesManager().load(com.peropixel.sbcollections.api.CollectionsAPI.class);
                    yield col == null || col.getTier(pid, com.peropixel.sbcollections.model.CollectionCategory.valueOf(cat)) >= (int)req.getValue();
                }
                case QUEST_COMPLETE -> {
                    String qid = req.getTarget().replace("QUEST_","");
                    PlayerQuestProgress p = plugin.getProgressManager().getOrCreate(pid, qid);
                    yield p.getStatus() == PlayerQuestProgress.Status.CLAIMED;
                }
                case ISLAND_LEVEL -> {
                    var isl = Bukkit.getServicesManager().load(com.peropixel.sbislands.api.IslandsAPI.class);
                    yield isl == null || isl.getIslandLevel(pid) >= (int)req.getValue();
                }
                case ITEM_OWNED -> {
                    String itemId = req.getTarget().replace("ITEM_","");
                    var items = (com.peropixel.sbitems.SBItems) Bukkit.getPluginManager().getPlugin("SB-Items");
                    if (items == null) yield true;
                    for (org.bukkit.inventory.ItemStack stack : player.getInventory().getContents()) {
                        if (items.getItemRegistry().fromItemStack(stack)
                            .map(d -> d.getItemId().equals(itemId)).orElse(false)) yield true;
                    }
                    yield false;
                }
                case REPUTATION_LEVEL -> {
                    yield plugin.getReputationManager().getLevel(pid, "GUILD") >= (int)req.getValue();
                }
            };
        } catch (Exception e) { return true; } // don't block if integration unavailable
    }

    // ------------------------------------------------------------------
    // Objective matching
    // ------------------------------------------------------------------

    private boolean matchesObjective(QuestObjective obj, ObjectiveType type, String target) {
        if (obj.getType() != type) return false;
        String t = obj.getTarget().toUpperCase();
        return t.equals("ANY") || t.equals(target.toUpperCase())
            || (t.equals("LOG") && target.toUpperCase().endsWith("_LOG"))
            || (t.equals("CROP") && isCrop(target))
            || (t.equals("STONE") && isStoneType(target))
            || (t.equals("FISH") && isFishType(target));
    }

    private boolean isCrop(String m){ return m.contains("WHEAT")||m.contains("CARROT")||m.contains("POTATO")||m.contains("BEETROOT")||m.contains("MELON")||m.contains("PUMPKIN")||m.contains("SUGAR_CANE")||m.contains("NETHER_WART"); }
    private boolean isStoneType(String m){ return m.contains("STONE")||m.contains("COBBLESTONE")||m.contains("DEEPSLATE")||m.equals("OBSIDIAN")||m.equals("NETHERRACK")||m.equals("BLACKSTONE"); }
    private boolean isFishType(String m){ return m.contains("COD")||m.contains("SALMON")||m.contains("TROPICAL")||m.contains("PUFFERFISH")||m.equals("FISH"); }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    public UUID resolveProfileId(Player player) {
        try {
            var api = Bukkit.getServicesManager().load(com.peropixel.sbprofiles.api.ProfilesAPI.class);
            if (api != null) { UUID v = api.getActiveVirtualUuid(player.getUniqueId()); if (v != null) return v; }
        } catch (Exception ignored) {}
        return player.getUniqueId();
    }

    private String formatTime(long ms) {
        long s=ms/1000,m=s/60,h=m/60,d=h/24;
        if(d>0) return d+"d "+(h%24)+"h";
        if(h>0) return h+"h "+(m%60)+"m";
        if(m>0) return m+"m "+(s%60)+"s";
        return s+"s";
    }
}
