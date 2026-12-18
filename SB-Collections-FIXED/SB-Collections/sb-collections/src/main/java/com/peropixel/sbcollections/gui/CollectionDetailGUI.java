package com.peropixel.sbcollections.gui;

import com.peropixel.sbcollections.SBCollections;
import com.peropixel.sbcollections.model.*;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.inventory.*;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 54-slot detail view for one CollectionCategory.
 * Shows all 5 tiers, XP progress, rewards (locked/unlocked), and choice prompts.
 *
 * Layout:
 *   Slot 4   → category icon with XP bar
 *   Slots 10-16 → Tier I rewards
 *   Slots 19-25 → Tier II rewards
 *   Slots 28-34 → Tier III rewards
 *   Slots 37-43 → Tier IV rewards (+ choice if applicable)
 *   Slot 49  → Tier V rewards summary
 *   Slot 0   → Back button
 *   Slot 8   → Close
 */
public class CollectionDetailGUI implements Listener {

    private static final String TITLE_PREFIX = ChatColor.DARK_PURPLE + "✦ Collection: ";
    private final SBCollections plugin;
    private final Map<UUID, CollectionCategory> viewing = new ConcurrentHashMap<>();

    public CollectionDetailGUI(SBCollections plugin) { this.plugin = plugin; }

    public void open(Player player, CollectionCategory cat) {
        viewing.put(player.getUniqueId(), cat);
        UUID pid = plugin.getCollectionEngine().resolveProfileIdPublic(player);
        CollectionProgress prog = plugin.getProgressManager().getProgress(pid, cat);
        List<CollectionTier> tiers = plugin.getCollectionRegistry().getTiers(cat);

        Inventory inv = Bukkit.createInventory(null, 54, TITLE_PREFIX + cat.getDisplayName());
        border(inv);

        // Category header (slot 4)
        int curTier = prog.getTier();
        long xp = prog.getXp();
        long nextXp = curTier < 5
            ? tiers.stream().filter(t -> t.getTier() == curTier + 1).mapToLong(CollectionTier::getXpRequired).findFirst().orElse(250_000L)
            : 250_000L;
        int bars = curTier == 5 ? 10 : (int)(Math.min(1.0, (double)(xp - tierThreshold(curTier)) / Math.max(1, nextXp - tierThreshold(curTier))) * 10);
        String bar = "§a" + "▮".repeat(Math.max(0,bars)) + "§8" + "▮".repeat(Math.max(0,10-bars));

        inv.setItem(4, named(cat.getGuiIcon(), "§6" + cat.getIcon() + " " + cat.getDisplayName(),
            "§7" + cat.getDescription(), "",
            "§6Current Tier: §e" + (curTier == 0 ? "None" : "Tier " + roman(curTier)),
            "§7XP: §f" + xp + (curTier < 5 ? " / " + nextXp : " §a(MAX)"),
            bar));

        // Tier rows — each tier gets a row of slots
        int[][] tierSlots = {
            {10,11,12,13,14,15,16},
            {19,20,21,22,23,24,25},
            {28,29,30,31,32,33,34},
            {37,38,39,40,41,42,43}
        };

        for (int ti = 0; ti < Math.min(4, tiers.size()); ti++) {
            CollectionTier tier = tiers.get(ti);
            boolean unlocked = curTier >= tier.getTier();
            boolean pendingChoice = unlocked && tier.hasChoiceReward() && prog.getChoice(tier.getTier()) == null;

            // Tier label slot
            inv.setItem(tierSlots[ti][0], named(
                unlocked ? Material.LIME_DYE : Material.GRAY_DYE,
                (unlocked ? "§a" : "§7") + "Tier " + tier.getRomanTier() + " — " + tier.getTierTitle(),
                "§7XP required: §f" + tier.getXpRequired(),
                unlocked ? "§a✔ Unlocked" : "§c✗ Locked"));

            // Rewards
            List<CollectionReward> rewards = tier.getRewards();
            for (int ri = 0; ri < Math.min(5, rewards.size()); ri++) {
                CollectionReward reward = rewards.get(ri);
                boolean claimed = prog.hasClaimed(reward.getRewardId());
                boolean isChoice = reward.getType() == RewardType.CHOICE_REWARD;

                Material iconMat = switch (reward.getType()) {
                    case ITEM_UNLOCK, MATERIAL_UNLOCK -> Material.CHEST;
                    case RECIPE_UNLOCK    -> Material.BOOK;
                    case STAT_BONUS       -> Material.DIAMOND;
                    case CRAFTING_SPEED_BONUS -> Material.CLOCK;
                    case MINION_BONUS     -> Material.COMPARATOR;
                    case SKILL_XP_BONUS   -> Material.EXPERIENCE_BOTTLE;
                    case ENCHANT_UNLOCK   -> Material.ENCHANTING_TABLE;
                    default               -> Material.NETHER_STAR;
                };

                String statusLine = !unlocked ? "§8🔒 Locked" : claimed ? "§a✔ Claimed" : "§e⬡ Available";
                String actionLine = (pendingChoice && !claimed) ? "§eClick to choose!" : "";

                inv.setItem(tierSlots[ti][ri + 1], named(
                    unlocked && claimed ? iconMat : Material.GRAY_STAINED_GLASS_PANE,
                    (unlocked ? "§e" : "§8") + reward.getDisplayName(),
                    "§7" + reward.getDescription(),
                    "", statusLine,
                    actionLine.isBlank() ? null : actionLine));
            }

            // Pending choice indicator
            if (pendingChoice) {
                inv.setItem(tierSlots[ti][6], named(Material.BLAZE_POWDER,
                    "§d§l⚡ CHOOSE A REWARD!",
                    "§7Click the reward you want above.",
                    "§cThis choice is permanent!"));
            }
        }

        // Tier 5 summary (slot 49) — special endgame tier
        if (tiers.size() >= 5) {
            CollectionTier t5 = tiers.get(4);
            boolean t5unlocked = curTier >= 5;
            inv.setItem(49, named(
                t5unlocked ? Material.NETHER_STAR : Material.GRAY_DYE,
                (t5unlocked ? "§d§l" : "§8") + "Tier V — " + t5.getTierTitle(),
                "§7XP: §f" + t5.getXpRequired(),
                "",
                t5unlocked ? "§d✔ MASTERED!" : "§8🔒 " + t5.getXpRequired() + " XP required",
                "",
                t5unlocked ? "§aAll rewards claimed!" : "§7Complete Tier IV first"));
        }

        inv.setItem(0,  named(Material.ARROW, "§eBack", "§7Return to Collections"));
        inv.setItem(8,  named(Material.BARRIER, ChatColor.RED + "Close"));
        player.openInventory(inv);
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (!event.getView().getTitle().startsWith(TITLE_PREFIX)) return;
        event.setCancelled(true);

        int slot = event.getRawSlot();
        CollectionCategory cat = viewing.get(player.getUniqueId());
        if (cat == null) return;

        if (slot == 0) { player.closeInventory(); plugin.getCollectionMenuGUI().open(player); return; }
        if (slot == 8) { player.closeInventory(); return; }

        // Detect choice reward clicks
        UUID pid = plugin.getCollectionEngine().resolveProfileIdPublic(player);
        CollectionProgress prog = plugin.getProgressManager().getProgress(pid, cat);
        List<CollectionTier> tiers = plugin.getCollectionRegistry().getTiers(cat);

        int[][] tierSlots = {
            {10,11,12,13,14,15,16},
            {19,20,21,22,23,24,25},
            {28,29,30,31,32,33,34},
            {37,38,39,40,41,42,43}
        };

        for (int ti = 0; ti < Math.min(4, tiers.size()); ti++) {
            CollectionTier tier = tiers.get(ti);
            if (prog.getTier() < tier.getTier()) continue;
            if (!tier.hasChoiceReward()) continue;
            if (prog.getChoice(tier.getTier()) != null) continue;

            List<CollectionReward> rewards = tier.getRewards();
            for (int ri = 0; ri < Math.min(5, rewards.size()); ri++) {
                if (slot == tierSlots[ti][ri + 1]) {
                    CollectionReward reward = rewards.get(ri);
                    boolean selected = plugin.getCollectionEngine()
                        .selectChoiceReward(player, cat, tier.getTier(), reward.getRewardId());
                    if (selected) {
                        player.closeInventory();
                        plugin.getCollectionDetailGUI().open(player, cat);
                    }
                    return;
                }
            }
        }
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        if (!(event.getPlayer() instanceof Player p)) return;
        if (event.getView().getTitle().startsWith(TITLE_PREFIX)) viewing.remove(p.getUniqueId());
    }

    private long tierThreshold(int tier) {
        long[] t = {0,0,1_000,5_000,20_000,75_000};
        return tier < t.length ? t[tier] : 0;
    }

    private String roman(int n) {
        String[] r = {"","I","II","III","IV","V"};
        return n < r.length ? r[n] : String.valueOf(n);
    }

    private void border(Inventory inv) {
        ItemStack g = named(Material.GRAY_STAINED_GLASS_PANE, " ");
        for (int i = 0; i < inv.getSize(); i++) inv.setItem(i, g);
    }

    private ItemStack named(Material m, String name, String... lore) {
        ItemStack s = new ItemStack(m); ItemMeta meta = s.getItemMeta();
        meta.setDisplayName(name);
        List<String> l = new ArrayList<>();
        for (String line : lore) if (line != null) l.add(line);
        if (!l.isEmpty()) meta.setLore(l);
        s.setItemMeta(meta); return s;
    }
}
