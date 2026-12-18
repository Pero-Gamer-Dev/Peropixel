package com.peropixel.sbvips.lootbox;

import com.peropixel.sbvips.SBVIPs;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public final class LootboxCommand implements CommandExecutor {

    private final SBVIPs plugin;

    public LootboxCommand(SBVIPs plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Players only.");
            return true;
        }
        LootboxManager lm = plugin.getLootboxManager();
        if (args.length == 0) {
            lm.openOne(player);
            return true;
        }
        switch (args[0].toLowerCase()) {
            case "shop" -> openShop(player);
            case "all" -> lm.openAll(player);
            case "keys", "key" -> {
                int amt = args.length > 1 ? Integer.parseInt(args[1]) : 1;
                lm.buyKey(player, amt);
            }
            case "buy" -> {
                int amt = args.length > 1 ? Integer.parseInt(args[1]) : 1;
                boolean bundle = args.length > 2 && args[2].equalsIgnoreCase("bundle");
                lm.buyLootbox(player, amt, bundle || amt >= 10);
            }
            default -> player.sendMessage("§cUsage: /lootbox [shop|all|keys <amount>|buy <amount>]");
        }
        return true;
    }

    private void openShop(Player player) {
        player.sendMessage("§6✦ Lootbox Shop");
        player.sendMessage("§7Keys: §e" + plugin.getLootboxManager().getKeys(player.getUniqueId()));
        player.sendMessage("§7Lootboxes: §e" + plugin.getLootboxManager().getLootboxes(player.getUniqueId()));
        player.sendMessage("§e/lootbox keys <amount> §7— buy keys with gems");
        player.sendMessage("§e/lootbox buy <amount> §7— buy lootboxes (bundles auto-discounted)");
        player.sendMessage("§e/lootbox §7— open one");
        player.sendMessage("§e/lootbox all §7— open all");
    }
}
