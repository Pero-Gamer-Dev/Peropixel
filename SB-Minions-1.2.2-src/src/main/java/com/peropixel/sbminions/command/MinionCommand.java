package com.peropixel.sbminions.command;

import com.peropixel.sbminions.SBMinions;
import com.peropixel.sbminions.model.MinionCategory;
import com.peropixel.sbminions.model.MinionInstance;
import com.peropixel.sbminions.model.MinionType;
import com.peropixel.sbminions.model.MinionUpgradeModule;
import com.peropixel.sbminions.util.Lang;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Handles {@code /minion} (aliases: minions, mn).
 *
 * <pre>
 * /minion list                  - list your minions
 * /minion info                  - info about the minion you're looking at
 * /minion types [category]      - list all 51 minion types
 * /minion collect               - collect items from the targeted minion
 * /minion collectall            - collect items from all your minions
 * /minion overview              - GUI: all minion types, locked / unlocked
 * /minion modules               - list all upgrade modules
 * /minion slot                  - unlock a module slot on the targeted minion
 * /minion module <name>         - install a module on the targeted minion
 * /minion mode <mode>           - set behavior mode on the targeted minion
 * /minion give <type>           - admin: convenience alias for /minionadmin give self
 * </pre>
 */
public class MinionCommand implements CommandExecutor, TabCompleter {

    private static final List<String> SUBCOMMANDS = List.of(
            "list", "info", "types", "modules", "slot", "module", "mode", "collect", "collectall", "overview", "help"
    );

    private final SBMinions plugin;

    public MinionCommand(SBMinions plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(Lang.PLAYER_ONLY);
            return true;
        }
        if (!player.hasPermission("sbminions.use")) {
            player.sendMessage(Lang.NO_PERMISSION);
            return true;
        }

        String sub = args.length > 0 ? args[0].toLowerCase() : "help";

        switch (sub) {
            case "list"    -> handleList(player);
            case "info"    -> handleInfo(player);
            case "types"   -> handleTypes(player, args);
            case "modules" -> handleModules(player);
            case "slot"    -> handleSlot(player);
            case "module"  -> handleModule(player, args);
            case "mode"    -> handleMode(player, args);
            case "collect" -> handleCollect(player);
            case "collectall" -> handleCollectAll(player);
            case "overview", "unlocked", "unlocks" -> plugin.getOverviewGUI().open(player, 0,
                    com.peropixel.sbminions.gui.MinionOverviewGUI.Filter.ALL);
            default        -> sendHelp(player);
        }
        return true;
    }

    // ------------------------------------------------------------------
    // /minion list
    // ------------------------------------------------------------------

    private void handleList(Player player) {
        Collection<MinionInstance> minions = plugin.getMinionManager().getMinionsByOwner(player.getUniqueId());
        int limit = plugin.getMinionManager().getMinionLimit(player.getUniqueId());

        player.sendMessage(Lang.PREFIX + "§6--- §eYour Minions §7(" + minions.size() + "/" + limit + ") §6---");
        if (minions.isEmpty()) {
            player.sendMessage("  §7You have no minions placed.");
            return;
        }
        for (MinionInstance m : minions) {
            player.sendMessage("  §e" + m.getType().getDisplayName()
                    + " §7- Tier §f" + m.getTier() + " §7| Energy "
                    + m.getEnergyState().getChatColor() + m.getEnergy()
                    + " §7| Storage §f" + m.getStorage().getTotalStacks() + "/" + m.getStorage().getMaxStacks());
        }
    }

    // ------------------------------------------------------------------
    // /minion info (target block player is looking at)
    // ------------------------------------------------------------------

    private void handleInfo(Player player) {
        var target = player.getTargetBlockExact(6);
        if (target == null) { player.sendMessage(Lang.MINION_NOT_FOUND); return; }

        Optional<MinionInstance> opt = plugin.getMinionManager().getMinionAt(target.getLocation());
        if (opt.isEmpty()) { player.sendMessage(Lang.MINION_NOT_FOUND); return; }

        plugin.getMinionGUI().open(player, opt.get());
    }

    // ------------------------------------------------------------------
    // /minion types [category]
    // ------------------------------------------------------------------

    private void handleTypes(Player player, String[] args) {
        if (args.length >= 2) {
            MinionCategory cat = parseCategory(player, args[1]);
            if (cat == null) return;
            player.sendMessage(Lang.PREFIX + "§6--- §e" + cat.getDisplayName() + " Minions §6---");
            for (MinionType t : MinionType.forCategory(cat)) {
                player.sendMessage("  §e" + t.getDisplayName() + " §7- drops §f" + t.getPrimaryDrop());
            }
        } else {
            player.sendMessage(Lang.PREFIX + "§6--- §eMinion Categories §6---");
            for (MinionCategory cat : MinionCategory.values()) {
                player.sendMessage("  " + cat.getIcon() + " §e" + cat.getDisplayName()
                        + " §7(" + MinionType.forCategory(cat).length + " types) - §7"
                        + cat.getDescription());
            }
            player.sendMessage("§7Use §e/minion types <category> §7to see specific minions.");
        }
    }

    // ------------------------------------------------------------------
    // /minion modules
    // ------------------------------------------------------------------

    private void handleModules(Player player) {
        player.sendMessage(Lang.PREFIX + "§6--- §eUpgrade Modules §6---");
        for (MinionUpgradeModule m : MinionUpgradeModule.values()) {
            player.sendMessage("  §b" + m.getDisplayName() + " §7- " + m.getDescription());
        }
    }

    // ------------------------------------------------------------------
    // /minion slot (unlock a module slot on targeted minion)
    // ------------------------------------------------------------------

    private void handleSlot(Player player) {
        MinionInstance minion = getTargetMinion(player);
        if (minion == null) return;

        plugin.getMinionManager().unlockModuleSlot(minion.getMinionId()).thenAccept(success ->
                player.sendMessage(success ? Lang.SLOT_UNLOCKED : Lang.CANT_AFFORD));
    }

    // ------------------------------------------------------------------
    // /minion module <name> (install on targeted minion)
    // ------------------------------------------------------------------

    private void handleModule(Player player, String[] args) {
        if (args.length < 2) {
            player.sendMessage(Lang.PREFIX + "§cUsage: /minion module <name>");
            return;
        }
        MinionInstance minion = getTargetMinion(player);
        if (minion == null) return;

        MinionUpgradeModule module;
        try {
            module = MinionUpgradeModule.valueOf(args[1].toUpperCase());
        } catch (IllegalArgumentException e) {
            player.sendMessage(Lang.INVALID_MODULE);
            return;
        }

        if (minion.getFreeModuleSlots() <= 0) { player.sendMessage(Lang.MODULE_NO_SLOT); return; }

        boolean installed = plugin.getMinionManager().installModule(minion.getMinionId(), module);
        player.sendMessage(installed ? Lang.MODULE_INSTALLED : Lang.PREFIX + "§cCould not install that module.");
    }

    // ------------------------------------------------------------------
    // /minion mode <mode> (targeted minion)
    // ------------------------------------------------------------------

    private void handleMode(Player player, String[] args) {
        if (args.length < 2) {
            player.sendMessage(Lang.PREFIX + "§cUsage: /minion mode <balanced|speed|efficiency|profit|targeted>");
            return;
        }
        MinionInstance minion = getTargetMinion(player);
        if (minion == null) return;

        com.peropixel.sbminions.model.BehaviorMode mode;
        try {
            mode = com.peropixel.sbminions.model.BehaviorMode.valueOf(args[1].toUpperCase());
        } catch (IllegalArgumentException e) {
            player.sendMessage(Lang.PREFIX + "§cUnknown mode.");
            return;
        }

        plugin.getMinionManager().setBehaviorMode(minion.getMinionId(), mode);
        player.sendMessage(Lang.MODE_CHANGED.replace("{mode}", mode.getDisplayName()));
    }

    // ------------------------------------------------------------------
    // /minion collect  |  /minion collectall
    // ------------------------------------------------------------------

    /** Collect from the minion you are looking at. */
    private void handleCollect(Player player) {
        MinionInstance minion = getTargetMinion(player);
        if (minion == null) return;
        if (!minion.getOwnerUuid().equals(player.getUniqueId()) && !player.hasPermission("sbminions.admin")) {
            player.sendMessage(Lang.NO_PERMISSION);
            return;
        }
        var r = plugin.getMinionManager().collect(player, minion);
        com.peropixel.sbminions.gui.MinionGUI.reportCollect(player, r, 1);
    }

    /** Collect from every minion you own. */
    private void handleCollectAll(Player player) {
        int count = plugin.getMinionManager().getMinionsByOwner(player.getUniqueId()).size();
        if (count == 0) { player.sendMessage(Lang.NO_MINIONS); return; }
        var r = plugin.getMinionManager().collectAll(player);
        com.peropixel.sbminions.gui.MinionGUI.reportCollect(player, r, count);
    }

    // ------------------------------------------------------------------
    // Help
    // ------------------------------------------------------------------

    private void sendHelp(Player player) {
        player.sendMessage(Lang.PREFIX + "§6--- §eMinion Commands §6---");
        player.sendMessage("§e/minion list §7- List your minions");
        player.sendMessage("§e/minion info §7- View info for the minion you're looking at");
        player.sendMessage("§e/minion types [category] §7- Browse minion types");
        player.sendMessage("§e/minion collect §7- Collect items from the minion you're looking at");
        player.sendMessage("§e/minion collectall §7- Collect items from all your minions");
        player.sendMessage("§e/minion overview §7- View all locked and unlocked minions");
        player.sendMessage("§e/minion modules §7- List upgrade modules");
        player.sendMessage("§e/minion slot §7- Unlock a module slot (targeted minion)");
        player.sendMessage("§e/minion module <name> §7- Install a module (targeted minion)");
        player.sendMessage("§e/minion mode <mode> §7- Change behavior mode (targeted minion)");
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private MinionInstance getTargetMinion(Player player) {
        var block = player.getTargetBlockExact(6);
        if (block == null) { player.sendMessage(Lang.MINION_NOT_FOUND); return null; }
        Optional<MinionInstance> opt = plugin.getMinionManager().getMinionAt(block.getLocation());
        if (opt.isEmpty()) { player.sendMessage(Lang.MINION_NOT_FOUND); return null; }
        return opt.get();
    }

    private MinionCategory parseCategory(Player player, String raw) {
        try { return MinionCategory.valueOf(raw.toUpperCase()); }
        catch (IllegalArgumentException e) {
            player.sendMessage(Lang.PREFIX + "§cUnknown category. Valid: mining, farming, combat, foraging, fishing.");
            return null;
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            return SUBCOMMANDS.stream().filter(s -> s.startsWith(args[0].toLowerCase())).toList();
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("types")) {
            List<String> names = new ArrayList<>();
            for (MinionCategory c : MinionCategory.values()) {
                if (c.name().toLowerCase().startsWith(args[1].toLowerCase())) names.add(c.name().toLowerCase());
            }
            return names;
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("module")) {
            List<String> names = new ArrayList<>();
            for (MinionUpgradeModule m : MinionUpgradeModule.values()) {
                if (m.name().toLowerCase().startsWith(args[1].toLowerCase())) names.add(m.name().toLowerCase());
            }
            return names;
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("mode")) {
            List<String> names = new ArrayList<>();
            for (var m : com.peropixel.sbminions.model.BehaviorMode.values()) {
                if (m.name().toLowerCase().startsWith(args[1].toLowerCase())) names.add(m.name().toLowerCase());
            }
            return names;
        }
        return List.of();
    }
}
