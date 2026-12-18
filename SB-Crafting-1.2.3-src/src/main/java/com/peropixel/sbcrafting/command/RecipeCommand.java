package com.peropixel.sbcrafting.command;

import com.peropixel.sbcrafting.SBCrafting;
import com.peropixel.sbcrafting.model.CraftingRecipe;
import com.peropixel.sbcrafting.model.RecipeType;
import com.peropixel.sbcrafting.util.Lang;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.command.*;
import org.bukkit.entity.Player;

import java.util.*;

/**
 * /recipe — recipe listing and admin management.
 * /recipe list [category]              → list unlocked recipes
 * /recipe view <id>                    → open detail GUI
 * /recipe unlock <id>                  → try to unlock
 * /recipe give <player> <id>           → admin: force unlock
 * /recipe delete <id>                  → admin: delete
 * /recipe create <id> <type> <mat> <amount> → admin: create
 */
public class RecipeCommand implements CommandExecutor, TabCompleter {

    private final SBCrafting plugin;

    public RecipeCommand(SBCrafting plugin) { this.plugin = plugin; }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) { sendHelp(sender); return true; }
        switch (args[0].toLowerCase()) {

            case "list" -> {
                if (!(sender instanceof Player player)) { sender.sendMessage(Lang.PLAYER_ONLY); return true; }
                String cat = args.length >= 2 ? args[1] : null;
                UUID pid = res(player);
                plugin.getCraftingManager().loadProfile(pid).thenAccept(profile ->
                    Bukkit.getScheduler().runTask(plugin, () -> {
                        Collection<CraftingRecipe> recipes = cat == null ? plugin.getRecipeRegistry().getAll() : plugin.getRecipeRegistry().getByCategory(cat);
                        player.sendMessage(Lang.PREFIX + "§6--- §eYour Recipes" + (cat != null ? " [" + cat + "]" : "") + " §6---");
                        int shown = 0;
                        for (CraftingRecipe r : recipes) {
                            if (!profile.hasUnlocked(r.getRecipeId())) continue;
                            player.sendMessage("  §e" + r.getRecipeId() + " §7- " + r.getDisplayName() + " §7| Mastery §f" + profile.getMasteryLevel(r.getRecipeId()) + "/5");
                            shown++;
                        }
                        player.sendMessage("§7Unlocked: §f" + shown + "/" + recipes.size());
                    }));
            }

            case "view" -> {
                if (!(sender instanceof Player player)) { sender.sendMessage(Lang.PLAYER_ONLY); return true; }
                if (args.length < 2) { player.sendMessage(Lang.PREFIX + "§cUsage: /recipe view <id>"); return true; }
                plugin.getRecipeRegistry().get(args[1]).ifPresentOrElse(
                    r -> plugin.getRecipeDetailGUI().open(player, r),
                    () -> player.sendMessage(Lang.RECIPE_NOT_FOUND.replace("{id}", args[1])));
            }

            case "search" -> {
                if (args.length < 2) { sender.sendMessage(Lang.PREFIX + "§cUsage: /recipe search <text>"); return true; }
                String q = String.join(" ", Arrays.copyOfRange(args, 1, args.length)).toLowerCase().replace(' ', '_');
                List<CraftingRecipe> hits = plugin.getRecipeRegistry().getAll().stream()
                    .filter(r -> r.getRecipeId().toLowerCase().contains(q) || r.getDisplayName().toLowerCase().replace(' ', '_').contains(q)).limit(30).toList();
                sender.sendMessage(Lang.PREFIX + "§6--- §eRecipes matching '" + q + "' §6(" + hits.size() + ") ---");
                for (CraftingRecipe r : hits) sender.sendMessage("  §e" + r.getRecipeId() + " §7- " + r.getDisplayName() + " §8[" + r.getCategory() + "]");
            }

            case "unlock" -> {
                if (!(sender instanceof Player player)) { sender.sendMessage(Lang.PLAYER_ONLY); return true; }
                if (args.length < 2) { player.sendMessage(Lang.PREFIX + "§cUsage: /recipe unlock <id>"); return true; }
                plugin.getCraftingManager().unlockRecipe(player, args[1]);
            }

            case "give" -> {
                if (!sender.hasPermission("sbcrafting.admin")) { sender.sendMessage(Lang.NO_PERMISSION); return true; }
                if (args.length < 3) { sender.sendMessage("§cUsage: /recipe give <player> <id>"); return true; }
                Player target = Bukkit.getPlayer(args[1]);
                if (target == null) { sender.sendMessage(Lang.PREFIX + "§cPlayer not found."); return true; }
                UUID pid = res(target);
                plugin.getCraftingManager().forceUnlock(pid, args[2]);
                sender.sendMessage(Lang.RECIPE_GIVEN.replace("{id}", args[2]).replace("{player}", target.getName()));
                target.sendMessage(Lang.RECIPE_UNLOCKED.replace("{name}", args[2]));
            }

            case "delete" -> {
                if (!sender.hasPermission("sbcrafting.admin")) { sender.sendMessage(Lang.NO_PERMISSION); return true; }
                if (args.length < 2) { sender.sendMessage("§cUsage: /recipe delete <id>"); return true; }
                plugin.getRecipeRegistry().unregister(args[1]);
                sender.sendMessage(Lang.RECIPE_DELETED.replace("{id}", args[1]));
            }

            case "create" -> {
                if (!sender.hasPermission("sbcrafting.admin")) { sender.sendMessage(Lang.NO_PERMISSION); return true; }
                if (args.length < 5) { sender.sendMessage("§cUsage: /recipe create <id> <SHAPED|SHAPELESS|FORGE|...> <MATERIAL> <amount>"); return true; }
                RecipeType type;
                try { type = RecipeType.valueOf(args[2].toUpperCase()); } catch (IllegalArgumentException e) { sender.sendMessage("§cInvalid type."); return true; }
                Material mat;
                try { mat = Material.valueOf(args[3].toUpperCase()); } catch (IllegalArgumentException e) { sender.sendMessage("§cInvalid material."); return true; }
                int amount;
                try { amount = Integer.parseInt(args[4]); } catch (NumberFormatException e) { sender.sendMessage("§cInvalid amount."); return true; }
                CraftingRecipe recipe = new CraftingRecipe(args[1], args[1].replace("_", " "), type,
                        Map.of(), mat, amount, 5, 0, null, 0, null,
                        Collections.emptyList(), Collections.emptyList(), false, "Custom", 0.0);
                plugin.getRecipeRegistry().register(recipe);
                sender.sendMessage(Lang.RECIPE_CREATED.replace("{id}", args[1]));
            }

            default -> sendHelp(sender);
        }
        return true;
    }

    private void sendHelp(CommandSender s) {
        s.sendMessage(Lang.PREFIX + "§6--- §eRecipe Commands §6---");
        s.sendMessage("§e/recipe list [category] §7- List unlocked recipes");
        s.sendMessage("§e/recipe view <id> §7- View recipe details");
        s.sendMessage("§e/recipe search <text> §7- Find a recipe by name (e.g. minion)");
        s.sendMessage("§e/recipe unlock <id> §7- Try to unlock a recipe");
        if (s.hasPermission("sbcrafting.admin")) {
            s.sendMessage("§c/recipe give <player> <id> §7- Force unlock for player");
            s.sendMessage("§c/recipe delete <id> §7- Delete recipe");
            s.sendMessage("§c/recipe create <id> <type> <mat> <amount> §7- Create recipe");
        }
    }

    private UUID res(Player p) {
        try { var api = Bukkit.getServicesManager().load(com.peropixel.sbprofiles.api.ProfilesAPI.class); if (api != null) { UUID v = api.getActiveVirtualUuid(p.getUniqueId()); if (v != null) return v; } } catch (Exception ignored) {}
        return p.getUniqueId();
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) return List.of("list","view","search","unlock","give","delete","create").stream().filter(s -> s.startsWith(args[0].toLowerCase())).toList();
        if (args.length == 2 && List.of("view","unlock","delete").contains(args[0].toLowerCase()))
            return plugin.getRecipeRegistry().getAll().stream().map(CraftingRecipe::getRecipeId).filter(id -> id.startsWith(args[1].toLowerCase())).toList();
        if (args.length == 2 && args[0].equalsIgnoreCase("list"))
            return new ArrayList<>(plugin.getRecipeRegistry().getCategories()).stream().filter(c -> c.toLowerCase().startsWith(args[1].toLowerCase())).toList();
        if (args.length == 2 && args[0].equalsIgnoreCase("give"))
            return Bukkit.getOnlinePlayers().stream().map(Player::getName).filter(n -> n.toLowerCase().startsWith(args[1].toLowerCase())).toList();
        return List.of();
    }
}
