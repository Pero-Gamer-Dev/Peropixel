package com.peropixel.sbcrafting.command;

import com.peropixel.sbcrafting.SBCrafting;
import com.peropixel.sbcrafting.model.CraftingRecipe;
import com.peropixel.sbcrafting.model.StationType;
import com.peropixel.sbcrafting.util.Lang;
import org.bukkit.Bukkit;
import org.bukkit.command.*;
import org.bukkit.entity.Player;

import java.util.*;

/**
 * /craft — main player crafting command.
 * /craft                      → open crafting GUI
 * /craft <recipeId>           → instant craft
 * /craft queue <id> <amount>  → add to queue
 * /craft auto on|off          → toggle auto-craft
 * /craft station <type>       → give station item (admin)
 */
public class CraftCommand implements CommandExecutor, TabCompleter {

    private final SBCrafting plugin;
    private static final List<String> SUBS = List.of("menu","queue","auto","station");

    public CraftCommand(SBCrafting plugin) { this.plugin = plugin; }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) { sender.sendMessage(Lang.PLAYER_ONLY); return true; }
        if (!player.hasPermission("sbcrafting.use")) { player.sendMessage(Lang.NO_PERMISSION); return true; }

        if (args.length == 0 || args[0].equalsIgnoreCase("menu")) {
            plugin.getCraftingGUI().open(player); return true;
        }

        switch (args[0].toLowerCase()) {
            case "queue" -> {
                if (args.length < 3) { player.sendMessage(Lang.PREFIX + "§cUsage: /craft queue <recipe> <amount>"); return true; }
                int amt;
                try { amt = Math.max(1, Integer.parseInt(args[2])); } catch (NumberFormatException e) { player.sendMessage(Lang.INVALID_AMOUNT); return true; }
                plugin.getCraftingManager().queueCrafting(player, args[1], amt);
            }
            case "auto" -> {
                if (args.length < 2) { player.sendMessage(Lang.PREFIX + "§cUsage: /craft auto <on|off>"); return true; }
                UUID pid = res(player);
                boolean on = args[1].equalsIgnoreCase("on");
                plugin.getCraftingManager().setAutoCraft(pid, on);
                player.sendMessage(on ? Lang.AUTO_CRAFT_ON : Lang.AUTO_CRAFT_OFF);
            }
            case "station" -> {
                if (!player.hasPermission("sbcrafting.admin")) { player.sendMessage(Lang.NO_PERMISSION); return true; }
                if (args.length < 2) { player.sendMessage(Lang.PREFIX + "§cUsage: /craft station <FORGE|COMPRESSOR|ALCHEMY_TABLE|TECH_ASSEMBLER>"); return true; }
                StationType type;
                try { type = StationType.valueOf(args[1].toUpperCase()); } catch (IllegalArgumentException e) { player.sendMessage(Lang.PREFIX + "§cUnknown station type."); return true; }
                player.getInventory().addItem(plugin.getCraftingListener().createStationItem(type));
                player.sendMessage(Lang.PREFIX + "§aGiven §e" + type.getDisplayName() + "§a station item.");
            }
            default -> plugin.getCraftingManager().craftItem(player, args[0]);
        }
        return true;
    }

    private UUID res(Player p) {
        try { var api = Bukkit.getServicesManager().load(com.peropixel.sbprofiles.api.ProfilesAPI.class); if (api != null) { UUID v = api.getActiveVirtualUuid(p.getUniqueId()); if (v != null) return v; } } catch (Exception ignored) {}
        return p.getUniqueId();
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            List<String> all = new ArrayList<>(SUBS);
            plugin.getRecipeRegistry().getAll().forEach(r -> all.add(r.getRecipeId()));
            return all.stream().filter(s -> s.startsWith(args[0].toLowerCase())).toList();
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("auto")) return List.of("on","off").stream().filter(s -> s.startsWith(args[1].toLowerCase())).toList();
        if (args.length == 2 && args[0].equalsIgnoreCase("queue")) return plugin.getRecipeRegistry().getAll().stream().map(CraftingRecipe::getRecipeId).filter(id -> id.startsWith(args[1].toLowerCase())).toList();
        if (args.length == 2 && args[0].equalsIgnoreCase("station")) return Arrays.stream(StationType.values()).map(t -> t.name().toLowerCase()).filter(n -> n.startsWith(args[1].toLowerCase())).toList();
        return List.of();
    }
}
