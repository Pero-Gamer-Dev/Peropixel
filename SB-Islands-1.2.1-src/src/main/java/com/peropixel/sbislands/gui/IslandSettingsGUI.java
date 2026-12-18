package com.peropixel.sbislands.gui;

import com.peropixel.sbcore.api.IslandData;
import com.peropixel.sbislands.SBIslands;
import com.peropixel.sbislands.model.IslandProfile;
import com.peropixel.sbislands.model.IslandRole;
import com.peropixel.sbislands.model.IslandTrait;
import com.peropixel.sbislands.util.IslandWorldUtil;
import com.peropixel.sbislands.util.Lang;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.List;

/**
 * Settings GUI opened by {@code /is settings}. Requires TRUSTED or higher.
 *
 * <pre>
 * Slot 11 – Toggle public/private
 * Slot 13 – Set warp to current location
 * Slot 15 – Trait reroll (shows token count, consume on click)
 * Slot 22 – Close
 * </pre>
 */
public class IslandSettingsGUI implements Listener {

    private static final String TITLE = ChatColor.DARK_AQUA + "Island Settings";

    private final SBIslands plugin;

    public IslandSettingsGUI(SBIslands plugin) {
        this.plugin = plugin;
    }

    public void open(Player player) {
        IslandData island = plugin.getIslandManager().getIslandDataForPlayer(player.getUniqueId());
        if (island == null) { player.sendMessage(Lang.NO_ISLAND); return; }

        IslandProfile profile = IslandProfile.from(island);
        IslandRole role = plugin.getIslandManager().getRole(player.getUniqueId(), island, profile);

        if (!role.isAtLeast(IslandRole.TRUSTED)) {
            player.sendMessage(Lang.NO_PERMISSION);
            return;
        }

        Inventory inv = Bukkit.createInventory(null, 27, TITLE);
        GUIUtil.fillBorder(inv);

        // Public/private toggle
        inv.setItem(11, GUIUtil.toggleButton("Public Island", profile.isPublic()));

        // Warp setter
        String warpStatus = profile.isWarpSet()
                ? ChatColor.GREEN + "Warp is SET"
                : ChatColor.RED + "No warp set";
        inv.setItem(13, GUIUtil.named(Material.ENDER_PEARL,
                ChatColor.YELLOW + "Set Warp Here",
                warpStatus,
                ChatColor.GRAY + "Click to set warp to your current location."));

        // Trait reroll
        IslandTrait trait = profile.getTrait();
        String traitName = trait != null ? trait.getDisplayName() : "None";
        inv.setItem(15, GUIUtil.named(Material.NETHER_STAR,
                ChatColor.LIGHT_PURPLE + "Reroll Trait",
                ChatColor.GRAY + "Current trait: " + ChatColor.AQUA + traitName,
                ChatColor.GRAY + "Reroll tokens: " + ChatColor.GOLD + profile.getRerollTokens(),
                "",
                ChatColor.YELLOW + "Click to reroll (costs 1 token)"));

        inv.setItem(22, GUIUtil.closeButton());

        player.openInventory(inv);
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (!TITLE.equals(event.getView().getTitle())) return;
        event.setCancelled(true);

        ItemStack clicked = event.getCurrentItem();
        if (clicked == null || clicked.getType() == Material.AIR) return;

        int slot = event.getRawSlot();

        switch (slot) {
            case 11 -> handleTogglePublic(player);
            case 13 -> handleSetWarp(player);
            case 15 -> handleReroll(player);
            case 22 -> player.closeInventory();
        }
    }

    private void handleTogglePublic(Player player) {
        IslandData island = plugin.getIslandManager().getIslandDataForPlayer(player.getUniqueId());
        if (island == null) return;
        IslandProfile profile = IslandProfile.from(island);
        profile.setPublic(!profile.isPublic());
        profile.save(island);
        plugin.getIslandManager().saveIsland(island);
        player.sendMessage(PREFIX + ChatColor.YELLOW + "Island is now "
                + (profile.isPublic() ? ChatColor.GREEN + "PUBLIC" : ChatColor.RED + "PRIVATE") + ChatColor.YELLOW + ".");
        open(player); // refresh
    }

    private void handleSetWarp(Player player) {
        IslandData island = plugin.getIslandManager().getIslandDataForPlayer(player.getUniqueId());
        if (island == null) return;

        Location loc = player.getLocation();
        if (!IslandWorldUtil.isInIslandWorld(loc)) {
            player.sendMessage(PREFIX + ChatColor.RED + "You must be on your island to set a warp.");
            return;
        }

        IslandProfile profile = IslandProfile.from(island);
        profile.setWarp(loc.getX(), loc.getY(), loc.getZ(), loc.getWorld().getName());
        profile.save(island);
        plugin.getIslandManager().saveIsland(island);
        player.sendMessage(Lang.WARP_SET);
        open(player);
    }

    private void handleReroll(Player player) {
        IslandTrait newTrait = plugin.getTraitManager().rerollTrait(player.getUniqueId());
        if (newTrait == null) {
            player.sendMessage(Lang.NO_REROLL_TOKENS);
            return;
        }
        player.sendMessage(Lang.TRAIT_REROLLED.replace("{trait}", newTrait.getDisplayName()));
        open(player);
    }

    private static final String PREFIX = Lang.PREFIX;
}
