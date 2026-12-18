package com.peropixel.sbskills.gui;

import com.peropixel.sbskills.SBSkills;
import com.peropixel.sbskills.model.SkillMissionType;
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
 * Mission overview GUI, opened by {@code /skill missions} or from
 * {@link SkillMenuGUI}.
 *
 * <p>Shows one item per {@link SkillMissionType} with progress bar,
 * completion state, and a claim button if completed and unclaimed.</p>
 */
public class MissionGUI implements Listener {

    private static final String TITLE = ChatColor.AQUA + "✦ " + ChatColor.GOLD + "Skill Missions" + ChatColor.AQUA + " ✦";

    private final SBSkills plugin;

    public MissionGUI(SBSkills plugin) {
        this.plugin = plugin;
    }

    public void open(Player player) {
        SkillProfile profile = plugin.getSkillManager().getProfile(player);
        SkillMissionType[] missions = SkillMissionType.values();

        int size = ((missions.length / 9) + 1) * 9;
        size = Math.max(27, Math.min(54, size + 9));

        Inventory inv = Bukkit.createInventory(null, size, TITLE);
        fillBorder(inv);

        int slot = 10;
        for (SkillMissionType mission : missions) {
            inv.setItem(slot, buildMissionItem(profile, mission));
            slot++;
            if ((slot + 1) % 9 == 0) slot += 2; // skip border columns
        }

        inv.setItem(size - 5, named(Material.BARRIER, ChatColor.RED + "Close", ChatColor.GRAY + "Click to close."));

        player.openInventory(inv);
    }

    private ItemStack buildMissionItem(SkillProfile profile, SkillMissionType mission) {
        int progress = profile.getMissionProgress(mission);
        int target   = mission.getTargetCount();
        boolean complete = profile.isMissionComplete(mission);
        boolean claimed  = profile.isMissionClaimed(mission);

        List<String> lore = new ArrayList<>();
        lore.add(ChatColor.GRAY + mission.getDescription());
        lore.add("");
        lore.add(ChatColor.YELLOW + "Skill: " + ChatColor.WHITE
                + mission.getSkill().getIcon() + " " + mission.getSkill().getDisplayName());
        lore.add(ChatColor.YELLOW + "Progress: " + ChatColor.WHITE + progress + " / " + target);
        lore.add(progressBar(progress, target));
        if (mission.resetsOnDeath()) {
            lore.add(ChatColor.RED + "⚠ Resets on death!");
        }
        lore.add("");
        lore.add(ChatColor.GOLD + "Reward: " + ChatColor.WHITE + mission.getXpReward() + " XP, "
                + mission.getTokenReward() + " tokens");
        lore.add("");

        Material mat;
        if (claimed) {
            lore.add(ChatColor.GREEN + "✔ Reward claimed");
            mat = Material.LIME_DYE;
        } else if (complete) {
            lore.add(ChatColor.YELLOW + "Click to claim reward!");
            mat = Material.CHEST;
        } else {
            lore.add(ChatColor.GRAY + "In progress...");
            mat = Material.PAPER;
        }

        ItemStack stack = new ItemStack(mat);
        ItemMeta meta = stack.getItemMeta();
        meta.setDisplayName((claimed ? ChatColor.GREEN : complete ? ChatColor.GOLD : ChatColor.WHITE)
                + mission.getDisplayName());
        meta.setLore(lore);
        stack.setItemMeta(meta);
        return stack;
    }

    private String progressBar(int current, int max) {
        int filled = max <= 0 ? 10 : Math.min(10, (int) ((current / (double) max) * 10));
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
        if (clicked.getType() == Material.BARRIER) { player.closeInventory(); return; }
        if (clicked.getType() != Material.CHEST) return; // only completed-unclaimed missions are clickable

        String displayName = ChatColor.stripColor(clicked.getItemMeta().getDisplayName());
        for (SkillMissionType mission : SkillMissionType.values()) {
            if (mission.getDisplayName().equals(displayName)) {
                plugin.getMissionManager().claimReward(player, mission);
                open(player); // refresh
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
