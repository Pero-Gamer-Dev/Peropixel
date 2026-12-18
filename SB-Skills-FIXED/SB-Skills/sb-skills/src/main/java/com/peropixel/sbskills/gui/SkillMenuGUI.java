package com.peropixel.sbskills.gui;

import com.peropixel.sbskills.SBSkills;
import com.peropixel.sbskills.model.SkillCategory;
import com.peropixel.sbskills.model.SkillPath;
import com.peropixel.sbskills.model.SkillProfile;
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
 * Main skill overview GUI, opened by {@code /skill menu}.
 *
 * <p>Shows all 5 skills as icons with level, XP bar, chosen path (if any),
 * and token count. Clicking a skill opens {@link SkillDetailGUI} for that
 * skill.</p>
 */
public class SkillMenuGUI implements Listener {

    private static final String TITLE = ChatColor.DARK_PURPLE + "✦ " + ChatColor.GOLD + "Your Skills" + ChatColor.DARK_PURPLE + " ✦";

    private static final int[] SKILL_SLOTS = {11, 13, 15, 29, 31};
    private static final Material[] ICONS = {
            Material.IRON_PICKAXE,  // MINING
            Material.WHEAT,         // FARMING
            Material.DIAMOND_SWORD, // COMBAT
            Material.IRON_AXE,      // FORAGING
            Material.FISHING_ROD    // FISHING
    };

    private final SBSkills plugin;

    public SkillMenuGUI(SBSkills plugin) {
        this.plugin = plugin;
    }

    public void open(Player player) {
        SkillProfile profile = plugin.getSkillManager().getProfile(player);

        Inventory inv = Bukkit.createInventory(null, 45, TITLE);
        fillBorder(inv);

        SkillCategory[] skills = SkillCategory.values();
        for (int i = 0; i < skills.length; i++) {
            inv.setItem(SKILL_SLOTS[i], buildSkillItem(profile, skills[i], ICONS[i]));
        }

        inv.setItem(40, named(Material.WRITABLE_BOOK,
                ChatColor.AQUA + "Missions",
                ChatColor.GRAY + "View your active skill missions.",
                "", ChatColor.YELLOW + "Click to open"));

        inv.setItem(44, named(Material.BARRIER,
                ChatColor.RED + "Close", ChatColor.GRAY + "Click to close."));

        player.openInventory(inv);
    }

    private ItemStack buildSkillItem(SkillProfile profile, SkillCategory skill, Material icon) {
        int level   = profile.getLevel(skill);
        int xp      = profile.getXp(skill);
        int nextXp  = SkillCategory.xpForNextLevel(xp);
        SkillPath path = profile.getChosenPath(skill);
        int tokens  = profile.getTokens(skill);

        List<String> lore = new ArrayList<>();
        lore.add(ChatColor.GRAY + skill.getDescription());
        lore.add("");
        lore.add(ChatColor.YELLOW + "Level: " + ChatColor.WHITE + level + " / " + SkillCategory.MAX_LEVEL);
        lore.add(ChatColor.YELLOW + "XP: " + ChatColor.WHITE + xp
                + (nextXp > 0 ? " / " + nextXp : ChatColor.GOLD + " MAX"));
        lore.add(progressBar(xp, nextXp));
        lore.add("");

        if (path != null) {
            lore.add(ChatColor.LIGHT_PURPLE + "Path: " + path.getIcon() + " " + ChatColor.WHITE + path.getDisplayName());
            lore.add(ChatColor.GRAY + "  Upgrade: " + ChatColor.AQUA
                    + profile.getPathUpgradeLevel(path) + "/" + SkillProfile.MAX_PATH_UPGRADE);
        } else if (level >= SkillCategory.PATH_CHOICE_LEVEL) {
            lore.add(ChatColor.GOLD + "§l⚠ Choose your specialization!");
        } else {
            lore.add(ChatColor.DARK_GRAY + "Path unlocks at level " + SkillCategory.PATH_CHOICE_LEVEL);
        }

        lore.add(ChatColor.GOLD + "Tokens: " + ChatColor.WHITE + tokens);
        lore.add("");
        lore.add(ChatColor.YELLOW + "Click for details");

        ItemStack stack = new ItemStack(icon);
        ItemMeta meta = stack.getItemMeta();
        meta.setDisplayName(ChatColor.GOLD + "" + ChatColor.BOLD + skill.getIcon() + " " + skill.getDisplayName());
        meta.setLore(lore);
        stack.setItemMeta(meta);
        return stack;
    }

    private String progressBar(int xp, int nextXp) {
        if (nextXp <= 0) return ChatColor.GOLD + "[▮▮▮▮▮▮▮▮▮▮] MAX";
        int filled = Math.min(10, (int) ((xp / (double) nextXp) * 10));
        return ChatColor.GREEN + "[" + "▮".repeat(filled)
                + ChatColor.DARK_GRAY + "▮".repeat(10 - filled) + ChatColor.GREEN + "]";
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (!TITLE.equals(event.getView().getTitle())) return;
        event.setCancelled(true);

        ItemStack clicked = event.getCurrentItem();
        if (clicked == null || clicked.getType() == Material.AIR) return;

        int slot = event.getRawSlot();
        if (slot == 44) { player.closeInventory(); return; }
        if (slot == 40) { plugin.getMissionGUI().open(player); return; }

        SkillCategory[] skills = SkillCategory.values();
        for (int i = 0; i < SKILL_SLOTS.length; i++) {
            if (slot == SKILL_SLOTS[i]) {
                plugin.getSkillDetailGUI().open(player, skills[i]);
                return;
            }
        }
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
