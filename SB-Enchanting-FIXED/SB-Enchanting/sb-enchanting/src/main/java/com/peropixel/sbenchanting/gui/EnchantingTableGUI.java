package com.peropixel.sbenchanting.gui;

import com.peropixel.sbenchanting.SBEnchanting;
import com.peropixel.sbenchanting.model.*;
import com.peropixel.sbenchanting.session.EnchantingSession;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.inventory.*;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 54-slot custom Enchanting Table GUI.
 *
 * Layout:
 *   Slot 4  → item being enchanted (player places it here)
 *   Slots 10-16 → enchant selection tabs (STAT / ABILITY / SPECIAL)
 *   Slots 19-43 → available enchant list (paginated)
 *   Slot 22 → selected enchant detail (success %, materials, current level)
 *   Slot 31 → ENCHANT button
 *   Slot 33 → OVER-ENCHANT toggle (red/green)
 *   Slot 49 → material status (have / need)
 *   Slot 45 → prev page, slot 53 → next page
 *   Slot 8  → close
 */
public class EnchantingTableGUI implements Listener {

    private static final String TITLE = ChatColor.DARK_PURPLE + "✦ " + ChatColor.GOLD + "Enchanting Table";
    private static final int ITEM_SLOT     = 4;
    private static final int ENCHANT_BTN   = 31;
    private static final int OVER_TOGGLE   = 33;
    private static final int DETAIL_SLOT   = 22;
    private static final int MATERIAL_SLOT = 49;
    private static final int[] ENCHANT_SLOTS = {19,20,21,23,24,25,28,29,30,32,34,35,37,38,39,40,41};
    private static final int[] TAB_SLOTS = {10,11,12};

    private final SBEnchanting plugin;
    private final Map<UUID, EnchantingSession> sessions  = new ConcurrentHashMap<>();
    private final Map<UUID, String>            selTab    = new ConcurrentHashMap<>();
    private final Map<UUID, String>            selEnchant= new ConcurrentHashMap<>();
    private final Map<UUID, Integer>           pages     = new ConcurrentHashMap<>();

    public EnchantingTableGUI(SBEnchanting plugin) { this.plugin = plugin; }

    // ------------------------------------------------------------------
    // Open
    // ------------------------------------------------------------------

    public void open(Player player, ItemStack itemToEnchant) {
        ItemStack moved = null;
        if (itemToEnchant != null && itemToEnchant.getType() != Material.AIR) {
            // Move the real item out of the player's hand so close/return cannot duplicate it.
            moved = itemToEnchant.clone();
            player.getInventory().setItemInMainHand(null);
        }
        EnchantingSession session = new EnchantingSession(player, moved);
        sessions.put(player.getUniqueId(), session);
        selTab.put(player.getUniqueId(), "ALL");
        pages.put(player.getUniqueId(), 0);

        Inventory inv = Bukkit.createInventory(null, 54, TITLE);
        border(inv);
        render(player, inv, session);
        player.openInventory(inv);
    }

    private void render(Player player, Inventory inv, EnchantingSession session) {
        String tab    = selTab.getOrDefault(player.getUniqueId(), "ALL");
        int    pg     = pages.getOrDefault(player.getUniqueId(), 0);
        String selId  = selEnchant.get(player.getUniqueId());
        boolean over  = session.isOverEnchantMode();

        // Item slot
        ItemStack item = session.getTargetItem();
        inv.setItem(ITEM_SLOT, item != null ? item.clone() : named(Material.GRAY_STAINED_GLASS_PANE, "§7Place item here"));

        // Type tabs
        inv.setItem(TAB_SLOTS[0], named(tab.equals("ALL")    ? Material.LIME_DYE : Material.GRAY_DYE,     (tab.equals("ALL")    ?"§a§l":"§7")+"ALL"));
        inv.setItem(TAB_SLOTS[1], named(tab.equals("STAT")   ? Material.LIME_DYE : Material.GRAY_DYE,     (tab.equals("STAT")   ?"§a§l":"§7")+"STAT"));
        inv.setItem(TAB_SLOTS[2], named(tab.equals("ABILITY") ? Material.LIME_DYE : Material.GRAY_DYE,   (tab.equals("ABILITY") ?"§a§l":"§7")+"ABILITY / SPECIAL"));

        // Enchant list
        List<EnchantDefinition> filtered = plugin.getEnchantRegistry().getAll().stream()
            .filter(e -> tab.equals("ALL") || e.getType().name().equals(tab) || (tab.equals("ABILITY") && e.getType() == EnchantType.SPECIAL))
            .filter(e -> item == null || matchesItem(item, e))
            .sorted(Comparator.comparing(EnchantDefinition::getDisplayName))
            .toList();

        int start = pg * ENCHANT_SLOTS.length;
        for (int i = 0; i < ENCHANT_SLOTS.length; i++) inv.setItem(ENCHANT_SLOTS[i], named(Material.GRAY_STAINED_GLASS_PANE, " "));
        for (int i = 0; i < ENCHANT_SLOTS.length && start + i < filtered.size(); i++) {
            EnchantDefinition def = filtered.get(start + i);
            int curLevel = item != null ? session.getCurrentEnchants().getLevel(def.getEnchantId()) : 0;
            boolean isSel = def.getEnchantId().equals(selId);
            inv.setItem(ENCHANT_SLOTS[i], enchantIcon(def, curLevel, isSel, over));
        }

        // Detail panel
        if (selId != null) {
            plugin.getEnchantRegistry().get(selId).ifPresent(def -> {
                int cur = item != null ? session.getCurrentEnchants().getLevel(def.getEnchantId()) : 0;
                double chance = item != null ? plugin.getEnchantingEngine().calculateSuccess(player, def, item, over) : def.getBaseSuccessRate();
                inv.setItem(DETAIL_SLOT, enchantDetail(def, cur, chance, over));
                inv.setItem(MATERIAL_SLOT, materialStatus(player, def));
                inv.setItem(ENCHANT_BTN, named(item != null ? Material.ENCHANTING_TABLE : Material.BARRIER,
                    item != null ? "§a§l✦ ENCHANT" : "§cPlace item first",
                    item != null ? "§7Success: §a" + String.format("%.1f%%", chance * 100) : "",
                    item != null ? "§eClick to enchant!" : ""));
            });
        } else {
            inv.setItem(DETAIL_SLOT, named(Material.BOOK, "§7Select an enchant"));
            inv.setItem(ENCHANT_BTN, named(Material.GRAY_STAINED_GLASS_PANE, " "));
            inv.setItem(MATERIAL_SLOT, named(Material.GRAY_STAINED_GLASS_PANE, " "));
        }

        // Over-enchant toggle
        inv.setItem(OVER_TOGGLE, named(over ? Material.LIME_CONCRETE : Material.RED_CONCRETE,
            over ? "§a✦ Over-Enchant: ON" : "§c✦ Over-Enchant: OFF",
            "§7Push beyond max level",
            over ? "§c⚠ High failure risk!" : "§eClick to enable"));

        // Navigation
        if (pg > 0) inv.setItem(45, named(Material.ARROW, "§e← Previous"));
        else inv.setItem(45, named(Material.GRAY_STAINED_GLASS_PANE, " "));
        if (start + ENCHANT_SLOTS.length < filtered.size()) inv.setItem(53, named(Material.ARROW, "§eNext →"));
        else inv.setItem(53, named(Material.GRAY_STAINED_GLASS_PANE, " "));

        inv.setItem(8, named(Material.BARRIER, ChatColor.RED + "Close"));
    }

    // ------------------------------------------------------------------
    // Click handler
    // ------------------------------------------------------------------

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (!TITLE.equals(event.getView().getTitle())) return;

        int slot = event.getRawSlot();
        EnchantingSession session = sessions.get(player.getUniqueId());
        if (session == null) return;

        // Player inventory clicks must stay allowed so items can be moved in/out
        if (slot >= event.getView().getTopInventory().getSize()) {
            return;
        }

        // Allow taking/placing item in slot 4
        if (slot == ITEM_SLOT) {
            event.setCancelled(false);
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                ItemStack placed = event.getView().getTopInventory().getItem(ITEM_SLOT);
                session.setTargetItem(placed);
                session.refreshEnchants(plugin);
                renderRefresh(player);
            }, 1L);
            return;
        }

        event.setCancelled(true);
        if (event.getCurrentItem() == null || event.getCurrentItem().getType() == Material.AIR) return;

        // Close
        if (slot == 8) { returnItem(player, session); player.closeInventory(); return; }

        // Tabs
        if (slot == TAB_SLOTS[0]) { selTab.put(player.getUniqueId(), "ALL");    pages.put(player.getUniqueId(), 0); renderRefresh(player); return; }
        if (slot == TAB_SLOTS[1]) { selTab.put(player.getUniqueId(), "STAT");   pages.put(player.getUniqueId(), 0); renderRefresh(player); return; }
        if (slot == TAB_SLOTS[2]) { selTab.put(player.getUniqueId(), "ABILITY");pages.put(player.getUniqueId(), 0); renderRefresh(player); return; }

        // Navigation
        if (slot == 45) { pages.merge(player.getUniqueId(), -1, Integer::sum); renderRefresh(player); return; }
        if (slot == 53) { pages.merge(player.getUniqueId(),  1, Integer::sum); renderRefresh(player); return; }

        // Over-enchant toggle
        if (slot == OVER_TOGGLE) { session.setOverEnchantMode(!session.isOverEnchantMode()); renderRefresh(player); return; }

        // Enchant button
        if (slot == ENCHANT_BTN) {
            String eid = selEnchant.get(player.getUniqueId());
            if (eid == null || session.getTargetItem() == null) return;
            plugin.getEnchantRegistry().get(eid).ifPresent(def -> {
                session.setSelectedEnchant(def);
                EnchantOutcome outcome = plugin.getEnchantingEngine().applyEnchant(session);
                // Update item in GUI slot
                inv(player).setItem(ITEM_SLOT, session.getTargetItem());
                renderRefresh(player);
            });
            return;
        }

        // Enchant list selection
        String tab = selTab.getOrDefault(player.getUniqueId(), "ALL");
        int pg = pages.getOrDefault(player.getUniqueId(), 0);
        List<EnchantDefinition> filtered = plugin.getEnchantRegistry().getAll().stream()
            .filter(e -> tab.equals("ALL") || e.getType().name().equals(tab) || (tab.equals("ABILITY") && e.getType() == EnchantType.SPECIAL))
            .filter(e -> session.getTargetItem() == null || matchesItem(session.getTargetItem(), e))
            .sorted(Comparator.comparing(EnchantDefinition::getDisplayName)).toList();
        int start = pg * ENCHANT_SLOTS.length;
        for (int i = 0; i < ENCHANT_SLOTS.length; i++) {
            if (slot == ENCHANT_SLOTS[i]) {
                int idx = start + i;
                if (idx < filtered.size()) { selEnchant.put(player.getUniqueId(), filtered.get(idx).getEnchantId()); renderRefresh(player); }
                return;
            }
        }
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        if (!(event.getPlayer() instanceof Player player)) return;
        if (!TITLE.equals(event.getView().getTitle())) return;
        EnchantingSession session = sessions.remove(player.getUniqueId());
        selTab.remove(player.getUniqueId()); selEnchant.remove(player.getUniqueId()); pages.remove(player.getUniqueId());
        if (session != null) returnItem(player, session);
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private void returnItem(Player player, EnchantingSession session) {
        ItemStack item = session.getTargetItem();
        session.setTargetItem(null);
        if (item != null && item.getType() != Material.AIR) {
            if (player.getInventory().firstEmpty() == -1) player.getWorld().dropItemNaturally(player.getLocation(), item);
            else player.getInventory().addItem(item);
        }
    }

    private void renderRefresh(Player p) {
        Inventory top = inv(p);
        if (top == null) return;
        EnchantingSession session = sessions.get(p.getUniqueId());
        if (session != null) render(p, top, session);
    }

    private Inventory inv(Player p) {
        var view = p.getOpenInventory();
        return view != null && TITLE.equals(view.getTitle()) ? view.getTopInventory() : null;
    }

    private boolean matchesItem(ItemStack item, EnchantDefinition def) {
        if (def.getItemTypeRestriction() == null) return true;
        try {
            var itemsPlugin = (com.peropixel.sbitems.SBItems) org.bukkit.Bukkit.getPluginManager().getPlugin("SB-Items");
            if (itemsPlugin == null) return true;
            return itemsPlugin.getItemRegistry().fromItemStack(item)
                .map(d -> d.getType().name().equals(def.getItemTypeRestriction()))
                .orElse(true);
        } catch (Exception e) { return true; }
    }

    private ItemStack enchantIcon(EnchantDefinition def, int curLevel, boolean selected, boolean over) {
        Material mat = switch (def.getType()) {
            case STAT    -> Material.BOOK;
            case ABILITY -> Material.BLAZE_ROD;
            case SPECIAL -> Material.NETHER_STAR;
        };
        int nextLevel = curLevel + 1;
        double rate = def.getSuccessRateAtLevel(nextLevel) * (over ? 0.60 : 1.0);
        List<String> lore = new ArrayList<>();
        lore.add("§7" + def.getType().getIcon() + " " + def.getType().getDisplayName());
        lore.add("§7Current: §f" + (curLevel == 0 ? "None" : "Level " + curLevel));
        lore.add("§7Next: §f" + nextLevel + " / " + (over ? def.getOverEnchantMaxLevel() : def.getMaxLevel()));
        lore.add("§7Success: §a" + String.format("%.0f%%", rate * 100));
        lore.add(""); lore.add("§7" + def.getDescription());
        if (selected) lore.add(""); lore.add(selected ? "§a► SELECTED" : "§eClick to select");
        ItemStack s = new ItemStack(selected ? Material.LIME_CONCRETE : mat);
        ItemMeta m = s.getItemMeta();
        m.setDisplayName(def.getDisplayName() + (curLevel > 0 ? " §7" + levelRoman(curLevel) : ""));
        m.setLore(lore); s.setItemMeta(m); return s;
    }

    private ItemStack enchantDetail(EnchantDefinition def, int curLevel, double chance, boolean over) {
        List<String> lore = new ArrayList<>();
        lore.add("§7" + def.getDescription());
        lore.add("");
        lore.add("§7Current level: §f" + (curLevel == 0 ? "None" : curLevel));
        lore.add("§7Next level: §f" + (curLevel + 1));
        lore.add("§7Success chance: §a" + String.format("%.1f%%", chance * 100));
        if (over) lore.add("§c⚠ Over-enchant mode active!");
        lore.add("");
        lore.add("§6Required materials:");
        def.getRequiredMaterials().forEach((mat, qty) -> lore.add("§7  " + mat.name() + " ×" + qty));
        if (def.getFailurePenalty() > 0) { lore.add(""); lore.add("§cFail penalty: §f" + (int)(def.getFailurePenalty()*100) + "% downgrade risk"); }
        if (!def.getIncompatibleWith().isEmpty()) { lore.add(""); lore.add("§cIncompatible: §f" + String.join(", ", def.getIncompatibleWith())); }
        if (!def.getSynergyWith().isEmpty()) { lore.add("§5Synergy: §f" + String.join(", ", def.getSynergyWith())); }
        return named(Material.ENCHANTING_TABLE, def.getDisplayName() + " — Detail", lore.toArray(new String[0]));
    }

    private ItemStack materialStatus(Player player, EnchantDefinition def) {
        List<String> lore = new ArrayList<>();
        lore.add("§7Materials required:");
        boolean hasAll = true;
        for (var e : def.getRequiredMaterials().entrySet()) {
            boolean has = player.getInventory().containsAtLeast(new ItemStack(e.getKey()), e.getValue());
            lore.add((has ? "§a✔" : "§c✘") + " §f" + e.getKey().name() + " ×" + e.getValue());
            if (!has) hasAll = false;
        }
        return named(hasAll ? Material.GREEN_CONCRETE : Material.RED_CONCRETE,
            hasAll ? "§a✔ All materials ready" : "§c✘ Missing materials", lore.toArray(new String[0]));
    }

    private String levelRoman(int n) {
        String[] r = {"","I","II","III","IV","V","VI","VII","VIII","IX","X","XI","XII","XIII","XIV","XV"};
        return n < r.length ? r[n] : String.valueOf(n);
    }

    private void border(Inventory inv) {
        ItemStack g = named(Material.GRAY_STAINED_GLASS_PANE, " ");
        for (int i = 0; i < inv.getSize(); i++) inv.setItem(i, g);
    }

    private ItemStack named(Material m, String name, String... lore) {
        ItemStack s = new ItemStack(m); ItemMeta meta = s.getItemMeta();
        meta.setDisplayName(name);
        if (lore.length > 0) meta.setLore(List.of(lore));
        s.setItemMeta(meta); return s;
    }
}
