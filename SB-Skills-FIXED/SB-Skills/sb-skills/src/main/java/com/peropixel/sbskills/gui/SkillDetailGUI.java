package com.peropixel.sbskills.gui;

import com.peropixel.sbskills.SBSkills;
import com.peropixel.sbskills.model.SkillAbility;
import com.peropixel.sbskills.model.SkillCategory;
import com.peropixel.sbskills.model.SkillPath;
import com.peropixel.sbskills.model.SkillProfile;
import com.peropixel.sbskills.model.SkillSynergy;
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
 * Detail view for one skill, opened by clicking a skill in {@link SkillMenuGUI}.
 *
 * <pre>
 * Row 1: [border]
 * Row 2: [Path Info]  [Ability Info]  [Synergies]
 * Row 3: [border]
 * Row 4: [Upgrade Perk 1] [Upgrade Perk 2] [Upgrade Perk 3]   (if path chosen)
 * Row 5: [Back]  ...  [Close]
 * </pre>
 *
 * <p>Title encodes the skill name so the click handler can recover which
 * skill is being viewed without extra session state.</p>
 */
public class SkillDetailGUI implements Listener {

    private final SBSkills plugin;

    public SkillDetailGUI(SBSkills plugin) {
        this.plugin = plugin;
    }

    private String titleFor(SkillCategory skill) {
        return ChatColor.GOLD + skill.getIcon() + " " + skill.getDisplayName() + ChatColor.DARK_GRAY + " Details";
    }

    public void open(Player player, SkillCategory skill) {
        SkillProfile profile = plugin.getSkillManager().getProfile(player);
        int level = profile.getLevel(skill);

        Inventory inv = Bukkit.createInventory(null, 45, titleFor(skill));
        fillBorder(inv);

        // Slot 10 — Path info / choice prompt
        SkillPath path = profile.getChosenPath(skill);
        if (path != null) {
            inv.setItem(10, buildPathItem(profile, path));
        } else if (level >= SkillCategory.PATH_CHOICE_LEVEL) {
            inv.setItem(10, named(Material.NETHER_STAR,
                    ChatColor.GOLD + "" + ChatColor.BOLD + "Choose Your Path!",
                    ChatColor.GRAY + "You've unlocked specialization.",
                    "", ChatColor.YELLOW + "Click to choose"));
        } else {
            inv.setItem(10, named(Material.GRAY_DYE,
                    ChatColor.GRAY + "Path Locked",
                    ChatColor.DARK_GRAY + "Unlocks at level " + SkillCategory.PATH_CHOICE_LEVEL,
                    ChatColor.DARK_GRAY + "Current: level " + level));
        }

        // Slot 13 — Ability info
        SkillAbility ability = SkillAbility.forSkill(skill);
        boolean unlocked = level >= SkillAbility.UNLOCK_LEVEL;
        long cooldownRemaining = unlocked
                ? profile.getAbilityCooldownRemaining(skill, ability.getCooldownSeconds(level)) : -1;

        List<String> abilityLore = new ArrayList<>();
        abilityLore.add(ChatColor.GRAY + ability.getDescription());
        abilityLore.add("");
        if (unlocked) {
            abilityLore.add(ChatColor.YELLOW + "Cooldown: " + ChatColor.WHITE + ability.getCooldownSeconds(level) + "s");
            abilityLore.add(cooldownRemaining > 0
                    ? ChatColor.RED + "On cooldown: " + cooldownRemaining + "s"
                    : ChatColor.GREEN + "✔ Ready to use!");
            abilityLore.add("");
            abilityLore.add(ChatColor.YELLOW + "Click to activate (or use /skill ability " + skill.name().toLowerCase() + ")");
        } else {
            abilityLore.add(ChatColor.DARK_GRAY + "Unlocks at level " + SkillAbility.UNLOCK_LEVEL);
        }
        inv.setItem(13, named(unlocked ? Material.BLAZE_POWDER : Material.GUNPOWDER,
                ChatColor.LIGHT_PURPLE + "" + ChatColor.BOLD + ability.getDisplayName(),
                abilityLore.toArray(new String[0])));

        // Slot 16 — Synergies
        inv.setItem(16, buildSynergyItem(profile, skill));

        // Row 4 — Perk upgrade buttons (only if path chosen)
        if (path != null) {
            int slotStart = 28;
            int i = 0;
            for (Map.Entry<String, Double> perk : path.getPerks().entrySet()) {
                if (i >= 3) break;
                inv.setItem(slotStart + i, buildPerkUpgradeItem(profile, path, perk.getKey(), perk.getValue()));
                i++;
            }
        }

        // Back / Close
        inv.setItem(36, named(Material.ARROW, ChatColor.YELLOW + "Back", ChatColor.GRAY + "Return to skill overview."));
        inv.setItem(44, named(Material.BARRIER, ChatColor.RED + "Close", ChatColor.GRAY + "Close this menu."));

        player.openInventory(inv);
    }

    // ------------------------------------------------------------------
    // Item builders
    // ------------------------------------------------------------------

    private ItemStack buildPathItem(SkillProfile profile, SkillPath path) {
        List<String> lore = new ArrayList<>();
        lore.add(ChatColor.GRAY + path.getDescription());
        lore.add("");
        lore.add(ChatColor.YELLOW + "Upgrade Level: " + ChatColor.WHITE
                + profile.getPathUpgradeLevel(path) + " / " + SkillProfile.MAX_PATH_UPGRADE);
        lore.add("");
        lore.add(ChatColor.GOLD + "Perks:");
        for (Map.Entry<String, Double> perk : path.getPerks().entrySet()) {
            double effective = perk.getValue() * profile.getPathUpgradeMultiplier(path);
            lore.add(ChatColor.GRAY + "  " + prettyPerkName(perk.getKey()) + ": "
                    + ChatColor.GREEN + "+" + String.format("%.0f%%", effective * 100));
        }
        return named(Material.TOTEM_OF_UNDYING,
                ChatColor.LIGHT_PURPLE + "" + ChatColor.BOLD + path.getIcon() + " " + path.getDisplayName(),
                lore.toArray(new String[0]));
    }

    private ItemStack buildSynergyItem(SkillProfile profile, SkillCategory skill) {
        List<String> lore = new ArrayList<>();
        SkillSynergy[] synergies = SkillSynergy.synergiesFor(skill);

        if (synergies.length == 0) {
            lore.add(ChatColor.GRAY + "No synergies for this skill.");
        } else {
            for (SkillSynergy synergy : synergies) {
                SkillCategory other = synergy.getSkillA() == skill ? synergy.getSkillB() : synergy.getSkillA();
                double bonus = synergy.computeBonus(profile.getLevel(skill), profile.getLevel(other));
                lore.add(ChatColor.AQUA + synergy.getDisplayName()
                        + ChatColor.GRAY + " (+" + other.getDisplayName() + ")");
                lore.add(ChatColor.GRAY + "  " + synergy.getDescription());
                lore.add(ChatColor.GREEN + "  Current bonus: +" + String.format("%.0f%%", bonus * 100));
                lore.add("");
            }
        }

        return named(Material.ENCHANTED_BOOK, ChatColor.AQUA + "" + ChatColor.BOLD + "Synergies",
                lore.toArray(new String[0]));
    }

    private ItemStack buildPerkUpgradeItem(SkillProfile profile, SkillPath path, String perkKey, double baseValue) {
        int currentLevel = profile.getPathUpgradeLevel(path);
        boolean maxed = currentLevel >= SkillProfile.MAX_PATH_UPGRADE;
        int tokens = profile.getTokens(path.getSkill());
        boolean canAfford = tokens >= SkillProfile.TOKEN_COST_PER_UPGRADE;

        double currentEffective = baseValue * profile.getPathUpgradeMultiplier(path);
        double nextEffective = baseValue * (1.0 + ((currentLevel + 1) * 0.10));

        List<String> lore = new ArrayList<>();
        lore.add(ChatColor.GRAY + "Current: " + ChatColor.GREEN + "+" + String.format("%.0f%%", currentEffective * 100));
        if (!maxed) {
            lore.add(ChatColor.GRAY + "Next:    " + ChatColor.AQUA + "+" + String.format("%.0f%%", nextEffective * 100));
            lore.add("");
            lore.add(ChatColor.GOLD + "Cost: " + SkillProfile.TOKEN_COST_PER_UPGRADE + " tokens "
                    + ChatColor.GRAY + "(you have " + tokens + ")");
            lore.add(canAfford ? ChatColor.YELLOW + "Click to upgrade!" : ChatColor.RED + "Not enough tokens.");
        } else {
            lore.add("");
            lore.add(ChatColor.GOLD + "§lMAX LEVEL");
        }

        Material mat = maxed ? Material.GOLDEN_APPLE
                : canAfford ? Material.EXPERIENCE_BOTTLE : Material.GLASS_BOTTLE;

        return named(mat, ChatColor.YELLOW + prettyPerkName(perkKey) + " " + ChatColor.GRAY
                + "(" + currentLevel + "/" + SkillProfile.MAX_PATH_UPGRADE + ")",
                lore.toArray(new String[0]));
    }

    private String prettyPerkName(String key) {
        String[] words = key.split("_");
        StringBuilder sb = new StringBuilder();
        for (String w : words) {
            sb.append(Character.toUpperCase(w.charAt(0))).append(w.substring(1)).append(' ');
        }
        return sb.toString().trim();
    }

    // ------------------------------------------------------------------
    // Click handling
    // ------------------------------------------------------------------

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;

        SkillCategory skill = matchSkillFromTitle(event.getView().getTitle());
        if (skill == null) return;
        event.setCancelled(true);

        ItemStack clicked = event.getCurrentItem();
        if (clicked == null || clicked.getType() == Material.AIR) return;

        int slot = event.getRawSlot();

        if (slot == 44) { player.closeInventory(); return; }
        if (slot == 36) { plugin.getSkillMenuGUI().open(player); return; }

        SkillProfile profile = plugin.getSkillManager().getProfile(player);

        if (slot == 10) {
            if (profile.getChosenPath(skill) == null && profile.getLevel(skill) >= SkillCategory.PATH_CHOICE_LEVEL) {
                player.closeInventory();
                plugin.getPathChoiceGUI().open(player, skill);
            }
            return;
        }

        if (slot == 13) {
            plugin.getAbilityManager().triggerAbility(player, skill);
            open(player, skill); // refresh
            return;
        }

        // Perk upgrade slots (28, 29, 30)
        if (slot >= 28 && slot <= 30) {
            SkillPath path = profile.getChosenPath(skill);
            if (path == null) return;
            plugin.getSkillManager().upgradePathPerk(player, path);
            open(player, skill); // refresh
        }
    }

    private SkillCategory matchSkillFromTitle(String title) {
        for (SkillCategory skill : SkillCategory.values()) {
            if (title.startsWith(ChatColor.GOLD + "" + skill.getIcon())) return skill;
        }
        return null;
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
