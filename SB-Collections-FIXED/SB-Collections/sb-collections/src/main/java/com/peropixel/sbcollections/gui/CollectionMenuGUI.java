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
 * Main 54-slot Collection Hub GUI showing all 10 categories.
 * Clicking a category opens CollectionDetailGUI for that category.
 */
public class CollectionMenuGUI implements Listener {

    private static final String TITLE = ChatColor.DARK_PURPLE + "✦ " + ChatColor.GOLD + "Collections";

    // Category icon positions in the 54-slot GUI
    private static final int[] CAT_SLOTS = {10,11,12,13,14,15,16, 28,29,30,31,32};
    private final SBCollections plugin;
    private final Map<UUID, Long> lastOpen = new ConcurrentHashMap<>();

    public CollectionMenuGUI(SBCollections plugin) { this.plugin = plugin; }

    public void open(Player player) {
        UUID pid = plugin.getCollectionEngine().resolveProfileIdPublic(player);
        Inventory inv = Bukkit.createInventory(null, 54, TITLE);
        border(inv);

        CollectionCategory[] cats = CollectionCategory.values();
        for (int i = 0; i < Math.min(CAT_SLOTS.length, cats.length); i++) {
            CollectionCategory cat = cats[i];
            CollectionProgress prog = plugin.getProgressManager().getProgress(pid, cat);
            int tier = prog.getTier();
            long xp  = prog.getXp();
            long next = tier < 5
                ? plugin.getCollectionRegistry().getTier(cat, tier + 1).map(CollectionTier::getXpRequired).orElse(250_000L)
                : 250_000L;

            // Progress bar (10 chars)
            int bars = tier == 5 ? 10 : (int)((xp - (tier > 0 ? tierXp(tier) : 0)) * 10.0 / Math.max(1, next - (tier > 0 ? tierXp(tier) : 0)));
            bars = Math.max(0, Math.min(10, bars));
            String bar = "§a" + "▮".repeat(bars) + "§8" + "▮".repeat(10 - bars);

            // Color by tier
            String tierColor = switch (tier) {
                case 0 -> "§7"; case 1 -> "§f"; case 2 -> "§a"; case 3 -> "§b"; case 4 -> "§6"; default -> "§d";
            };
            String tierLabel = tier == 0 ? "§7Not started" : tierColor + "Tier " + CollectionTier_roman(tier);

            List<String> lore = new ArrayList<>();
            lore.add("§7" + cat.getDescription());
            lore.add("");
            lore.add("§6Progress: " + tierLabel);
            lore.add("§7XP: §f" + xp + (tier < 5 ? " §7/ §f" + next : " §a(MAX)"));
            lore.add(bar);
            lore.add("");
            if (tier < 5) {
                long needed = next - xp;
                lore.add("§7Next tier in: §f" + needed + " XP");
            }
            lore.add("");
            lore.add("§eClick to view details");

            inv.setItem(CAT_SLOTS[i], named(cat.getGuiIcon(),
                tierColor + cat.getIcon() + " " + cat.getDisplayName(), lore.toArray(new String[0])));
        }

        // Stats summary (slot 49)
        double craftBonus = plugin.getCollectionEngine().getCraftingSpeedBonus(pid);
        double minionBonus = plugin.getCollectionEngine().getMinionBonus(pid);
        inv.setItem(49, named(Material.NETHER_STAR, "§6✦ Your Collection Bonuses",
            "§7Crafting Speed: §a+" + String.format("%.0f", craftBonus * 100) + "%",
            "§7Minion Output: §a+" + String.format("%.0f", minionBonus * 100) + "%",
            "",
            "§7More bonuses shown per category!"));

        inv.setItem(8, named(Material.BARRIER, ChatColor.RED + "Close"));
        player.openInventory(inv);
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (!TITLE.equals(event.getView().getTitle())) return;
        event.setCancelled(true);
        int slot = event.getRawSlot();
        if (slot == 8) { player.closeInventory(); return; }

        CollectionCategory[] cats = CollectionCategory.values();
        for (int i = 0; i < Math.min(CAT_SLOTS.length, cats.length); i++) {
            if (slot == CAT_SLOTS[i]) {
                player.closeInventory();
                plugin.getCollectionDetailGUI().open(player, cats[i]);
                return;
            }
        }
    }

    private long tierXp(int tier) {
        long[] xp = {0,0,1_000,5_000,20_000,75_000};
        return tier < xp.length ? xp[tier] : 0;
    }

    private String CollectionTier_roman(int n) {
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
        if (lore.length > 0) meta.setLore(Arrays.asList(lore));
        s.setItemMeta(meta); return s;
    }
}
