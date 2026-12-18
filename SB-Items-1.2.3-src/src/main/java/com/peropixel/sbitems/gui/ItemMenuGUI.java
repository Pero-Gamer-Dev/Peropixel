package com.peropixel.sbitems.gui;

import com.peropixel.sbitems.SBItems;
import com.peropixel.sbitems.model.*;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.inventory.*;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 54-slot Item Menu: category tabs, item display, upgrade/give admin button, stat display.
 * Players see all items they can use (or locked items grayed out).
 * Clicking an item shows info; Shift-click upgrades (if applicable).
 */
public class ItemMenuGUI implements Listener {

    private static final String TITLE = ChatColor.DARK_PURPLE + "✦ " + ChatColor.GOLD + "Item Compendium";
    private static final int[] TAB_SLOTS    = {1, 2, 3, 4, 5, 6, 7};
    private static final int[] ITEM_SLOTS   = {19,20,21,22,23,24,25, 28,29,30,31,32,33,34, 37,38,39,40,41,42,43};
    private static final Map<UUID, String>  viewing = new ConcurrentHashMap<>();
    private static final Map<UUID, Integer> page    = new ConcurrentHashMap<>();

    private static final List<String> CATEGORIES = List.of(
            "ALL","WEAPON","TOOL","ARMOR","ARTIFACT","MATERIAL","CONSUMABLE","SPECIAL"
    );

    private final SBItems plugin;

    public ItemMenuGUI(SBItems plugin) { this.plugin = plugin; }

    public void open(Player p) { open(p, viewing.getOrDefault(p.getUniqueId(), "ALL"), 0); }

    public void open(Player p, String cat, int pg) {
        viewing.put(p.getUniqueId(), cat);
        page.put(p.getUniqueId(), pg);

        Inventory inv = Bukkit.createInventory(null, 54, TITLE);
        border(inv);

        // Category tabs
        for (int i = 0; i < TAB_SLOTS.length && i < CATEGORIES.size(); i++) {
            String c = CATEGORIES.get(i);
            boolean sel = c.equals(cat);
            inv.setItem(TAB_SLOTS[i], named(sel ? Material.LIME_STAINED_GLASS_PANE : Material.GRAY_STAINED_GLASS_PANE,
                    (sel ? "§a§l" : "§7") + c));
        }

        // Filtered items
        List<SBItem> filtered = plugin.getItemRegistry().getAll().stream()
                .filter(it -> cat.equals("ALL") || it.getType().name().equals(cat))
                .sorted(Comparator.comparing(SBItem::getRarity).reversed().thenComparing(SBItem::getDisplayName))
                .toList();

        int start = pg * ITEM_SLOTS.length;
        for (int i = 0; i < ITEM_SLOTS.length; i++) {
            int idx = start + i;
            if (idx >= filtered.size()) break;
            inv.setItem(ITEM_SLOTS[i], buildPreview(filtered.get(idx), p));
        }

        // Navigation
        if (pg > 0) inv.setItem(45, named(Material.ARROW, "§e← Previous Page"));
        if (start + ITEM_SLOTS.length < filtered.size()) inv.setItem(53, named(Material.ARROW, "§eNext Page →"));

        // Player stats display (bottom center)
        ItemStats stats = plugin.getStatEngine().getCachedStats(p);
        List<String> sl = new ArrayList<>();
        sl.add("§7Your total equipped stats:");
        stats.asMap().forEach((st, v) -> sl.add("§7 " + stats.formatValue(st, v)));
        inv.setItem(49, named(Material.NETHER_STAR, "§6Your Stats", sl.toArray(new String[0])));

        // Close
        inv.setItem(8, named(Material.BARRIER, ChatColor.RED + "Close"));
        p.openInventory(inv);
    }

    private ItemStack buildPreview(SBItem item, Player p) {
        ItemStack stack = new ItemStack(item.getMaterial());
        ItemMeta meta = stack.getItemMeta();
        meta.setDisplayName(item.getRarity().formatName(item.getDisplayName()));
        List<String> lore = new ArrayList<>();
        lore.add(item.getRarity().getColorCode() + item.getType().getIcon() + " " + item.getRarity().getName() + " " + item.getType().getDisplayName());
        if (item.getDescription() != null) lore.add("§7" + item.getDescription());
        lore.add("");
        ItemStats eff = item.getEffectiveStats(0);
        eff.asMap().forEach((st, v) -> lore.add("§7 " + eff.formatValue(st, v)));
        if (!item.getAbilities().isEmpty()) {
            lore.add("");
            item.getAbilities().forEach(ab -> lore.add("§6✦ " + ab.getDisplayName()));
        }
        lore.add(""); lore.add("§eClick §7for full details");
        if (p.hasPermission("sbitems.admin")) lore.add("§cShift+Click §7to give to yourself");
        meta.setLore(lore);
        meta.setUnbreakable(true);
        if (item.getRarity().isGlowing()) {
            meta.addEnchant(org.bukkit.enchantments.Enchantment.LUCK_OF_THE_SEA, 1, true);
            meta.addItemFlags(org.bukkit.inventory.ItemFlag.HIDE_ENCHANTS, org.bukkit.inventory.ItemFlag.HIDE_UNBREAKABLE, org.bukkit.inventory.ItemFlag.HIDE_ATTRIBUTES);
        }
        stack.setItemMeta(meta);
        return stack;
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player p)) return;
        if (!TITLE.equals(event.getView().getTitle())) return;
        event.setCancelled(true);
        if (event.getCurrentItem() == null || event.getCurrentItem().getType() == Material.AIR) return;
        int slot = event.getRawSlot();
        String cat = viewing.getOrDefault(p.getUniqueId(), "ALL");
        int pg = page.getOrDefault(p.getUniqueId(), 0);

        if (slot == 8) { p.closeInventory(); return; }
        if (slot == 45 && pg > 0) { open(p, cat, pg - 1); return; }
        if (slot == 53) { open(p, cat, pg + 1); return; }

        // Category tabs
        for (int i = 0; i < TAB_SLOTS.length && i < CATEGORIES.size(); i++) {
            if (slot == TAB_SLOTS[i]) { open(p, CATEGORIES.get(i), 0); return; }
        }

        // Item slots
        List<SBItem> filtered = plugin.getItemRegistry().getAll().stream()
                .filter(it -> cat.equals("ALL") || it.getType().name().equals(cat))
                .sorted(Comparator.comparing(SBItem::getRarity).reversed().thenComparing(SBItem::getDisplayName))
                .toList();
        int start = pg * ITEM_SLOTS.length;
        for (int i = 0; i < ITEM_SLOTS.length; i++) {
            if (slot != ITEM_SLOTS[i]) continue;
            int idx = start + i;
            if (idx >= filtered.size()) return;
            SBItem item = filtered.get(idx);
            if (event.isShiftClick() && p.hasPermission("sbitems.admin")) {
                p.closeInventory();
                plugin.getItemManager().giveItem(p, item.getItemId());
            } else {
                plugin.getItemInfoGUI().open(p, item);
            }
            return;
        }
    }

    private void border(Inventory inv) { ItemStack g = named(Material.GRAY_STAINED_GLASS_PANE, " "); for (int i = 0; i < inv.getSize(); i++) inv.setItem(i, g); }
    private ItemStack named(Material m, String n, String... lore) { ItemStack s = new ItemStack(m); ItemMeta meta = s.getItemMeta(); meta.setDisplayName(n); if (lore.length > 0) meta.setLore(List.of(lore)); s.setItemMeta(meta); return s; }
}
