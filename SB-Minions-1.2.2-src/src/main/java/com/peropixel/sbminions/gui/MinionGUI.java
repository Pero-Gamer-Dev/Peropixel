package com.peropixel.sbminions.gui;

import com.peropixel.sbminions.SBMinions;
import com.peropixel.sbminions.model.BehaviorMode;
import com.peropixel.sbminions.model.MinionInstance;
import com.peropixel.sbminions.model.MinionUpgradeModule;
import com.peropixel.sbminions.util.Lang;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Minion management GUI. Opened by right-clicking a placed minion or via
 * {@code /minion info}.
 *
 * <pre>
 * Row 1: [border]
 * Row 2: [Info]     [Storage]   [Energy]
 * Row 3: [border]
 * Row 4: [Behavior]  [Upgrade Tier]  [Modules]
 * Row 5: [border]
 * Row 6: [border] ... [Close]
 * </pre>
 */
public class MinionGUI implements Listener {

    private static final String TITLE_PREFIX = ChatColor.GOLD + "⚙ Minion: ";
    private final SBMinions plugin;

    public MinionGUI(SBMinions plugin) {
        this.plugin = plugin;
    }

    private String titleFor(MinionInstance minion) {
        return TITLE_PREFIX + ChatColor.YELLOW + minion.getMinionId().substring(0, 8);
    }

    public void open(Player player, MinionInstance minion) {
        Inventory inv = Bukkit.createInventory(null, 54, titleFor(minion));
        fillBorder(inv);

        inv.setItem(10, buildInfoItem(minion));
        inv.setItem(12, buildStorageItem(minion));
        inv.setItem(14, buildEnergyItem(minion));
        inv.setItem(16, buildCollectAllItem(player));

        inv.setItem(28, buildBehaviorItem(minion));
        inv.setItem(30, buildUpgradeItem(minion));
        inv.setItem(32, buildModulesItem(minion));

        inv.setItem(34, named(Material.ENDER_EYE, ChatColor.LIGHT_PURPLE + "" + ChatColor.BOLD + "Minion Overview",
                ChatColor.GRAY + "See every minion type and which",
                ChatColor.GRAY + "ones you have unlocked.", "", ChatColor.YELLOW + "Click to open"));
        inv.setItem(49, named(Material.BARRIER, ChatColor.RED + "Close", ChatColor.GRAY + "Click to close."));

        player.openInventory(inv);
        // Stash the minionId in a transient map for click resolution
        plugin.getGuiSessionMap().put(player.getUniqueId(), minion.getMinionId());
    }

    // ------------------------------------------------------------------
    // Item builders
    // ------------------------------------------------------------------

    private ItemStack buildInfoItem(MinionInstance minion) {
        List<String> lore = new ArrayList<>();
        lore.add(ChatColor.GRAY + "Category: " + ChatColor.WHITE + minion.getType().getCategory().getDisplayName());
        lore.add(ChatColor.GRAY + "Tier: " + ChatColor.YELLOW + minion.getTier());
        lore.add(ChatColor.GRAY + "Level: " + ChatColor.YELLOW + minion.getLevel());
        lore.add(ChatColor.GRAY + "Intelligence: " + ChatColor.AQUA + minion.getIntelligence() + "/100");
        lore.add(ChatColor.GRAY + "Intelligence bonus: " + ChatColor.GREEN
                + "+" + String.format("%.0f%%", (minion.getIntelligenceMultiplier() - 1) * 100));
        return named(minion.getType().getPrimaryDrop(),
                ChatColor.GOLD + "" + ChatColor.BOLD + minion.getType().getDisplayName(),
                lore.toArray(new String[0]));
    }

    private ItemStack buildStorageItem(MinionInstance minion) {
        List<String> lore = new ArrayList<>();
        lore.add(ChatColor.GRAY + "Used: " + ChatColor.WHITE + minion.getStorage().getTotalStacks()
                + " / " + minion.getStorage().getMaxStacks() + " stacks");
        lore.add("");
        if (minion.getStorage().isEmpty()) {
            lore.add(ChatColor.DARK_GRAY + "Empty.");
        } else {
            for (Map.Entry<Material, Integer> entry : minion.getStorage().getItems().entrySet()) {
                lore.add(ChatColor.YELLOW + entry.getKey().name() + ": " + ChatColor.WHITE + entry.getValue());
            }
        }
        lore.add("");
        lore.add(minion.getStorage().isFull()
                ? ChatColor.RED + "⚠ Storage full!"
                : ChatColor.GREEN + "Storage OK");
        lore.add("");
        lore.add(minion.getStorage().isEmpty()
                ? ChatColor.DARK_GRAY + "Nothing to collect."
                : ChatColor.YELLOW + "Click to collect everything §7(/minion collect)");
        return named(Material.CHEST, ChatColor.YELLOW + "" + ChatColor.BOLD + "Storage",
                lore.toArray(new String[0]));
    }

    private ItemStack buildCollectAllItem(Player player) {
        int stored = plugin.getMinionManager().storedItemCount(player.getUniqueId());
        int count = plugin.getMinionManager().getMinionsByOwner(player.getUniqueId()).size();
        return named(Material.HOPPER, ChatColor.GREEN + "" + ChatColor.BOLD + "Collect All",
                ChatColor.GRAY + "Minions: " + ChatColor.WHITE + count,
                ChatColor.GRAY + "Waiting items: " + ChatColor.WHITE + String.format("%,d", stored),
                "",
                ChatColor.YELLOW + "Click to collect from all your minions",
                ChatColor.GRAY + "(same as /minion collectall)");
    }

    private ItemStack buildEnergyItem(MinionInstance minion) {
        List<String> lore = new ArrayList<>();
        lore.add(ChatColor.GRAY + "Energy: " + minion.getEnergyState().getChatColor()
                + minion.getEnergy() + "§7/1000");
        lore.add(ChatColor.GRAY + "State: " + minion.getEnergyState().getChatColor()
                + minion.getEnergyState().getIcon() + " " + minion.getEnergyState().getDisplayName());
        lore.add("");
        lore.add(ChatColor.YELLOW + "Right-click the minion with Glowstone Dust");
        lore.add(ChatColor.YELLOW + "to recharge its energy.");
        return named(Material.GLOWSTONE_DUST, ChatColor.AQUA + "" + ChatColor.BOLD + "Energy",
                lore.toArray(new String[0]));
    }

    private ItemStack buildBehaviorItem(MinionInstance minion) {
        List<String> lore = new ArrayList<>();
        lore.add(ChatColor.GRAY + "Current mode: " + ChatColor.WHITE
                + minion.getBehaviorMode().getIcon() + " " + minion.getBehaviorMode().getDisplayName());
        lore.add(ChatColor.GRAY + minion.getBehaviorMode().getDescription());
        lore.add("");
        lore.add(ChatColor.YELLOW + "Click to cycle to the next mode:");
        for (BehaviorMode mode : BehaviorMode.values()) {
            String marker = mode == minion.getBehaviorMode() ? "§a▶ " : "§7  ";
            lore.add(marker + mode.getIcon() + " " + mode.getDisplayName());
        }
        return named(Material.COMPARATOR, ChatColor.LIGHT_PURPLE + "" + ChatColor.BOLD + "Behavior Mode",
                lore.toArray(new String[0]));
    }

    private ItemStack buildUpgradeItem(MinionInstance minion) {
        double baseCost = plugin.getConfig().getDouble("upgrades.base-tier-cost", 1000.0);
        double multiplier = plugin.getConfig().getDouble("upgrades.tier-cost-multiplier", 2.0);
        double cost = baseCost * Math.pow(multiplier, minion.getTier() - 1);

        List<String> lore = new ArrayList<>();
        lore.add(ChatColor.GRAY + "Current tier: " + ChatColor.YELLOW + minion.getTier());
        lore.add(ChatColor.GRAY + "Next tier cost: " + ChatColor.GOLD + String.format("%,.0f coins", cost));
        lore.add("");
        lore.add(ChatColor.YELLOW + "Click to upgrade!");
        return named(Material.ANVIL, ChatColor.GOLD + "" + ChatColor.BOLD + "Upgrade Tier",
                lore.toArray(new String[0]));
    }

    private ItemStack buildModulesItem(MinionInstance minion) {
        List<String> lore = new ArrayList<>();
        lore.add(ChatColor.GRAY + "Slots: " + ChatColor.WHITE
                + minion.getInstalledModules().size() + " / " + minion.getModuleSlots());
        lore.add("");
        if (minion.getInstalledModules().isEmpty()) {
            lore.add(ChatColor.DARK_GRAY + "No modules installed.");
        } else {
            for (MinionUpgradeModule m : minion.getInstalledModules()) {
                lore.add(ChatColor.AQUA + "✔ " + m.getDisplayName());
            }
        }
        lore.add("");
        lore.add(ChatColor.YELLOW + "Use §e/minion modules §7for the full list.");
        lore.add(ChatColor.YELLOW + "Use §e/minion slot §7to unlock a new slot.");
        return named(Material.REDSTONE, ChatColor.AQUA + "" + ChatColor.BOLD + "Modules",
                lore.toArray(new String[0]));
    }

    // ------------------------------------------------------------------
    // Click handling
    // ------------------------------------------------------------------

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (!event.getView().getTitle().startsWith(TITLE_PREFIX)) return;
        event.setCancelled(true);

        ItemStack clicked = event.getCurrentItem();
        if (clicked == null || clicked.getType() == Material.AIR) return;

        String minionId = plugin.getGuiSessionMap().get(player.getUniqueId());
        if (minionId == null) return;
        var opt = plugin.getMinionManager().getMinionById(minionId);
        if (opt.isEmpty()) { player.closeInventory(); return; }
        MinionInstance minion = opt.get();

        int slot = event.getRawSlot();
        switch (slot) {
            case 28 -> { // cycle behavior mode
                BehaviorMode[] modes = BehaviorMode.values();
                int nextIndex = (minion.getBehaviorMode().ordinal() + 1) % modes.length;
                plugin.getMinionManager().setBehaviorMode(minionId, modes[nextIndex]);
                player.sendMessage(Lang.MODE_CHANGED.replace("{mode}", modes[nextIndex].getDisplayName()));
                open(player, minion);
            }
            case 30 -> { // upgrade tier
                plugin.getMinionManager().upgradeTier(minionId).thenAccept(success ->
                        Bukkit.getScheduler().runTask(plugin, () -> {
                            if (success) {
                                player.sendMessage(Lang.TIER_UPGRADED.replace("{tier}", String.valueOf(minion.getTier())));
                            } else {
                                player.sendMessage(Lang.CANT_AFFORD);
                            }
                            open(player, minion);
                        }));
            }
            case 12 -> { // collect this minion's storage
                var r = plugin.getMinionManager().collect(player, minion);
                reportCollect(player, r, 1);
                open(player, minion);
            }
            case 16 -> { // collect from every minion
                var r = plugin.getMinionManager().collectAll(player);
                reportCollect(player, r, plugin.getMinionManager().getMinionsByOwner(player.getUniqueId()).size());
                open(player, minion);
            }
            case 34 -> plugin.getOverviewGUI().open(player, 0, MinionOverviewGUI.Filter.ALL);
            case 49 -> player.closeInventory();
            default -> {}
        }
    }

    /** Shared chat feedback for collect actions. */
    public static void reportCollect(Player player, com.peropixel.sbminions.manager.MinionManager.CollectResult r, int minions) {
        if (r.moved() == 0 && r.left() == 0) { player.sendMessage(Lang.NOTHING_TO_COLLECT); return; }
        if (r.moved() > 0) {
            player.sendMessage(Lang.COLLECTED.replace("{items}", String.format("%,d", r.moved()))
                    .replace("{minions}", String.valueOf(minions)));
        }
        if (r.left() > 0) player.sendMessage(Lang.COLLECT_PARTIAL.replace("{left}", String.format("%,d", r.left())));
    }

    private void fillBorder(Inventory inv) {
        ItemStack glass = named(Material.GRAY_STAINED_GLASS_PANE, " ");
        for (int i = 0; i < inv.getSize(); i++) {
            if (inv.getItem(i) == null) inv.setItem(i, glass);
        }
    }

    private ItemStack named(Material mat, String name, String... lore) {
        ItemStack stack = new ItemStack(mat);
        ItemMeta meta = stack.getItemMeta();
        meta.setDisplayName(name);
        if (lore.length > 0) meta.setLore(List.of(lore));
        stack.setItemMeta(meta);
        return stack;
    }
}
