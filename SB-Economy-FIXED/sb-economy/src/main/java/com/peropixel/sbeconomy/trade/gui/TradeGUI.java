package com.peropixel.sbeconomy.trade.gui;

import com.peropixel.sbeconomy.SBEconomy;
import com.peropixel.sbeconomy.trade.model.TradeOffer;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.inventory.*;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 54-slot Trade GUI. Left side = sender's offer. Right side = receiver's offer.
 * Both players see the same GUI layout; each only interacts with their own side.
 *
 * Layout:
 *   Slots 0-3,  9-12, 18-21, 27-30 → Sender offer area (4×4 = 16 item slots)
 *   Slots 5-8, 14-17, 23-26, 32-35 → Receiver offer area
 *   Slot 4  → divider (glass)
 *   Slot 22 → Sender confirms  |  Slot 31 → Receiver confirms
 *   Slot 40 → Coins sender     |  Slot 41 → Coins receiver (click to adjust)
 *   Slot 49 → Cancel
 */
public class TradeGUI implements Listener {

    private static final String TITLE_PREFIX = ChatColor.GOLD + "✦ Trade: ";
    private static final int[] SENDER_SLOTS   = {0,1,2,3,9,10,11,12,18,19,20,21,27,28,29,30};
    private static final int[] RECEIVER_SLOTS = {5,6,7,8,14,15,16,17,23,24,25,26,32,33,34,35};

    private final SBEconomy plugin;
    // Map player → their trade offerId
    private final Map<UUID, String> playerOffer = new ConcurrentHashMap<>();

    public TradeGUI(SBEconomy plugin) { this.plugin = plugin; }

    public void open(Player sender, Player receiver, TradeOffer offer) {
        playerOffer.put(sender.getUniqueId(), offer.getOfferId());
        playerOffer.put(receiver.getUniqueId(), offer.getOfferId());

        String title = TITLE_PREFIX + sender.getName() + " ↔ " + receiver.getName();
        Inventory sInv = Bukkit.createInventory(null, 54, title);
        render(sInv, offer, sender);
        sender.openInventory(sInv);

        Inventory rInv = Bukkit.createInventory(null, 54, title);
        render(rInv, offer, receiver);
        receiver.openInventory(rInv);
    }

    private void render(Inventory inv, TradeOffer offer, Player viewer) {
        // Clear
        for (int i = 0; i < 54; i++) inv.setItem(i, g());

        // Divider
        for (int row = 0; row < 6; row++) inv.setItem(row*9 + 4, named(Material.BLACK_STAINED_GLASS_PANE, "§8──── Trade ────"));

        // Sender items (left side)
        for (int i = 0; i < Math.min(SENDER_SLOTS.length, offer.getSenderItems().size()); i++)
            inv.setItem(SENDER_SLOTS[i], offer.getSenderItems().get(i).clone());

        // Receiver items (right side)
        for (int i = 0; i < Math.min(RECEIVER_SLOTS.length, offer.getReceiverItems().size()); i++)
            inv.setItem(RECEIVER_SLOTS[i], offer.getReceiverItems().get(i).clone());

        // Labels
        inv.setItem(36, named(Material.LIME_STAINED_GLASS_PANE, "§a" + offer.getSenderName() + "'s Offer"));
        inv.setItem(44, named(Material.BLUE_STAINED_GLASS_PANE, "§b" + offer.getReceiverName() + "'s Offer"));

        // Coins display
        inv.setItem(40, named(Material.GOLD_INGOT, "§6" + offer.getSenderName() + " coins: §f" + String.format("%.0f", offer.getSenderCoins()), "§7Click +, Shift-click + 100, right-click -"));
        inv.setItem(41, named(Material.GOLD_INGOT, "§6" + offer.getReceiverName() + " coins: §f" + String.format("%.0f", offer.getReceiverCoins()), "§7Click +, Shift-click + 100, right-click -"));

        // Confirm buttons
        inv.setItem(22, named(Material.LIME_CONCRETE, "§a§l✦ CONFIRM TRADE", "§7Click when you're happy with the offer."));
        inv.setItem(31, named(Material.LIME_CONCRETE, "§a§l✦ CONFIRM TRADE", "§7Click when you're happy with the offer."));

        // Cancel
        inv.setItem(49, named(Material.BARRIER, ChatColor.RED + "Cancel Trade"));
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        String title = event.getView().getTitle();
        if (!title.startsWith(ChatColor.GOLD + "✦ Trade:")) return;

        int    slot    = event.getRawSlot();
        String offerId = playerOffer.get(player.getUniqueId());
        if (offerId == null) { event.setCancelled(true); return; }
        TradeOffer offer = plugin.getTradeManager().getOffer(offerId);
        if (offer == null) { event.setCancelled(true); player.closeInventory(); return; }

        boolean isSender = player.getUniqueId().equals(offer.getSenderUuid());

        // Allow items to be placed in own side slots
        int[] ownSlots = isSender ? SENDER_SLOTS : RECEIVER_SLOTS;
        if (slot < 54) {
            for (int s : ownSlots) {
                if (slot == s) {
                    // Let the click through — item goes into slot
                    Bukkit.getScheduler().runTaskLater(plugin, () -> {
                        // Sync items to offer model
                        syncItemsFromGUI(event.getView().getTopInventory(), offer, isSender);
                        refreshBothPlayers(offer);
                    }, 1L);
                    return; // NOT cancelled
                }
            }
        }

        event.setCancelled(true);
        if (event.getCurrentItem() == null || event.getCurrentItem().getType() == Material.AIR) return;

        // Coin adjustments
        if (slot == 40 && isSender) {
            double adj = event.isShiftClick() ? 100 : event.isRightClick() ? -10 : 10;
            offer.setSenderCoins(Math.max(0, offer.getSenderCoins() + adj));
        } else if (slot == 41 && !isSender) {
            double adj = event.isShiftClick() ? 100 : event.isRightClick() ? -10 : 10;
            offer.setReceiverCoins(Math.max(0, offer.getReceiverCoins() + adj));
        }

        // Confirm
        if (slot == 22 || slot == 31) {
            plugin.getTradeManager().confirmTrade(player, offerId);
        }

        // Cancel
        if (slot == 49) {
            plugin.getTradeManager().cancelTrade(offerId);
        }

        refreshBothPlayers(offer);
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        if (!(event.getPlayer() instanceof Player p)) return;
        String title = event.getView().getTitle();
        if (!title.startsWith(ChatColor.GOLD + "✦ Trade:")) return;
        String offerId = playerOffer.remove(p.getUniqueId());
        if (offerId != null) {
            TradeOffer offer = plugin.getTradeManager().getOffer(offerId);
            if (offer != null && offer.getStatus() == TradeOffer.Status.PENDING)
                plugin.getTradeManager().cancelTrade(offerId);
        }
    }

    private void syncItemsFromGUI(Inventory inv, TradeOffer offer, boolean isSender) {
        int[] slots = isSender ? SENDER_SLOTS : RECEIVER_SLOTS;
        List<ItemStack> list = isSender ? offer.getSenderItems() : offer.getReceiverItems();
        list.clear();
        for (int s : slots) {
            ItemStack item = inv.getItem(s);
            if (item != null && item.getType() != Material.AIR) list.add(item.clone());
        }
    }

    private void refreshBothPlayers(TradeOffer offer) {
        refreshPlayer(offer.getSenderUuid(), offer);
        refreshPlayer(offer.getReceiverUuid(), offer);
    }

    private void refreshPlayer(UUID uid, TradeOffer offer) {
        Player p = Bukkit.getPlayer(uid);
        if (p == null) return;
        Inventory top = p.getOpenInventory().getTopInventory();
        if (top != null && p.getOpenInventory().getTitle().startsWith(ChatColor.GOLD + "✦ Trade:"))
            render(top, offer, p);
    }

    private ItemStack g() { ItemStack s=new ItemStack(Material.GRAY_STAINED_GLASS_PANE); ItemMeta m=s.getItemMeta(); m.setDisplayName(" "); s.setItemMeta(m); return s; }
    private ItemStack named(Material m,String name,String... lore){ItemStack s=new ItemStack(m);ItemMeta meta=s.getItemMeta();meta.setDisplayName(name);if(lore.length>0)meta.setLore(Arrays.asList(lore));s.setItemMeta(meta);return s;}
}
