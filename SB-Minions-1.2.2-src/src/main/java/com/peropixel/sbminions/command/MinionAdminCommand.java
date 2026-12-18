package com.peropixel.sbminions.command;

import com.peropixel.sbminions.SBMinions;
import com.peropixel.sbminions.model.MinionInstance;
import com.peropixel.sbminions.model.MinionType;
import com.peropixel.sbminions.util.Lang;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Optional;

/**
 * Handles {@code /minionadmin} (alias: mnadmin).
 *
 * <pre>
 * /minionadmin give <player> <type>   - give a minion item
 * /minionadmin remove                  - remove the targeted minion
 * /minionadmin removeall <player>      - remove all minions for a player
 * /minionadmin settier <tier>           - set tier on targeted minion
 * /minionadmin setenergy <amount>       - set energy on targeted minion
 * /minionadmin reload                   - reload config
 * </pre>
 */
public class MinionAdminCommand implements CommandExecutor, TabCompleter {

    private static final List<String> SUBCOMMANDS = List.of(
            "give", "remove", "removeall", "settier", "setenergy", "reload"
    );

    private final SBMinions plugin;

    public MinionAdminCommand(SBMinions plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("sbminions.admin")) {
            sender.sendMessage(Lang.NO_PERMISSION);
            return true;
        }
        if (args.length == 0) {
            sender.sendMessage("§6[MinionAdmin] §eUsage: /minionadmin <subcommand>");
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "give"      -> handleGive(sender, args);
            case "remove"    -> handleRemove(sender);
            case "removeall" -> handleRemoveAll(sender, args);
            case "settier"   -> handleSetTier(sender, args);
            case "setenergy" -> handleSetEnergy(sender, args);
            case "reload"    -> { plugin.reloadConfig(); sender.sendMessage(Lang.ADMIN_RELOAD); }
            default -> sender.sendMessage("§cUnknown subcommand.");
        }
        return true;
    }

    private void handleGive(CommandSender sender, String[] args) {
        if (args.length < 3) { sender.sendMessage("§cUsage: /minionadmin give <player> <type>"); return; }
        Player target = Bukkit.getPlayer(args[1]);
        if (target == null) { sender.sendMessage(Lang.PREFIX + "§cPlayer not found."); return; }

        MinionType type;
        try { type = MinionType.valueOf(args[2].toUpperCase()); }
        catch (IllegalArgumentException e) { sender.sendMessage(Lang.INVALID_TYPE); return; }

        target.getInventory().addItem(plugin.getMinionListener().createMinionItem(type));
        plugin.getUnlockManager().unlock(target.getUniqueId(), type);
        sender.sendMessage(Lang.ADMIN_SPAWNED
                .replace("{type}", type.getDisplayName())
                .replace("{player}", target.getName()));
    }

    private void handleRemove(CommandSender sender) {
        if (!(sender instanceof Player player)) { sender.sendMessage(Lang.PLAYER_ONLY); return; }
        var block = player.getTargetBlockExact(6);
        if (block == null) { sender.sendMessage(Lang.MINION_NOT_FOUND); return; }

        Optional<MinionInstance> opt = plugin.getMinionManager().getMinionAt(block.getLocation());
        if (opt.isEmpty()) { sender.sendMessage(Lang.MINION_NOT_FOUND); return; }

        String id = opt.get().getMinionId();
        plugin.getMinionManager().removeMinion(id).thenAccept(success -> {
            if (success) {
                Bukkit.getScheduler().runTask(plugin, () -> block.setType(org.bukkit.Material.AIR));
                sender.sendMessage(Lang.ADMIN_REMOVED.replace("{id}", id.substring(0, 8)));
            }
        });
    }

    private void handleRemoveAll(CommandSender sender, String[] args) {
        if (args.length < 2) { sender.sendMessage("§cUsage: /minionadmin removeall <player>"); return; }
        Player target = Bukkit.getPlayer(args[1]);
        if (target == null) { sender.sendMessage(Lang.PREFIX + "§cPlayer not found."); return; }

        var minions = plugin.getMinionManager().getMinionsByOwner(target.getUniqueId());
        for (var m : List.copyOf(minions)) {
            plugin.getMinionManager().removeMinion(m.getMinionId());
        }
        sender.sendMessage(Lang.PREFIX + "§aRemoved all minions for §e" + target.getName() + "§a.");
    }

    private void handleSetTier(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) { sender.sendMessage(Lang.PLAYER_ONLY); return; }
        if (args.length < 2) { sender.sendMessage("§cUsage: /minionadmin settier <tier>"); return; }

        var block = player.getTargetBlockExact(6);
        if (block == null) { sender.sendMessage(Lang.MINION_NOT_FOUND); return; }
        Optional<MinionInstance> opt = plugin.getMinionManager().getMinionAt(block.getLocation());
        if (opt.isEmpty()) { sender.sendMessage(Lang.MINION_NOT_FOUND); return; }

        try {
            int tier = Integer.parseInt(args[1]);
            opt.get().setTier(tier);
            plugin.getMinionRepository().save(opt.get());
            sender.sendMessage(Lang.PREFIX + "§aSet tier to §e" + tier + "§a.");
        } catch (NumberFormatException e) {
            sender.sendMessage("§cInvalid tier.");
        }
    }

    private void handleSetEnergy(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) { sender.sendMessage(Lang.PLAYER_ONLY); return; }
        if (args.length < 2) { sender.sendMessage("§cUsage: /minionadmin setenergy <amount>"); return; }

        var block = player.getTargetBlockExact(6);
        if (block == null) { sender.sendMessage(Lang.MINION_NOT_FOUND); return; }
        Optional<MinionInstance> opt = plugin.getMinionManager().getMinionAt(block.getLocation());
        if (opt.isEmpty()) { sender.sendMessage(Lang.MINION_NOT_FOUND); return; }

        try {
            int energy = Integer.parseInt(args[1]);
            opt.get().setEnergy(energy);
            plugin.getMinionRepository().save(opt.get());
            sender.sendMessage(Lang.PREFIX + "§aSet energy to §e" + energy + "§a.");
        } catch (NumberFormatException e) {
            sender.sendMessage("§cInvalid amount.");
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!sender.hasPermission("sbminions.admin")) return List.of();
        if (args.length == 1) {
            return SUBCOMMANDS.stream().filter(s -> s.startsWith(args[0].toLowerCase())).toList();
        }
        if (args.length == 2 && (args[0].equalsIgnoreCase("give") || args[0].equalsIgnoreCase("removeall"))) {
            return Bukkit.getOnlinePlayers().stream().map(Player::getName)
                    .filter(n -> n.toLowerCase().startsWith(args[1].toLowerCase())).toList();
        }
        if (args.length == 3 && args[0].equalsIgnoreCase("give")) {
            return java.util.Arrays.stream(MinionType.values()).map(Enum::name)
                    .filter(n -> n.toLowerCase().startsWith(args[2].toLowerCase())).toList();
        }
        return List.of();
    }
}
