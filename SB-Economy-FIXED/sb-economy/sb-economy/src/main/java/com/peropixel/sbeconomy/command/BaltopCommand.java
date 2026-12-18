package com.peropixel.sbeconomy.command;

import com.peropixel.sbeconomy.SBEconomy;
import com.peropixel.sbeconomy.api.EconomyAPI.BalanceEntry;
import com.peropixel.sbeconomy.util.Lang;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.List;

/**
 * Handles {@code /baltop [page]} — shows the richest players on the server,
 * paginated by {@code baltop-page-size} in config.
 */
public class BaltopCommand implements CommandExecutor, TabCompleter {

    private final SBEconomy plugin;

    public BaltopCommand(SBEconomy plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        int pageSize = plugin.getConfig().getInt("baltop-page-size", 10);
        int page     = 1;

        if (args.length > 0) {
            try {
                page = Math.max(1, Integer.parseInt(args[0]));
            } catch (NumberFormatException e) {
                sender.sendMessage(Lang.INVALID_AMOUNT);
                return true;
            }
        }

        final int finalPage = page;
        int fetchLimit      = pageSize * 10; // fetch extra so pagination works

        sender.sendMessage(Lang.PREFIX + "§7Loading top balances...");

        plugin.getEconomyManager().getTopBalances(fetchLimit).thenAccept(entries ->
                Bukkit.getScheduler().runTask(plugin, () -> {
                    if (entries.isEmpty()) {
                        sender.sendMessage(Lang.PREFIX + "§7No data available yet.");
                        return;
                    }

                    int totalPages = (int) Math.ceil(entries.size() / (double) pageSize);
                    int clampedPage = Math.min(finalPage, totalPages);
                    int from  = (clampedPage - 1) * pageSize;
                    int to    = Math.min(from + pageSize, entries.size());

                    String symbol = plugin.getEconomyManager().getCurrencySymbol();
                    sender.sendMessage(Lang.PREFIX + "§6--- §e" + symbol
                            + " Top Balances §6(Page " + clampedPage + "/" + totalPages + ") §6---");

                    for (int i = from; i < to; i++) {
                        BalanceEntry entry = entries.get(i);
                        int rank = i + 1;

                        String rankColor = switch (rank) {
                            case 1 -> ChatColor.GOLD + "⭐";
                            case 2 -> ChatColor.GRAY + "⭐";
                            case 3 -> ChatColor.DARK_RED + "⭐";
                            default -> ChatColor.DARK_GRAY + "#";
                        };

                        boolean isViewer = sender instanceof Player p
                                && p.getUniqueId().equals(entry.uuid());

                        sender.sendMessage(
                                "  " + rankColor + " §f" + rank + ". "
                                + (isViewer ? ChatColor.AQUA : ChatColor.YELLOW) + entry.playerName()
                                + ChatColor.GRAY + " — "
                                + ChatColor.GOLD + symbol + " "
                                + ChatColor.WHITE + String.format("%,.2f", entry.balance())
                        );
                    }

                    if (clampedPage < totalPages) {
                        sender.sendMessage(ChatColor.GRAY + "  Use §e/baltop "
                                + (clampedPage + 1) + " §7for the next page.");
                    }
                })
        );
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender s, Command c, String a, String[] args) {
        return List.of();
    }
}
