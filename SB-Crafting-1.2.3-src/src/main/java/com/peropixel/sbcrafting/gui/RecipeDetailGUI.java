package com.peropixel.sbcrafting.gui;

import com.peropixel.sbcrafting.SBCrafting;
import com.peropixel.sbcrafting.model.*;
import com.peropixel.sbcrafting.util.Lang;
import com.peropixel.sbcrafting.model.CraftingRecipe;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.*;

/** Per-recipe detail view: ingredients, output, mastery, craft/queue buttons. */
public class RecipeDetailGUI implements Listener {

    private static final String TITLE_PREFIX = ChatColor.GOLD + "Recipe: ";
    private final SBCrafting plugin;
    private final Map<UUID, String> viewing = new java.util.concurrent.ConcurrentHashMap<>();

    public RecipeDetailGUI(SBCrafting plugin) { this.plugin = plugin; }

    public void open(Player p, CraftingRecipe recipe) {
        viewing.put(p.getUniqueId(), recipe.getRecipeId());
        UUID pid = res(p);
        plugin.getCraftingManager().loadProfile(pid).thenAccept(profile ->
            Bukkit.getScheduler().runTask(plugin, () -> {
                Inventory inv = Bukkit.createInventory(null, 45, TITLE_PREFIX + recipe.getDisplayName());
                border(inv);
                boolean unlocked = plugin.getRecipeEngine().canAccess(p, recipe, profile);
                int mastery = profile.getMasteryLevel(recipe.getRecipeId());
                int crafts  = profile.getCraftCount(recipe.getRecipeId());
                // Info slot
                List<String> info = new ArrayList<>();
                info.add("§7Type: §f" + recipe.getType().getDisplayName()); info.add("§7Category: §f" + recipe.getCategory());
                info.add("§7Craft time: §f" + recipe.getCraftTimeSeconds() + "s");
                if (recipe.requiresStation()) info.add("§7Station: §e" + recipe.getStationRequired());
                info.add(""); info.add("§6Mastery: §f" + mastery + "/5 §7(" + crafts + " crafts)");
                inv.setItem(10, named(recipe.getResultMaterial(), "§6" + recipe.getDisplayName(), info.toArray(new String[0])));
                // Ingredients
                int[] ingSlots = {12,13,14,15,16,21,23};
                int n = 0;
                for (Map.Entry<Material, Integer> e : recipe.getIngredients().entrySet()) {
                    if (n >= ingSlots.length) break;
                    inv.setItem(ingSlots[n++], named(e.getKey(), "§e" + com.peropixel.sbcrafting.util.Names.pretty(e.getKey()), "§7Required: §f" + e.getValue()));
                }
                // Output
                inv.setItem(22, named(recipe.getResultMaterial(), "§aOutput: §f" + recipe.getResultAmount() + "x " + recipe.getDisplayName(), "§7Value: §6" + String.format("%.2f coins", recipe.getBaseCoinValue())));
                // Buttons
                if (unlocked) {
                    inv.setItem(28, named(Material.CRAFTING_TABLE, "§aCraft Now", "§7Instantly craft one batch.", "§eClick to craft"));
                    inv.setItem(30, named(Material.BOOK, "§bAdd to Queue", "§7Click §ex1 §7| §eShift §7for x5"));
                } else {
                    inv.setItem(28, named(Material.BARRIER, "§cLocked", "§7Meet requirements to unlock."));
                    if (recipe.getSkillRequired() != null)
                        inv.setItem(30, named(Material.EXPERIENCE_BOTTLE, "§eRequires " + recipe.getSkillRequired(), "§7Level §f" + recipe.getSkillLevelRequired()));
                }
                inv.setItem(36, named(Material.ARROW, "§eBack", "§7Return to crafting menu."));
                inv.setItem(44, named(Material.BARRIER, ChatColor.RED + "Close"));
                p.openInventory(inv);
            }));
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player p)) return;
        if (!event.getView().getTitle().startsWith(TITLE_PREFIX)) return;
        event.setCancelled(true);
        if (event.getCurrentItem() == null || event.getCurrentItem().getType() == Material.AIR) return;
        String rid = viewing.get(p.getUniqueId()); if (rid == null) return;
        Optional<CraftingRecipe> opt = plugin.getRecipeRegistry().get(rid); if (opt.isEmpty()) return;
        switch (event.getRawSlot()) {
            case 28 -> { p.closeInventory(); plugin.getCraftingManager().craftItem(p, rid); }
            case 30 -> { int amt = event.isShiftClick() ? 5 : 1; p.closeInventory(); plugin.getCraftingManager().queueCrafting(p, rid, amt); }
            case 36 -> { p.closeInventory(); plugin.getCraftingGUI().open(p); }
            case 44 -> p.closeInventory();
        }
    }

    private UUID res(Player p) { try { var api = org.bukkit.Bukkit.getServicesManager().load(com.peropixel.sbprofiles.api.ProfilesAPI.class); if (api != null) { UUID v = api.getActiveVirtualUuid(p.getUniqueId()); if (v != null) return v; } } catch (Exception ignored) {} return p.getUniqueId(); }
    private void border(Inventory inv) { ItemStack g = named(Material.GRAY_STAINED_GLASS_PANE, " "); for (int i = 0; i < inv.getSize(); i++) if (inv.getItem(i) == null) inv.setItem(i, g); }
    private ItemStack named(Material m, String name, String... lore) { ItemStack s = new ItemStack(m); ItemMeta meta = s.getItemMeta(); meta.setDisplayName(name); if (lore.length > 0) meta.setLore(List.of(lore)); s.setItemMeta(meta); return s; }
}
