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

/** Main 54-slot crafting menu: category tabs + recipe grid + queue/auto buttons. */
public class CraftingGUI implements Listener {

    private static final String TITLE = ChatColor.DARK_PURPLE + "✦ " + ChatColor.GOLD + "Crafting Menu";
    private static final int[] CAT_SLOTS    = {10,11,12,13,14,15,16};
    private static final int[] RECIPE_SLOTS = {28,29,30,31,32,33,34,37,38,39,40,41,42,43};

    private final SBCrafting plugin;
    private final Map<UUID, String> selectedCat = new java.util.concurrent.ConcurrentHashMap<>();
    private final Map<UUID, Integer> page = new java.util.concurrent.ConcurrentHashMap<>();
    private final Map<UUID, Integer> catPage = new java.util.concurrent.ConcurrentHashMap<>();

    public CraftingGUI(SBCrafting plugin) { this.plugin = plugin; }

    public void open(Player p) { open(p, selectedCat.getOrDefault(p.getUniqueId(), "All")); }

    public void open(Player p, String cat) {
        if (!cat.equals(selectedCat.get(p.getUniqueId()))) page.put(p.getUniqueId(), 0);
        selectedCat.put(p.getUniqueId(), cat);
        render(p);
    }

    private List<String> categories() {
        List<String> cats = new ArrayList<>(); cats.add("All"); cats.addAll(plugin.getRecipeRegistry().getCategories());
        return cats;
    }

    private List<CraftingRecipe> recipesFor(String cat) {
        return cat.equals("All") ? new ArrayList<>(plugin.getRecipeRegistry().getAll()) : new ArrayList<>(plugin.getRecipeRegistry().getByCategory(cat));
    }

    private void render(Player p) {
        String cat = selectedCat.getOrDefault(p.getUniqueId(), "All");
        UUID pid = res(p);
        plugin.getCraftingManager().loadProfile(pid).thenAccept(profile ->
            Bukkit.getScheduler().runTask(plugin, () -> {
                Inventory inv = Bukkit.createInventory(null, 54, TITLE);
                border(inv);
                // Category tabs (paged)
                List<String> cats = categories();
                int cp = Math.min(catPage.getOrDefault(p.getUniqueId(), 0), Math.max(0, (cats.size() - 1) / CAT_SLOTS.length));
                catPage.put(p.getUniqueId(), cp);
                for (int i = 0; i < CAT_SLOTS.length; i++) {
                    int idx = cp * CAT_SLOTS.length + i; if (idx >= cats.size()) break;
                    String c = cats.get(idx); boolean sel = c.equals(cat);
                    inv.setItem(CAT_SLOTS[i], named(sel ? Material.LIME_DYE : Material.GRAY_DYE, (sel ? "§a" : "§7") + c));
                }
                if (cp > 0) inv.setItem(9, named(Material.ARROW, "§ePrevious categories"));
                if ((cp + 1) * CAT_SLOTS.length < cats.size()) inv.setItem(17, named(Material.ARROW, "§eMore categories"));
                // Recipes (paged)
                List<CraftingRecipe> recipes = recipesFor(cat);
                int pages = Math.max(1, (recipes.size() + RECIPE_SLOTS.length - 1) / RECIPE_SLOTS.length);
                int pg = Math.min(page.getOrDefault(p.getUniqueId(), 0), pages - 1);
                page.put(p.getUniqueId(), pg);
                for (int i = 0; i < RECIPE_SLOTS.length; i++) {
                    int idx = pg * RECIPE_SLOTS.length + i; if (idx >= recipes.size()) break;
                    inv.setItem(RECIPE_SLOTS[i], recipeItem(p, recipes.get(idx), profile));
                }
                if (pg > 0) inv.setItem(45, named(Material.ARROW, "§ePrevious page"));
                if (pg < pages - 1) inv.setItem(53, named(Material.ARROW, "§eNext page"));
                inv.setItem(47, named(Material.PAPER, "§7Page §f" + (pg + 1) + "§7/§f" + pages, "§7" + recipes.size() + " recipes in " + cat));
                // Bottom
                inv.setItem(46, named(Material.BOOK, ChatColor.AQUA + "Queue", "§7View crafting queue", "§eClick to open"));
                boolean auto = profile.isAutoCraftEnabled();
                inv.setItem(49, named(auto ? Material.LIME_CONCRETE : Material.RED_CONCRETE, (auto ? "§aAuto-Craft: ON" : "§cAuto-Craft: OFF"), "§7Auto-sell crafted items", "§eClick to toggle"));
                inv.setItem(52, named(Material.BARRIER, ChatColor.RED + "Close"));
                p.openInventory(inv);
            }));
    }

    private ItemStack recipeItem(Player p, CraftingRecipe r, PlayerCraftingProfile profile) {
        boolean access = plugin.getRecipeEngine().canAccess(p, r, profile);
        List<String> lore = new ArrayList<>();
        lore.add("§7" + r.getType().getIcon() + " " + r.getType().getDisplayName());
        lore.add("");
        lore.add("§eIngredients:");
        if (r.getIngredients().isEmpty()) lore.add("§7  (none)");
        r.getIngredients().forEach((m, v) -> lore.add("§7  " + com.peropixel.sbcrafting.util.Names.pretty(m) + " x" + v));
        lore.add(""); lore.add("§7Output: §f" + r.getResultAmount() + "x " + r.getDisplayName());
        lore.add("§7Craft time: §f" + r.getCraftTimeSeconds() + "s");
        if (r.requiresStation()) lore.add("§7Station: §e" + r.getStationRequired());
        if (access) {
            lore.add("§6Mastery: §f" + profile.getMasteryLevel(r.getRecipeId()) + "/5 §7(" + profile.getCraftCount(r.getRecipeId()) + " crafts)");
            lore.add(""); lore.add("§eLeft-click §7to craft now"); lore.add("§bRight-click §7for details/queue");
        } else {
            lore.add(""); lore.add("§c§lLOCKED");
            if (r.getSkillRequired() != null) lore.add("§7Requires: §f" + r.getSkillRequired() + " level " + r.getSkillLevelRequired());
            r.getRequirements().forEach(req -> lore.add("§7• " + req.getDescription()));
            if (r.isBlueprint()) lore.add("§7Needs a blueprint to unlock.");
        }
        ItemStack s = new ItemStack(access ? r.getResultMaterial() : Material.GRAY_STAINED_GLASS_PANE);
        ItemMeta m = s.getItemMeta(); m.setDisplayName((access ? "§e" : "§7") + r.getDisplayName()); m.setLore(lore); s.setItemMeta(m); return s;
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player p)) return;
        if (!TITLE.equals(event.getView().getTitle())) return;
        event.setCancelled(true);
        ItemStack clicked = event.getCurrentItem();
        if (clicked == null || clicked.getType() == Material.AIR) return;
        int slot = event.getRawSlot(); UUID pid = res(p); UUID id = p.getUniqueId();
        if (slot == 52) { p.closeInventory(); return; }
        if (slot == 49) {
            PlayerCraftingProfile pr = plugin.getCraftingManager().getProfile(pid);
            if (pr != null) { boolean n = !pr.isAutoCraftEnabled(); plugin.getCraftingManager().setAutoCraft(pid, n); p.sendMessage(n ? Lang.AUTO_CRAFT_ON : Lang.AUTO_CRAFT_OFF); render(p); }
            return;
        }
        if (slot == 46) { plugin.getQueueGUI().open(p); return; }
        if (slot == 45 && clicked.getType() == Material.ARROW) { page.merge(id, -1, Integer::sum); render(p); return; }
        if (slot == 53 && clicked.getType() == Material.ARROW) { page.merge(id, 1, Integer::sum); render(p); return; }
        if (slot == 9 && clicked.getType() == Material.ARROW) { catPage.merge(id, -1, Integer::sum); render(p); return; }
        if (slot == 17 && clicked.getType() == Material.ARROW) { catPage.merge(id, 1, Integer::sum); render(p); return; }
        // Category
        List<String> cats = categories(); int cp = catPage.getOrDefault(id, 0);
        for (int i = 0; i < CAT_SLOTS.length; i++) {
            int idx = cp * CAT_SLOTS.length + i;
            if (slot == CAT_SLOTS[i] && idx < cats.size()) { open(p, cats.get(idx)); return; }
        }
        // Recipe
        String cat = selectedCat.getOrDefault(id, "All");
        List<CraftingRecipe> recipes = recipesFor(cat); int pg = page.getOrDefault(id, 0);
        for (int i = 0; i < RECIPE_SLOTS.length; i++) {
            int idx = pg * RECIPE_SLOTS.length + i;
            if (slot == RECIPE_SLOTS[i] && idx < recipes.size()) {
                CraftingRecipe recipe = recipes.get(idx);
                if (event.isRightClick()) plugin.getRecipeDetailGUI().open(p, recipe);
                else { p.closeInventory(); plugin.getCraftingManager().craftItem(p, recipe.getRecipeId()); }
                return;
            }
        }
    }

    private UUID res(Player p) { try { var api = Bukkit.getServicesManager().load(com.peropixel.sbprofiles.api.ProfilesAPI.class); if (api != null) { UUID v = api.getActiveVirtualUuid(p.getUniqueId()); if (v != null) return v; } } catch (Exception ignored) {} return p.getUniqueId(); }
    private void border(Inventory inv) { ItemStack g = named(Material.GRAY_STAINED_GLASS_PANE, " "); for (int i = 0; i < inv.getSize(); i++) if (inv.getItem(i) == null) inv.setItem(i, g); }
    private ItemStack named(Material m, String name, String... lore) { ItemStack s = new ItemStack(m); ItemMeta meta = s.getItemMeta(); meta.setDisplayName(name); if (lore.length > 0) meta.setLore(List.of(lore)); s.setItemMeta(meta); return s; }
}
