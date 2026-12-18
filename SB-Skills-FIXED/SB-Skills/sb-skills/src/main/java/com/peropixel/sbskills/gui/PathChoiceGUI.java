package com.peropixel.sbskills.gui;

import com.peropixel.sbskills.SBSkills;
import com.peropixel.sbskills.model.SkillCategory;
import com.peropixel.sbskills.model.SkillPath;
import com.peropixel.sbskills.model.SkillProfile;
import com.peropixel.sbskills.util.Lang;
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
 * Specialization choice GUI, shown automatically when a skill reaches
 * {@link SkillCategory#PATH_CHOICE_LEVEL}, or manually via
 * {@code /skill paths <skill>}.
 *
 * <p>Once chosen, a path is <b>permanent</b> for that skill (no UI re-pick
 * — a future "path reroll item" could call
 * {@code SkillManager#choosePath} again after clearing the existing choice,
 * but that's not implemented in the base system).</p>
 */
public class PathChoiceGUI implements Listener {

    private static final String TITLE_PREFIX = ChatColor.DARK_PURPLE + "✦ Choose Your Path: ";
    private static final int[] PATH_SLOTS = {11, 13, 15};

    private final SBSkills plugin;

    public PathChoiceGUI(SBSkills plugin) {
        this.plugin = plugin;
    }

    private String titleFor(SkillCategory skill) {
        return TITLE_PREFIX + ChatColor.GOLD + skill.getDisplayName();
    }

    public void open(Player player, SkillCategory skill) {
        SkillProfile profile = plugin.getSkillManager().getProfile(player);

        if (profile.getLevel(skill) < SkillCategory.PATH_CHOICE_LEVEL) {
            player.sendMessage(Lang.PATH_NOT_UNLOCKED
                    .replace("{level}", String.valueOf(SkillCategory.PATH_CHOICE_LEVEL)));
            return;
        }
        if (profile.hasChosenPath(skill)) {
            player.sendMessage(Lang.PATH_ALREADY_CHOSEN);
            return;
        }

        Inventory inv = Bukkit.createInventory(null, 27, titleFor(skill));
        fillBorder(inv);

        SkillPath[] paths = SkillPath.pathsFor(skill);
        for (int i = 0; i < paths.length && i < PATH_SLOTS.length; i++) {
            inv.setItem(PATH_SLOTS[i], buildPathItem(paths[i]));
        }

        player.openInventory(inv);
    }

    private ItemStack buildPathItem(SkillPath path) {
        List<String> lore = new ArrayList<>();
        lore.add(ChatColor.GRAY + path.getDescription());
        lore.add("");
        lore.add(ChatColor.GOLD + "Base Perks:");
        for (Map.Entry<String, Double> perk : path.getPerks().entrySet()) {
            lore.add(ChatColor.GRAY + "  " + prettyPerkName(perk.getKey()) + ": "
                    + ChatColor.GREEN + "+" + String.format("%.0f%%", perk.getValue() * 100));
        }
        lore.add("");
        lore.add(ChatColor.RED + "⚠ This choice is permanent!");
        lore.add(ChatColor.YELLOW + "Click to confirm");

        ItemStack stack = new ItemStack(iconFor(path));
        ItemMeta meta = stack.getItemMeta();
        meta.setDisplayName(ChatColor.LIGHT_PURPLE + "" + ChatColor.BOLD + path.getIcon() + " " + path.getDisplayName());
        meta.setLore(lore);
        stack.setItemMeta(meta);
        return stack;
    }

    private Material iconFor(SkillPath path) {
        return switch (path) {
            case ORE_EXTRACTOR     -> Material.DIAMOND;
            case CRUSHER           -> Material.TNT;
            case ALCHEMIST_MINER   -> Material.BREWING_STAND;
            case GROWTH_MASTER     -> Material.BONE_MEAL;
            case RANCHER           -> Material.WHEAT;
            case MUTATOR           -> Material.FERMENTED_SPIDER_EYE;
            case BERSERKER         -> Material.IRON_SWORD;
            case GUARDIAN          -> Material.SHIELD;
            case SHADOW            -> Material.ENDER_PEARL;
            case LUMBERJACK        -> Material.IRON_AXE;
            case NATURALIST        -> Material.OAK_SAPLING;
            case TRAPPER           -> Material.LEAD;
            case DEEP_DIVER        -> Material.NAUTILUS_SHELL;
            case MONSTER_HUNTER    -> Material.TRIDENT;
            case MERCHANT_ANGLER   -> Material.GOLD_NUGGET;
        };
    }

    private String prettyPerkName(String key) {
        String[] words = key.split("_");
        StringBuilder sb = new StringBuilder();
        for (String w : words) sb.append(Character.toUpperCase(w.charAt(0))).append(w.substring(1)).append(' ');
        return sb.toString().trim();
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        String title = event.getView().getTitle();
        if (!title.startsWith(TITLE_PREFIX)) return;
        event.setCancelled(true);

        ItemStack clicked = event.getCurrentItem();
        if (clicked == null || clicked.getType() == Material.AIR) return;

        SkillCategory skill = matchSkill(title);
        if (skill == null) return;

        for (SkillPath path : SkillPath.pathsFor(skill)) {
            if (iconFor(path) == clicked.getType()) {
                player.closeInventory();
                plugin.getSkillManager().choosePath(player, path);
                return;
            }
        }
    }

    private SkillCategory matchSkill(String title) {
        for (SkillCategory skill : SkillCategory.values()) {
            if (title.endsWith(ChatColor.GOLD + "" + skill.getDisplayName())) return skill;
        }
        return null;
    }

    private void fillBorder(Inventory inv) {
        ItemStack glass = new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
        ItemMeta meta = glass.getItemMeta();
        meta.setDisplayName(" ");
        glass.setItemMeta(meta);
        for (int i = 0; i < inv.getSize(); i++) {
            if (inv.getItem(i) == null) inv.setItem(i, glass);
        }
    }
}
