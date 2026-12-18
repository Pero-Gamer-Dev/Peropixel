package com.peropixel.sbquests.listener;

import com.peropixel.sbquests.SBQuests;
import com.peropixel.sbquests.model.ObjectiveType;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.entity.*;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.*;

import java.util.List;
import java.util.UUID;

/**
 * Routes all in-game events → QuestEngine.trackProgress().
 *
 * Covered:
 *   BREAK_BLOCK    → BlockBreakEvent       (MINING, FORAGING, FARMING)
 *   KILL_MOB       → EntityDeathEvent
 *   FISH_CATCH     → PlayerFishEvent
 *   EARN_COINS     → tracked externally via EconomyAPI listener hook
 *   SELL_ITEM      → tracked via AH sale event hook
 *   ENCHANT_ITEM   → EnchantItemEvent
 *   CRAFT_ITEM     → tracked via CraftingAPI hook (CraftingManager calls back)
 *   USE_MINION     → tracked via MinionAPI callback
 *   PLACE_MINION   → PlayerInteractEvent on minion placement
 *   OPEN_GUI       → InventoryOpenEvent
 *   JOIN/QUIT      → load/unload player cache
 */
public class QuestListener implements Listener {

    private final SBQuests plugin;

    public QuestListener(SBQuests plugin) { this.plugin = plugin; }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent e) {
        UUID pid = plugin.getQuestEngine().resolveProfileId(e.getPlayer());
        plugin.getProgressManager().loadPlayer(e.getPlayer(), pid);
        plugin.getReputationManager().loadPlayer(e.getPlayer(), pid);
        // Show active quests reminder
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            List<com.peropixel.sbquests.model.PlayerQuestProgress> active = plugin.getProgressManager().getActive(pid);
            if (active.isEmpty()) {
                // Auto-start first tutorial quest
                plugin.getQuestEngine().startQuest(e.getPlayer(), "welcome_peropixel");
                e.getPlayer().sendMessage("§6[§eQuests§6] §aStarter tutorial started! Type §e/quest§a to view.");
            } else {
                e.getPlayer().sendMessage("§6[§eQuests§6] §7You have §e" + active.size() + "§7 active quest(s). Type §e/quest§7 to view.");
            }
        }, 40L);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent e) {
        UUID pid = plugin.getQuestEngine().resolveProfileId(e.getPlayer());
        plugin.getProgressManager().unloadPlayer(pid);
        plugin.getReputationManager().unloadPlayer(pid);
    }

    // ── Block break → BREAK_BLOCK ──────────────────────────────────
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent e) {
        String mat = e.getBlock().getType().name();
        plugin.getQuestEngine().trackProgress(e.getPlayer(), ObjectiveType.BREAK_BLOCK, mat, 1);
        // Also track as FISH_CATCH for seaweed/kelp — no, keep separate
    }

    // ── Entity kill → KILL_MOB ─────────────────────────────────────
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onKill(EntityDeathEvent e) {
        if (!(e.getEntity().getKiller() instanceof Player p)) return;
        plugin.getQuestEngine().trackProgress(p, ObjectiveType.KILL_MOB, e.getEntity().getType().name(), 1);
    }

    // ── Fish → FISH_CATCH ──────────────────────────────────────────
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onFish(PlayerFishEvent e) {
        if (e.getState() != PlayerFishEvent.State.CAUGHT_FISH &&
            e.getState() != PlayerFishEvent.State.CAUGHT_ENTITY) return;
        plugin.getQuestEngine().trackProgress(e.getPlayer(), ObjectiveType.FISH_CATCH, "FISH", 1);
    }

    // ── Enchant → ENCHANT_ITEM ─────────────────────────────────────
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onEnchant(org.bukkit.event.enchantment.EnchantItemEvent e) {
        plugin.getQuestEngine().trackProgress(e.getEnchanter(), ObjectiveType.ENCHANT_ITEM, "ANY", 1);
    }

    // ── Inventory open → OPEN_GUI ──────────────────────────────────
    @EventHandler(priority = EventPriority.MONITOR)
    public void onGuiOpen(org.bukkit.event.inventory.InventoryOpenEvent e) {
        if (!(e.getPlayer() instanceof Player p)) return;
        String title = e.getView().getTitle();
        String guiKey = "UNKNOWN";
        if (title.contains("Collection")) guiKey = "COLLECTIONS";
        else if (title.contains("Auction")) guiKey = "AUCTION";
        else if (title.contains("Quest"))   guiKey = "QUESTS";
        else if (title.contains("Enchant")) guiKey = "ENCHANTING";
        else if (title.contains("Item"))    guiKey = "ITEMS";
        if (!guiKey.equals("UNKNOWN"))
            plugin.getQuestEngine().trackProgress(p, ObjectiveType.OPEN_GUI, guiKey, 1);
    }

    // ── Coin earning hook (called externally by EconomyAPI) ─────────
    // SB-Economy calls QuestsAPI.trackEarnCoins(player, amount) on each deposit
    // This is wired in SBQuests.onEnable via a Bukkit event or direct API call

    // ── Craft hook (called by SB-Crafting CraftingManager) ──────────
    // CraftingManager calls QuestsAPI.trackCraft(player, itemId, amount) after each craft
}
