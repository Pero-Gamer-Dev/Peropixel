package com.peropixel.sbquests.gui;

import com.peropixel.sbquests.SBQuests;
import com.peropixel.sbquests.model.*;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.inventory.*;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 54-slot Quest Detail GUI.
 * Slot 4   → Quest icon + full info
 * Slots 10-16 → Objectives (progress bars)
 * Slots 19-25 → Rewards
 * Slots 28-34 → Choice rewards (if applicable)
 * Slot 37 → Requirements
 * Slot 40 → Start / Claim / Abandon button
 * Slot 41 → Chain info
 * Slot 0  → Back | Slot 8 → Close
 */
public class QuestDetailGUI implements Listener {

    private static final String TITLE_PREFIX = ChatColor.GOLD + "✦ Quest: ";
    private final SBQuests plugin;
    private final Map<UUID, String> viewingQuest = new ConcurrentHashMap<>();

    public QuestDetailGUI(SBQuests plugin) { this.plugin = plugin; }

    public void open(Player player, Quest quest) {
        viewingQuest.put(player.getUniqueId(), quest.getQuestId());
        Inventory inv = Bukkit.createInventory(null, 54, TITLE_PREFIX + ChatColor.stripColor(quest.getName()));
        render(player, inv, quest);
        player.openInventory(inv);
    }

    private void render(Player player, Inventory inv, Quest quest) {
        UUID pid = plugin.getQuestEngine().resolveProfileId(player);
        PlayerQuestProgress prog = plugin.getProgressManager().getOrCreate(pid, quest.getQuestId());
        border(inv);

        // ── Quest header (slot 4) ─────────────────────────────────
        List<String> headerLore = new ArrayList<>();
        headerLore.add("§7" + quest.getDescription());
        headerLore.add("");
        headerLore.add("§7Type: " + quest.getType().getColor() + quest.getType().getIcon() + " " + quest.getType().getDisplayName());
        headerLore.add(quest.getDifficultyColor() + "✦ Difficulty: " + quest.getDifficultyLabel());
        if (quest.isRepeatable()) headerLore.add("§a♻ Repeatable " + (quest.getCooldownMs() > 0 ? "(cooldown)" : ""));
        if (quest.isHidden())     headerLore.add("§5🔍 Hidden Quest");
        if (quest.getChainNextQuestId() != null)
            headerLore.add("§e→ Chains to: §f" + plugin.getQuestRegistry().get(quest.getChainNextQuestId()).map(Quest::getName).orElse("???"));
        headerLore.add("");
        headerLore.add("§7Completions: §f" + prog.getCompletionCount());
        headerLore.add("§7Status: " + statusLabel(prog.getStatus()));
        headerLore.add("§7Overall: §f" + String.format("%.0f", prog.getOverallPercent(quest)) + "%");
        inv.setItem(4, named(quest.getType().getGuiMat(), quest.getName(), headerLore.toArray(new String[0])));

        // ── Objectives (row 2) ────────────────────────────────────
        inv.setItem(9, named(Material.BOOK, "§e§lObjectives"));
        List<QuestObjective> objs = quest.getObjectives();
        for (int i = 0; i < Math.min(6, objs.size()); i++) {
            QuestObjective obj = objs.get(i);
            long cur = Math.min(prog.getProgress(obj.getObjectiveId()), obj.getRequired());
            boolean done = cur >= obj.getRequired();
            int barFill = obj.getRequired() > 0 ? (int)(cur * 10 / obj.getRequired()) : 10;
            String bar = (done ? "§a" : "§e") + "▮".repeat(Math.max(0,barFill)) + "§8▮".repeat(Math.max(0,10-barFill));
            inv.setItem(10 + i, named(done ? Material.LIME_CONCRETE : Material.YELLOW_CONCRETE,
                (done ? "§a✔ " : "§e▸ ") + obj.getDisplayName(),
                "§7Progress: §f" + cur + " / " + obj.getRequired(),
                bar, done ? "§aObjective complete!" : "§7Keep going!"));
        }

        // ── Rewards (row 3) ───────────────────────────────────────
        inv.setItem(18, named(Material.CHEST, "§6§lRewards"));
        List<QuestReward> rewards = quest.getRewards();
        for (int i = 0; i < Math.min(6, rewards.size()); i++) {
            QuestReward r = rewards.get(i);
            Material mat = switch (r.getType()) {
                case COINS           -> Material.GOLD_INGOT;
                case SKILL_XP        -> Material.EXPERIENCE_BOTTLE;
                case COLLECTION_XP   -> Material.AMETHYST_SHARD;
                case ITEM, ENCHANTED_MATERIAL -> Material.CHEST;
                case RECIPE_UNLOCK   -> Material.BOOK;
                case CRATE_KEY       -> Material.TRIPWIRE_HOOK;
                case REPUTATION      -> Material.NETHER_STAR;
                default              -> Material.PAPER;
            };
            inv.setItem(19 + i, named(mat, r.getDisplayName()));
        }

        // ── Choice rewards (row 4) ────────────────────────────────
        if (quest.hasChoiceRewards()) {
            inv.setItem(27, named(Material.BLAZE_POWDER, "§d§lChoice Reward",
                "§7Pick ONE of the rewards below.", "§dChoose wisely — it's permanent!"));
            String chosen = prog.getChosenRewardId();
            List<QuestReward> choices = quest.getChoiceRewards();
            for (int i = 0; i < Math.min(5, choices.size()); i++) {
                QuestReward r = choices.get(i);
                boolean isSel = r.getRewardId().equals(chosen);
                inv.setItem(28 + i, named(isSel ? Material.LIME_CONCRETE : Material.PAPER,
                    (isSel ? "§a✔ " : "§7○ ") + r.getDisplayName(),
                    isSel ? "§aSelected!" : "§eClick to choose (after claiming)"));
            }
        }

        // ── Requirements (slot 37) ────────────────────────────────
        if (!quest.getRequirements().isEmpty()) {
            List<String> reqLore = new ArrayList<>();
            reqLore.add("§7Must meet all to start:");
            quest.getRequirements().forEach(r -> {
                boolean met = plugin.getQuestEngine().meetsRequirements(player, pid,
                    Quest.builder("_tmp").req(r).build());
                reqLore.add((met ? "§a✔ " : "§c✘ ") + r.getDisplayName());
            });
            inv.setItem(37, named(Material.IRON_BARS, "§c§lRequirements", reqLore.toArray(new String[0])));
        }

        // ── Action button (slot 40) ───────────────────────────────
        ItemStack action = switch (prog.getStatus()) {
            case AVAILABLE, FAILED -> named(Material.LIME_CONCRETE, "§a§l▶ START QUEST", "§7Click to begin this quest.");
            case ACTIVE            -> named(Material.YELLOW_CONCRETE, "§e§lIN PROGRESS", "§7Quest is active.","§cShift-click to abandon.");
            case COMPLETED         -> named(Material.GOLD_BLOCK, "§6§l✦ CLAIM REWARDS!", "§eClick to collect your rewards!");
            case CLAIMED           -> named(Material.GRAY_CONCRETE, "§7✔ CLAIMED", "§7Rewards already collected.", quest.isRepeatable() ? "§aRepeatable — cooldown applies." : "");
        };
        inv.setItem(40, action);

        // ── Navigation ────────────────────────────────────────────
        inv.setItem(0, named(Material.ARROW, "§eBack", "§7Return to Quest Journal"));
        inv.setItem(8, named(Material.BARRIER, ChatColor.RED + "Close"));
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (!event.getView().getTitle().startsWith(TITLE_PREFIX)) return;
        event.setCancelled(true);
        int slot = event.getRawSlot();
        String qid = viewingQuest.get(player.getUniqueId());
        if (qid == null) return;
        Quest quest = plugin.getQuestRegistry().get(qid).orElse(null);
        if (quest == null) return;
        UUID pid = plugin.getQuestEngine().resolveProfileId(player);
        PlayerQuestProgress prog = plugin.getProgressManager().getOrCreate(pid, qid);

        if (slot == 0) { player.closeInventory(); plugin.getQuestMenuGUI().open(player); return; }
        if (slot == 8) { player.closeInventory(); return; }

        if (slot == 40) {
            switch (prog.getStatus()) {
                case AVAILABLE, FAILED -> {
                    player.closeInventory();
                    plugin.getQuestEngine().startQuest(player, qid);
                }
                case ACTIVE -> {
                    if (event.isShiftClick()) {
                        plugin.getQuestEngine().abandonQuest(player, qid);
                        player.closeInventory();
                        plugin.getQuestMenuGUI().open(player);
                    }
                }
                case COMPLETED -> {
                    // If no choice rewards, claim immediately
                    if (!quest.hasChoiceRewards()) {
                        plugin.getQuestEngine().claimRewards(player, qid, null);
                        player.closeInventory();
                        plugin.getQuestMenuGUI().open(player);
                    } else {
                        player.sendMessage("§d✦ Choose a reward by clicking one below first!");
                    }
                }
                case CLAIMED -> {}
            }
            return;
        }

        // Choice reward clicks (slots 28-32)
        if (quest.hasChoiceRewards() && prog.getStatus() == PlayerQuestProgress.Status.COMPLETED) {
            List<QuestReward> choices = quest.getChoiceRewards();
            for (int i = 0; i < Math.min(5, choices.size()); i++) {
                if (slot == 28 + i) {
                    plugin.getQuestEngine().claimRewards(player, qid, choices.get(i).getRewardId());
                    player.closeInventory();
                    plugin.getQuestMenuGUI().open(player);
                    return;
                }
            }
        }
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        if (!(event.getPlayer() instanceof Player p)) return;
        if (event.getView().getTitle().startsWith(TITLE_PREFIX)) viewingQuest.remove(p.getUniqueId());
    }

    private String statusLabel(PlayerQuestProgress.Status s) {
        return switch (s) {
            case AVAILABLE -> "§f○ Available"; case ACTIVE    -> "§e⬡ In Progress";
            case COMPLETED -> "§a✔ Complete";  case CLAIMED   -> "§7✔ Claimed";
            case FAILED    -> "§c✗ Failed";
        };
    }

    private void border(Inventory inv) { ItemStack g=named(Material.GRAY_STAINED_GLASS_PANE," "); for(int i=0;i<inv.getSize();i++) inv.setItem(i,g); }
    private ItemStack named(Material m,String name,String... lore){ItemStack s=new ItemStack(m);ItemMeta meta=s.getItemMeta();meta.setDisplayName(name);if(lore.length>0){List<String>l=new ArrayList<>();for(String x:lore)if(x!=null&&!x.isEmpty())l.add(x);meta.setLore(l);}s.setItemMeta(meta);return s;}
}
