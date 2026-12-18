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

/** Full detail view for a single item: stats, abilities, upgrade button, set bonus info. */
public class ItemInfoGUI implements Listener {

    private static final String TITLE_PREFIX = ChatColor.GOLD + "Item: ";
    private final SBItems plugin;
    private final Map<UUID, String> viewing = new ConcurrentHashMap<>();

    public ItemInfoGUI(SBItems plugin) { this.plugin = plugin; }

    public void open(Player p, SBItem item) {
        viewing.put(p.getUniqueId(), item.getItemId());
        Inventory inv = Bukkit.createInventory(null, 45, TITLE_PREFIX + item.getDisplayName());
        border(inv);

        // Item display (center)
        inv.setItem(13, item.buildItemStack(plugin, 0, 0));

        // Stats panel (left)
        List<String> statLore = new ArrayList<>();
        statLore.add("§7Base stats (at upgrade +0):");
        item.getBaseStats().asMap().forEach((st, v) -> statLore.add("§7 " + item.getBaseStats().formatValue(st, v)));
        statLore.add(""); statLore.add("§7Rarity: " + item.getRarity().getColorCode() + item.getRarity().getName());
        statLore.add("§7Value: §6" + String.format("%.0f coins", item.getBaseCoinValue()));
        if (item.getMaxUpgradeLevel() > 0) statLore.add("§7Max upgrade: §f+" + item.getMaxUpgradeLevel());
        inv.setItem(11, named(Material.BOOK, "§eStats", statLore.toArray(new String[0])));

        // Abilities panel (right)
        List<String> abilLore = new ArrayList<>();
        if (item.getAbilities().isEmpty()) { abilLore.add("§7No abilities."); }
        else {
            for (ItemAbility ab : item.getAbilities()) {
                abilLore.add("§6✦ " + ab.getDisplayName());
                abilLore.add("§7  " + ab.getDescription());
                if (ab.hasCooldown()) abilLore.add("§8  CD: " + ab.getCooldownMs()/1000 + "s");
                abilLore.add("");
            }
        }
        inv.setItem(15, named(Material.BLAZE_ROD, "§eAbilities", abilLore.toArray(new String[0])));

        // Set bonus
        if (item.getSetId() != null) {
            plugin.getItemRegistry().getSetBonus(item.getSetId()).ifPresent(bonus -> {
                List<String> sl = new ArrayList<>();
                sl.add("§7" + bonus.getDescription());
                sl.add(""); sl.add("§dRequires: §f4 pieces equipped");
                inv.setItem(22, named(Material.DIAMOND, "§d✦ Set Bonus: " + bonus.getDisplayName(), sl.toArray(new String[0])));
            });
        }

        // Upgrade button
        if (item.isUpgradeable()) {
            inv.setItem(28, named(Material.ANVIL, "§6⚒ Upgrade",
                    "§7Consumes §fMutation Essence",
                    "§7Cost: §f(current level + 1) Essence",
                    "", "§eHold item and click to upgrade"));
        }

        // Give (admin)
        if (p.hasPermission("sbitems.admin")) {
            inv.setItem(32, named(Material.COMMAND_BLOCK, "§c[Admin] Give to Self", "§7Click to receive this item."));
        }

        inv.setItem(36, named(Material.ARROW, "§eBack", "§7Return to item menu."));
        inv.setItem(44, named(Material.BARRIER, ChatColor.RED + "Close"));
        p.openInventory(inv);
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player p)) return;
        if (!event.getView().getTitle().startsWith(TITLE_PREFIX)) return;
        event.setCancelled(true);
        String id = viewing.get(p.getUniqueId()); if (id == null) return;
        Optional<SBItem> opt = plugin.getItemRegistry().get(id); if (opt.isEmpty()) return;
        switch (event.getRawSlot()) {
            case 28 -> {
                ItemStack hand = p.getInventory().getItemInMainHand();
                Optional<SBItem> handDef = plugin.getItemRegistry().fromItemStack(hand);
                if (handDef.isEmpty() || !handDef.get().getItemId().equals(id)) {
                    p.sendMessage("§c✦ Hold the item you want to upgrade."); return;
                }
                plugin.getItemManager().upgradeItem(p, hand);
                open(p, opt.get());
            }
            case 32 -> { if (p.hasPermission("sbitems.admin")) { p.closeInventory(); plugin.getItemManager().giveItem(p, id); } }
            case 36 -> { p.closeInventory(); plugin.getItemMenuGUI().open(p); }
            case 44 -> p.closeInventory();
        }
    }

    private void border(Inventory inv) { ItemStack g = named(Material.GRAY_STAINED_GLASS_PANE, " "); for (int i = 0; i < inv.getSize(); i++) inv.setItem(i, g); }
    private ItemStack named(Material m, String n, String... lore) { ItemStack s = new ItemStack(m); ItemMeta meta = s.getItemMeta(); meta.setDisplayName(n); if (lore.length > 0) meta.setLore(List.of(lore)); s.setItemMeta(meta); return s; }
}
