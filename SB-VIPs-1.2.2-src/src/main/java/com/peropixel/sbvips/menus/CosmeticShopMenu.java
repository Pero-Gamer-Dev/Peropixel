package com.peropixel.sbvips.menus;

import com.peropixel.sbvips.SBVIPs;
import com.peropixel.sbvips.cosmetics.CosmeticManager;
import com.peropixel.sbvips.cosmetics.CosmeticManager.Category;
import com.peropixel.sbvips.cosmetics.CosmeticManager.Item;
import com.peropixel.sbvips.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * /cosmeticshop - main menu with five categories; each opens its own sub-GUI where cosmetics can be
 * viewed, bought and equipped. Buying asks for a second click to confirm.
 *
 * <p>Only reacts to inventories whose holder is {@link MenuHolder} with id {@code cosmeticshop}; it never
 * looks at clicks anywhere else (an earlier version kept a "session" set and hijacked every other GUI).</p>
 */
public final class CosmeticShopMenu implements Listener {

    private static final String ID = "cosmeticshop";
    private static final String TITLE_MAIN = Text.color("&d&l✦ Cosmetic Shop");

    private static final int[] CATEGORY_SLOTS = {10, 11, 12, 13, 14, 15, 16};
    private static final int[] ITEM_SLOTS = {10, 11, 12, 13, 14, 15, 16, 19, 20, 21, 22, 23, 24, 25};
    private static final int MAIN_CLOSE = 22, SUB_BACK = 31, SUB_GEMS = 35, MAIN_GEMS = 26;
    private static final long CONFIRM_MS = 6000L;

    private final SBVIPs plugin;
    /** player -> "itemId@timestamp" of a purchase waiting for its confirming second click. */
    private final Map<UUID, String> pending = new ConcurrentHashMap<>();

    public CosmeticShopMenu(SBVIPs plugin) { this.plugin = plugin; }

    // ------------------------------------------------------------------
    // Open
    // ------------------------------------------------------------------

    public void open(Player player) {
        MenuHolder holder = new MenuHolder(ID);
        holder.extra = "main";
        Inventory inv = Bukkit.createInventory(holder, 27, TITLE_MAIN);
        holder.setInventory(inv);
        CosmeticManager cm = plugin.cosmetics();
        UUID uuid = player.getUniqueId();

        Category[] cats = Category.values();
        for (int i = 0; i < cats.length && i < CATEGORY_SLOTS.length; i++) {
            Category c = cats[i];
            List<String> lore = new ArrayList<>();
            lore.add(Text.color(c.blurb));
            lore.add("");
            lore.add(Text.color("&7Owned: &f" + cm.ownedCount(uuid, c) + "&7/&f" + CosmeticManager.inCategory(c).size()));
            String eq = cm.equippedNameIn(uuid, c);
            lore.add(Text.color("&7Equipped: " + (eq == null ? "&8none" : "&a" + eq)));
            lore.add("");
            lore.add(Text.color("&eClick to view, buy & equip"));
            inv.setItem(CATEGORY_SLOTS[i], build(c.icon, "&6&l" + c.title, lore, false));
        }
        inv.setItem(MAIN_CLOSE, build(Material.BARRIER, "&cClose", List.of(), false));
        inv.setItem(MAIN_GEMS, build(Material.GOLD_INGOT, "&6Your gems: &b" + plugin.gems().getGems(uuid), List.of(), false));
        player.openInventory(inv);
    }

    private void openCategory(Player player, Category category) {
        MenuHolder holder = new MenuHolder(ID);
        holder.extra = category.name();
        Inventory inv = Bukkit.createInventory(holder, 36, Text.color("&d&l" + category.title));
        holder.setInventory(inv);
        CosmeticManager cm = plugin.cosmetics();
        UUID uuid = player.getUniqueId();

        List<Item> items = CosmeticManager.inCategory(category);
        for (int i = 0; i < items.size() && i < ITEM_SLOTS.length; i++) {
            inv.setItem(ITEM_SLOTS[i], itemIcon(uuid, items.get(i), cm));
        }
        inv.setItem(SUB_BACK, build(Material.ARROW, "&e« Back to categories", List.of(), false));
        inv.setItem(SUB_GEMS, build(Material.GOLD_INGOT, "&6Your gems: &b" + plugin.gems().getGems(uuid), List.of(), false));
        player.openInventory(inv);
    }

    private ItemStack itemIcon(UUID uuid, Item item, CosmeticManager cm) {
        boolean has = cm.owns(uuid, item.id());
        boolean on = has && cm.isEquipped(uuid, item);
        List<String> lore = new ArrayList<>();
        lore.add(Text.color(item.lore()));
        lore.add("");
        if (on) {
            lore.add(Text.color("&a✔ EQUIPPED"));
            lore.add(Text.color("&eClick to unequip"));
        } else if (has) {
            lore.add(Text.color("&aOwned"));
            lore.add(Text.color("&eClick to equip"));
        } else {
            lore.add(Text.color("&7Cost: &b" + item.gems() + " gems"));
            lore.add(Text.color("&eClick to buy"));
        }
        return build(item.icon(), (on ? "&a" : "&e") + item.display(), lore, on);
    }

    // ------------------------------------------------------------------
    // Clicks
    // ------------------------------------------------------------------

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder() instanceof MenuHolder mh) || !ID.equals(mh.id)) return;
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (event.getClickedInventory() != event.getView().getTopInventory()) return;
        if (event.getCurrentItem() == null || event.getCurrentItem().getType() == Material.AIR) return;
        int slot = event.getRawSlot();

        if ("main".equals(mh.extra)) {
            if (slot == MAIN_CLOSE) { player.closeInventory(); return; }
            Category[] cats = Category.values();
            for (int i = 0; i < cats.length && i < CATEGORY_SLOTS.length; i++) {
                if (slot == CATEGORY_SLOTS[i]) { openCategory(player, cats[i]); return; }
            }
            return;
        }

        Category category;
        try { category = Category.valueOf(mh.extra); } catch (Exception e) { return; }
        if (slot == SUB_BACK) { open(player); return; }

        List<Item> items = CosmeticManager.inCategory(category);
        for (int i = 0; i < items.size() && i < ITEM_SLOTS.length; i++) {
            if (slot != ITEM_SLOTS[i]) continue;
            handleItem(player, items.get(i), category);
            return;
        }
    }

    @EventHandler
    public void onDrag(org.bukkit.event.inventory.InventoryDragEvent event) {
        if (event.getInventory().getHolder() instanceof MenuHolder mh && ID.equals(mh.id)) event.setCancelled(true);
    }

    private void handleItem(Player player, Item item, Category category) {
        CosmeticManager cm = plugin.cosmetics();
        UUID uuid = player.getUniqueId();

        if (cm.owns(uuid, item.id())) {
            if (cm.isEquipped(uuid, item)) {
                cm.unequip(player, item);
                player.sendMessage(Text.color("&7Unequipped: &e" + item.display()));
            } else {
                cm.equip(player, item);
                player.sendMessage(Text.color("&aEquipped: &e" + item.display()));
            }
            openCategory(player, category);
            return;
        }

        // Purchase - needs a confirming second click.
        String key = item.id() + "@";
        String p = pending.get(uuid);
        long now = System.currentTimeMillis();
        boolean confirmed = false;
        if (p != null && p.startsWith(key)) {
            try { confirmed = now - Long.parseLong(p.substring(key.length())) <= CONFIRM_MS; }
            catch (NumberFormatException ignored) { }
        }
        if (!confirmed) {
            if (plugin.gems().getGems(uuid) < item.gems()) {
                player.sendMessage(Text.color("&cYou need &b" + item.gems() + " &cgems for &e" + item.display()
                    + "&c. You have &b" + plugin.gems().getGems(uuid) + "&c."));
                return;
            }
            pending.put(uuid, key + now);
            player.sendMessage(Text.color("&eClick &6" + item.display() + " &eagain within 6 seconds to buy it for &b"
                + item.gems() + " gems&e."));
            return;
        }
        pending.remove(uuid);

        if (plugin.gems().getGems(uuid) < item.gems()) {
            player.sendMessage(Text.color("&cYou need &b" + item.gems() + " &cgems."));
            return;
        }
        if (!plugin.gems().removeGems(uuid, item.gems(), "purchase", "cosmeticshop", null, item.id())) {
            player.sendMessage(Text.color("&cCould not charge your gems."));
            return;
        }
        cm.grant(uuid, item.id());
        cm.equip(player, item);
        player.sendMessage(Text.color("&aUnlocked and equipped &e" + item.display() + "&a!"));
        openCategory(player, category);
    }

    @EventHandler
    public void onQuit(org.bukkit.event.player.PlayerQuitEvent event) {
        pending.remove(event.getPlayer().getUniqueId());
    }

    // ------------------------------------------------------------------

    private static ItemStack build(Material m, String name, List<String> lore, boolean glint) {
        ItemStack it = new ItemStack(m);
        ItemMeta meta = it.getItemMeta();
        meta.setDisplayName(Text.color(name));
        if (!lore.isEmpty()) meta.setLore(lore);
        if (glint) meta.setEnchantmentGlintOverride(true);
        meta.addItemFlags(org.bukkit.inventory.ItemFlag.HIDE_ATTRIBUTES);
        it.setItemMeta(meta);
        return it;
    }
}
