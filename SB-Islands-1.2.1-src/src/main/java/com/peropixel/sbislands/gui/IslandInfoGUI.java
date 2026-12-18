package com.peropixel.sbislands.gui;

import com.peropixel.sbcore.api.IslandData;
import com.peropixel.sbislands.SBIslands;
import com.peropixel.sbislands.model.ActiveIslandEvent;
import com.peropixel.sbislands.model.BuildLimits;
import com.peropixel.sbislands.model.IslandProfile;
import com.peropixel.sbislands.model.IslandReview;
import com.peropixel.sbislands.model.IslandTrait;
import com.peropixel.sbislands.model.IslandType;
import com.peropixel.sbislands.util.Lang;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Info GUI opened by {@code /is info}. Shows a compact, read-only island
 * overview: type, trait tier, island level/XP, active event, build
 * limit usage, member list, and average rating.
 *
 * <pre>
 * Row 1: [Type icon]  [Level/XP]   [Trait]
 * Row 2: [Event]      [Limits]     [Members]
 * Row 3: [Rating]     ........     [Close]
 * </pre>
 */
public class IslandInfoGUI implements Listener {

    private static final String TITLE = ChatColor.GOLD + "Island Info";

    private final SBIslands plugin;

    public IslandInfoGUI(SBIslands plugin) {
        this.plugin = plugin;
    }

    /** Opens the info panel for the given owner's island. */
    public void open(Player viewer, UUID ownerUuid) {
        IslandData island = plugin.getIslandManager().getIslandDataForPlayer(ownerUuid);
        if (island == null) { viewer.sendMessage(Lang.ISLAND_NOT_FOUND); return; }

        IslandProfile profile = IslandProfile.from(island);
        BuildLimits limits   = plugin.getBuildLimitManager().getLimitsFor(ownerUuid);
        ActiveIslandEvent event = plugin.getEventManager().getActiveEvent(island.getId());

        Inventory inv = Bukkit.createInventory(null, 27, TITLE);
        GUIUtil.fillBorder(inv);

        // --- Row 1 ---

        // Type
        IslandType type = profile.getType();
        inv.setItem(10, GUIUtil.named(type.getIcon(),
                ChatColor.YELLOW + "Island Type: " + ChatColor.WHITE + type.getDisplayName(),
                ChatColor.GRAY + type.getDescription()));

        // Level / XP
        int level = profile.getIslandLevel();
        int xp    = profile.getTotalXp();
        int nextXp = profile.getXpForNextLevel();
        inv.setItem(13, GUIUtil.named(Material.EXPERIENCE_BOTTLE,
                ChatColor.AQUA + "Island Level " + ChatColor.WHITE + level,
                ChatColor.GRAY + "XP: " + ChatColor.WHITE + xp +
                        (nextXp > 0 ? " / " + nextXp : ChatColor.GOLD + " MAX"),
                GUIUtil.progressBar(xp, nextXp)));

        // Trait
        IslandTrait trait = profile.getTrait();
        String traitName  = trait != null ? trait.getDisplayName() : "None";
        int tier          = trait != null ? IslandTrait.tierForLevel(level) : 1;
        inv.setItem(16, GUIUtil.named(Material.NETHER_STAR,
                ChatColor.LIGHT_PURPLE + "Trait: " + ChatColor.WHITE + traitName,
                ChatColor.GRAY + "Tier: " + ChatColor.GOLD + tier,
                trait != null ? ChatColor.GRAY + trait.getDescription() : ""));

        // --- Row 2 ---

        // Active event
        if (event != null) {
            inv.setItem(10 + 9, GUIUtil.glow(GUIUtil.named(Material.FIRE_CHARGE,
                    ChatColor.RED + "Active Event: " + ChatColor.WHITE + event.getType().getDisplayName(),
                    ChatColor.GRAY + "Time left: " + ChatColor.YELLOW + event.getSecondsRemaining() + "s",
                    ChatColor.GRAY + event.getType().getDescription())));
        } else {
            inv.setItem(10 + 9, GUIUtil.named(Material.CLOCK,
                    ChatColor.GRAY + "No Active Event",
                    ChatColor.DARK_GRAY + "Events fire randomly while you play."));
        }

        // Build limits
        inv.setItem(13 + 9, GUIUtil.named(Material.BRICKS,
                ChatColor.YELLOW + "Build Limits",
                ChatColor.GRAY + "Blocks: "    + bar(profile.getBlockCount(),     limits.getMaxBlocks()),
                ChatColor.GRAY + "Entities: "  + bar(profile.getEntityCount(),    limits.getMaxEntities()),
                ChatColor.GRAY + "Hoppers: "   + bar(profile.getHopperCount(),    limits.getMaxHoppers()),
                ChatColor.GRAY + "Storage: "   + bar(profile.getStorageCount(),   limits.getMaxStorage()),
                ChatColor.GRAY + "Generators: "+ bar(profile.getGeneratorCount(), limits.getMaxGenerators())
        ));

        // Members
        List<String> memberLines = new ArrayList<>();
        memberLines.add(ChatColor.WHITE + "" + Bukkit.getOfflinePlayer(island.getOwnerUuid()).getName()
                + " " + ChatColor.GOLD + "[Owner]");
        for (UUID member : island.getMembers()) {
            String mName = Bukkit.getOfflinePlayer(member).getName();
            String role  = profile.getMemberRole(member) != null
                    ? profile.getMemberRole(member).getDisplayName() : "Member";
            memberLines.add(ChatColor.WHITE + mName + " " + ChatColor.GRAY + "[" + role + "]");
        }
        inv.setItem(16 + 9, GUIUtil.named(Material.PLAYER_HEAD,
                ChatColor.YELLOW + "Members (" + (island.getMembers().size() + 1) + ")",
                memberLines.toArray(new String[0])));

        // --- Row 3 ---

        // Rating
        double avg = profile.getAverageRating();
        int reviewCount = profile.getReviews().size();
        String stars = avg > 0
                ? ChatColor.GOLD + String.format("%.1f★  ", avg) + ChatColor.GRAY + "(" + reviewCount + " reviews)"
                : ChatColor.GRAY + "No reviews yet.";
        inv.setItem(22, GUIUtil.named(Material.GOLD_INGOT,
                ChatColor.YELLOW + "Island Rating",
                stars));

        // Close
        inv.setItem(26, GUIUtil.closeButton());

        viewer.openInventory(inv);
    }

    private String bar(int current, int max) {
        return ChatColor.WHITE.toString() + current + ChatColor.DARK_GRAY + "/" + ChatColor.WHITE + max;
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) return;
        if (!TITLE.equals(event.getView().getTitle())) return;
        event.setCancelled(true);
        if (event.getCurrentItem() != null
                && event.getCurrentItem().getType() == Material.BARRIER) {
            event.getWhoClicked().closeInventory();
        }
    }
}
