package com.peropixel.sbeconomy.bank.gui;

import com.peropixel.sbcore.api.DatabaseAPI;
import com.peropixel.sbcore.api.SBCoreProvider;
import com.peropixel.sbeconomy.SBEconomy;
import com.peropixel.sbeconomy.bank.manager.BankLang;
import com.peropixel.sbeconomy.bank.manager.BankManager;
import com.peropixel.sbeconomy.bank.model.ActiveLoan;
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
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;

/**
 * Main bank menu opened by {@code /bank}.
 *
 * <pre>
 * ┌─────────────────────────────────────────────┐
 * │  §6🏦 Your Bank Account                       │
 * │                                              │
 * │  [Account Info]  [Deposit]  [Withdraw]       │
 * │                                              │
 * │  [Upgrade Bank]  [Loans]    [Close]          │
 * │                                              │
 * └─────────────────────────────────────────────┘
 * Slots: 54 (6 rows), centered layout
 * </pre>
 */
public class BankGUI implements Listener {

    public static final String TITLE = ChatColor.GOLD + "🏦 " + ChatColor.YELLOW + "Your Bank Account";

    private final SBEconomy plugin;

    public BankGUI(SBEconomy plugin) {
        this.plugin = plugin;
    }

    // ------------------------------------------------------------------
    // Open
    // ------------------------------------------------------------------

    public void open(Player player) {
        BankAccount account = plugin.getBankManager().getAccount(player.getUniqueId());
        if (account == null) {
            player.sendMessage(BankLang.ACCOUNT_LOADING);
            // Load async then reopen
            plugin.getBankManager().loadAccount(player.getUniqueId())
                    .thenRun(() -> Bukkit.getScheduler().runTask(plugin, () -> open(player)));
            return;
        }

        DatabaseAPI db = SBCoreProvider.get();
        double walletBalance = db != null ? db.getCoins(player.getUniqueId()) : 0;

        Inventory inv = Bukkit.createInventory(null, 54, TITLE);
        fillBorder(inv);

        // Slot 10 — Account Info
        inv.setItem(10, buildAccountInfo(account, walletBalance));

        // Slot 12 — Deposit
        inv.setItem(12, buildItem(Material.EMERALD,
                ChatColor.GREEN + "Deposit",
                ChatColor.GRAY + "Move coins from your wallet",
                ChatColor.GRAY + "into your bank account.",
                "",
                ChatColor.GRAY + "Wallet: " + ChatColor.GOLD + BankManager.formatCoins(walletBalance),
                ChatColor.GRAY + "Bank capacity left: " + ChatColor.AQUA
                        + BankManager.formatCoins(account.getRemainingCapacity()),
                "",
                ChatColor.YELLOW + "Click to deposit or use §e/deposit <amount>"));

        // Slot 14 — Withdraw
        inv.setItem(14, buildItem(Material.GOLD_INGOT,
                ChatColor.YELLOW + "Withdraw",
                ChatColor.GRAY + "Move coins from your bank",
                ChatColor.GRAY + "back to your wallet.",
                "",
                ChatColor.GRAY + "Bank balance: " + ChatColor.GOLD
                        + BankManager.formatCoins(account.getBalance()),
                "",
                ChatColor.YELLOW + "Click to withdraw or use §e/withdraw <amount>"));

        // Slot 28 — Upgrade
        String upgradeStatus = account.canUpgrade()
                ? ChatColor.GREEN + "Available — Cost: §e"
                  + BankManager.formatCoins(account.getNextUpgradeFee())
                : ChatColor.RED + "Maximum level reached";
        inv.setItem(28, buildItem(Material.EXPERIENCE_BOTTLE,
                ChatColor.AQUA + "Upgrade Bank",
                ChatColor.GRAY + "Increase your deposit limit.",
                "",
                ChatColor.GRAY + "Current level: " + ChatColor.WHITE + account.getUpgradeLevel(),
                ChatColor.GRAY + "Current limit: " + ChatColor.WHITE
                        + BankManager.formatCoins(account.getDepositLimit()),
                ChatColor.GRAY + "Next limit: " + ChatColor.WHITE + (account.canUpgrade()
                        ? BankManager.formatCoins(account.getDepositLimit()
                                + BankAccount.LIMIT_PER_UPGRADE) : "N/A"),
                "",
                ChatColor.GRAY + "Status: " + upgradeStatus,
                "",
                ChatColor.YELLOW + "Click to open upgrade menu"));

        // Slot 30 — Loans
        ActiveLoan loan = account.getActiveLoan();
        inv.setItem(30, buildLoanButton(account, loan));

        // Slot 49 — Close
        inv.setItem(49, buildItem(Material.BARRIER,
                ChatColor.RED + "Close",
                ChatColor.GRAY + "Click to close the bank menu."));

        player.openInventory(inv);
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
            case 12 -> {
                player.closeInventory();
                player.sendMessage(BankLang.PREFIX + "§7Use §e/deposit <amount> §7to deposit coins.");
            }
            case 14 -> {
                player.closeInventory();
                player.sendMessage(BankLang.PREFIX + "§7Use §e/withdraw <amount> §7to withdraw coins.");
            }
            case 28 -> {
                player.closeInventory();
                plugin.getBankUpgradeGUI().open(player);
            }
            case 30 -> {
                player.closeInventory();
                plugin.getBankLoanGUI().open(player);
            }
            case 49 -> player.closeInventory();
        }
    }

    // ------------------------------------------------------------------
    // Item builders
    // ------------------------------------------------------------------

    private ItemStack buildAccountInfo(BankAccount account, double walletBalance) {
        List<String> lore = new ArrayList<>();
        lore.add(ChatColor.DARK_GRAY + "▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬");
        lore.add(ChatColor.GRAY + "  Wallet:     " + ChatColor.GOLD
                + BankManager.formatCoins(walletBalance));
        lore.add(ChatColor.GRAY + "  Bank:       " + ChatColor.AQUA
                + BankManager.formatCoins(account.getBalance()));
        lore.add(ChatColor.GRAY + "  Limit:      " + ChatColor.WHITE
                + BankManager.formatCoins(account.getDepositLimit()));
        lore.add(ChatColor.GRAY + "  Level:      " + ChatColor.WHITE
                + account.getUpgradeLevel() + " / " + BankAccount.MAX_UPGRADES);
        lore.add(ChatColor.DARK_GRAY + "▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬");

        if (account.hasActiveLoan()) {
            ActiveLoan loan = account.getActiveLoan();
            lore.add(ChatColor.RED + "  Active Loan: " + ChatColor.WHITE
                    + loan.getTier().getDisplayName());
            lore.add(ChatColor.RED + "  Total Owed:  " + ChatColor.WHITE
                    + BankManager.formatCoins(loan.getTotalOwed()));
        } else {
            lore.add(ChatColor.GREEN + "  No active loans ✔");
        }
        lore.add(ChatColor.DARK_GRAY + "▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬");

        return buildItem(Material.BOOK, ChatColor.GOLD + "" + ChatColor.BOLD + "Account Overview",
                lore.toArray(new String[0]));
    }

    private ItemStack buildLoanButton(BankAccount account, ActiveLoan loan) {
        List<String> lore = new ArrayList<>();
        lore.add(ChatColor.GRAY + "Borrow coins with interest.");
        lore.add("");

        if (loan != null) {
            lore.add(ChatColor.RED    + "  Active: " + ChatColor.WHITE + loan.getTier().getDisplayName());
            lore.add(ChatColor.GRAY   + "  Principal: " + ChatColor.WHITE
                    + BankManager.formatCoins(loan.getPrincipal()));
            lore.add(ChatColor.GRAY   + "  Interest:  " + ChatColor.RED
                    + BankManager.formatCoins(loan.getAccruedInterest()));
            lore.add(ChatColor.GRAY   + "  Owed:      " + ChatColor.YELLOW
                    + BankManager.formatCoins(loan.getTotalOwed()));
            lore.add(ChatColor.GRAY   + "  Age:       " + ChatColor.WHITE
                    + loan.getDaysActive() + " day(s)");
            lore.add("");
            lore.add(ChatColor.YELLOW + "Click to manage / repay");
        } else {
            lore.add(ChatColor.GREEN + "  No active loan");
            lore.add("");
            lore.add(ChatColor.YELLOW + "Click to view available loans");
        }

        Material mat = loan != null ? Material.PAPER : Material.WRITABLE_BOOK;
        return buildItem(mat, ChatColor.LIGHT_PURPLE + "Loans", lore.toArray(new String[0]));
    }

    // ------------------------------------------------------------------
    // Shared helpers
    // ------------------------------------------------------------------

    static ItemStack buildItem(Material mat, String name, String... loreLines) {
        ItemStack stack = new ItemStack(mat);
        ItemMeta meta   = stack.getItemMeta();
        meta.setDisplayName(name);
        if (loreLines.length > 0) meta.setLore(List.of(loreLines));
        stack.setItemMeta(meta);
        return stack;
    }

    static void fillBorder(Inventory inv) {
        ItemStack glass = buildItem(Material.GRAY_STAINED_GLASS_PANE, " ");
        for (int i = 0; i < inv.getSize(); i++) {
            if (inv.getItem(i) == null) inv.setItem(i, glass);
        }
    }
}
