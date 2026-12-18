package com.peropixel.sbeconomy.bank.gui;

import com.peropixel.sbcore.api.DatabaseAPI;
import com.peropixel.sbcore.api.SBCoreProvider;
import com.peropixel.sbeconomy.SBEconomy;
import com.peropixel.sbeconomy.bank.manager.BankLang;
import com.peropixel.sbeconomy.bank.manager.BankManager;
import com.peropixel.sbeconomy.bank.model.BankAccount;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Bank upgrade GUI showing current level, upgrade cost, and future limit preview.
 *
 * <pre>
 * Row 2: [Current Level Info]   [Upgrade Button]   [Future Level Preview]
 * Row 4: [Back]                                    [Close]
 * </pre>
 */
public class BankUpgradeGUI implements Listener {

    private static final String TITLE = ChatColor.AQUA + "🏦 " + ChatColor.WHITE + "Bank Upgrade";

    private final SBEconomy plugin;

    public BankUpgradeGUI(SBEconomy plugin) {
        this.plugin = plugin;
    }

    // ------------------------------------------------------------------
    // Open
    // ------------------------------------------------------------------

    public void open(Player player) {
        BankAccount account = plugin.getBankManager().getAccount(player.getUniqueId());
        if (account == null) {
            player.sendMessage(BankLang.NO_ACCOUNT);
            return;
        }

        DatabaseAPI db      = SBCoreProvider.get();
        double walletBal    = db != null ? db.getCoins(player.getUniqueId()) : 0;
        int    currentLevel = account.getUpgradeLevel();
        double fee          = account.getNextUpgradeFee();
        boolean canAfford   = walletBal >= fee;
        boolean canUpgrade  = account.canUpgrade();

        Inventory inv = Bukkit.createInventory(null, 45, TITLE);
        BankGUI.fillBorder(inv);

        // Slot 11 — Current level info
        inv.setItem(11, buildCurrentLevel(account, walletBal));

        // Slot 13 — Upgrade button
        if (canUpgrade) {
            List<String> upgLore = new ArrayList<>();
            upgLore.add(ChatColor.GRAY + "Upgrade your bank account.");
            upgLore.add("");
            upgLore.add(ChatColor.GRAY   + "  Cost:       " + (canAfford ? ChatColor.GREEN : ChatColor.RED)
                    + BankManager.formatCoins(fee));
            upgLore.add(ChatColor.GRAY   + "  Your wallet: " + ChatColor.WHITE
                    + BankManager.formatCoins(walletBal));
            upgLore.add("");
            if (canAfford) {
                upgLore.add(ChatColor.GREEN + "  ✔ Click to upgrade!");
            } else {
                upgLore.add(ChatColor.RED + "  ✘ Not enough coins.");
                upgLore.add(ChatColor.GRAY + "  Need " + ChatColor.RED
                        + BankManager.formatCoins(fee - walletBal) + ChatColor.GRAY + " more.");
            }

            ItemStack upgradeBtn = BankGUI.buildItem(
                    canAfford ? Material.LIME_CONCRETE : Material.RED_CONCRETE,
                    canAfford
                            ? ChatColor.GREEN + "" + ChatColor.BOLD + "⬆ Upgrade (Level "
                              + (currentLevel + 1) + ")"
                            : ChatColor.RED + "" + ChatColor.BOLD + "✘ Cannot Afford Upgrade",
                    upgLore.toArray(new String[0])
            );
            if (canAfford) {
                // Add enchant glow to show it's clickable
                upgradeBtn.addUnsafeEnchantment(
                        org.bukkit.enchantments.Enchantment.UNBREAKING, 1);
                var meta = upgradeBtn.getItemMeta();
                meta.addItemFlags(org.bukkit.inventory.ItemFlag.HIDE_ENCHANTS);
                upgradeBtn.setItemMeta(meta);
            }
            inv.setItem(13, upgradeBtn);
        } else {
            inv.setItem(13, BankGUI.buildItem(Material.BARRIER,
                    ChatColor.RED + "Maximum Level Reached",
                    ChatColor.GRAY + "Your bank is fully upgraded!",
                    ChatColor.GRAY + "Level: " + ChatColor.GOLD + currentLevel
                            + " / " + BankAccount.MAX_UPGRADES));
        }

        // Slot 15 — Future level preview
        if (canUpgrade) {
            double nextLimit = account.getDepositLimit() + BankAccount.LIMIT_PER_UPGRADE;
            inv.setItem(15, BankGUI.buildItem(Material.GOLD_BLOCK,
                    ChatColor.GOLD + "After Upgrade — Level " + (currentLevel + 1),
                    ChatColor.GRAY + "  New deposit limit:",
                    ChatColor.WHITE + "  " + BankManager.formatCoins(nextLimit),
                    "",
                    ChatColor.GRAY + "  +10M coins deposit capacity",
                    ChatColor.GRAY + "  Unlocks higher loan tiers"));
        }

        // Slot 36 — Back
        inv.setItem(36, BankGUI.buildItem(Material.ARROW,
                ChatColor.YELLOW + "← Back",
                ChatColor.GRAY + "Return to bank menu."));

        // Slot 44 — Close
        inv.setItem(44, BankGUI.buildItem(Material.BARRIER,
                ChatColor.RED + "Close"));

        player.openInventory(inv);
    }

    private ItemStack buildCurrentLevel(BankAccount account, double walletBal) {
        return BankGUI.buildItem(Material.DIAMOND,
                ChatColor.AQUA + "Current Bank Level: " + ChatColor.WHITE
                        + account.getUpgradeLevel() + " / " + BankAccount.MAX_UPGRADES,
                ChatColor.GRAY + "  Bank balance:   " + ChatColor.AQUA
                        + BankManager.formatCoins(account.getBalance()),
                ChatColor.GRAY + "  Deposit limit:  " + ChatColor.WHITE
                        + BankManager.formatCoins(account.getDepositLimit()),
                ChatColor.GRAY + "  Wallet balance: " + ChatColor.GOLD
                        + BankManager.formatCoins(walletBal));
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

        switch (event.getRawSlot()) {
            case 13 -> {
                // Upgrade button
                if (clicked.getType() == Material.LIME_CONCRETE) {
                    BankManager.BankResult result = plugin.getBankManager().upgrade(player);
                    player.sendMessage(BankLang.PREFIX + result.message());
                    if (result.success()) {
                        open(player); // refresh
                    }
                } else {
                    player.sendMessage(BankLang.PREFIX + "§cYou cannot afford this upgrade.");
                }
            }
            case 36 -> {
                player.closeInventory();
                plugin.getBankGUI().open(player);
            }
            case 44 -> player.closeInventory();
        }
    }
}
