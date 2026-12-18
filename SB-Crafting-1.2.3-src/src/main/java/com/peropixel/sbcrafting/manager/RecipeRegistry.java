package com.peropixel.sbcrafting.manager;

import com.peropixel.sbcrafting.SBCrafting;
import com.peropixel.sbcrafting.model.*;
import org.bukkit.Material;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory registry of all server-defined recipes.
 * Vanilla recipes (no skill/station requirement) are tagged for auto-unlock.
 * SkyBlock advanced recipes (Forge, Compression, Alchemy, Assembly, Pipeline)
 * require skill levels and/or stations.
 */
public class RecipeRegistry {

    private final SBCrafting plugin;
    private final Map<String, CraftingRecipe> byId      = new ConcurrentHashMap<>();
    private final Map<String, List<CraftingRecipe>> byCat = new ConcurrentHashMap<>();
    private final Set<String> autoUnlockIds              = ConcurrentHashMap.newKeySet();

    public RecipeRegistry(SBCrafting plugin) { this.plugin = plugin; }

    // ------------------------------------------------------------------
    // Load
    // ------------------------------------------------------------------

    /**
     * Builds every built-in recipe in memory. Definitions live in code, so they always match the running
     * version of the plugin (the old database copy never picked up new recipes and raced with SB-Items,
     * which registers its recipes right after startup). Only player progress is stored in the database.
     */
    public void load() {
        byId.clear(); byCat.clear(); autoUnlockIds.clear();
        for (CraftingRecipe r : VanillaRecipeSeeder.buildAll()) reg(r, true);
        for (CraftingRecipe r : buildSkyBlock())               reg(r, isAutoUnlock(r));
        int minions = (int) byId.values().stream().filter(r -> "Minions".equals(r.getCategory())).count();
        plugin.getLogger().info("Loaded " + byId.size() + " built-in recipes (" + autoUnlockIds.size()
            + " auto-unlock, " + minions + " minion recipes). SB-Items adds its own right after startup.");
    }

    private void reg(CraftingRecipe r, boolean auto) {
        CraftingRecipe old = byId.put(r.getRecipeId(), r);
        if (old != null) {                       // re-registered (reload): replace, never duplicate in the category list
            List<CraftingRecipe> oldList = byCat.get(old.getCategory());
            if (oldList != null) oldList.removeIf(x -> x.getRecipeId().equals(r.getRecipeId()));
        }
        byCat.computeIfAbsent(r.getCategory(), k -> new ArrayList<>()).add(r);
        if (auto) autoUnlockIds.add(r.getRecipeId()); else autoUnlockIds.remove(r.getRecipeId());
    }

    private boolean isAutoUnlock(CraftingRecipe r) {
        return r.getSkillRequired() == null && !r.requiresStation()
                && r.getRequirements().isEmpty() && !r.isBlueprint();
    }

    // ------------------------------------------------------------------
    // CRUD
    // ------------------------------------------------------------------

    /** Registers (or replaces) a recipe in memory. Used by SB-Items, SB-Enchanting and /recipe create. */
    public void register(CraftingRecipe r) {
        reg(r, isAutoUnlock(r));
    }

    public void unregister(String id) {
        CraftingRecipe r = byId.remove(id);
        if (r != null) {
            List<CraftingRecipe> list = byCat.get(r.getCategory());
            if (list != null) list.removeIf(x -> x.getRecipeId().equals(id));
            if (list != null && list.isEmpty()) byCat.remove(r.getCategory());
            autoUnlockIds.remove(id);
        }
    }

    public Optional<CraftingRecipe> get(String id)      { return Optional.ofNullable(byId.get(id)); }
    public Collection<CraftingRecipe> getAll()           { return byId.values(); }
    public Set<String> getAutoUnlockIds()                { return Collections.unmodifiableSet(autoUnlockIds); }
    public List<CraftingRecipe> getByCategory(String c)  { return byCat.getOrDefault(c, Collections.emptyList()); }
    public Set<String> getCategories()                   { return byCat.keySet(); }
    public int size()                                    { return byId.size(); }

    // ------------------------------------------------------------------
    // Built-in SkyBlock recipes
    // ------------------------------------------------------------------

    private List<CraftingRecipe> buildSkyBlock() {
        List<CraftingRecipe> L = new ArrayList<>();
        // Forge recipes
        L.add(f("iron_ingot_forge",  "Iron Ingot",     Material.IRON_INGOT,   1,8, null,0, "Metals",3.5,   Map.of(Material.RAW_IRON,1)));
        L.add(f("gold_ingot_forge",  "Gold Ingot",      Material.GOLD_INGOT,   1,10,null,0, "Metals",5.0,   Map.of(Material.RAW_GOLD,1)));
        L.add(f("copper_ingot_forge","Copper Ingot",    Material.COPPER_INGOT, 1,6, null,0, "Metals",2.0,   Map.of(Material.RAW_COPPER,1)));
        L.add(f("glass_forge",       "Glass",           Material.GLASS,        1,5, null,0, "Building",0.5, Map.of(Material.SAND,1)));
        L.add(f("smooth_stone_forge","Smooth Stone",    Material.SMOOTH_STONE, 1,5, null,0, "Building",1.0, Map.of(Material.COBBLESTONE,1)));
        L.add(f("brick_forge",       "Brick",           Material.BRICK,        1,8, null,0, "Building",1.5, Map.of(Material.CLAY_BALL,1)));
        L.add(f("charcoal_forge",    "Charcoal",        Material.CHARCOAL,     1,5, null,0, "Misc",1.0,     Map.of(Material.OAK_LOG,1)));
        L.add(f("cooked_beef_forge", "Steak",           Material.COOKED_BEEF,  1,4, null,0, "Food",2.0,     Map.of(Material.BEEF,1)));
        L.add(f("cooked_pork_forge", "Cooked Pork",     Material.COOKED_PORKCHOP,1,4,null,0,"Food",2.0,     Map.of(Material.PORKCHOP,1)));
        L.add(f("cooked_chicken_forge","Cooked Chicken",Material.COOKED_CHICKEN,1,4,null,0,"Food",1.5,     Map.of(Material.CHICKEN,1)));
        L.add(f("cooked_fish_forge", "Cooked Fish",     Material.COOKED_COD,   1,4, null,0, "Food",1.5,     Map.of(Material.COD,1)));
        L.add(f("baked_potato_forge","Baked Potato",    Material.BAKED_POTATO, 1,4, null,0, "Food",1.0,     Map.of(Material.POTATO,1)));
        // Compression
        L.add(c("packed_ice","Packed Ice",Material.PACKED_ICE,1,4,null,0,"Building",5.0,Map.of(Material.ICE,9)));
        L.add(c("blue_ice","Blue Ice",Material.BLUE_ICE,1,5,null,0,"Building",12.0,Map.of(Material.PACKED_ICE,9)));
        // Alchemy
        L.add(a("fermented_eye_alch","Fermented Spider Eye",Material.FERMENTED_SPIDER_EYE,1,10,null,0,"Magic",10.0,Map.of(Material.SPIDER_EYE,1,Material.BROWN_MUSHROOM,1,Material.SUGAR,1)));
        L.add(a("golden_apple_enchanted","Enchanted Golden Apple",Material.ENCHANTED_GOLDEN_APPLE,1,30,"FARMING",20,"Magic",500.0,Map.of(Material.APPLE,1,Material.GOLD_BLOCK,8)));
        // Assembly
        L.add(as("beacon_assemble","Beacon",Material.BEACON,1,60,"COMBAT",20,"Advanced",500.0,Map.of(Material.GLASS,5,Material.OBSIDIAN,3,Material.NETHER_STAR,1)));
        L.add(as("conduit_assemble","Conduit",Material.CONDUIT,1,45,"FISHING",15,"Advanced",400.0,Map.of(Material.PRISMARINE_SHARD,8,Material.HEART_OF_THE_SEA,1)));
        L.add(as("netherite_ingot","Netherite Ingot",Material.NETHERITE_INGOT,1,30,"MINING",25,"Metals",800.0,Map.of(Material.GOLD_INGOT,4,Material.NETHERITE_SCRAP,4)));
        L.add(as("netherite_pickaxe","Netherite Pickaxe",Material.NETHERITE_PICKAXE,1,40,"MINING",30,"Tools",900.0,Map.of(Material.DIAMOND_PICKAXE,1,Material.NETHERITE_INGOT,1)));
        L.add(as("netherite_sword","Netherite Sword",Material.NETHERITE_SWORD,1,40,"COMBAT",30,"Weapons",950.0,Map.of(Material.DIAMOND_SWORD,1,Material.NETHERITE_INGOT,1)));
        L.add(as("netherite_helmet","Netherite Helmet",Material.NETHERITE_HELMET,1,40,"COMBAT",25,"Armor",870.0,Map.of(Material.DIAMOND_HELMET,1,Material.NETHERITE_INGOT,1)));
        L.add(as("netherite_chestplate","Netherite Chestplate",Material.NETHERITE_CHESTPLATE,1,45,"COMBAT",25,"Armor",1200.0,Map.of(Material.DIAMOND_CHESTPLATE,1,Material.NETHERITE_INGOT,1)));
        L.add(as("netherite_leggings","Netherite Leggings",Material.NETHERITE_LEGGINGS,1,45,"COMBAT",25,"Armor",1100.0,Map.of(Material.DIAMOND_LEGGINGS,1,Material.NETHERITE_INGOT,1)));
        L.add(as("netherite_boots","Netherite Boots",Material.NETHERITE_BOOTS,1,40,"COMBAT",25,"Armor",900.0,Map.of(Material.DIAMOND_BOOTS,1,Material.NETHERITE_INGOT,1)));
        // Pipeline
        L.add(new CraftingRecipe("refined_beacon","Refined Beacon",RecipeType.PIPELINE,
                Map.of(Material.NETHER_STAR,1,Material.DIAMOND,2,Material.OBSIDIAN,3,Material.GLASS,5),
                Material.BEACON,1,120,0,"MINING",25,null,Collections.emptyList(),
                List.of("iron_ingot_forge","beacon_assemble"),false,"Advanced",2000.0));

        // ── STATIONS ──────────────────────────────────────────────────
        // The four base stations are crafted by hand so every other station/recipe type is reachable.
        L.add(station(RecipeType.SHAPED, "station_tech_assembler", StationType.TECH_ASSEMBLER, 10, null, 0, 600.0,
            Map.of(Material.IRON_INGOT, 8, Material.REDSTONE, 4, Material.CRAFTING_TABLE, 1)));
        L.add(station(RecipeType.SHAPED, "station_forge", StationType.FORGE, 10, null, 0, 400.0,
            Map.of(Material.FURNACE, 1, Material.IRON_INGOT, 5, Material.COBBLESTONE, 8)));
        L.add(station(RecipeType.SHAPED, "station_compressor", StationType.COMPRESSOR, 10, null, 0, 400.0,
            Map.of(Material.PISTON, 2, Material.IRON_INGOT, 4, Material.COBBLESTONE, 4)));
        L.add(station(RecipeType.SHAPED, "station_alchemy_table", StationType.ALCHEMY_TABLE, 10, null, 0, 400.0,
            Map.of(Material.BREWING_STAND, 1, Material.GOLD_INGOT, 3, Material.GLASS_BOTTLE, 2)));
        // Advanced stations are built at the Tech Assembler.
        L.add(station(RecipeType.ASSEMBLY, "station_cooking_station", StationType.COOKING_STATION, 20, null, 0, 500.0,
            Map.of(Material.IRON_INGOT, 4, Material.FURNACE, 1, Material.BRICK, 4)));
        L.add(station(RecipeType.ASSEMBLY, "station_refinery", StationType.REFINERY, 25, null, 0, 800.0,
            Map.of(Material.IRON_BLOCK, 2, Material.STONE, 4, Material.REDSTONE_BLOCK, 1)));
        L.add(station(RecipeType.ASSEMBLY, "station_arcane_forge", StationType.ARCANE_FORGE, 45, "MINING", 15, 3000.0,
            Map.of(Material.OBSIDIAN, 4, Material.DIAMOND, 2, Material.BOOK, 1, Material.LAPIS_BLOCK, 2)));
        L.add(station(RecipeType.ASSEMBLY, "station_enchanting_station", StationType.ENCHANTING_STATION, 30, null, 0, 1500.0,
            Map.of(Material.BOOKSHELF, 3, Material.GOLD_INGOT, 4, Material.LAPIS_LAZULI, 8)));
        L.addAll(buildMinionRecipes());
        return L;
    }

    private CraftingRecipe f(String id, String n, Material r, int a, int t, String sk, int sl, String cat, double cv, Map<Material, Integer> ing) {
        return new CraftingRecipe(id, n, RecipeType.FORGE, ing, r, a, t, 0, sk, sl,
            StationType.FORGE.name(), Collections.emptyList(), Collections.emptyList(), false, cat, cv);
    }

    private CraftingRecipe c(String id, String n, Material r, int a, int t, String sk, int sl, String cat, double cv, Map<Material, Integer> ing) {
        return new CraftingRecipe(id, n, RecipeType.COMPRESSION, ing, r, a, t, 0, sk, sl,
            StationType.COMPRESSOR.name(), Collections.emptyList(), Collections.emptyList(), false, cat, cv);
    }

    private CraftingRecipe a(String id, String n, Material r, int a, int t, String sk, int sl, String cat, double cv, Map<Material, Integer> ing) {
        return new CraftingRecipe(id, n, RecipeType.ALCHEMY, ing, r, a, t, 0, sk, sl,
            StationType.ALCHEMY_TABLE.name(), Collections.emptyList(), Collections.emptyList(), false, cat, cv);
    }

    private CraftingRecipe as(String id, String n, Material r, int a, int t, String sk, int sl, String cat, double cv, Map<Material, Integer> ing) {
        return new CraftingRecipe(id, n, RecipeType.ASSEMBLY, ing, r, a, t, 0, sk, sl,
            StationType.TECH_ASSEMBLER.name(), Collections.emptyList(), Collections.emptyList(), false, cat, cv);
    }

    private CraftingRecipe station(RecipeType type, String id, StationType st, int time, String skill, int skillLvl,
                                   double value, Map<Material, Integer> ing) {
        String needs = type == RecipeType.ASSEMBLY ? StationType.TECH_ASSEMBLER.name() : null;
        return new CraftingRecipe(id, st.getDisplayName(), type, ing, st.getBlockMaterial(), 1, time, 0, skill, skillLvl,
            needs, Collections.emptyList(), Collections.emptyList(), false, "Stations", value, "station:" + st.name());
    }

    /**
     * One recipe for every craftable minion type that SB-Minions reports (so new minion types appear
     * automatically). Cost: a stack of the minion's own drop + 16 oak planks + 8 redstone, built at the
     * Tech Assembler. Inferno minions are boss drops and have no recipe.
     */
    private List<CraftingRecipe> buildMinionRecipes() {
        List<CraftingRecipe> L = new ArrayList<>();
        org.bukkit.plugin.Plugin minions = org.bukkit.Bukkit.getPluginManager().getPlugin("SB-Minions");
        if (minions == null) {
            plugin.getLogger().warning("SB-Minions is not installed - no minion recipes were created.");
            return L;
        }
        try {
            Class<?> typeCl = Class.forName("com.peropixel.sbminions.model.MinionType", true, minions.getClass().getClassLoader());
            var isCraftable = typeCl.getMethod("isCraftable");
            var displayName = typeCl.getMethod("getDisplayName");
            var primaryDrop = typeCl.getMethod("getPrimaryDrop");
            var coinValue   = typeCl.getMethod("getBaseCoinValuePerDrop");
            for (Object t : typeCl.getEnumConstants()) {
                if (!(Boolean) isCraftable.invoke(t)) continue;
                String name = ((Enum<?>) t).name();
                Material drop = (Material) primaryDrop.invoke(t);
                double value = (Double) coinValue.invoke(t);
                int amount = value >= 30 ? 24 : value >= 8 ? 40 : value >= 3 ? 64 : 80;
                Map<Material, Integer> ing = new LinkedHashMap<>();
                ing.put(drop, amount);
                ing.merge(Material.OAK_PLANKS, 16, Integer::sum);
                ing.merge(Material.REDSTONE, 8, Integer::sum);
                L.add(new CraftingRecipe("minion_" + name.toLowerCase(), (String) displayName.invoke(t), RecipeType.ASSEMBLY,
                    ing, drop, 1, 20, 0, null, 0, StationType.TECH_ASSEMBLER.name(),
                    Collections.emptyList(), Collections.emptyList(), false, "Minions", 15.0, "minion:" + name));
            }
        } catch (Throwable ex) {
            plugin.getLogger().warning("Could not read SB-Minions types, no minion recipes created: " + ex);
        }
        return L;
    }
}
