package com.peropixel.sbislands.gui;

import com.peropixel.sbislands.SBIslands;
import com.peropixel.sbislands.model.IslandProfile;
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

import java.util.ArrayList;
import java.util.List;

/**
 * Skill tree overview GUI (opened by {@code /is skills}).
 * Displays one panel per {@link SkillType} showing current level, XP progress
 * bar and the skill's effect description.
 */
public class IslandSkillGUI implements Listener {

    private static final String TITLE = ChatColor.DARK_PURPLE + "Island Skills";

    private final SBIslands plugin;

    private static final int[] SLOTS = {10, 12, 14, 16};
    private static final Material[] ICONS = {
            Material.WHEAT,       // FARMING
            Material.IRON_PICKAXE, // MINING
            Material.DIAMOND_SWORD, // COMBAT
            Material.REDSTONE      // UTILITY
    };

    public IslandSkillGUI(SBIslands plugin) {
        this.plugin = plugin;
    }

    public void open(Player player) {
        IslandProfile profile = plugin.getIslandManager().getProfileForPlayer(player.getUniqueId());
        if (profile == null) {
            player.sendMessage(Lang.NO_ISLAND);
            return;
        }

        Inventory inv = Bukkit.createInventory(null, 27, TITLE);
        GUIUtil.fillBorder(inv);

        SkillType[] skills = SkillType.values();
        for (int i = 0; i < skills.length && i < SLOTS.length; i++) {
            inv.setItem(SLOTS[i], buildItem(skills[i], profile, ICONS[i]));
        }

        // Close button
        ItemStack close = GUIUtil.closeButton();
        inv.setItem(26, close);

        player.openInventory(inv);
    }

    private ItemStack buildItem(SkillType skill, IslandProfile profile, Material icon) {
        int level = profile.getSkillLevel(skill);
        int xp = profile.getSkillXp(skill);
        int nextXp = SkillType.xpForNextLevel(xp);

        ItemStack stack = new ItemStack(icon);
        ItemMeta meta = stack.getItemMeta();
        meta.setDisplayName(ChatColor.GOLD + "" + ChatColor.BOLD + skill.getDisplayName());

        List<String> lore = new ArrayList<>();
        lore.add(ChatColor.GRAY + skill.getDescription());
        lore.add("");
        lore.add(ChatColor.YELLOW + "Level: " + ChatColor.WHITE + level + " / " + SkillType.MAX_LEVEL);
        lore.add(ChatColor.YELLOW + "XP: " + ChatColor.WHITE + xp +
                (nextXp > 0 ? " / " + nextXp : ChatColor.GOLD + " MAX"));
        lore.add(ChatColor.AQUA + "Effect: ×" + String.format("%.2f", SkillType.effectMultiplier(level)));
        lore.add("");
        lore.add(xpBar(xp, nextXp));

        meta.setLore(lore);
        stack.setItemMeta(meta);
        return stack;
    }

    private String xpBar(int xp, int nextXp) {
        if (nextXp <= 0) return ChatColor.GOLD + "[▮▮▮▮▮▮▮▮▮▮] MAX";
        int filled = (int) ((xp / (double) nextXp) * 10);
        filled = Math.min(10, Math.max(0, filled));
        return ChatColor.GREEN + "[" +
                "▮".repeat(filled) +
                ChatColor.DARK_GRAY + "▮".repeat(10 - filled) +
                ChatColor.GREEN + "]";
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) return;
        if (!TITLE.equals(event.getView().getTitle())) return;
        event.setCancelled(true);
        Player player = (Player) event.getWhoClicked();
        if (event.getCurrentItem() != null && event.getCurrentItem().getType() == Material.BARRIER) {
            player.closeInventory();
        }
    }
}
