package com.peropixel.sbminions.gui;

import com.peropixel.sbminions.SBMinions;
import com.peropixel.sbminions.model.MinionInstance;
import com.peropixel.sbminions.model.MinionType;
import com.peropixel.sbminions.util.Lang;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * {@code /minion overview}: every minion type, shown as unlocked (with stats) or locked.
 * Filter button cycles ALL / UNLOCKED / LOCKED. Includes a "Collect All" button.
 */
public final class MinionOverviewGUI implements Listener {

    public enum Filter {
        ALL("All minions"), UNLOCKED("Unlocked only"), LOCKED("Locked only");
        final String label;
        Filter(String label) { this.label = label; }
        Filter next() { return values()[(ordinal() + 1) % values().length]; }
    }

    private static final int PAGE_SIZE = 45;
    private static final int SLOT_PREV = 45, SLOT_FILTER = 46, SLOT_SUMMARY = 47, SLOT_COLLECT = 49,
            SLOT_CLOSE = 52, SLOT_NEXT = 53;

    private static final class Holder implements InventoryHolder {
        final int page; final Filter filter; Inventory inv;
        Holder(int page, Filter filter) { this.page = page; this.filter = filter; }
        @Override public Inventory getInventory() { return inv; }
    }

    private final SBMinions plugin;

    public MinionOverviewGUI(SBMinions plugin) { this.plugin = plugin; }

    private List<MinionType> filtered(UUID uuid, Filter filter) {
        List<MinionType> out = new ArrayList<>();
        for (MinionType t : MinionType.values()) {
            boolean open = plugin.getUnlockManager().isUnlocked(uuid, t);
            if (filter == Filter.ALL || (filter == Filter.UNLOCKED) == open) out.add(t);
        }
        return out;
    }

    public void open(Player player, int page, Filter filter) {
        UUID uuid = player.getUniqueId();
        List<MinionType> list = filtered(uuid, filter);
        int pages = Math.max(1, (int) Math.ceil(list.size() / (double) PAGE_SIZE));
        page = Math.max(0, Math.min(page, pages - 1));

        Holder holder = new Holder(page, filter);
        Inventory inv = Bukkit.createInventory(holder, 54, "§6✦ Minion Overview §7(" + (page + 1) + "/" + pages + ")");
        holder.inv = inv;

        int from = page * PAGE_SIZE;
        for (int i = 0; i < PAGE_SIZE && from + i < list.size(); i++) {
            inv.setItem(i, entry(uuid, list.get(from + i)));
        }

        ItemStack pane = named(Material.GRAY_STAINED_GLASS_PANE, " ");
        for (int s = 45; s < 54; s++) inv.setItem(s, pane);

        if (page > 0) inv.setItem(SLOT_PREV, named(Material.ARROW, "§e« Previous page"));
        if (page < pages - 1) inv.setItem(SLOT_NEXT, named(Material.ARROW, "§eNext page »"));
        inv.setItem(SLOT_FILTER, named(Material.HOPPER, "§bFilter: §f" + filter.label,
                "§7Click to switch: all / unlocked / locked"));

        int total = MinionType.values().length;
        int open = plugin.getUnlockManager().countUnlocked(uuid);
        int placed = plugin.getMinionManager().getMinionsByOwner(uuid).size();
        int limit = plugin.getMinionManager().getMinionLimit(uuid);
        inv.setItem(SLOT_SUMMARY, named(Material.BOOK, "§6Your progress",
                "§7Unlocked: §a" + open + "§7/§f" + total,
                "§7Locked: §c" + (total - open),
                "§7Placed minions: §e" + placed + "§7/§e" + limit,
                "",
                "§7Place or receive a minion to unlock it."));

        int stored = plugin.getMinionManager().storedItemCount(uuid);
        inv.setItem(SLOT_COLLECT, named(Material.CHEST_MINECART, "§a§lCollect All",
                "§7Waiting items: §f" + String.format("%,d", stored),
                "", "§eClick to collect from all minions", "§7(same as /minion collectall)"));
        inv.setItem(SLOT_CLOSE, named(Material.BARRIER, "§cClose"));

        player.openInventory(inv);
    }

    private ItemStack entry(UUID uuid, MinionType t) {
        boolean open = plugin.getUnlockManager().isUnlocked(uuid, t);
        List<String> lore = new ArrayList<>();
        if (open) {
            lore.add("§7Category: §f" + t.getCategory().getDisplayName());
            lore.add("§7Produces: §f" + pretty(t.getPrimaryDrop()));
            lore.add("§7Speed (tier 1): §f1 action / " + t.getBaseTickIntervalSeconds() + "s");
            lore.add("§7Coin value: §6" + t.getBaseCoinValuePerDrop() + " §7per drop");
            if (t.isInferno()) lore.add("§c🔥 Inferno minion");
            long placed = plugin.getMinionManager().getMinionsByOwner(uuid).stream().filter(m -> m.getType() == t).count();
            lore.add("");
            lore.add("§7Placed: §e" + placed);
            lore.add("§a✔ Unlocked");
            return named(t.getPrimaryDrop(), "§e" + t.getDisplayName(), lore.toArray(new String[0]));
        }
        lore.add("§7Category: §f" + t.getCategory().getDisplayName());
        lore.add("");
        lore.add(t.isInferno() ? "§cBoss drop only - defeat the boss to find one."
                               : "§7Place or receive one to unlock it.");
        lore.add("§c✘ Locked");
        return named(Material.GRAY_DYE, "§8" + t.getDisplayName(), lore.toArray(new String[0]));
    }

    private static String pretty(Material m) {
        String n = m.name().toLowerCase().replace('_', ' ');
        return Character.toUpperCase(n.charAt(0)) + n.substring(1);
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder() instanceof Holder holder)) return;
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (event.getClickedInventory() != event.getView().getTopInventory()) return;

        switch (event.getRawSlot()) {
            case SLOT_PREV -> open(player, holder.page - 1, holder.filter);
            case SLOT_NEXT -> open(player, holder.page + 1, holder.filter);
            case SLOT_FILTER -> open(player, 0, holder.filter.next());
            case SLOT_COLLECT -> {
                var r = plugin.getMinionManager().collectAll(player);
                MinionGUI.reportCollect(player, r, plugin.getMinionManager().getMinionsByOwner(player.getUniqueId()).size());
                open(player, holder.page, holder.filter);
            }
            case SLOT_CLOSE -> player.closeInventory();
            default -> { }
        }
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        if (event.getInventory().getHolder() instanceof Holder) event.setCancelled(true);
    }

    private static ItemStack named(Material m, String name, String... lore) {
        ItemStack it = new ItemStack(m);
        ItemMeta meta = it.getItemMeta();
        meta.setDisplayName(name);
        if (lore.length > 0) meta.setLore(List.of(lore));
        it.setItemMeta(meta);
        return it;
    }
}
