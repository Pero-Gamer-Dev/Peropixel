package com.peropixel.sbeconomy.bank.gui;

import com.peropixel.sbcore.api.DatabaseAPI;
import com.peropixel.sbcore.api.SBCoreProvider;
import com.peropixel.sbeconomy.SBEconomy;
import com.peropixel.sbeconomy.bank.manager.BankLang;
import com.peropixel.sbeconomy.bank.manager.BankManager;
import com.peropixel.sbeconomy.bank.model.ActiveLoan;
import com.peropixel.sbeconomy.bank.model.BankAccount;
import com.peropixel.sbeconomy.bank.model.LoanTier;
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
 * Loan GUI with two states:
 *
 * <p><b>State A — No active loan:</b> shows all three loan tiers with their
 * requirements, amounts and interest rates. Locked tiers show what is needed
 * to unlock them. Available tiers can be clicked to borrow.</p>
 *
 * <p><b>State B — Active loan:</b> shows details of the current loan
 * (principal, accrued interest, total owed, days active) and a
 * "Repay All" button that pays everything owed in one click if the player
 * has sufficient wallet balance.</p>
 */
public class BankLoanGUI implements Listener {

    private static final String TITLE_NO_LOAN  = ChatColor.LIGHT_PURPLE + "🏦 Available Loans";
    private static final String TITLE_HAS_LOAN = ChatColor.RED          + "🏦 Active Loan";

    private final SBEconomy plugin;

    public BankLoanGUI(SBEconomy plugin) {
        this.plugin = plugin;
    }

    // ------------------------------------------------------------------
    // Open
    // ------------------------------------------------------------------

    public void open(Player player) {
        BankAccount account = plugin.getBankManager().getAccount(player.getUniqueId());
        if (account == null) { player.sendMessage(BankLang.NO_ACCOUNT); return; }

        if (account.hasActiveLoan()) {
            openActiveLoan(player, account);
        } else {
            openLoanSelect(player, account);
        }
    }

    // ------------------------------------------------------------------
    // State A — Loan selection
    // ------------------------------------------------------------------

    private void openLoanSelect(Player player, BankAccount account) {
        DatabaseAPI db   = SBCoreProvider.get();
        double walletBal = db != null ? db.getCoins(player.getUniqueId()) : 0;

        Inventory inv = Bukkit.createInventory(null, 45, TITLE_NO_LOAN);
        BankGUI.fillBorder(inv);

        // Three loan tiers — slots 11, 22, 33
        int[] slots = {11, 22, 33};
        LoanTier[] tiers = LoanTier.values();

        for (int i = 0; i < tiers.length; i++) {
            inv.setItem(slots[i], buildLoanTierItem(tiers[i], account, walletBal));
        }

        // Slot 36 — Back
        inv.setItem(36, BankGUI.buildItem(Material.ARROW,
                ChatColor.YELLOW + "← Back", ChatColor.GRAY + "Return to bank menu."));

        // Slot 44 — Close
        inv.setItem(44, BankGUI.buildItem(Material.BARRIER, ChatColor.RED + "Close"));

        player.openInventory(inv);
    }

    private ItemStack buildLoanTierItem(LoanTier tier, BankAccount account, double walletBal) {
        boolean meetsUpgrade = account.meetsLoanRequirement(tier);
        boolean meetsWallet  = tier.getWalletRequired() <= 0 || walletBal >= tier.getWalletRequired();
        boolean available    = meetsUpgrade && meetsWallet;

        Material mat = switch (tier) {
            case BASIC  -> Material.GREEN_CONCRETE;
            case SILVER -> Material.YELLOW_CONCRETE;
            case GOLD   -> Material.ORANGE_CONCRETE;
        };

        if (!available) mat = Material.RED_CONCRETE;

        List<String> lore = new ArrayList<>();
        lore.add(ChatColor.DARK_GRAY + "▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬");
        lore.add(ChatColor.GRAY + "  Max amount:  " + ChatColor.GREEN
                + BankManager.formatCoins(tier.getMaxAmount()));
        lore.add(ChatColor.GRAY + "  Interest:    " + ChatColor.RED
                + tier.getInterestDisplay() + " monthly");
        lore.add(ChatColor.GRAY + "  Daily rate:  " + ChatColor.RED
                + String.format("%.3f%%", tier.getDailyInterestRate() * 100));
        lore.add(ChatColor.DARK_GRAY + "▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬");
        lore.add(ChatColor.GRAY + "  Requirements:");

        // Upgrade requirement
        String upgReq = tier.getUpgradesRequired() == 0 ? "§aNone" :
                (meetsUpgrade ? ChatColor.GREEN + "✔ " : ChatColor.RED + "✘ ")
                + tier.getUpgradesRequired() + " bank upgrade(s) "
                + (meetsUpgrade ? "" : ChatColor.GRAY + "(you have " + account.getUpgradeLevel() + ")");
        lore.add("    §7Bank upgrades: " + upgReq);

        // Wallet requirement
        String walReq = tier.getWalletRequired() <= 0 ? "§aNone" :
                (meetsWallet ? ChatColor.GREEN + "✔ " : ChatColor.RED + "✘ ")
                + BankManager.formatCoins(tier.getWalletRequired()) + " wallet balance";
        lore.add("    §7Wallet:        " + walReq);

        lore.add(ChatColor.DARK_GRAY + "▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬");
        if (available) {
            lore.add(ChatColor.GREEN + "  ✔ Click to take this loan!");
        } else {
            lore.add(ChatColor.RED + "  ✘ Requirements not met.");
        }

        String displayName = tier.getColoredRank() + "" + ChatColor.BOLD
                + " " + tier.getDisplayName();
        return BankGUI.buildItem(mat, displayName, lore.toArray(new String[0]));
    }

    // ------------------------------------------------------------------
    // State B — Active loan management
    // ------------------------------------------------------------------

    private void openActiveLoan(Player player, BankAccount account) {
        ActiveLoan loan = account.getActiveLoan();
        DatabaseAPI db  = SBCoreProvider.get();
        double wallet   = db != null ? db.getCoins(player.getUniqueId()) : 0;

        Inventory inv = Bukkit.createInventory(null, 45, TITLE_HAS_LOAN);
        BankGUI.fillBorder(inv);

        // Slot 13 — Loan details
        List<String> detailLore = new ArrayList<>();
        detailLore.add(ChatColor.DARK_GRAY + "▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬");
        detailLore.add(ChatColor.GRAY + "  Tier:      " + loan.getTier().getColoredRank()
                + " " + loan.getTier().getDisplayName());
        detailLore.add(ChatColor.GRAY + "  Principal: " + ChatColor.WHITE
                + BankManager.formatCoins(loan.getPrincipal()));
        detailLore.add(ChatColor.GRAY + "  Interest:  " + ChatColor.RED
                + BankManager.formatCoins(loan.getAccruedInterest()));
        detailLore.add(ChatColor.GRAY + "  Total:     " + ChatColor.YELLOW
                + BankManager.formatCoins(loan.getTotalOwed()));
        detailLore.add(ChatColor.DARK_GRAY + "▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬");
        detailLore.add(ChatColor.GRAY + "  Rate:      " + ChatColor.RED
                + loan.getTier().getInterestDisplay() + " monthly");
        detailLore.add(ChatColor.GRAY + "  Age:       " + ChatColor.WHITE
                + loan.getDaysActive() + " day(s)");
        detailLore.add(ChatColor.DARK_GRAY + "▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬");

        inv.setItem(13, BankGUI.buildItem(Material.PAPER,
                ChatColor.RED + "" + ChatColor.BOLD + "Active Loan Details",
                detailLore.toArray(new String[0])));

        // Slot 29 — Repay All
        double owed       = loan.getTotalOwed();
        boolean canRepay  = wallet >= owed;
        List<String> repayLore = new ArrayList<>();
        repayLore.add(ChatColor.GRAY + "Pay back the entire loan");
        repayLore.add(ChatColor.GRAY + "including all accrued interest.");
        repayLore.add("");
        repayLore.add(ChatColor.GRAY + "  Total owed:    " + ChatColor.YELLOW
                + BankManager.formatCoins(owed));
        repayLore.add(ChatColor.GRAY + "  Your wallet:   " + (canRepay ? ChatColor.GREEN : ChatColor.RED)
                + BankManager.formatCoins(wallet));
        repayLore.add("");
        repayLore.add(canRepay
                ? ChatColor.GREEN + "  ✔ Click to repay in full!"
                : ChatColor.RED   + "  ✘ Insufficient funds.");

        inv.setItem(29, BankGUI.buildItem(
                canRepay ? Material.LIME_STAINED_GLASS_PANE : Material.RED_STAINED_GLASS_PANE,
                ChatColor.GREEN + "Repay Full Loan (" + BankManager.formatCoins(owed) + ")",
                repayLore.toArray(new String[0])));

        // Slot 33 — Partial repay info
        inv.setItem(33, BankGUI.buildItem(Material.GOLD_NUGGET,
                ChatColor.YELLOW + "Partial Repayment",
                ChatColor.GRAY + "Use the command instead:",
                ChatColor.WHITE + "/loan repay <amount>",
                "",
                ChatColor.GRAY + "Payments clear interest first,",
                ChatColor.GRAY + "then reduce the principal."));

        // Slot 36 — Back
        inv.setItem(36, BankGUI.buildItem(Material.ARROW,
                ChatColor.YELLOW + "← Back", ChatColor.GRAY + "Return to bank menu."));

        // Slot 44 — Close
        inv.setItem(44, BankGUI.buildItem(Material.BARRIER, ChatColor.RED + "Close"));

        player.openInventory(inv);
    }

    // ------------------------------------------------------------------
    // Click handler
    // ------------------------------------------------------------------

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        String title = event.getView().getTitle();
        boolean isLoanSelect = TITLE_NO_LOAN.equals(title);
        boolean isActiveLoan = TITLE_HAS_LOAN.equals(title);
        if (!isLoanSelect && !isActiveLoan) return;
        event.setCancelled(true);

        ItemStack clicked = event.getCurrentItem();
        if (clicked == null || clicked.getType() == Material.AIR) return;

        int slot = event.getRawSlot();

        if (isLoanSelect) {
            // Back / Close
            if (slot == 36) { player.closeInventory(); plugin.getBankGUI().open(player); return; }
            if (slot == 44) { player.closeInventory(); return; }

            // Loan tier slots: 11 = BASIC, 22 = SILVER, 33 = GOLD
            LoanTier tier = switch (slot) {
                case 11 -> LoanTier.BASIC;
                case 22 -> LoanTier.SILVER;
                case 33 -> LoanTier.GOLD;
                default -> null;
            };
            if (tier == null) return;

            BankManager.BankResult result = plugin.getBankManager().takeLoan(player, tier);
            player.sendMessage(BankLang.PREFIX + result.message());
            if (result.success()) open(player); // refresh to active-loan view
        }

        if (isActiveLoan) {
            if (slot == 36) { player.closeInventory(); plugin.getBankGUI().open(player); return; }
            if (slot == 44) { player.closeInventory(); return; }
            if (slot == 29) {
                // Repay full loan
                BankAccount account = plugin.getBankManager().getAccount(player.getUniqueId());
                if (account == null || !account.hasActiveLoan()) return;
                double owed = account.getActiveLoan().getTotalOwed();
                BankManager.BankResult result = plugin.getBankManager().repayLoan(player, owed);
                player.sendMessage(BankLang.PREFIX + result.message());
                if (result.success()) open(player); // back to select view
            }
        }
    }
}
