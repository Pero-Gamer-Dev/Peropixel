package com.peropixel.sbcrafting.engine;

import com.peropixel.sbcrafting.SBCrafting;
import com.peropixel.sbcrafting.model.*;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import java.util.*;

/**
 * Core crafting logic: requirement checks, time calculation, outcome resolution, ingredient consumption.
 */
public class RecipeEngine {

    private final SBCrafting plugin;
    private final Random random = new Random();

    public RecipeEngine(SBCrafting plugin) { this.plugin = plugin; }

    public boolean meetsRequirements(Player player, CraftingRecipe recipe, PlayerCraftingProfile profile) {
        if (recipe.getSkillRequired() != null && recipe.getSkillLevelRequired() > 0)
            if (getSkillLevel(player, recipe.getSkillRequired()) < recipe.getSkillLevelRequired()) return false;
        for (RecipeRequirement req : recipe.getRequirements()) {
            switch (req.getType()) {
                case SKILL_LEVEL -> { if (getSkillLevel(player, req.getKey()) < req.getValue()) return false; }
                case RECIPE_KNOWN -> { if (!profile.hasUnlocked(req.getKey())) return false; }
                case BLUEPRINT    -> { if (!hasBlueprint(player, req.getKey())) return false; }
                default -> {}
            }
        }
        return true;
    }

    /**
     * A recipe can be used once it is unlocked, or - for non-blueprint recipes - as soon as the skill/other
     * requirements are met (so skill-gated recipes never need a manual unlock step).
     */
    public boolean canAccess(Player player, CraftingRecipe recipe, PlayerCraftingProfile profile) {
        if (profile.hasUnlocked(recipe.getRecipeId())) return true;
        if (recipe.isBlueprint()) return false;
        return meetsRequirements(player, recipe, profile);
    }

    public boolean hasIngredients(Player player, CraftingRecipe recipe) { return hasIngredients(player, recipe, 1); }

    public boolean hasIngredients(Player player, CraftingRecipe recipe, int batches) {
        Map<Material, Integer> have = countInventory(player);
        for (var e : recipe.getIngredients().entrySet())
            if (have.getOrDefault(e.getKey(), 0) < (long) e.getValue() * Math.max(1, batches)) return false;
        return true;
    }

    public int computeCraftTimeMs(Player player, CraftingRecipe recipe, PlayerCraftingProfile profile, CraftingStation station) {
        double base = recipe.getCraftTimeSeconds();
        int skillLevel = recipe.getSkillRequired() != null ? getSkillLevel(player, recipe.getSkillRequired()) : 0;
        double skillReduce = skillLevel * plugin.getConfig().getDouble("crafting.skill-time-reduction-per-level", 0.5);
        int mastery = profile.getMasteryLevel(recipe.getRecipeId());
        double masteryReduce = mastery * plugin.getConfig().getDouble("crafting.mastery.speed-bonus-per-level", 2.0);
        long ms = (long)(Math.max(1.0, base - skillReduce - masteryReduce) * 1000L);
        if (station != null) {
            double bpl = plugin.getConfig().getDouble("crafting.stations." + station.getType().getConfigKey() + ".speed-bonus-per-level", 0.15);
            ms = station.applySpeedBonus(ms, bpl);
        }
        return (int) Math.max(500L, ms);
    }

    public CraftResult resolveOutcome(CraftingRecipe recipe, PlayerCraftingProfile profile, Player player) {
        double failChance = plugin.getConfig().getDouble("crafting.failure.base-chance", 0.02);
        double mutChance  = plugin.getConfig().getDouble("crafting.failure.mutation-chance", 0.005);
        double overChance = plugin.getConfig().getDouble("crafting.overcraft-base-chance", 0.05);
        int mastery = profile.getMasteryLevel(recipe.getRecipeId());
        failChance  = Math.max(0, failChance - mastery * 0.003);
        overChance  = Math.min(0.30, overChance + mastery * plugin.getConfig().getDouble("crafting.mastery.output-bonus-per-level", 0.05));
        double roll = random.nextDouble();
        boolean custom = recipe.hasResultRef();   // minions, stations and SB-Items gear: no mutation / overcraft
        if (plugin.getConfig().getBoolean("crafting.failure.enabled", true)) {
            if (roll < failChance) return CraftResult.failure();
            if (!custom && roll < failChance + mutChance) return CraftResult.mutation(mutationOf(recipe.getResultMaterial()));
        }
        if (!custom && roll > 1.0 - overChance) return CraftResult.overcraft(recipe.getResultMaterial(), recipe.getResultAmount() + 1);
        return CraftResult.success(recipe.getResultMaterial(), recipe.getResultAmount());
    }

    public void consumeIngredients(Player player, CraftingRecipe recipe) { consumeIngredients(player, recipe, 1); }

    public void consumeIngredients(Player player, CraftingRecipe recipe, int batches) {
        for (Map.Entry<Material, Integer> entry : recipe.getIngredients().entrySet()) {
            int toRemove = entry.getValue() * Math.max(1, batches);
            for (ItemStack item : player.getInventory().getContents()) {
                if (item == null || item.getType() != entry.getKey() || isCustom(item)) continue;
                int removing = Math.min(item.getAmount(), toRemove);
                item.setAmount(item.getAmount() - removing);
                toRemove -= removing;
                if (toRemove <= 0) break;
            }
        }
        player.updateInventory();
    }

    /**
     * Items made by other SB plugins (custom gear, enchanted materials, minions, stations) share a vanilla
     * material with plain ingredients. They must never be eaten by a recipe that only asked for the vanilla item.
     */
    private boolean isCustom(ItemStack item) {
        if (!item.hasItemMeta()) return false;
        for (org.bukkit.NamespacedKey k : item.getItemMeta().getPersistentDataContainer().getKeys())
            if (k.getNamespace().startsWith("sb-") || k.getNamespace().startsWith("sb_")) return true;
        return false;
    }

    private Map<Material, Integer> countInventory(Player player) {
        Map<Material, Integer> counts = new EnumMap<>(Material.class);
        for (ItemStack item : player.getInventory().getContents()) {
            if (item == null || item.getType() == Material.AIR || isCustom(item)) continue;
            counts.merge(item.getType(), item.getAmount(), Integer::sum);
        }
        return counts;
    }

    private int getSkillLevel(Player player, String skillName) {
        try {
            var sp = (com.peropixel.sbskills.SBSkills) org.bukkit.Bukkit.getPluginManager().getPlugin("SB-Skills");
            if (sp == null) return 0;
            return sp.getSkillManager().getProfile(player).getLevel(com.peropixel.sbskills.model.SkillCategory.valueOf(skillName.toUpperCase()));
        } catch (Exception e) { return 0; }
    }

    private boolean hasBlueprint(Player player, String recipeId) {
        var key = new org.bukkit.NamespacedKey(plugin, "blueprint_recipe");
        for (ItemStack item : player.getInventory().getContents()) {
            if (item == null || !item.hasItemMeta()) continue;
            String v = item.getItemMeta().getPersistentDataContainer().get(key, org.bukkit.persistence.PersistentDataType.STRING);
            if (recipeId.equals(v)) return true;
        }
        return false;
    }

    private Material mutationOf(Material base) {
        return switch (base) {
            case IRON_INGOT  -> Material.GOLD_INGOT;
            case GOLD_INGOT  -> Material.DIAMOND;
            case DIAMOND     -> Material.EMERALD;
            case COAL        -> Material.CHARCOAL;
            case STICK       -> Material.BLAZE_ROD;
            default          -> Material.NETHER_STAR;
        };
    }
}
