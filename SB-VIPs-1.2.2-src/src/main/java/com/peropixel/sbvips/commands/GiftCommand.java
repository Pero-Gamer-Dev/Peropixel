package com.peropixel.sbvips.commands;

import com.peropixel.sbvips.SBVIPs;
import com.peropixel.sbvips.menus.RankShopMenu;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Optional;

/**
 * /gift <player> <rank> — gift a rank if the gifter can afford it with gems.
 */
public final class GiftCommand implements CommandExecutor {

    private final SBVIPs plugin;

    public GiftCommand(SBVIPs plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player gifter)) {
            sender.sendMessage("§cPlayers only.");
            return true;
        }
        if (args.length < 2) {
            gifter.sendMessage("§cUsage: /gift <player> <rank>");
            gifter.sendMessage("§7Ranks: vip, mvp, s (and their + upgrades)");
            return true;
        }
        Player target = Bukkit.getPlayerExact(args[0]);
        if (target == null) {
            gifter.sendMessage("§cPlayer not found or offline.");
            return true;
        }
        String rankId = args[1].toLowerCase();

        Optional<RankShopMenu.Offer> offerOpt = RankShopMenu.BASE.stream()
                .filter(o -> o.rankId().equalsIgnoreCase(rankId))
                .findFirst();
        if (offerOpt.isEmpty()) {
            gifter.sendMessage("§cUnknown rank. Use: vip, mvp, s");
            return true;
        }
        RankShopMenu.Offer offer = offerOpt.get();

        long cost = offer.gems();
        if (!plugin.gems().removeGems(gifter.getUniqueId(), cost, "gift", "rank", null, rankId)) {
            gifter.sendMessage("§cNot enough gems! Need §b" + cost + " §cgems to gift §e" + offer.display() + "§c.");
            return true;
        }

        // Grant the rank (via entitlement)
        plugin.entitlements().grant(target.getUniqueId(), "rank_" + rankId, "gift", 0L);
        gifter.sendMessage("§a✦ Gifted §e" + offer.display() + " §ato §f" + target.getName() + "§a!");
        target.sendMessage("§a✦ " + gifter.getName() + " gifted you the §e" + offer.display() + " §arank!");
        return true;
    }
}
