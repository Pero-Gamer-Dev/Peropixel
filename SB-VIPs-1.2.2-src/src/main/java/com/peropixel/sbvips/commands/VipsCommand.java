package com.peropixel.sbvips.commands;

import com.peropixel.sbvips.SBVIPs;
import com.peropixel.sbvips.boosts.BoostType;
import com.peropixel.sbvips.firesale.FireSaleManager;
import com.peropixel.sbvips.menus.BoostMenu;
import com.peropixel.sbvips.menus.FireSaleMenu;
import com.peropixel.sbvips.menus.PaidShopMenu;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.*;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.stream.Stream;

public final class VipsCommand implements CommandExecutor, TabCompleter {

    private final SBVIPs plugin;
    public VipsCommand(SBVIPs plugin) { this.plugin = plugin; }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        String lab = label == null ? "" : label.toLowerCase(Locale.ROOT);
        if (lab.equals("rankshop") || lab.equals("rs")) {
            if (!(sender instanceof Player p)) { sender.sendMessage("§cPlayers only."); return true; }
            plugin.rankShop().open(p);
            return true;
        }
        if (lab.equals("cosmaticshop") || lab.equals("cosmeticshop") || lab.equals("cs")) {
            if (!(sender instanceof Player p)) { sender.sendMessage("§cPlayers only."); return true; }
            plugin.cosmeticShop().open(p);
            return true;
        }

        String name = cmd.getName().toLowerCase(Locale.ROOT);
        if (name.equals("paidshop") || name.equals("ps")) {
            if (!(sender instanceof Player p)) { sender.sendMessage("Players only."); return true; }
            PaidShopMenu.open(plugin, p); return true;
        }
        if (name.equals("firesale") || name.equals("fs")) {
            if (!(sender instanceof Player p)) { sender.sendMessage("Players only."); return true; }
            FireSaleMenu.open(plugin, p); return true;
        }

        if (args.length == 0) {
            if (sender instanceof Player p) {
                p.sendMessage("§6♦ Balance: §f" + plugin.gems().format(plugin.gems().getGems(p.getUniqueId())));
                p.sendMessage("§e/vips balance|transactions|boosts|daily");
            } else sender.sendMessage("/vips gems|shop|firesale|boost|store|reload");
            return true;
        }

        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "balance" -> {
                if (!(sender instanceof Player p)) { sender.sendMessage("Players only."); return true; }
                p.sendMessage("§6♦ " + plugin.gems().format(plugin.gems().getGems(p.getUniqueId())));
            }
            case "transactions" -> {
                if (!(sender instanceof Player p)) { sender.sendMessage("Players only."); return true; }
                var tx = plugin.gems().getTransactions(p.getUniqueId(), 10);
                if (tx.isEmpty()) p.sendMessage("§7No gem transactions yet.");
                else tx.forEach(p::sendMessage);
            }
            case "boosts" -> {
                if (!(sender instanceof Player p)) { sender.sendMessage("Players only."); return true; }
                BoostMenu.open(plugin, p);
            }
            case "daily" -> {
                if (!(sender instanceof Player p)) { sender.sendMessage("Players only."); return true; }
                plugin.entitlements().claimDaily(p);
            }
            case "gems" -> gems(sender, args);
            case "rankshop", "ranks" -> {
                if (!(sender instanceof Player p)) { sender.sendMessage("§cPlayers only."); return true; }
                plugin.rankShop().open(p);
            }
            case "cosmeticshop", "cosmetics" -> {
                if (!(sender instanceof Player p)) { sender.sendMessage("§cPlayers only."); return true; }
                plugin.cosmeticShop().open(p);
            }
            case "shop" -> shop(sender, args);
            case "firesale" -> firesaleAdmin(sender, args);
            case "boost" -> boostAdmin(sender, args);
            case "store" -> store(sender, args);
            case "reload" -> {
                if (!sender.hasPermission("sbvips.admin.reload")) { sender.sendMessage("§cNo permission."); return true; }
                plugin.reloadConfig();
                plugin.shop().loadCatalog();
                plugin.shop().rotate(true);
                sender.sendMessage("§aSB-VIPs reloaded and shop rotated.");
            }
            case "debug" -> {
                if (!sender.hasPermission("sbvips.admin.debug")) { sender.sendMessage("§cNo permission."); return true; }
                sender.sendMessage("§6Catalog / rotation: " + (plugin.shop().current() == null ? "none" : plugin.shop().current().entries().size()));
                sender.sendMessage("§6Active fire sales: " + plugin.fireSale().activeOffers().size());
            }
            default -> sender.sendMessage("§e/vips balance|transactions|boosts|daily|gems|shop|rankshop|cosmeticshop|firesale|boost|store|reload");
        }
        return true;
    }

    private void gems(CommandSender sender, String[] args) {
        if (!sender.hasPermission("sbvips.admin.gems")) { sender.sendMessage("§cNo permission."); return; }
        if (args.length < 3) {
            sender.sendMessage("§e/vips gems <give|remove|set|balance|transactions> <player> [amount] [reason]");
            return;
        }
        String sub = args[1].toLowerCase(Locale.ROOT);
        OfflinePlayer t = Bukkit.getOfflinePlayer(args[2]);
        UUID id = t.getUniqueId();
        UUID staff = sender instanceof Player p ? p.getUniqueId() : null;
        switch (sub) {
            case "balance" -> sender.sendMessage("§6" + args[2] + ": " + plugin.gems().format(plugin.gems().getGems(id)));
            case "transactions" -> plugin.gems().getTransactions(id, 15).forEach(sender::sendMessage);
            case "give", "remove", "set" -> {
                if (args.length < 4) { sender.sendMessage("§cAmount required."); return; }
                long amt;
                try { amt = Long.parseLong(args[3]); } catch (Exception e) { sender.sendMessage("§cInvalid amount."); return; }
                if (amt < 0) { sender.sendMessage("§cAmount must be >= 0."); return; }
                String reason = args.length >= 5 ? String.join(" ", java.util.Arrays.copyOfRange(args, 4, args.length)) : "admin";
                boolean ok = switch (sub) {
                    case "give" -> plugin.gems().addGems(id, amt, "ADMIN_GRANT", "admin", staff, reason);
                    case "remove" -> plugin.gems().removeGems(id, amt, "ADMIN_DEDUCTION", "admin", staff, reason);
                    default -> plugin.gems().setGems(id, amt, staff, reason);
                };
                sender.sendMessage(ok ? "§aUpdated gems for " + args[2] + " to " + plugin.gems().format(plugin.gems().getGems(id))
                    : "§cFailed (insufficient gems?).");
            }
            default -> sender.sendMessage("§e/vips gems give|remove|set|balance|transactions");
        }
    }

    private void shop(CommandSender sender, String[] args) {
        if (!sender.hasPermission("sbvips.admin.shop")) { sender.sendMessage("§cNo permission."); return; }
        if (args.length < 2) { sender.sendMessage("§e/vips shop list|rotate|reload"); return; }
        switch (args[1].toLowerCase(Locale.ROOT)) {
            case "list" -> {
                var rot = plugin.shop().current();
                if (rot == null) { sender.sendMessage("§cNo rotation."); return; }
                rot.entries().forEach(e -> sender.sendMessage(" §6" + e.rarity + " §f" + e.id + " §7" + e.price + "♦ stock=" + e.stock));
            }
            case "rotate" -> sender.sendMessage(plugin.shop().rotate(true) ? "§aShop rotated." : "§cRotation failed.");
            case "reload" -> { plugin.shop().loadCatalog(); sender.sendMessage("§aCatalog reloaded."); }
            default -> sender.sendMessage("§e/vips shop list|rotate|reload");
        }
    }

    private void firesaleAdmin(CommandSender sender, String[] args) {
        if (!sender.hasPermission("sbvips.admin.firesale")) { sender.sendMessage("§cNo permission."); return; }
        if (args.length < 2) { sender.sendMessage("§e/vips firesale list|create|stop"); return; }
        switch (args[1].toLowerCase(Locale.ROOT)) {
            case "list" -> {
                var list = plugin.fireSale().activeOffers();
                if (list.isEmpty()) sender.sendMessage("§cNo active Fire Sale offers.");
                else list.forEach(o -> sender.sendMessage(" §c" + o.id + " §f" + o.name + " §7" + o.salePrice + "♦ stock=" + o.stock));
            }
            case "create" -> {
                // /vips firesale create <id> <itemId> <original> <discountPct> <stock> [hours] [name...]
                if (args.length < 7) {
                    sender.sendMessage("§e/vips firesale create <id> <itemId> <originalGems> <discount%> <stock> [hours] [name]");
                    return;
                }
                try {
                    String id = args[2], item = args[3];
                    long original = Long.parseLong(args[4]);
                    int disc = Integer.parseInt(args[5]);
                    int stock = Integer.parseInt(args[6]);
                    long hours = args.length >= 8 ? Long.parseLong(args[7]) : 6;
                    String name = args.length >= 9 ? String.join(" ", java.util.Arrays.copyOfRange(args, 8, args.length)) : item;
                    FireSaleManager.Offer o = plugin.fireSale().create(id, name, item, Material.NETHER_STAR, original, disc, stock, 1, hours * 3_600_000L);
                    sender.sendMessage("§aFire Sale §f" + o.id + " §aat " + o.salePrice + "♦ (" + o.discountPct + "% off).");
                } catch (Exception e) { sender.sendMessage("§cInvalid numbers."); }
            }
            case "stop" -> {
                if (args.length < 3) { sender.sendMessage("§cUsage: /vips firesale stop <id>"); return; }
                sender.sendMessage(plugin.fireSale().stop(args[2]) ? "§aStopped." : "§cNot found.");
            }
            default -> sender.sendMessage("§e/vips firesale list|create|stop");
        }
    }

    private void boostAdmin(CommandSender sender, String[] args) {
        if (!sender.hasPermission("sbvips.admin.boost")) { sender.sendMessage("§cNo permission."); return; }
        if (args.length < 4) { sender.sendMessage("§e/vips boost give|remove <player> <TYPE>"); return; }
        Player t = Bukkit.getPlayerExact(args[2]);
        if (t == null) { sender.sendMessage("§cOnline player required."); return; }
        BoostType type;
        try { type = BoostType.valueOf(args[3].toUpperCase(Locale.ROOT)); }
        catch (Exception e) { sender.sendMessage("§cTypes: " + java.util.Arrays.toString(BoostType.values())); return; }
        if (args[1].equalsIgnoreCase("give")) {
            plugin.boosts().activateBoost(t.getUniqueId(), type, plugin.boosts().defaultDurationMs(), plugin.boosts().defaultMultiplier());
            sender.sendMessage("§aGave " + type + " boost to " + t.getName());
        } else {
            plugin.boosts().removeBoost(t.getUniqueId(), type);
            sender.sendMessage("§aRemoved " + type + " boost from " + t.getName());
        }
    }

    private void store(CommandSender sender, String[] args) {
        if (!sender.hasPermission("sbvips.admin.store") && !sender.hasPermission("sbvips.admin")) {
            sender.sendMessage("§cNo permission."); return;
        }
        // /vips store grant <purchaseId> <player> <productId> <gems> [signature]
        if (args.length < 6 || !args[1].equalsIgnoreCase("grant")) {
            sender.sendMessage("§e/vips store grant <purchaseId> <player> <productId> <gems> [signature]");
            sender.sendMessage("§7Signature ADMIN is accepted while store_secret is default.");
            return;
        }
        OfflinePlayer t = Bukkit.getOfflinePlayer(args[3]);
        long gems;
        try { gems = Long.parseLong(args[5]); } catch (Exception e) { sender.sendMessage("§cInvalid gems."); return; }
        String sig = args.length >= 7 ? args[6] : "ADMIN";
        boolean ok = plugin.store().grant(args[2], t.getUniqueId(), args[4], gems, sig);
        sender.sendMessage(ok ? "§aStore grant applied." : "§cRejected (duplicate or bad signature).");
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command cmd, String alias, String[] args) {
        if (!cmd.getName().equalsIgnoreCase("vips")) return List.of();
        if (args.length == 1) {
            return Stream.of("balance","transactions","boosts","daily","gems","shop","firesale","boost","store","reload","debug")
                .filter(s -> s.startsWith(args[0].toLowerCase(Locale.ROOT))).toList();
        }
        return List.of();
    }
}
