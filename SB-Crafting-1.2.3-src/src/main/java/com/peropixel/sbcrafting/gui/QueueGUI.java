package com.peropixel.sbcrafting.gui;

import com.peropixel.sbcrafting.SBCrafting;
import com.peropixel.sbcrafting.model.*;
import com.peropixel.sbcrafting.util.Lang;
import com.peropixel.sbcrafting.model.CraftingRecipe;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.*;

/** Shows the player's crafting queue with progress bars. Click entry to cancel. */
public class QueueGUI implements Listener {

    private static final String TITLE = ChatColor.DARK_AQUA + "✦ " + ChatColor.YELLOW + "Crafting Queue";
    private final SBCrafting plugin;

    public QueueGUI(SBCrafting plugin) { this.plugin = plugin; }

    public void open(Player p) {
        UUID pid = res(p);
        plugin.getCraftingManager().loadProfile(pid).thenAccept(profile ->
            Bukkit.getScheduler().runTask(plugin, () -> {
                Inventory inv = Bukkit.createInventory(null, 54, TITLE);
                border(inv);
                List<QueueEntry> queue = new ArrayList<>(profile.getQueue());
                if (queue.isEmpty()) {
                    inv.setItem(22, named(Material.GRAY_DYE, "§7Queue is empty.", "§8Use /craft queue <recipe> <amount>"));
                } else {
                    int slot = 10;
                    for (QueueEntry e : queue) {
                        if (slot > 43) break;
                        Optional<CraftingRecipe> r = plugin.getRecipeRegistry().get(e.getRecipeId());
                        String name = r.map(CraftingRecipe::getDisplayName).orElse(e.getRecipeId());
                        Material mat = r.map(CraftingRecipe::getResultMaterial).orElse(Material.PAPER);
                        int bars = (int)(e.getBatchProgress() * 10);
                        String bar = "§a" + "▮".repeat(bars) + "§8" + "▮".repeat(10 - bars);
                        String sc = switch (e.getStatus()) { case IN_PROGRESS -> "§a"; case PENDING -> "§7"; case PAUSED -> "§e"; default -> "§c"; };
                        inv.setItem(slot, named(mat, "§e" + name, sc + e.getStatus().name(), "§7Progress: " + bar, "§7Done: §f" + e.getAmountCompleted() + "/" + e.getAmountRequested(), "", "§cClick to cancel"));
                        slot++; if ((slot + 1) % 9 == 0) slot += 2;
                    }
                }
                inv.setItem(45, named(Material.ARROW, "§eBack", "§7Return to crafting menu."));
                inv.setItem(49, named(Material.BARRIER, ChatColor.RED + "Close"));
                p.openInventory(inv);
            }));
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player p)) return;
        if (!TITLE.equals(event.getView().getTitle())) return;
        event.setCancelled(true);
        int slot = event.getRawSlot();
        if (slot == 49) { p.closeInventory(); return; }
        if (slot == 45) { p.closeInventory(); plugin.getCraftingGUI().open(p); return; }
        UUID pid = res(p); PlayerCraftingProfile profile = plugin.getCraftingManager().getProfile(pid);
        if (profile == null) return;
        List<QueueEntry> queue = new ArrayList<>(profile.getQueue());
        List<Integer> slots = new ArrayList<>();
        int s = 10; for (int i = 0; i < queue.size(); i++) { slots.add(s++); if ((s+1)%9==0) s+=2; }
        int idx = slots.indexOf(slot);
        if (idx >= 0 && idx < queue.size()) {
            QueueEntry e = queue.get(idx);
            plugin.getCraftingManager().cancelQueueEntry(p, e);
            p.sendMessage(Lang.PREFIX + "§aCancelled queue entry. Unused ingredients were returned.");
            open(p);
        }
    }

    private UUID res(Player p) { try { var api = org.bukkit.Bukkit.getServicesManager().load(com.peropixel.sbprofiles.api.ProfilesAPI.class); if (api != null) { UUID v = api.getActiveVirtualUuid(p.getUniqueId()); if (v != null) return v; } } catch (Exception ignored) {} return p.getUniqueId(); }
    private void border(Inventory inv) { ItemStack g = named(Material.GRAY_STAINED_GLASS_PANE, " "); for (int i = 0; i < inv.getSize(); i++) if (inv.getItem(i) == null) inv.setItem(i, g); }
    private ItemStack named(Material m, String name, String... lore) { ItemStack s = new ItemStack(m); ItemMeta meta = s.getItemMeta(); meta.setDisplayName(name); if (lore.length > 0) meta.setLore(List.of(lore)); s.setItemMeta(meta); return s; }
}
