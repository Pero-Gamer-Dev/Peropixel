package com.peropixel.sbeconomy.command;

import com.peropixel.sbeconomy.SBEconomy;
import com.peropixel.sbeconomy.api.EconomyResponse;
import com.peropixel.sbeconomy.util.Lang;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Handles {@code /pay <player> <amount>} (alias: transfer).
 *
 * <p>Enforces the configured cooldown between sends, minimum and maximum
 * transaction bounds, and notifies both parties on success.</p>
 */
public class PayCommand implements CommandExecutor, TabCompleter {

    private final SBEconomy plugin;
    /** playerUuid → last pay timestamp (ms) */
    private final Map<UUID, Long> cooldowns = new ConcurrentHashMap<>();

    public PayCommand(SBEconomy plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player payer)) {
            sender.sendMessage(Lang.PLAYER_ONLY);
            return true;
        }

        if (args.length < 2) {
            payer.sendMessage(Lang.PREFIX + "§cUsage: §e/pay <player> <amount>");
            return true;
        }

        // Cooldown check
        long cooldownSecs = plugin.getConfig().getLong("pay-cooldown-seconds", 3);
        if (cooldownSecs > 0) {
            long last    = cooldowns.getOrDefault(payer.getUniqueId(), 0L);
            long elapsed = (System.currentTimeMillis() - last) / 1000;
            if (elapsed < cooldownSecs) {
                payer.sendMessage(Lang.PAY_COOLDOWN
                        .replace("{seconds}", String.valueOf(cooldownSecs - elapsed)));
                return true;
            }
        }

        // Resolve target
        Player target = Bukkit.getPlayer(args[0]);
        if (target == null) {
            payer.sendMessage(Lang.PLAYER_NOT_FOUND.replace("{player}", args[0]));
            return true;
        }

        // Parse amount
        double amount;
        try {
            amount = Double.parseDouble(args[1].replace(",", ""));
        } catch (NumberFormatException e) {
            payer.sendMessage(Lang.INVALID_AMOUNT);
            return true;
        }

        // Execute pay
        EconomyResponse result = plugin.getEconomyManager()
                .pay(payer.getUniqueId(), target.getUniqueId(), amount, "Player payment");

        if (result.isSuccess()) {
            cooldowns.put(payer.getUniqueId(), System.currentTimeMillis());

            String formatted = plugin.getEconomyManager().format(amount);
            payer.sendMessage(Lang.PAY_SENT
                    .replace("{amount}", formatted)
                    .replace("{player}", target.getName())
                    .replace("{balance}", plugin.getEconomyManager().format(result.getNewBalance())));
            target.sendMessage(Lang.PAY_RECEIVED
                    .replace("{amount}", formatted)
                    .replace("{player}", payer.getName())
                    .replace("{balance}", plugin.getEconomyManager()
                            .format(plugin.getEconomyManager().getBalance(target.getUniqueId()))));
        } else {
            payer.sendMessage(Lang.PREFIX + "§c"
                    + result.getReason(plugin.getEconomyManager().getCurrencyNamePlural()));
        }

        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1 && sender instanceof Player p) {
            List<String> names = new ArrayList<>();
            String partial = args[0].toLowerCase();
            for (Player online : Bukkit.getOnlinePlayers()) {
                if (!online.equals(p) && online.getName().toLowerCase().startsWith(partial)) {
                    names.add(online.getName());
                }
            }
            return names;
        }
        return List.of();
    }
}
