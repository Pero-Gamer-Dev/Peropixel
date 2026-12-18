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
 * Main 54-slot Quest Hub GUI.
 * Row 0: Category tabs (Tutorial / Progression / Daily / Weekly / Hidden / Active)
 * Rows 1-4: Quest list (filtered + paginated)
 * Row 5: Navigation + reputation display
 */
public class QuestMenuGUI implements Listener {

    private static final String TITLE = ChatColor.GOLD + "✦ Quest Journal";
    private static final int[] QUEST_SLOTS = {
        9,10,11,12,13,14,15,16,17,
        18,19,20,21,22,23,24,25,26,
        27,28,29,30,31,32,33,34,35,
        36,37,38,39,40,41,42,43,44
    };
    private static final int[] TAB_SLOTS = {0,1,2,3,4,5,6,7};

    private final SBQuests plugin;
    private final Map<UUID, String>  selTab = new ConcurrentHashMap<>();
    private final Map<UUID, Integer> pages  = new ConcurrentHashMap<>();

    public QuestMenuGUI(SBQuests plugin) { this.plugin = plugin; }

    public void open(Player player) {
        selTab.putIfAbsent(player.getUniqueId(), "ALL");
        pages.putIfAbsent(player.getUniqueId(), 0);
        renderAndOpen(player);
    }

    private void renderAndOpen(Player player) {
        Inventory inv = Bukkit.createInventory(null, 54, TITLE);
        render(player, inv);
        player.openInventory(inv);
    }

    private void render(Player player, Inventory inv) {
        UUID pid = plugin.getQuestEngine().resolveProfileId(player);
        String tab = selTab.getOrDefault(player.getUniqueId(), "ALL");
        int pg = pages.getOrDefault(player.getUniqueId(), 0);
        border(inv);

        // ── Category tabs ─────────────────────────────────────────
        String[] tabs = {"ALL","TUTORIAL","PROGRESSION","DAILY","WEEKLY","HIDDEN","ACTIVE"};
        String[] tabNames = {"§fAll","§eTutorial","§bProgression","§aDaily","§6Weekly","§5Hidden","§cActive"};
        Material[] tabMats = {Material.BOOK,Material.OAK_SIGN,Material.DIAMOND_SWORD,Material.SUNFLOWER,
                              Material.CLOCK,Material.ENDER_EYE,Material.BLAZE_POWDER};
        for (int i = 0; i < Math.min(tabs.length, TAB_SLOTS.length); i++) {
            boolean sel = tabs[i].equals(tab);
            inv.setItem(TAB_SLOTS[i], named(sel ? Material.LIME_CONCRETE : tabMats[i],
                (sel ? "§a§l" : "") + tabNames[i]));
        }

        // ── Quest list ────────────────────────────────────────────
        List<Quest> filtered = getFiltered(player, pid, tab);
        int start = pg * QUEST_SLOTS.length;
        for (int i = 0; i < QUEST_SLOTS.length; i++) {
            int idx = start + i;
            if (idx < filtered.size()) inv.setItem(QUEST_SLOTS[i], questIcon(filtered.get(idx), pid, player));
            else inv.setItem(QUEST_SLOTS[i], named(Material.GRAY_STAINED_GLASS_PANE, " "));
        }

        // ── Navigation ────────────────────────────────────────────
        if (pg > 0) inv.setItem(45, named(Material.ARROW, "§e← Previous"));
        else inv.setItem(45, named(Material.GRAY_STAINED_GLASS_PANE, " "));
        if (start + QUEST_SLOTS.length < filtered.size()) inv.setItem(53, named(Material.ARROW, "§eNext →"));
        else inv.setItem(53, named(Material.GRAY_STAINED_GLASS_PANE, " "));

        // ── Reputation display ────────────────────────────────────
        int repLevel = plugin.getReputationManager().getLevel(pid, "GUILD");
        long rep     = plugin.getReputationManager().getReputation(pid, "GUILD");
        long nextRep = plugin.getReputationManager().getNextThreshold(repLevel);
        String repColor = plugin.getReputationManager().getLevelColor(repLevel);
        String repName  = plugin.getReputationManager().getLevelName(repLevel);
        inv.setItem(49, named(Material.NETHER_STAR, "§6Reputation",
            repColor + repName + " §7(Level " + repLevel + ")",
            "§7XP: §f" + rep + " / " + nextRep,
            "§7-5% cooldown per reputation level"));

        // ── Active count ──────────────────────────────────────────
        int active = plugin.getProgressManager().getActive(pid).size();
        inv.setItem(46, named(Material.BLAZE_POWDER, "§cActive Quests: §f" + active,
            "§7You have §e" + active + "§7 active quest(s)."));

        inv.setItem(8, named(Material.BARRIER, ChatColor.RED + "Close"));
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (!TITLE.equals(event.getView().getTitle())) return;
        event.setCancelled(true);
        int slot = event.getRawSlot();
        UUID pid = plugin.getQuestEngine().resolveProfileId(player);
        String tab = selTab.getOrDefault(player.getUniqueId(), "ALL");
        int pg = pages.getOrDefault(player.getUniqueId(), 0);

        if (slot == 8) { player.closeInventory(); return; }
        if (slot == 45) { pages.put(player.getUniqueId(), Math.max(0, pg - 1)); refresh(player); return; }
        if (slot == 53) { pages.put(player.getUniqueId(), pg + 1); refresh(player); return; }

        // Tab clicks
        String[] tabs = {"ALL","TUTORIAL","PROGRESSION","DAILY","WEEKLY","HIDDEN","ACTIVE"};
        for (int i = 0; i < Math.min(tabs.length, TAB_SLOTS.length); i++) {
            if (slot == TAB_SLOTS[i]) { selTab.put(player.getUniqueId(), tabs[i]); pages.put(player.getUniqueId(), 0); refresh(player); return; }
        }

        // Quest slot clicks
        List<Quest> filtered = getFiltered(player, pid, tab);
        int start = pg * QUEST_SLOTS.length;
        for (int i = 0; i < QUEST_SLOTS.length; i++) {
            if (slot == QUEST_SLOTS[i]) {
                int idx = start + i;
                if (idx >= filtered.size()) return;
                Quest quest = filtered.get(idx);
                player.closeInventory();
                plugin.getQuestDetailGUI().open(player, quest);
                return;
            }
        }
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        if (!(event.getPlayer() instanceof Player p)) return;
        if (!TITLE.equals(event.getView().getTitle())) return;
        selTab.remove(p.getUniqueId()); pages.remove(p.getUniqueId());
    }

    private List<Quest> getFiltered(Player player, UUID pid, String tab) {
        return plugin.getQuestRegistry().getAll().stream()
            .filter(q -> {
                if (q.isHidden()) {
                    // Only show hidden quests if player has made progress on them or in HIDDEN tab
                    PlayerQuestProgress prog = plugin.getProgressManager().getOrCreate(pid, q.getQuestId());
                    boolean discovered = prog.getStatus() != PlayerQuestProgress.Status.AVAILABLE;
                    if (!tab.equals("HIDDEN") && !discovered) return false;
                }
                return switch (tab) {
                    case "TUTORIAL"    -> q.getType() == QuestType.TUTORIAL;
                    case "PROGRESSION" -> q.getType() == QuestType.PROGRESSION;
                    case "DAILY"       -> q.getType() == QuestType.DAILY;
                    case "WEEKLY"      -> q.getType() == QuestType.WEEKLY;
                    case "HIDDEN"      -> q.getType() == QuestType.HIDDEN;
                    case "ACTIVE"      -> plugin.getProgressManager().getOrCreate(pid, q.getQuestId()).getStatus() == PlayerQuestProgress.Status.ACTIVE;
                    default            -> true;
                };
            })
            .sorted(Comparator.comparingInt(Quest::getDifficultyScale).thenComparing(Quest::getName))
            .toList();
    }

    private ItemStack questIcon(Quest quest, UUID pid, Player player) {
        PlayerQuestProgress prog = plugin.getProgressManager().getOrCreate(pid, quest.getQuestId());
        Material mat = quest.isHidden() && prog.getStatus() == PlayerQuestProgress.Status.AVAILABLE
            ? Material.GRAY_STAINED_GLASS_PANE : quest.getType().getGuiMat();
        String statusColor = switch (prog.getStatus()) {
            case ACTIVE    -> "§e"; case COMPLETED -> "§a"; case CLAIMED -> "§7";
            case AVAILABLE -> "§f"; default        -> "§8";
        };
        String statusLabel = switch (prog.getStatus()) {
            case ACTIVE    -> "§e⬡ In Progress"; case COMPLETED -> "§a✔ Complete — Claim!";
            case CLAIMED   -> "§7✔ Claimed";     case AVAILABLE -> "§f○ Available";
            default        -> "§8✗";
        };
        List<String> lore = new ArrayList<>();
        if (quest.isHidden() && prog.getStatus() == PlayerQuestProgress.Status.AVAILABLE) {
            lore.add("§8This quest is hidden...");
            lore.add("§8Discover it through your adventures.");
        } else {
            lore.add("§7" + quest.getDescription());
            lore.add("");
            lore.add(quest.getDifficultyColor() + "✦ " + quest.getDifficultyLabel() + " Difficulty");
            lore.add(statusLabel);
            if (prog.getStatus() == PlayerQuestProgress.Status.ACTIVE) {
                lore.add("§7Progress: §f" + String.format("%.0f", prog.getOverallPercent(quest)) + "%");
                quest.getObjectives().forEach(o -> {
                    long cur = Math.min(prog.getProgress(o.getObjectiveId()), o.getRequired());
                    boolean done = cur >= o.getRequired();
                    lore.add("  " + (done ? "§a✔" : "§7▸") + " §f" + o.getDisplayName() + " §8[" + cur + "/" + o.getRequired() + "]");
                });
            }
            lore.add("");
            lore.add("§eClick to view details");
        }
        return named(mat, statusColor + quest.getName(), lore.toArray(new String[0]));
    }

    private void refresh(Player p) {
        Inventory top = p.getOpenInventory().getTopInventory();
        if (top != null && TITLE.equals(p.getOpenInventory().getTitle())) render(p, top);
    }

    private void border(Inventory inv) { ItemStack g=named(Material.GRAY_STAINED_GLASS_PANE," "); for(int i=0;i<inv.getSize();i++) inv.setItem(i,g); }
    private ItemStack named(Material m,String name,String... lore){ItemStack s=new ItemStack(m);ItemMeta meta=s.getItemMeta();meta.setDisplayName(name);if(lore.length>0)meta.setLore(Arrays.asList(lore));s.setItemMeta(meta);return s;}
}
