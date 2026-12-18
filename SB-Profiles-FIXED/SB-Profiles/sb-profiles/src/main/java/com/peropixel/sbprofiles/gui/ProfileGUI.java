package com.peropixel.sbprofiles.gui;

import com.peropixel.sbcore.api.DatabaseAPI;
import com.peropixel.sbcore.api.PlayerData;
import com.peropixel.sbcore.api.SBCoreProvider;
import com.peropixel.sbprofiles.SBProfiles;
import com.peropixel.sbprofiles.model.PlayerProfileState;
import com.peropixel.sbprofiles.model.Profile;
import com.peropixel.sbprofiles.util.Lang;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The main Profile selection GUI, opened by {@code /profile menu}.
 *
 * <h2>Layout (54 slots — 6 rows)</h2>
 * <pre>
 * Row 1:  [GLASS border]
 * Row 2:  [Profile 1]  [Profile 2]  [Profile 3]  [Profile 4]  [Profile 5]  (centered)
 * Row 3:  — same row continues if > 5 profiles —
 * Row 4:  [empty / glass]
 * Row 5:  [empty / glass]
 * Row 6:  [glass] ... [Create New] ... [Close]
 * </pre>
 *
 * <p>Each profile slot shows:</p>
 * <ul>
 *   <li>Player skull icon (cosmetic — same skin for all)</li>
 *   <li>Profile name (highlighted gold if active)</li>
 *   <li>Coins, island level (loaded from SB-Core if cached)</li>
 *   <li>Created / last used timestamps</li>
 *   <li>Active badge (glowing enchant effect)</li>
 *   <li>Left-click → switch, Right-click → delete (with confirmation)</li>
 * </ul>
 */
public class ProfileGUI implements Listener {

    private static final String TITLE = ChatColor.DARK_PURPLE + "✦ " + ChatColor.GOLD + "Your Profiles" + ChatColor.DARK_PURPLE + " ✦";
    private static final SimpleDateFormat DATE_FMT = new SimpleDateFormat("dd/MM/yyyy HH:mm");

    // Slot positions for up to 5 profiles (centred in rows 2–3)
    private static final int[] PROFILE_SLOTS = {10, 12, 14, 16, 28};

    private final SBProfiles plugin;

    // Players who right-clicked to delete — waiting for confirmation click
    private final Set<UUID> pendingDelete = ConcurrentHashMap.newKeySet();

    public ProfileGUI(SBProfiles plugin) {
        this.plugin = plugin;
    }

    // ------------------------------------------------------------------
    // Open
    // ------------------------------------------------------------------

    public void open(Player player) {
        PlayerProfileState state = plugin.getProfileManager().getState(player.getUniqueId());
        if (state == null) {
            player.sendMessage(Lang.CORE_UNAVAILABLE);
            return;
        }

        Inventory inv = Bukkit.createInventory(null, 54, TITLE);

        // Fill border
        fillBorder(inv);

        // Profile slots
        List<Profile> profiles = state.getProfiles();
        int maxSlots = plugin.getProfileManager().getMaxSlots(player);

        for (int i = 0; i < PROFILE_SLOTS.length; i++) {
            int invSlot = PROFILE_SLOTS[i];

            if (i < profiles.size()) {
                Profile profile = profiles.get(i);
                boolean isActive = profile.getSlot() == state.getActiveSlot();
                inv.setItem(invSlot, buildProfileItem(player, profile, isActive));
            } else if (i < maxSlots) {
                // Empty slot — can create a new profile here
                inv.setItem(invSlot, buildEmptySlotItem(i + 1));
            } else {
                // Locked slot — player needs sbprofiles.extra
                inv.setItem(invSlot, buildLockedSlotItem(i + 1));
            }
        }

        // Bottom row buttons
        inv.setItem(46, buildCreateButton(profiles.size() >= maxSlots));
        inv.setItem(49, buildInfoButton(state));
        inv.setItem(52, buildCloseButton());

        player.openInventory(inv);
    }

    // ------------------------------------------------------------------
    // Item builders
    // ------------------------------------------------------------------

    private ItemStack buildProfileItem(Player player, Profile profile, boolean isActive) {
        ItemStack skull = new ItemStack(Material.PLAYER_HEAD);
        SkullMeta meta  = (SkullMeta) skull.getItemMeta();

        // Name line
        String nameColor = isActive ? ChatColor.GOLD + "" + ChatColor.BOLD : ChatColor.YELLOW + "";
        meta.setDisplayName(nameColor + profile.getName()
                + (isActive ? ChatColor.GREEN + " ✔ [ACTIVE]" : ""));

        // Stats from SB-Core (fast cache read — already loaded on join)
        DatabaseAPI db = SBCoreProvider.get();
        double coins    = 0;
        int islandId    = -1;

        if (db != null) {
            UUID vUuid = profile.getVirtualUuid();
            if (db.isLoaded(vUuid)) {
                coins    = db.getCoins(vUuid);
                Integer isl = db.getIslandId(vUuid);
                islandId = isl != null ? isl : -1;
            }
        }

        List<String> lore = new ArrayList<>();
        lore.add(ChatColor.DARK_GRAY + "▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬");
        lore.add(ChatColor.GRAY + "  Slot:    " + ChatColor.WHITE + "Profile " + profile.getDisplayNumber());
        lore.add(ChatColor.GRAY + "  Coins:   " + ChatColor.GOLD + String.format("%,.1f", coins));
        lore.add(ChatColor.GRAY + "  Island:  " + (islandId > 0
                ? ChatColor.GREEN + "ID #" + islandId
                : ChatColor.RED   + "None"));
        lore.add(ChatColor.DARK_GRAY + "▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬");
        lore.add(ChatColor.GRAY + "  Created:   " + ChatColor.WHITE + DATE_FMT.format(new Date(profile.getCreatedAt())));
        lore.add(ChatColor.GRAY + "  Last used: " + ChatColor.WHITE + DATE_FMT.format(new Date(profile.getLastUsedAt())));
        lore.add(ChatColor.DARK_GRAY + "▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬");

        if (isActive) {
            lore.add(ChatColor.GREEN + "  ✔ Currently active");
            // Add glow effect to show it's active
            meta.addEnchant(Enchantment.UNBREAKING, 1, true);
            meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
        } else {
            lore.add(ChatColor.YELLOW + "  Left-click  §fto §aswitch");
            lore.add(ChatColor.RED    + "  Right-click §fto §cdelete");
        }

        meta.setLore(lore);
        skull.setItemMeta(meta);
        return skull;
    }

    private ItemStack buildEmptySlotItem(int number) {
        return named(Material.LIME_STAINED_GLASS_PANE,
                ChatColor.GREEN + "Empty Slot " + number,
                ChatColor.GRAY + "Click to create a new profile here.",
                ChatColor.DARK_GRAY + "Use /profile create <name>");
    }

    private ItemStack buildLockedSlotItem(int number) {
        return named(Material.RED_STAINED_GLASS_PANE,
                ChatColor.RED + "Locked Slot " + number,
                ChatColor.GRAY + "You need the §bsbprofiles.extra §7permission",
                ChatColor.GRAY + "to unlock this profile slot.");
    }

    private ItemStack buildCreateButton(boolean atLimit) {
        if (atLimit) {
            return named(Material.BARRIER,
                    ChatColor.RED + "Profile Limit Reached",
                    ChatColor.GRAY + "Delete a profile to create another.");
        }
        return named(Material.NETHER_STAR,
                ChatColor.GREEN + "" + ChatColor.BOLD + "+ Create New Profile",
                ChatColor.GRAY + "Click to create a new profile.",
                ChatColor.DARK_GRAY + "Or use: /profile create <name>");
    }

    private ItemStack buildInfoButton(PlayerProfileState state) {
        Profile active = state.getActiveProfile();
        String activeName = active != null ? active.getName() : "None";
        return named(Material.BOOK,
                ChatColor.AQUA + "Profile Info",
                ChatColor.GRAY + "Active: " + ChatColor.YELLOW + activeName,
                ChatColor.GRAY + "Total:  " + ChatColor.WHITE + state.getProfileCount()
                        + ChatColor.GRAY + " profiles");
    }

    private ItemStack buildCloseButton() {
        return named(Material.BARRIER,
                ChatColor.RED + "Close",
                ChatColor.GRAY + "Click to close this menu.");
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

        int rawSlot = event.getRawSlot();

        // Close button
        if (rawSlot == 52 && clicked.getType() == Material.BARRIER) {
            player.closeInventory();
            return;
        }

        // Create button (slot 46)
        if (rawSlot == 46 && clicked.getType() == Material.NETHER_STAR) {
            player.closeInventory();
            player.sendMessage(Lang.PREFIX + "§7Use §e/profile create <name> §7to create a new profile.");
            return;
        }

        // Profile slot clicks
        PlayerProfileState state = plugin.getProfileManager().getState(player.getUniqueId());
        if (state == null) return;

        for (int i = 0; i < PROFILE_SLOTS.length; i++) {
            if (rawSlot != PROFILE_SLOTS[i]) continue;

            List<Profile> profiles = state.getProfiles();
            if (i >= profiles.size()) {
                // Empty slot — prompt to create
                player.closeInventory();
                player.sendMessage(Lang.PREFIX + "§7Use §e/profile create <name> §7to create a new profile.");
                return;
            }

            Profile profile = profiles.get(i);
            boolean isActive = profile.getSlot() == state.getActiveSlot();

            if (isActive) {
                player.sendMessage(Lang.ALREADY_ACTIVE.replace("{name}", profile.getName()));
                return;
            }

            switch (event.getClick()) {
                case LEFT, SHIFT_LEFT -> {
                    // Switch to this profile
                    player.closeInventory();
                    plugin.getProfileManager().switchProfile(player, profile.getSlot());
                }
                case RIGHT, SHIFT_RIGHT -> {
                    // Delete — require confirmation (second right-click)
                    UUID key = player.getUniqueId();
                    if (pendingDelete.contains(key)) {
                        pendingDelete.remove(key);
                        player.closeInventory();
                        plugin.getProfileManager().deleteProfile(player, profile.getSlot());
                    } else {
                        pendingDelete.add(key);
                        // Auto-expire after 5 seconds
                        Bukkit.getScheduler().runTaskLater(plugin,
                                () -> pendingDelete.remove(key), 5 * 20L);
                        player.sendMessage(Lang.CONFIRM_DELETE
                                .replace("{name}", profile.getName())
                                .replace("{slot}", String.valueOf(profile.getDisplayNumber())));
                        // Refresh GUI to show warning state
                        open(player);
                    }
                }
                default -> {}
            }
            return;
        }
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private void fillBorder(Inventory inv) {
        ItemStack glass = named(Material.GRAY_STAINED_GLASS_PANE, " ");
        for (int i = 0; i < 9; i++)  inv.setItem(i, glass);        // top row
        for (int i = 45; i < 54; i++) inv.setItem(i, glass);       // bottom row
        for (int i = 1; i < 6; i++) {                              // sides
            inv.setItem(i * 9, glass);
            inv.setItem(i * 9 + 8, glass);
        }
    }

    private ItemStack named(Material mat, String name, String... loreLines) {
        ItemStack stack = new ItemStack(mat);
        ItemMeta meta   = stack.getItemMeta();
        meta.setDisplayName(name);
        if (loreLines.length > 0) meta.setLore(List.of(loreLines));
        stack.setItemMeta(meta);
        return stack;
    }
}
