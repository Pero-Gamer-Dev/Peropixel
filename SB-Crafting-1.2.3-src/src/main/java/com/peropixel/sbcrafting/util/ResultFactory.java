package com.peropixel.sbcrafting.util;

import com.peropixel.sbcrafting.SBCrafting;
import com.peropixel.sbcrafting.model.CraftingRecipe;
import com.peropixel.sbcrafting.model.StationType;
import org.bukkit.Bukkit;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

import java.lang.reflect.Method;
import java.util.HashSet;
import java.util.Set;

/**
 * Turns a recipe into the item the player actually receives.
 *
 * <ul>
 *   <li>{@code sbitem:<id>}   - custom item from SB-Items</li>
 *   <li>{@code minion:<TYPE>} - minion item from SB-Minions (placeable)</li>
 *   <li>{@code station:<TYPE>}- placeable crafting station from this plugin</li>
 *   <li>no ref                - plain vanilla material</li>
 * </ul>
 * Other plugins are reached by reflection so SB-Crafting still starts without them.
 */
public final class ResultFactory {

    private final SBCrafting plugin;
    private final Set<String> warned = new HashSet<>();

    public ResultFactory(SBCrafting plugin) { this.plugin = plugin; }

    /** The real item for {@code amount} crafts of the recipe. Never null. */
    public ItemStack create(CraftingRecipe r, int amount) {
        amount = Math.max(1, amount);
        ItemStack custom = resolve(r.getResultRef());
        if (custom == null) {
            if (r.hasResultRef()) warnOnce(r.getResultRef(), "Could not build '" + r.getResultRef() + "' for recipe " + r.getRecipeId()
                + " - giving the plain " + r.getResultMaterial() + " instead.");
            return new ItemStack(r.getResultMaterial(), amount);
        }
        int max = Math.max(1, custom.getMaxStackSize());
        custom.setAmount(Math.min(amount, max));
        return custom;
    }

    /** True when the recipe's custom result can currently be built (used by diagnostics). */
    public boolean canResolve(CraftingRecipe r) { return !r.hasResultRef() || resolve(r.getResultRef()) != null; }

    private ItemStack resolve(String ref) {
        if (ref == null) return null;
        int c = ref.indexOf(':');
        if (c < 0) return null;
        String kind = ref.substring(0, c).toLowerCase();
        String key = ref.substring(c + 1);
        try {
            switch (kind) {
                case "sbitem" -> {
                    Plugin items = Bukkit.getPluginManager().getPlugin("SB-Items");
                    if (items == null || !items.isEnabled()) return null;
                    Class<?> api = Class.forName("com.peropixel.sbitems.api.ItemsAPI", true, items.getClass().getClassLoader());
                    Object svc = Bukkit.getServicesManager().load(api);
                    if (svc == null) return null;
                    Method m = api.getMethod("createItem", String.class);
                    Object out = m.invoke(svc, key);
                    return out instanceof ItemStack is ? is : null;
                }
                case "minion" -> {
                    Plugin minions = Bukkit.getPluginManager().getPlugin("SB-Minions");
                    if (minions == null || !minions.isEnabled()) return null;
                    ClassLoader cl = minions.getClass().getClassLoader();
                    Class<?> typeCl = Class.forName("com.peropixel.sbminions.model.MinionType", true, cl);
                    @SuppressWarnings({"unchecked", "rawtypes"})
                    Object type = Enum.valueOf((Class) typeCl, key);
                    Object listener = minions.getClass().getMethod("getMinionListener").invoke(minions);
                    Object out = listener.getClass().getMethod("createMinionItem", typeCl).invoke(listener, type);
                    return out instanceof ItemStack is ? is : null;
                }
                case "station" -> {
                    return plugin.getCraftingListener().createStationItem(StationType.valueOf(key));
                }
                default -> { return null; }
            }
        } catch (Throwable t) {
            warnOnce(ref, "Result '" + ref + "' failed: " + t.getClass().getSimpleName() + ": " + t.getMessage());
            return null;
        }
    }

    private void warnOnce(String key, String msg) {
        if (warned.add(key)) plugin.getLogger().warning(msg);
    }
}
