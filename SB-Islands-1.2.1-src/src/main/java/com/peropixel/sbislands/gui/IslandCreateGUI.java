package com.peropixel.sbislands.gui;

import com.peropixel.sbislands.SBIslands;
import com.peropixel.sbislands.model.IslandType;
import com.peropixel.sbislands.model.SkillType;
import com.peropixel.sbislands.util.Lang;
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

import java.util.Arrays;
import java.util.List;

/**
 * GUI shown by {@code /is create}. Displays one icon per {@link IslandType}
 * with its description and unique gameplay bonus.
 *
 * <p>Register this as a Bukkit listener for the click handler.</p>
 */
public class IslandCreateGUI implements Listener {

    private static final String TITLE = ChatColor.GOLD + "Choose Your Island Type";

    private final SBIslands plugin;

    /** Slot assignments for each type. */
    private static final int[] SLOTS = {10, 12, 14, 16};

    public IslandCreateGUI(SBIslands plugin) {
        this.plugin = plugin;
    }

    public void open(Player player) {
        Inventory inv = Bukkit.createInventory(null, 27, TITLE);
        GUIUtil.fillBorder(inv);

        IslandType[] types = IslandType.values();
        for (int i = 0; i < types.length && i < SLOTS.length; i++) {
            inv.setItem(SLOTS[i], buildItem(types[i]));
        }

        player.openInventory(inv);
    }

    private ItemStack buildItem(IslandType type) {
        ItemStack stack = new ItemStack(type.getIcon());
        ItemMeta meta = stack.getItemMeta();
        meta.setDisplayName(ChatColor.YELLOW + "" + ChatColor.BOLD + type.getDisplayName());
        meta.setLore(Arrays.asList(
                ChatColor.GRAY + type.getDescription(),
                "",
                ChatColor.GREEN + "Skill XP Bonus:",
                ChatColor.AQUA + "  Farming  ×" + format(type.getSkillXpMultiplier(SkillType.FARMING)),
                ChatColor.AQUA + "  Mining   ×" + format(type.getSkillXpMultiplier(SkillType.MINING)),
                ChatColor.AQUA + "  Combat   ×" + format(type.getSkillXpMultiplier(SkillType.COMBAT)),
                ChatColor.AQUA + "  Utility  ×" + format(type.getSkillXpMultiplier(SkillType.UTILITY)),
                "",
                ChatColor.YELLOW + "Click to select!"
        ));
        stack.setItemMeta(meta);
        return stack;
    }

    private String format(double d) {
        return d == (long) d ? String.valueOf((long) d) : String.format("%.2f", d);
    }

    // ------------------------------------------------------------------
    // Click handler
    // ------------------------------------------------------------------

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (!TITLE.equals(event.getView().getTitle())) return;
        event.setCancelled(true);

        ItemStack clicked = event.getCurrentItem();
        if (clicked == null || clicked.getType() == Material.AIR) return;
        if (!event.getClickedInventory().equals(event.getView().getTopInventory())) return;

        for (IslandType type : IslandType.values()) {
            if (type.getIcon() == clicked.getType()) {
                player.closeInventory();
                plugin.getIslandManager().createIsland(player, type);
                return;
            }
        }
    }
}
