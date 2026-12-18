package com.peropixel.sbcrafting.manager;

import com.peropixel.sbcrafting.model.CraftingRecipe;
import com.peropixel.sbcrafting.model.RecipeType;
import org.bukkit.Material;

import java.util.*;

/** All craftable vanilla Minecraft 1.8 recipes. Auto-unlocked for all players on first join. */
public class VanillaRecipeSeeder {

    public static List<CraftingRecipe> buildAll() {
        List<CraftingRecipe> R = new ArrayList<>();

        // TOOLS - Pickaxes
        R.add(s("wooden_pickaxe","Wooden Pickaxe",Material.WOODEN_PICKAXE,1,2,"Tools",2.0,Map.of(Material.OAK_PLANKS,3,Material.STICK,2)));
        R.add(s("stone_pickaxe","Stone Pickaxe",Material.STONE_PICKAXE,1,3,"Tools",5.0,Map.of(Material.COBBLESTONE,3,Material.STICK,2)));
        R.add(s("iron_pickaxe","Iron Pickaxe",Material.IRON_PICKAXE,1,5,"Tools",15.0,Map.of(Material.IRON_INGOT,3,Material.STICK,2)));
        R.add(s("golden_pickaxe","Golden Pickaxe",Material.GOLDEN_PICKAXE,1,4,"Tools",18.0,Map.of(Material.GOLD_INGOT,3,Material.STICK,2)));
        R.add(s("diamond_pickaxe","Diamond Pickaxe",Material.DIAMOND_PICKAXE,1,8,"Tools",120.0,Map.of(Material.DIAMOND,3,Material.STICK,2)));
        // TOOLS - Axes
        R.add(s("wooden_axe","Wooden Axe",Material.WOODEN_AXE,1,2,"Tools",2.0,Map.of(Material.OAK_PLANKS,3,Material.STICK,2)));
        R.add(s("stone_axe","Stone Axe",Material.STONE_AXE,1,3,"Tools",5.0,Map.of(Material.COBBLESTONE,3,Material.STICK,2)));
        R.add(s("iron_axe","Iron Axe",Material.IRON_AXE,1,5,"Tools",15.0,Map.of(Material.IRON_INGOT,3,Material.STICK,2)));
        R.add(s("golden_axe","Golden Axe",Material.GOLDEN_AXE,1,4,"Tools",18.0,Map.of(Material.GOLD_INGOT,3,Material.STICK,2)));
        R.add(s("diamond_axe","Diamond Axe",Material.DIAMOND_AXE,1,8,"Tools",120.0,Map.of(Material.DIAMOND,3,Material.STICK,2)));
        // TOOLS - Shovels
        R.add(s("wooden_shovel","Wooden Shovel",Material.WOODEN_SHOVEL,1,2,"Tools",1.5,Map.of(Material.OAK_PLANKS,1,Material.STICK,2)));
        R.add(s("stone_shovel","Stone Shovel",Material.STONE_SHOVEL,1,3,"Tools",3.0,Map.of(Material.COBBLESTONE,1,Material.STICK,2)));
        R.add(s("iron_shovel","Iron Shovel",Material.IRON_SHOVEL,1,4,"Tools",8.0,Map.of(Material.IRON_INGOT,1,Material.STICK,2)));
        R.add(s("golden_shovel","Golden Shovel",Material.GOLDEN_SHOVEL,1,3,"Tools",10.0,Map.of(Material.GOLD_INGOT,1,Material.STICK,2)));
        R.add(s("diamond_shovel","Diamond Shovel",Material.DIAMOND_SHOVEL,1,6,"Tools",45.0,Map.of(Material.DIAMOND,1,Material.STICK,2)));
        // TOOLS - Hoes
        R.add(s("wooden_hoe","Wooden Hoe",Material.WOODEN_HOE,1,2,"Tools",1.5,Map.of(Material.OAK_PLANKS,2,Material.STICK,2)));
        R.add(s("stone_hoe","Stone Hoe",Material.STONE_HOE,1,3,"Tools",3.0,Map.of(Material.COBBLESTONE,2,Material.STICK,2)));
        R.add(s("iron_hoe","Iron Hoe",Material.IRON_HOE,1,4,"Tools",8.0,Map.of(Material.IRON_INGOT,2,Material.STICK,2)));
        R.add(s("golden_hoe","Golden Hoe",Material.GOLDEN_HOE,1,3,"Tools",10.0,Map.of(Material.GOLD_INGOT,2,Material.STICK,2)));
        R.add(s("diamond_hoe","Diamond Hoe",Material.DIAMOND_HOE,1,6,"Tools",45.0,Map.of(Material.DIAMOND,2,Material.STICK,2)));
        // TOOLS - Other
        R.add(s("fishing_rod","Fishing Rod",Material.FISHING_ROD,1,3,"Tools",5.0,Map.of(Material.STICK,3,Material.STRING,2)));
        R.add(sl("flint_steel","Flint and Steel",Material.FLINT_AND_STEEL,1,2,"Tools",5.0,Map.of(Material.IRON_INGOT,1,Material.FLINT,1)));
        R.add(s("shears","Shears",Material.SHEARS,1,2,"Tools",6.0,Map.of(Material.IRON_INGOT,2)));
        R.add(s("compass","Compass",Material.COMPASS,1,5,"Tools",20.0,Map.of(Material.IRON_INGOT,4,Material.REDSTONE,1)));
        R.add(s("clock","Clock",Material.CLOCK,1,5,"Tools",22.0,Map.of(Material.GOLD_INGOT,4,Material.REDSTONE,1)));
        R.add(sl("fire_charge","Fire Charge",Material.FIRE_CHARGE,3,3,"Tools",4.0,Map.of(Material.GUNPOWDER,1,Material.BLAZE_POWDER,1,Material.COAL,1)));

        // WEAPONS
        R.add(s("wooden_sword","Wooden Sword",Material.WOODEN_SWORD,1,2,"Weapons",3.0,Map.of(Material.OAK_PLANKS,2,Material.STICK,1)));
        R.add(s("stone_sword","Stone Sword",Material.STONE_SWORD,1,3,"Weapons",6.0,Map.of(Material.COBBLESTONE,2,Material.STICK,1)));
        R.add(s("iron_sword","Iron Sword",Material.IRON_SWORD,1,5,"Weapons",20.0,Map.of(Material.IRON_INGOT,2,Material.STICK,1)));
        R.add(s("golden_sword","Golden Sword",Material.GOLDEN_SWORD,1,4,"Weapons",22.0,Map.of(Material.GOLD_INGOT,2,Material.STICK,1)));
        R.add(s("diamond_sword","Diamond Sword",Material.DIAMOND_SWORD,1,8,"Weapons",160.0,Map.of(Material.DIAMOND,2,Material.STICK,1)));
        R.add(s("bow","Bow",Material.BOW,1,4,"Weapons",12.0,Map.of(Material.STICK,3,Material.STRING,3)));
        R.add(sl("arrow","Arrow",Material.ARROW,4,2,"Weapons",0.5,Map.of(Material.FLINT,1,Material.STICK,1,Material.FEATHER,1)));

        // ARMOR - Leather
        R.add(s("leather_helmet","Leather Helmet",Material.LEATHER_HELMET,1,4,"Armor",10.0,Map.of(Material.LEATHER,5)));
        R.add(s("leather_chestplate","Leather Chestplate",Material.LEATHER_CHESTPLATE,1,5,"Armor",16.0,Map.of(Material.LEATHER,8)));
        R.add(s("leather_leggings","Leather Leggings",Material.LEATHER_LEGGINGS,1,5,"Armor",14.0,Map.of(Material.LEATHER,7)));
        R.add(s("leather_boots","Leather Boots",Material.LEATHER_BOOTS,1,4,"Armor",8.0,Map.of(Material.LEATHER,4)));
        // ARMOR - Chainmail
        R.add(s("chainmail_helmet","Chainmail Helmet",Material.CHAINMAIL_HELMET,1,5,"Armor",20.0,Map.of(Material.IRON_INGOT,5)));
        R.add(s("chainmail_chestplate","Chainmail Chestplate",Material.CHAINMAIL_CHESTPLATE,1,6,"Armor",32.0,Map.of(Material.IRON_INGOT,8)));
        R.add(s("chainmail_leggings","Chainmail Leggings",Material.CHAINMAIL_LEGGINGS,1,6,"Armor",28.0,Map.of(Material.IRON_INGOT,7)));
        R.add(s("chainmail_boots","Chainmail Boots",Material.CHAINMAIL_BOOTS,1,5,"Armor",18.0,Map.of(Material.IRON_INGOT,4)));
        // ARMOR - Iron
        R.add(s("iron_helmet","Iron Helmet",Material.IRON_HELMET,1,5,"Armor",28.0,Map.of(Material.IRON_INGOT,5)));
        R.add(s("iron_chestplate","Iron Chestplate",Material.IRON_CHESTPLATE,1,6,"Armor",45.0,Map.of(Material.IRON_INGOT,8)));
        R.add(s("iron_leggings","Iron Leggings",Material.IRON_LEGGINGS,1,6,"Armor",40.0,Map.of(Material.IRON_INGOT,7)));
        R.add(s("iron_boots","Iron Boots",Material.IRON_BOOTS,1,5,"Armor",22.0,Map.of(Material.IRON_INGOT,4)));
        // ARMOR - Gold
        R.add(s("golden_helmet","Golden Helmet",Material.GOLDEN_HELMET,1,5,"Armor",32.0,Map.of(Material.GOLD_INGOT,5)));
        R.add(s("golden_chestplate","Golden Chestplate",Material.GOLDEN_CHESTPLATE,1,6,"Armor",50.0,Map.of(Material.GOLD_INGOT,8)));
        R.add(s("golden_leggings","Golden Leggings",Material.GOLDEN_LEGGINGS,1,6,"Armor",45.0,Map.of(Material.GOLD_INGOT,7)));
        R.add(s("golden_boots","Golden Boots",Material.GOLDEN_BOOTS,1,5,"Armor",26.0,Map.of(Material.GOLD_INGOT,4)));
        // ARMOR - Diamond
        R.add(s("diamond_helmet","Diamond Helmet",Material.DIAMOND_HELMET,1,7,"Armor",210.0,Map.of(Material.DIAMOND,5)));
        R.add(s("diamond_chestplate","Diamond Chestplate",Material.DIAMOND_CHESTPLATE,1,8,"Armor",340.0,Map.of(Material.DIAMOND,8)));
        R.add(s("diamond_leggings","Diamond Leggings",Material.DIAMOND_LEGGINGS,1,8,"Armor",300.0,Map.of(Material.DIAMOND,7)));
        R.add(s("diamond_boots","Diamond Boots",Material.DIAMOND_BOOTS,1,7,"Armor",190.0,Map.of(Material.DIAMOND,4)));

        // BUILDING - Planks
        R.add(sl("oak_planks","Oak Planks",Material.OAK_PLANKS,4,1,"Building",0.2,Map.of(Material.OAK_LOG,1)));
        R.add(sl("spruce_planks","Spruce Planks",Material.SPRUCE_PLANKS,4,1,"Building",0.2,Map.of(Material.SPRUCE_LOG,1)));
        R.add(sl("birch_planks","Birch Planks",Material.BIRCH_PLANKS,4,1,"Building",0.2,Map.of(Material.BIRCH_LOG,1)));
        R.add(sl("jungle_planks","Jungle Planks",Material.JUNGLE_PLANKS,4,1,"Building",0.2,Map.of(Material.JUNGLE_LOG,1)));
        R.add(sl("acacia_planks","Acacia Planks",Material.ACACIA_PLANKS,4,1,"Building",0.2,Map.of(Material.ACACIA_LOG,1)));
        R.add(sl("dark_oak_planks","Dark Oak Planks",Material.DARK_OAK_PLANKS,4,1,"Building",0.2,Map.of(Material.DARK_OAK_LOG,1)));
        // BUILDING - Basic
        R.add(s("stick","Stick",Material.STICK,4,1,"Building",0.1,Map.of(Material.OAK_PLANKS,2)));
        R.add(s("crafting_table","Crafting Table",Material.CRAFTING_TABLE,1,1,"Building",0.5,Map.of(Material.OAK_PLANKS,4)));
        R.add(s("furnace","Furnace",Material.FURNACE,1,2,"Building",3.0,Map.of(Material.COBBLESTONE,8)));
        R.add(s("chest","Chest",Material.CHEST,1,1,"Building",2.0,Map.of(Material.OAK_PLANKS,8)));
        R.add(s("torch","Torch",Material.TORCH,4,1,"Building",0.1,Map.of(Material.COAL,1,Material.STICK,1)));
        R.add(s("torch_charcoal","Torch (Charcoal)",Material.TORCH,4,1,"Building",0.1,Map.of(Material.CHARCOAL,1,Material.STICK,1)));
        R.add(s("ladder","Ladder",Material.LADDER,3,1,"Building",0.3,Map.of(Material.STICK,7)));
        R.add(s("iron_bars","Iron Bars",Material.IRON_BARS,16,2,"Building",0.8,Map.of(Material.IRON_INGOT,6)));
        R.add(s("glowstone_block","Glowstone",Material.GLOWSTONE,1,2,"Building",8.0,Map.of(Material.GLOWSTONE_DUST,4)));
        R.add(s("snow_block","Snow Block",Material.SNOW_BLOCK,1,1,"Building",0.2,Map.of(Material.SNOWBALL,4)));
        R.add(s("clay_block","Clay Block",Material.CLAY,1,1,"Building",1.0,Map.of(Material.CLAY_BALL,4)));
        R.add(s("sandstone","Sandstone",Material.SANDSTONE,1,1,"Building",0.5,Map.of(Material.SAND,4)));
        R.add(s("red_sandstone","Red Sandstone",Material.RED_SANDSTONE,1,1,"Building",0.6,Map.of(Material.RED_SAND,4)));
        R.add(s("bricks","Bricks",Material.BRICKS,1,3,"Building",5.0,Map.of(Material.BRICK,4)));
        R.add(s("stone_bricks","Stone Bricks",Material.STONE_BRICKS,4,1,"Building",0.6,Map.of(Material.STONE,4)));
        R.add(s("nether_bricks","Nether Bricks",Material.NETHER_BRICKS,1,3,"Building",6.0,Map.of(Material.NETHER_BRICK,4)));
        R.add(s("quartz_block","Quartz Block",Material.QUARTZ_BLOCK,1,2,"Building",5.0,Map.of(Material.QUARTZ,4)));
        R.add(s("prismarine","Prismarine",Material.PRISMARINE,1,3,"Building",8.0,Map.of(Material.PRISMARINE_SHARD,4)));
        R.add(s("prismarine_bricks","Prismarine Bricks",Material.PRISMARINE_BRICKS,1,3,"Building",12.0,Map.of(Material.PRISMARINE_SHARD,9)));
        R.add(s("dark_prismarine","Dark Prismarine",Material.DARK_PRISMARINE,1,3,"Building",14.0,Map.of(Material.PRISMARINE_SHARD,8,Material.INK_SAC,1)));
        R.add(s("magma_block","Magma Block",Material.MAGMA_BLOCK,1,3,"Building",20.0,Map.of(Material.MAGMA_CREAM,4)));
        R.add(s("bone_block","Bone Block",Material.BONE_BLOCK,1,2,"Building",4.0,Map.of(Material.BONE_MEAL,9)));
        R.add(s("sea_lantern","Sea Lantern",Material.SEA_LANTERN,1,3,"Building",10.0,Map.of(Material.PRISMARINE_CRYSTALS,4,Material.PRISMARINE_SHARD,5)));
        R.add(s("lantern","Lantern",Material.LANTERN,1,2,"Building",3.0,Map.of(Material.IRON_NUGGET,8,Material.TORCH,1)));
        // BUILDING - Stairs (all wood types + stone)
        R.add(s("oak_stairs","Oak Stairs",Material.OAK_STAIRS,4,1,"Building",0.4,Map.of(Material.OAK_PLANKS,6)));
        R.add(s("spruce_stairs","Spruce Stairs",Material.SPRUCE_STAIRS,4,1,"Building",0.4,Map.of(Material.SPRUCE_PLANKS,6)));
        R.add(s("birch_stairs","Birch Stairs",Material.BIRCH_STAIRS,4,1,"Building",0.4,Map.of(Material.BIRCH_PLANKS,6)));
        R.add(s("jungle_stairs","Jungle Stairs",Material.JUNGLE_STAIRS,4,1,"Building",0.4,Map.of(Material.JUNGLE_PLANKS,6)));
        R.add(s("acacia_stairs","Acacia Stairs",Material.ACACIA_STAIRS,4,1,"Building",0.4,Map.of(Material.ACACIA_PLANKS,6)));
        R.add(s("dark_oak_stairs","Dark Oak Stairs",Material.DARK_OAK_STAIRS,4,1,"Building",0.4,Map.of(Material.DARK_OAK_PLANKS,6)));
        R.add(s("cobblestone_stairs","Cobblestone Stairs",Material.COBBLESTONE_STAIRS,4,1,"Building",0.4,Map.of(Material.COBBLESTONE,6)));
        R.add(s("brick_stairs","Brick Stairs",Material.BRICK_STAIRS,4,1,"Building",1.0,Map.of(Material.BRICKS,6)));
        R.add(s("stone_brick_stairs","Stone Brick Stairs",Material.STONE_BRICK_STAIRS,4,1,"Building",0.8,Map.of(Material.STONE_BRICKS,6)));
        R.add(s("nether_brick_stairs","Nether Brick Stairs",Material.NETHER_BRICK_STAIRS,4,1,"Building",1.5,Map.of(Material.NETHER_BRICKS,6)));
        R.add(s("sandstone_stairs","Sandstone Stairs",Material.SANDSTONE_STAIRS,4,1,"Building",0.8,Map.of(Material.SANDSTONE,6)));
        R.add(s("quartz_stairs","Quartz Stairs",Material.QUARTZ_STAIRS,4,1,"Building",5.0,Map.of(Material.QUARTZ_BLOCK,6)));
        // BUILDING - Slabs
        R.add(s("oak_slab","Oak Slab",Material.OAK_SLAB,6,1,"Building",0.2,Map.of(Material.OAK_PLANKS,3)));
        R.add(s("spruce_slab","Spruce Slab",Material.SPRUCE_SLAB,6,1,"Building",0.2,Map.of(Material.SPRUCE_PLANKS,3)));
        R.add(s("birch_slab","Birch Slab",Material.BIRCH_SLAB,6,1,"Building",0.2,Map.of(Material.BIRCH_PLANKS,3)));
        R.add(s("jungle_slab","Jungle Slab",Material.JUNGLE_SLAB,6,1,"Building",0.2,Map.of(Material.JUNGLE_PLANKS,3)));
        R.add(s("acacia_slab","Acacia Slab",Material.ACACIA_SLAB,6,1,"Building",0.2,Map.of(Material.ACACIA_PLANKS,3)));
        R.add(s("dark_oak_slab","Dark Oak Slab",Material.DARK_OAK_SLAB,6,1,"Building",0.2,Map.of(Material.DARK_OAK_PLANKS,3)));
        R.add(s("stone_slab","Stone Slab",Material.STONE_SLAB,6,1,"Building",0.2,Map.of(Material.STONE,3)));
        R.add(s("cobblestone_slab","Cobblestone Slab",Material.COBBLESTONE_SLAB,6,1,"Building",0.2,Map.of(Material.COBBLESTONE,3)));
        R.add(s("sandstone_slab","Sandstone Slab",Material.SANDSTONE_SLAB,6,1,"Building",0.3,Map.of(Material.SANDSTONE,3)));
        R.add(s("brick_slab","Brick Slab",Material.BRICK_SLAB,6,1,"Building",0.5,Map.of(Material.BRICKS,3)));
        R.add(s("stone_brick_slab","Stone Brick Slab",Material.STONE_BRICK_SLAB,6,1,"Building",0.4,Map.of(Material.STONE_BRICKS,3)));
        R.add(s("nether_brick_slab","Nether Brick Slab",Material.NETHER_BRICK_SLAB,6,1,"Building",0.8,Map.of(Material.NETHER_BRICKS,3)));
        R.add(s("quartz_slab","Quartz Slab",Material.QUARTZ_SLAB,6,1,"Building",2.5,Map.of(Material.QUARTZ_BLOCK,3)));
        // BUILDING - Walls
        R.add(s("cobblestone_wall","Cobblestone Wall",Material.COBBLESTONE_WALL,6,1,"Building",0.5,Map.of(Material.COBBLESTONE,6)));
        R.add(s("mossy_cobblestone_wall","Mossy Cobblestone Wall",Material.MOSSY_COBBLESTONE_WALL,6,1,"Building",0.6,Map.of(Material.MOSSY_COBBLESTONE,6)));
        // BUILDING - Fences
        R.add(s("oak_fence","Oak Fence",Material.OAK_FENCE,3,1,"Building",0.4,Map.of(Material.OAK_PLANKS,4,Material.STICK,2)));
        R.add(s("spruce_fence","Spruce Fence",Material.SPRUCE_FENCE,3,1,"Building",0.4,Map.of(Material.SPRUCE_PLANKS,4,Material.STICK,2)));
        R.add(s("birch_fence","Birch Fence",Material.BIRCH_FENCE,3,1,"Building",0.4,Map.of(Material.BIRCH_PLANKS,4,Material.STICK,2)));
        R.add(s("jungle_fence","Jungle Fence",Material.JUNGLE_FENCE,3,1,"Building",0.4,Map.of(Material.JUNGLE_PLANKS,4,Material.STICK,2)));
        R.add(s("acacia_fence","Acacia Fence",Material.ACACIA_FENCE,3,1,"Building",0.4,Map.of(Material.ACACIA_PLANKS,4,Material.STICK,2)));
        R.add(s("dark_oak_fence","Dark Oak Fence",Material.DARK_OAK_FENCE,3,1,"Building",0.4,Map.of(Material.DARK_OAK_PLANKS,4,Material.STICK,2)));
        R.add(s("nether_brick_fence","Nether Brick Fence",Material.NETHER_BRICK_FENCE,6,2,"Building",1.0,Map.of(Material.NETHER_BRICKS,4,Material.NETHER_BRICK,2)));
        // BUILDING - Fence Gates
        R.add(s("oak_fence_gate","Oak Fence Gate",Material.OAK_FENCE_GATE,1,1,"Building",1.0,Map.of(Material.OAK_PLANKS,2,Material.STICK,4)));
        R.add(s("spruce_fence_gate","Spruce Fence Gate",Material.SPRUCE_FENCE_GATE,1,1,"Building",1.0,Map.of(Material.SPRUCE_PLANKS,2,Material.STICK,4)));
        R.add(s("birch_fence_gate","Birch Fence Gate",Material.BIRCH_FENCE_GATE,1,1,"Building",1.0,Map.of(Material.BIRCH_PLANKS,2,Material.STICK,4)));
        R.add(s("jungle_fence_gate","Jungle Fence Gate",Material.JUNGLE_FENCE_GATE,1,1,"Building",1.0,Map.of(Material.JUNGLE_PLANKS,2,Material.STICK,4)));
        R.add(s("acacia_fence_gate","Acacia Fence Gate",Material.ACACIA_FENCE_GATE,1,1,"Building",1.0,Map.of(Material.ACACIA_PLANKS,2,Material.STICK,4)));
        R.add(s("dark_oak_fence_gate","Dark Oak Fence Gate",Material.DARK_OAK_FENCE_GATE,1,1,"Building",1.0,Map.of(Material.DARK_OAK_PLANKS,2,Material.STICK,4)));
        // BUILDING - Doors
        R.add(s("oak_door","Oak Door",Material.OAK_DOOR,3,2,"Building",1.5,Map.of(Material.OAK_PLANKS,6)));
        R.add(s("spruce_door","Spruce Door",Material.SPRUCE_DOOR,3,2,"Building",1.5,Map.of(Material.SPRUCE_PLANKS,6)));
        R.add(s("birch_door","Birch Door",Material.BIRCH_DOOR,3,2,"Building",1.5,Map.of(Material.BIRCH_PLANKS,6)));
        R.add(s("jungle_door","Jungle Door",Material.JUNGLE_DOOR,3,2,"Building",1.5,Map.of(Material.JUNGLE_PLANKS,6)));
        R.add(s("acacia_door","Acacia Door",Material.ACACIA_DOOR,3,2,"Building",1.5,Map.of(Material.ACACIA_PLANKS,6)));
        R.add(s("dark_oak_door","Dark Oak Door",Material.DARK_OAK_DOOR,3,2,"Building",1.5,Map.of(Material.DARK_OAK_PLANKS,6)));
        R.add(s("iron_door","Iron Door",Material.IRON_DOOR,3,2,"Building",8.0,Map.of(Material.IRON_INGOT,6)));
        R.add(s("oak_trapdoor","Oak Trapdoor",Material.OAK_TRAPDOOR,2,2,"Building",1.0,Map.of(Material.OAK_PLANKS,6)));
        R.add(s("iron_trapdoor","Iron Trapdoor",Material.IRON_TRAPDOOR,1,3,"Building",12.0,Map.of(Material.IRON_INGOT,4)));
        // BUILDING - Glass
        R.add(s("glass_pane","Glass Pane",Material.GLASS_PANE,16,2,"Building",0.3,Map.of(Material.GLASS,6)));
        // Stained Glass (all 16 colors)
        R.add(sl("white_stained_glass","White Stained Glass",Material.WHITE_STAINED_GLASS,8,2,"Building",1.0,Map.of(Material.GLASS,8,Material.WHITE_DYE,1)));
        R.add(sl("orange_stained_glass","Orange Stained Glass",Material.ORANGE_STAINED_GLASS,8,2,"Building",1.0,Map.of(Material.GLASS,8,Material.ORANGE_DYE,1)));
        R.add(sl("magenta_stained_glass","Magenta Stained Glass",Material.MAGENTA_STAINED_GLASS,8,2,"Building",1.0,Map.of(Material.GLASS,8,Material.MAGENTA_DYE,1)));
        R.add(sl("light_blue_stained_glass","Light Blue Stained Glass",Material.LIGHT_BLUE_STAINED_GLASS,8,2,"Building",1.0,Map.of(Material.GLASS,8,Material.LIGHT_BLUE_DYE,1)));
        R.add(sl("yellow_stained_glass","Yellow Stained Glass",Material.YELLOW_STAINED_GLASS,8,2,"Building",1.0,Map.of(Material.GLASS,8,Material.YELLOW_DYE,1)));
        R.add(sl("lime_stained_glass","Lime Stained Glass",Material.LIME_STAINED_GLASS,8,2,"Building",1.0,Map.of(Material.GLASS,8,Material.LIME_DYE,1)));
        R.add(sl("pink_stained_glass","Pink Stained Glass",Material.PINK_STAINED_GLASS,8,2,"Building",1.0,Map.of(Material.GLASS,8,Material.PINK_DYE,1)));
        R.add(sl("gray_stained_glass","Gray Stained Glass",Material.GRAY_STAINED_GLASS,8,2,"Building",1.0,Map.of(Material.GLASS,8,Material.GRAY_DYE,1)));
        R.add(sl("light_gray_stained_glass","Light Gray Stained Glass",Material.LIGHT_GRAY_STAINED_GLASS,8,2,"Building",1.0,Map.of(Material.GLASS,8,Material.LIGHT_GRAY_DYE,1)));
        R.add(sl("cyan_stained_glass","Cyan Stained Glass",Material.CYAN_STAINED_GLASS,8,2,"Building",1.0,Map.of(Material.GLASS,8,Material.CYAN_DYE,1)));
        R.add(sl("purple_stained_glass","Purple Stained Glass",Material.PURPLE_STAINED_GLASS,8,2,"Building",1.0,Map.of(Material.GLASS,8,Material.PURPLE_DYE,1)));
        R.add(sl("blue_stained_glass","Blue Stained Glass",Material.BLUE_STAINED_GLASS,8,2,"Building",1.0,Map.of(Material.GLASS,8,Material.BLUE_DYE,1)));
        R.add(sl("brown_stained_glass","Brown Stained Glass",Material.BROWN_STAINED_GLASS,8,2,"Building",1.0,Map.of(Material.GLASS,8,Material.BROWN_DYE,1)));
        R.add(sl("green_stained_glass","Green Stained Glass",Material.GREEN_STAINED_GLASS,8,2,"Building",1.0,Map.of(Material.GLASS,8,Material.GREEN_DYE,1)));
        R.add(sl("red_stained_glass","Red Stained Glass",Material.RED_STAINED_GLASS,8,2,"Building",1.0,Map.of(Material.GLASS,8,Material.RED_DYE,1)));
        R.add(sl("black_stained_glass","Black Stained Glass",Material.BLACK_STAINED_GLASS,8,2,"Building",1.0,Map.of(Material.GLASS,8,Material.BLACK_DYE,1)));
        // Stained Glass Panes (all 16 colors)
        R.add(s("white_stained_pane","White Glass Pane",Material.WHITE_STAINED_GLASS_PANE,16,2,"Building",0.4,Map.of(Material.WHITE_STAINED_GLASS,6)));
        R.add(s("orange_stained_pane","Orange Glass Pane",Material.ORANGE_STAINED_GLASS_PANE,16,2,"Building",0.4,Map.of(Material.ORANGE_STAINED_GLASS,6)));
        R.add(s("magenta_stained_pane","Magenta Glass Pane",Material.MAGENTA_STAINED_GLASS_PANE,16,2,"Building",0.4,Map.of(Material.MAGENTA_STAINED_GLASS,6)));
        R.add(s("light_blue_stained_pane","Light Blue Glass Pane",Material.LIGHT_BLUE_STAINED_GLASS_PANE,16,2,"Building",0.4,Map.of(Material.LIGHT_BLUE_STAINED_GLASS,6)));
        R.add(s("yellow_stained_pane","Yellow Glass Pane",Material.YELLOW_STAINED_GLASS_PANE,16,2,"Building",0.4,Map.of(Material.YELLOW_STAINED_GLASS,6)));
        R.add(s("lime_stained_pane","Lime Glass Pane",Material.LIME_STAINED_GLASS_PANE,16,2,"Building",0.4,Map.of(Material.LIME_STAINED_GLASS,6)));
        R.add(s("pink_stained_pane","Pink Glass Pane",Material.PINK_STAINED_GLASS_PANE,16,2,"Building",0.4,Map.of(Material.PINK_STAINED_GLASS,6)));
        R.add(s("gray_stained_pane","Gray Glass Pane",Material.GRAY_STAINED_GLASS_PANE,16,2,"Building",0.4,Map.of(Material.GRAY_STAINED_GLASS,6)));
        R.add(s("light_gray_stained_pane","Light Gray Glass Pane",Material.LIGHT_GRAY_STAINED_GLASS_PANE,16,2,"Building",0.4,Map.of(Material.LIGHT_GRAY_STAINED_GLASS,6)));
        R.add(s("cyan_stained_pane","Cyan Glass Pane",Material.CYAN_STAINED_GLASS_PANE,16,2,"Building",0.4,Map.of(Material.CYAN_STAINED_GLASS,6)));
        R.add(s("purple_stained_pane","Purple Glass Pane",Material.PURPLE_STAINED_GLASS_PANE,16,2,"Building",0.4,Map.of(Material.PURPLE_STAINED_GLASS,6)));
        R.add(s("blue_stained_pane","Blue Glass Pane",Material.BLUE_STAINED_GLASS_PANE,16,2,"Building",0.4,Map.of(Material.BLUE_STAINED_GLASS,6)));
        R.add(s("brown_stained_pane","Brown Glass Pane",Material.BROWN_STAINED_GLASS_PANE,16,2,"Building",0.4,Map.of(Material.BROWN_STAINED_GLASS,6)));
        R.add(s("green_stained_pane","Green Glass Pane",Material.GREEN_STAINED_GLASS_PANE,16,2,"Building",0.4,Map.of(Material.GREEN_STAINED_GLASS,6)));
        R.add(s("red_stained_pane","Red Glass Pane",Material.RED_STAINED_GLASS_PANE,16,2,"Building",0.4,Map.of(Material.RED_STAINED_GLASS,6)));
        R.add(s("black_stained_pane","Black Glass Pane",Material.BLACK_STAINED_GLASS_PANE,16,2,"Building",0.4,Map.of(Material.BLACK_STAINED_GLASS,6)));
        // Terracotta (all 16 colors)
        R.add(sl("white_terracotta","White Terracotta",Material.WHITE_TERRACOTTA,8,2,"Building",1.5,Map.of(Material.TERRACOTTA,8,Material.WHITE_DYE,1)));
        R.add(sl("orange_terracotta","Orange Terracotta",Material.ORANGE_TERRACOTTA,8,2,"Building",1.5,Map.of(Material.TERRACOTTA,8,Material.ORANGE_DYE,1)));
        R.add(sl("magenta_terracotta","Magenta Terracotta",Material.MAGENTA_TERRACOTTA,8,2,"Building",1.5,Map.of(Material.TERRACOTTA,8,Material.MAGENTA_DYE,1)));
        R.add(sl("light_blue_terracotta","Light Blue Terracotta",Material.LIGHT_BLUE_TERRACOTTA,8,2,"Building",1.5,Map.of(Material.TERRACOTTA,8,Material.LIGHT_BLUE_DYE,1)));
        R.add(sl("yellow_terracotta","Yellow Terracotta",Material.YELLOW_TERRACOTTA,8,2,"Building",1.5,Map.of(Material.TERRACOTTA,8,Material.YELLOW_DYE,1)));
        R.add(sl("lime_terracotta","Lime Terracotta",Material.LIME_TERRACOTTA,8,2,"Building",1.5,Map.of(Material.TERRACOTTA,8,Material.LIME_DYE,1)));
        R.add(sl("pink_terracotta","Pink Terracotta",Material.PINK_TERRACOTTA,8,2,"Building",1.5,Map.of(Material.TERRACOTTA,8,Material.PINK_DYE,1)));
        R.add(sl("gray_terracotta","Gray Terracotta",Material.GRAY_TERRACOTTA,8,2,"Building",1.5,Map.of(Material.TERRACOTTA,8,Material.GRAY_DYE,1)));
        R.add(sl("light_gray_terracotta","Light Gray Terracotta",Material.LIGHT_GRAY_TERRACOTTA,8,2,"Building",1.5,Map.of(Material.TERRACOTTA,8,Material.LIGHT_GRAY_DYE,1)));
        R.add(sl("cyan_terracotta","Cyan Terracotta",Material.CYAN_TERRACOTTA,8,2,"Building",1.5,Map.of(Material.TERRACOTTA,8,Material.CYAN_DYE,1)));
        R.add(sl("purple_terracotta","Purple Terracotta",Material.PURPLE_TERRACOTTA,8,2,"Building",1.5,Map.of(Material.TERRACOTTA,8,Material.PURPLE_DYE,1)));
        R.add(sl("blue_terracotta","Blue Terracotta",Material.BLUE_TERRACOTTA,8,2,"Building",1.5,Map.of(Material.TERRACOTTA,8,Material.BLUE_DYE,1)));
        R.add(sl("brown_terracotta","Brown Terracotta",Material.BROWN_TERRACOTTA,8,2,"Building",1.5,Map.of(Material.TERRACOTTA,8,Material.BROWN_DYE,1)));
        R.add(sl("green_terracotta","Green Terracotta",Material.GREEN_TERRACOTTA,8,2,"Building",1.5,Map.of(Material.TERRACOTTA,8,Material.GREEN_DYE,1)));
        R.add(sl("red_terracotta","Red Terracotta",Material.RED_TERRACOTTA,8,2,"Building",1.5,Map.of(Material.TERRACOTTA,8,Material.RED_DYE,1)));
        R.add(sl("black_terracotta","Black Terracotta",Material.BLACK_TERRACOTTA,8,2,"Building",1.5,Map.of(Material.TERRACOTTA,8,Material.BLACK_DYE,1)));
        // Wool (all 16 colors)
        R.add(s("white_wool","White Wool",Material.WHITE_WOOL,4,1,"Building",1.0,Map.of(Material.STRING,4)));
        R.add(sl("orange_wool","Orange Wool",Material.ORANGE_WOOL,1,1,"Building",1.5,Map.of(Material.WHITE_WOOL,1,Material.ORANGE_DYE,1)));
        R.add(sl("magenta_wool","Magenta Wool",Material.MAGENTA_WOOL,1,1,"Building",1.5,Map.of(Material.WHITE_WOOL,1,Material.MAGENTA_DYE,1)));
        R.add(sl("light_blue_wool","Light Blue Wool",Material.LIGHT_BLUE_WOOL,1,1,"Building",1.5,Map.of(Material.WHITE_WOOL,1,Material.LIGHT_BLUE_DYE,1)));
        R.add(sl("yellow_wool","Yellow Wool",Material.YELLOW_WOOL,1,1,"Building",1.5,Map.of(Material.WHITE_WOOL,1,Material.YELLOW_DYE,1)));
        R.add(sl("lime_wool","Lime Wool",Material.LIME_WOOL,1,1,"Building",1.5,Map.of(Material.WHITE_WOOL,1,Material.LIME_DYE,1)));
        R.add(sl("pink_wool","Pink Wool",Material.PINK_WOOL,1,1,"Building",1.5,Map.of(Material.WHITE_WOOL,1,Material.PINK_DYE,1)));
        R.add(sl("gray_wool","Gray Wool",Material.GRAY_WOOL,1,1,"Building",1.5,Map.of(Material.WHITE_WOOL,1,Material.GRAY_DYE,1)));
        R.add(sl("light_gray_wool","Light Gray Wool",Material.LIGHT_GRAY_WOOL,1,1,"Building",1.5,Map.of(Material.WHITE_WOOL,1,Material.LIGHT_GRAY_DYE,1)));
        R.add(sl("cyan_wool","Cyan Wool",Material.CYAN_WOOL,1,1,"Building",1.5,Map.of(Material.WHITE_WOOL,1,Material.CYAN_DYE,1)));
        R.add(sl("purple_wool","Purple Wool",Material.PURPLE_WOOL,1,1,"Building",1.5,Map.of(Material.WHITE_WOOL,1,Material.PURPLE_DYE,1)));
        R.add(sl("blue_wool","Blue Wool",Material.BLUE_WOOL,1,1,"Building",1.5,Map.of(Material.WHITE_WOOL,1,Material.BLUE_DYE,1)));
        R.add(sl("brown_wool","Brown Wool",Material.BROWN_WOOL,1,1,"Building",1.5,Map.of(Material.WHITE_WOOL,1,Material.BROWN_DYE,1)));
        R.add(sl("green_wool","Green Wool",Material.GREEN_WOOL,1,1,"Building",1.5,Map.of(Material.WHITE_WOOL,1,Material.GREEN_DYE,1)));
        R.add(sl("red_wool","Red Wool",Material.RED_WOOL,1,1,"Building",1.5,Map.of(Material.WHITE_WOOL,1,Material.RED_DYE,1)));
        R.add(sl("black_wool","Black Wool",Material.BLACK_WOOL,1,1,"Building",1.5,Map.of(Material.WHITE_WOOL,1,Material.BLACK_DYE,1)));
        // Carpets (all 16 colors)
        R.add(s("white_carpet","White Carpet",Material.WHITE_CARPET,3,1,"Building",0.5,Map.of(Material.WHITE_WOOL,2)));
        R.add(s("orange_carpet","Orange Carpet",Material.ORANGE_CARPET,3,1,"Building",0.5,Map.of(Material.ORANGE_WOOL,2)));
        R.add(s("magenta_carpet","Magenta Carpet",Material.MAGENTA_CARPET,3,1,"Building",0.5,Map.of(Material.MAGENTA_WOOL,2)));
        R.add(s("light_blue_carpet","Light Blue Carpet",Material.LIGHT_BLUE_CARPET,3,1,"Building",0.5,Map.of(Material.LIGHT_BLUE_WOOL,2)));
        R.add(s("yellow_carpet","Yellow Carpet",Material.YELLOW_CARPET,3,1,"Building",0.5,Map.of(Material.YELLOW_WOOL,2)));
        R.add(s("lime_carpet","Lime Carpet",Material.LIME_CARPET,3,1,"Building",0.5,Map.of(Material.LIME_WOOL,2)));
        R.add(s("pink_carpet","Pink Carpet",Material.PINK_CARPET,3,1,"Building",0.5,Map.of(Material.PINK_WOOL,2)));
        R.add(s("gray_carpet","Gray Carpet",Material.GRAY_CARPET,3,1,"Building",0.5,Map.of(Material.GRAY_WOOL,2)));
        R.add(s("light_gray_carpet","Light Gray Carpet",Material.LIGHT_GRAY_CARPET,3,1,"Building",0.5,Map.of(Material.LIGHT_GRAY_WOOL,2)));
        R.add(s("cyan_carpet","Cyan Carpet",Material.CYAN_CARPET,3,1,"Building",0.5,Map.of(Material.CYAN_WOOL,2)));
        R.add(s("purple_carpet","Purple Carpet",Material.PURPLE_CARPET,3,1,"Building",0.5,Map.of(Material.PURPLE_WOOL,2)));
        R.add(s("blue_carpet","Blue Carpet",Material.BLUE_CARPET,3,1,"Building",0.5,Map.of(Material.BLUE_WOOL,2)));
        R.add(s("brown_carpet","Brown Carpet",Material.BROWN_CARPET,3,1,"Building",0.5,Map.of(Material.BROWN_WOOL,2)));
        R.add(s("green_carpet","Green Carpet",Material.GREEN_CARPET,3,1,"Building",0.5,Map.of(Material.GREEN_WOOL,2)));
        R.add(s("red_carpet","Red Carpet",Material.RED_CARPET,3,1,"Building",0.5,Map.of(Material.RED_WOOL,2)));
        R.add(s("black_carpet","Black Carpet",Material.BLACK_CARPET,3,1,"Building",0.5,Map.of(Material.BLACK_WOOL,2)));
        // Beds (all 16 colors)
        R.add(s("white_bed","White Bed",Material.WHITE_BED,1,3,"Building",5.0,Map.of(Material.WHITE_WOOL,3,Material.OAK_PLANKS,3)));
        R.add(s("orange_bed","Orange Bed",Material.ORANGE_BED,1,3,"Building",5.0,Map.of(Material.ORANGE_WOOL,3,Material.OAK_PLANKS,3)));
        R.add(s("magenta_bed","Magenta Bed",Material.MAGENTA_BED,1,3,"Building",5.0,Map.of(Material.MAGENTA_WOOL,3,Material.OAK_PLANKS,3)));
        R.add(s("light_blue_bed","Light Blue Bed",Material.LIGHT_BLUE_BED,1,3,"Building",5.0,Map.of(Material.LIGHT_BLUE_WOOL,3,Material.OAK_PLANKS,3)));
        R.add(s("yellow_bed","Yellow Bed",Material.YELLOW_BED,1,3,"Building",5.0,Map.of(Material.YELLOW_WOOL,3,Material.OAK_PLANKS,3)));
        R.add(s("lime_bed","Lime Bed",Material.LIME_BED,1,3,"Building",5.0,Map.of(Material.LIME_WOOL,3,Material.OAK_PLANKS,3)));
        R.add(s("pink_bed","Pink Bed",Material.PINK_BED,1,3,"Building",5.0,Map.of(Material.PINK_WOOL,3,Material.OAK_PLANKS,3)));
        R.add(s("gray_bed","Gray Bed",Material.GRAY_BED,1,3,"Building",5.0,Map.of(Material.GRAY_WOOL,3,Material.OAK_PLANKS,3)));
        R.add(s("light_gray_bed","Light Gray Bed",Material.LIGHT_GRAY_BED,1,3,"Building",5.0,Map.of(Material.LIGHT_GRAY_WOOL,3,Material.OAK_PLANKS,3)));
        R.add(s("cyan_bed","Cyan Bed",Material.CYAN_BED,1,3,"Building",5.0,Map.of(Material.CYAN_WOOL,3,Material.OAK_PLANKS,3)));
        R.add(s("purple_bed","Purple Bed",Material.PURPLE_BED,1,3,"Building",5.0,Map.of(Material.PURPLE_WOOL,3,Material.OAK_PLANKS,3)));
        R.add(s("blue_bed","Blue Bed",Material.BLUE_BED,1,3,"Building",5.0,Map.of(Material.BLUE_WOOL,3,Material.OAK_PLANKS,3)));
        R.add(s("brown_bed","Brown Bed",Material.BROWN_BED,1,3,"Building",5.0,Map.of(Material.BROWN_WOOL,3,Material.OAK_PLANKS,3)));
        R.add(s("green_bed","Green Bed",Material.GREEN_BED,1,3,"Building",5.0,Map.of(Material.GREEN_WOOL,3,Material.OAK_PLANKS,3)));
        R.add(s("red_bed","Red Bed",Material.RED_BED,1,3,"Building",5.0,Map.of(Material.RED_WOOL,3,Material.OAK_PLANKS,3)));
        R.add(s("black_bed","Black Bed",Material.BLACK_BED,1,3,"Building",5.0,Map.of(Material.BLACK_WOOL,3,Material.OAK_PLANKS,3)));
        // Banners (all 16 colors)
        R.add(s("white_banner","White Banner",Material.WHITE_BANNER,1,2,"Decorations",3.0,Map.of(Material.WHITE_WOOL,6,Material.STICK,1)));
        R.add(s("orange_banner","Orange Banner",Material.ORANGE_BANNER,1,2,"Decorations",3.0,Map.of(Material.ORANGE_WOOL,6,Material.STICK,1)));
        R.add(s("magenta_banner","Magenta Banner",Material.MAGENTA_BANNER,1,2,"Decorations",3.0,Map.of(Material.MAGENTA_WOOL,6,Material.STICK,1)));
        R.add(s("light_blue_banner","Light Blue Banner",Material.LIGHT_BLUE_BANNER,1,2,"Decorations",3.0,Map.of(Material.LIGHT_BLUE_WOOL,6,Material.STICK,1)));
        R.add(s("yellow_banner","Yellow Banner",Material.YELLOW_BANNER,1,2,"Decorations",3.0,Map.of(Material.YELLOW_WOOL,6,Material.STICK,1)));
        R.add(s("lime_banner","Lime Banner",Material.LIME_BANNER,1,2,"Decorations",3.0,Map.of(Material.LIME_WOOL,6,Material.STICK,1)));
        R.add(s("pink_banner","Pink Banner",Material.PINK_BANNER,1,2,"Decorations",3.0,Map.of(Material.PINK_WOOL,6,Material.STICK,1)));
        R.add(s("gray_banner","Gray Banner",Material.GRAY_BANNER,1,2,"Decorations",3.0,Map.of(Material.GRAY_WOOL,6,Material.STICK,1)));
        R.add(s("light_gray_banner","Light Gray Banner",Material.LIGHT_GRAY_BANNER,1,2,"Decorations",3.0,Map.of(Material.LIGHT_GRAY_WOOL,6,Material.STICK,1)));
        R.add(s("cyan_banner","Cyan Banner",Material.CYAN_BANNER,1,2,"Decorations",3.0,Map.of(Material.CYAN_WOOL,6,Material.STICK,1)));
        R.add(s("purple_banner","Purple Banner",Material.PURPLE_BANNER,1,2,"Decorations",3.0,Map.of(Material.PURPLE_WOOL,6,Material.STICK,1)));
        R.add(s("blue_banner","Blue Banner",Material.BLUE_BANNER,1,2,"Decorations",3.0,Map.of(Material.BLUE_WOOL,6,Material.STICK,1)));
        R.add(s("brown_banner","Brown Banner",Material.BROWN_BANNER,1,2,"Decorations",3.0,Map.of(Material.BROWN_WOOL,6,Material.STICK,1)));
        R.add(s("green_banner","Green Banner",Material.GREEN_BANNER,1,2,"Decorations",3.0,Map.of(Material.GREEN_WOOL,6,Material.STICK,1)));
        R.add(s("red_banner","Red Banner",Material.RED_BANNER,1,2,"Decorations",3.0,Map.of(Material.RED_WOOL,6,Material.STICK,1)));
        R.add(s("black_banner","Black Banner",Material.BLACK_BANNER,1,2,"Decorations",3.0,Map.of(Material.BLACK_WOOL,6,Material.STICK,1)));
        // FOOD
        R.add(s("bread","Bread",Material.BREAD,1,2,"Food",1.5,Map.of(Material.WHEAT,3)));
        R.add(sl("cookie","Cookie",Material.COOKIE,8,2,"Food",0.5,Map.of(Material.WHEAT,2,Material.COCOA_BEANS,1)));
        R.add(sl("cake","Cake",Material.CAKE,1,5,"Food",8.0,Map.of(Material.MILK_BUCKET,3,Material.SUGAR,2,Material.EGG,1,Material.WHEAT,3)));
        R.add(sl("pumpkin_pie","Pumpkin Pie",Material.PUMPKIN_PIE,1,3,"Food",4.0,Map.of(Material.PUMPKIN,1,Material.SUGAR,1,Material.EGG,1)));
        R.add(sl("golden_apple","Golden Apple",Material.GOLDEN_APPLE,1,5,"Food",50.0,Map.of(Material.APPLE,1,Material.GOLD_INGOT,8)));
        R.add(sl("golden_carrot","Golden Carrot",Material.GOLDEN_CARROT,1,4,"Food",12.0,Map.of(Material.CARROT,1,Material.GOLD_NUGGET,8)));
        R.add(sl("mushroom_stew","Mushroom Stew",Material.MUSHROOM_STEW,1,2,"Food",2.0,Map.of(Material.RED_MUSHROOM,1,Material.BROWN_MUSHROOM,1,Material.BOWL,1)));
        R.add(sl("rabbit_stew","Rabbit Stew",Material.RABBIT_STEW,1,3,"Food",5.0,Map.of(Material.RABBIT,1,Material.BAKED_POTATO,1,Material.CARROT,1,Material.BROWN_MUSHROOM,1,Material.BOWL,1)));
        R.add(sl("beetroot_soup","Beetroot Soup",Material.BEETROOT_SOUP,1,2,"Food",2.0,Map.of(Material.BEETROOT,6,Material.BOWL,1)));
        R.add(s("bowl","Bowl",Material.BOWL,4,1,"Food",0.3,Map.of(Material.OAK_PLANKS,3)));
        R.add(sl("sugar","Sugar",Material.SUGAR,1,1,"Food",0.3,Map.of(Material.SUGAR_CANE,1)));
        // REDSTONE
        R.add(s("piston","Piston",Material.PISTON,1,4,"Redstone",8.0,Map.of(Material.OAK_PLANKS,3,Material.COBBLESTONE,4,Material.IRON_INGOT,1,Material.REDSTONE,1)));
        R.add(sl("sticky_piston","Sticky Piston",Material.STICKY_PISTON,1,5,"Redstone",12.0,Map.of(Material.PISTON,1,Material.SLIME_BALL,1)));
        R.add(s("dispenser","Dispenser",Material.DISPENSER,1,5,"Redstone",15.0,Map.of(Material.COBBLESTONE,7,Material.BOW,1,Material.REDSTONE,1)));
        R.add(s("dropper","Dropper",Material.DROPPER,1,4,"Redstone",8.0,Map.of(Material.COBBLESTONE,7,Material.REDSTONE,1)));
        R.add(s("hopper","Hopper",Material.HOPPER,1,5,"Redstone",18.0,Map.of(Material.IRON_INGOT,5,Material.CHEST,1)));
        R.add(s("observer","Observer",Material.OBSERVER,1,5,"Redstone",15.0,Map.of(Material.COBBLESTONE,6,Material.REDSTONE,2,Material.QUARTZ,1)));
        R.add(s("comparator","Redstone Comparator",Material.COMPARATOR,1,5,"Redstone",12.0,Map.of(Material.STONE,3,Material.REDSTONE_TORCH,3,Material.QUARTZ,1)));
        R.add(s("repeater","Redstone Repeater",Material.REPEATER,1,3,"Redstone",5.0,Map.of(Material.STONE,3,Material.REDSTONE_TORCH,2,Material.REDSTONE,1)));
        R.add(s("redstone_torch","Redstone Torch",Material.REDSTONE_TORCH,1,1,"Redstone",1.0,Map.of(Material.REDSTONE,1,Material.STICK,1)));
        R.add(s("redstone_lamp","Redstone Lamp",Material.REDSTONE_LAMP,1,4,"Redstone",10.0,Map.of(Material.GLOWSTONE,1,Material.REDSTONE,4)));
        R.add(s("lever","Lever",Material.LEVER,1,1,"Redstone",0.5,Map.of(Material.COBBLESTONE,1,Material.STICK,1)));
        R.add(s("oak_button","Oak Button",Material.OAK_BUTTON,1,1,"Redstone",0.3,Map.of(Material.OAK_PLANKS,1)));
        R.add(s("stone_button","Stone Button",Material.STONE_BUTTON,1,1,"Redstone",0.5,Map.of(Material.STONE,1)));
        R.add(s("oak_pressure_plate","Oak Pressure Plate",Material.OAK_PRESSURE_PLATE,1,1,"Redstone",0.5,Map.of(Material.OAK_PLANKS,2)));
        R.add(s("stone_pressure_plate","Stone Pressure Plate",Material.STONE_PRESSURE_PLATE,1,1,"Redstone",0.8,Map.of(Material.STONE,2)));
        R.add(s("gold_pressure_plate","Gold Pressure Plate",Material.LIGHT_WEIGHTED_PRESSURE_PLATE,1,2,"Redstone",8.0,Map.of(Material.GOLD_INGOT,2)));
        R.add(s("iron_pressure_plate","Iron Pressure Plate",Material.HEAVY_WEIGHTED_PRESSURE_PLATE,1,2,"Redstone",8.0,Map.of(Material.IRON_INGOT,2)));
        R.add(s("tripwire_hook","Tripwire Hook",Material.TRIPWIRE_HOOK,2,2,"Redstone",3.0,Map.of(Material.IRON_INGOT,1,Material.STICK,1,Material.OAK_PLANKS,1)));
        R.add(s("tnt","TNT",Material.TNT,1,3,"Redstone",6.0,Map.of(Material.GUNPOWDER,5,Material.SAND,4)));
        R.add(s("note_block","Note Block",Material.NOTE_BLOCK,1,3,"Redstone",4.0,Map.of(Material.OAK_PLANKS,8,Material.REDSTONE,1)));
        R.add(s("jukebox","Jukebox",Material.JUKEBOX,1,5,"Redstone",15.0,Map.of(Material.OAK_PLANKS,8,Material.DIAMOND,1)));
        R.add(s("daylight_detector","Daylight Detector",Material.DAYLIGHT_DETECTOR,1,5,"Redstone",12.0,Map.of(Material.GLASS,3,Material.QUARTZ,3,Material.OAK_SLAB,3)));
        R.add(s("trapped_chest","Trapped Chest",Material.TRAPPED_CHEST,1,3,"Redstone",8.0,Map.of(Material.CHEST,1,Material.TRIPWIRE_HOOK,1)));
        // STORAGE & MISC
        R.add(s("barrel","Barrel",Material.BARREL,1,3,"Storage",5.0,Map.of(Material.OAK_PLANKS,6,Material.OAK_SLAB,2)));
        R.add(s("ender_chest","Ender Chest",Material.ENDER_CHEST,1,8,"Storage",80.0,Map.of(Material.OBSIDIAN,8,Material.ENDER_EYE,1)));
        R.add(s("anvil","Anvil",Material.ANVIL,1,8,"Storage",90.0,Map.of(Material.IRON_BLOCK,3,Material.IRON_INGOT,4)));
        R.add(s("enchanting_table","Enchanting Table",Material.ENCHANTING_TABLE,1,8,"Magic",200.0,Map.of(Material.DIAMOND,2,Material.OBSIDIAN,4,Material.BOOK,1)));
        R.add(s("brewing_stand","Brewing Stand",Material.BREWING_STAND,1,6,"Magic",30.0,Map.of(Material.COBBLESTONE,3,Material.BLAZE_ROD,1)));
        R.add(s("cauldron","Cauldron",Material.CAULDRON,1,5,"Storage",15.0,Map.of(Material.IRON_INGOT,7)));
        // TRANSPORTATION
        R.add(s("minecart","Minecart",Material.MINECART,1,4,"Transport",20.0,Map.of(Material.IRON_INGOT,5)));
        R.add(sl("chest_minecart","Chest Minecart",Material.CHEST_MINECART,1,5,"Transport",25.0,Map.of(Material.MINECART,1,Material.CHEST,1)));
        R.add(sl("furnace_minecart","Furnace Minecart",Material.FURNACE_MINECART,1,5,"Transport",28.0,Map.of(Material.MINECART,1,Material.FURNACE,1)));
        R.add(sl("tnt_minecart","TNT Minecart",Material.TNT_MINECART,1,5,"Transport",25.0,Map.of(Material.MINECART,1,Material.TNT,1)));
        R.add(sl("hopper_minecart","Hopper Minecart",Material.HOPPER_MINECART,1,5,"Transport",30.0,Map.of(Material.MINECART,1,Material.HOPPER,1)));
        R.add(s("rail","Rail",Material.RAIL,16,2,"Transport",1.5,Map.of(Material.IRON_INGOT,6,Material.STICK,1)));
        R.add(s("powered_rail","Powered Rail",Material.POWERED_RAIL,6,3,"Transport",8.0,Map.of(Material.GOLD_INGOT,6,Material.STICK,1,Material.REDSTONE,1)));
        R.add(s("detector_rail","Detector Rail",Material.DETECTOR_RAIL,6,3,"Transport",6.0,Map.of(Material.IRON_INGOT,6,Material.STONE_PRESSURE_PLATE,1,Material.REDSTONE,1)));
        R.add(s("activator_rail","Activator Rail",Material.ACTIVATOR_RAIL,6,3,"Transport",6.0,Map.of(Material.IRON_INGOT,6,Material.STICK,2,Material.REDSTONE_TORCH,2)));
        R.add(s("oak_boat","Oak Boat",Material.OAK_BOAT,1,3,"Transport",5.0,Map.of(Material.OAK_PLANKS,5)));
        R.add(s("spruce_boat","Spruce Boat",Material.SPRUCE_BOAT,1,3,"Transport",5.0,Map.of(Material.SPRUCE_PLANKS,5)));
        R.add(s("birch_boat","Birch Boat",Material.BIRCH_BOAT,1,3,"Transport",5.0,Map.of(Material.BIRCH_PLANKS,5)));
        R.add(s("jungle_boat","Jungle Boat",Material.JUNGLE_BOAT,1,3,"Transport",5.0,Map.of(Material.JUNGLE_PLANKS,5)));
        R.add(s("acacia_boat","Acacia Boat",Material.ACACIA_BOAT,1,3,"Transport",5.0,Map.of(Material.ACACIA_PLANKS,5)));
        R.add(s("dark_oak_boat","Dark Oak Boat",Material.DARK_OAK_BOAT,1,3,"Transport",5.0,Map.of(Material.DARK_OAK_PLANKS,5)));
        // DECORATIONS
        R.add(s("painting","Painting",Material.PAINTING,1,2,"Decorations",2.0,Map.of(Material.STICK,8,Material.WHITE_WOOL,1)));
        R.add(s("item_frame","Item Frame",Material.ITEM_FRAME,1,2,"Decorations",4.0,Map.of(Material.STICK,8,Material.LEATHER,1)));
        R.add(s("flower_pot","Flower Pot",Material.FLOWER_POT,1,2,"Decorations",2.0,Map.of(Material.BRICK,3)));
        R.add(s("armor_stand","Armor Stand",Material.ARMOR_STAND,1,3,"Decorations",5.0,Map.of(Material.STICK,6,Material.STONE_SLAB,1)));
        R.add(s("oak_sign","Oak Sign",Material.OAK_SIGN,3,1,"Decorations",0.5,Map.of(Material.OAK_PLANKS,6,Material.STICK,1)));
        R.add(s("spruce_sign","Spruce Sign",Material.SPRUCE_SIGN,3,1,"Decorations",0.5,Map.of(Material.SPRUCE_PLANKS,6,Material.STICK,1)));
        R.add(s("birch_sign","Birch Sign",Material.BIRCH_SIGN,3,1,"Decorations",0.5,Map.of(Material.BIRCH_PLANKS,6,Material.STICK,1)));
        R.add(s("jungle_sign","Jungle Sign",Material.JUNGLE_SIGN,3,1,"Decorations",0.5,Map.of(Material.JUNGLE_PLANKS,6,Material.STICK,1)));
        R.add(s("acacia_sign","Acacia Sign",Material.ACACIA_SIGN,3,1,"Decorations",0.5,Map.of(Material.ACACIA_PLANKS,6,Material.STICK,1)));
        R.add(s("dark_oak_sign","Dark Oak Sign",Material.DARK_OAK_SIGN,3,1,"Decorations",0.5,Map.of(Material.DARK_OAK_PLANKS,6,Material.STICK,1)));
        // METALS & INGOTS
        R.add(sl("gold_nugget_from_ingot","Gold Nugget",Material.GOLD_NUGGET,9,1,"Metals",0.6,Map.of(Material.GOLD_INGOT,1)));
        R.add(s("gold_ingot_from_nuggets","Gold Ingot (Nuggets)",Material.GOLD_INGOT,1,2,"Metals",5.0,Map.of(Material.GOLD_NUGGET,9)));
        R.add(sl("iron_nugget_from_ingot","Iron Nugget",Material.IRON_NUGGET,9,1,"Metals",0.4,Map.of(Material.IRON_INGOT,1)));
        R.add(s("iron_ingot_from_nuggets","Iron Ingot (Nuggets)",Material.IRON_INGOT,1,2,"Metals",3.5,Map.of(Material.IRON_NUGGET,9)));
        R.add(s("iron_block","Iron Block",Material.IRON_BLOCK,1,3,"Metals",32.0,Map.of(Material.IRON_INGOT,9)));
        R.add(s("gold_block","Gold Block",Material.GOLD_BLOCK,1,3,"Metals",48.0,Map.of(Material.GOLD_INGOT,9)));
        R.add(s("diamond_block","Diamond Block",Material.DIAMOND_BLOCK,1,5,"Metals",370.0,Map.of(Material.DIAMOND,9)));
        R.add(s("emerald_block","Emerald Block",Material.EMERALD_BLOCK,1,5,"Metals",450.0,Map.of(Material.EMERALD,9)));
        R.add(s("lapis_block","Lapis Block",Material.LAPIS_BLOCK,1,3,"Metals",36.0,Map.of(Material.LAPIS_LAZULI,9)));
        R.add(s("coal_block","Coal Block",Material.COAL_BLOCK,1,2,"Metals",18.0,Map.of(Material.COAL,9)));
        R.add(s("redstone_block","Redstone Block",Material.REDSTONE_BLOCK,1,2,"Metals",22.0,Map.of(Material.REDSTONE,9)));
        R.add(sl("iron_ingot_from_block","Iron Ingot (Block)",Material.IRON_INGOT,9,2,"Metals",3.5,Map.of(Material.IRON_BLOCK,1)));
        R.add(sl("gold_ingot_from_block","Gold Ingot (Block)",Material.GOLD_INGOT,9,2,"Metals",5.0,Map.of(Material.GOLD_BLOCK,1)));
        R.add(sl("diamond_from_block","Diamond (Block)",Material.DIAMOND,9,3,"Metals",40.0,Map.of(Material.DIAMOND_BLOCK,1)));
        R.add(sl("emerald_from_block","Emerald (Block)",Material.EMERALD,9,3,"Metals",50.0,Map.of(Material.EMERALD_BLOCK,1)));
        R.add(sl("lapis_from_block","Lapis (Block)",Material.LAPIS_LAZULI,9,2,"Metals",4.0,Map.of(Material.LAPIS_BLOCK,1)));
        // MISC
        R.add(sl("book","Book",Material.BOOK,1,2,"Misc",2.0,Map.of(Material.PAPER,3,Material.LEATHER,1)));
        R.add(s("bookshelf","Bookshelf",Material.BOOKSHELF,1,3,"Misc",5.0,Map.of(Material.OAK_PLANKS,6,Material.BOOK,3)));
        R.add(s("paper","Paper",Material.PAPER,3,1,"Misc",0.3,Map.of(Material.SUGAR_CANE,3)));
        R.add(s("hay_bale","Hay Bale",Material.HAY_BLOCK,1,1,"Misc",4.5,Map.of(Material.WHEAT,9)));
        R.add(sl("wheat_from_bale","Wheat (Bale)",Material.WHEAT,9,1,"Misc",0.5,Map.of(Material.HAY_BLOCK,1)));
        R.add(s("slime_block","Slime Block",Material.SLIME_BLOCK,1,3,"Misc",18.0,Map.of(Material.SLIME_BALL,9)));
        R.add(sl("slime_from_block","Slime Ball (Block)",Material.SLIME_BALL,9,2,"Misc",2.0,Map.of(Material.SLIME_BLOCK,1)));
        R.add(sl("bone_meal","Bone Meal",Material.BONE_MEAL,3,1,"Misc",0.5,Map.of(Material.BONE,1)));
        R.add(s("map","Map",Material.MAP,1,3,"Misc",5.0,Map.of(Material.PAPER,8,Material.COMPASS,1)));
        R.add(s("empty_map","Empty Map",Material.MAP,1,1,"Misc",2.0,Map.of(Material.PAPER,9)));
        R.add(s("name_tag","Name Tag",Material.NAME_TAG,1,5,"Misc",20.0,Map.of(Material.STRING,1,Material.PAPER,1)));
        R.add(s("lead","Lead",Material.LEAD,2,3,"Misc",4.0,Map.of(Material.STRING,4,Material.SLIME_BALL,1)));
        R.add(sl("ender_eye","Eye of Ender",Material.ENDER_EYE,1,5,"Misc",30.0,Map.of(Material.ENDER_PEARL,1,Material.BLAZE_POWDER,1)));
        R.add(sl("magma_cream","Magma Cream",Material.MAGMA_CREAM,1,3,"Misc",8.0,Map.of(Material.BLAZE_POWDER,1,Material.SLIME_BALL,1)));
        R.add(sl("blaze_powder","Blaze Powder",Material.BLAZE_POWDER,2,2,"Misc",8.0,Map.of(Material.BLAZE_ROD,1)));
        R.add(sl("glistering_melon","Glistering Melon",Material.GLISTERING_MELON_SLICE,1,4,"Misc",15.0,Map.of(Material.MELON_SLICE,1,Material.GOLD_NUGGET,8)));
        R.add(sl("fermented_spider_eye","Fermented Spider Eye",Material.FERMENTED_SPIDER_EYE,1,4,"Misc",10.0,Map.of(Material.SPIDER_EYE,1,Material.BROWN_MUSHROOM,1,Material.SUGAR,1)));
        R.add(s("end_crystal","End Crystal",Material.END_CRYSTAL,1,8,"Misc",100.0,Map.of(Material.GLASS,7,Material.ENDER_EYE,1,Material.GHAST_TEAR,1)));
        R.add(sl("rabbit_hide_leather","Leather (Rabbit Hide)",Material.LEATHER,1,3,"Misc",4.0,Map.of(Material.RABBIT_HIDE,4)));
        R.add(s("saddle","Saddle",Material.SADDLE,1,6,"Misc",20.0,Map.of(Material.LEATHER,5,Material.IRON_INGOT,2)));
        // DYES
        R.add(sl("cyan_dye","Cyan Dye",Material.CYAN_DYE,2,1,"Dyes",0.5,Map.of(Material.BLUE_DYE,1,Material.GREEN_DYE,1)));
        R.add(sl("purple_dye","Purple Dye",Material.PURPLE_DYE,2,1,"Dyes",0.5,Map.of(Material.BLUE_DYE,1,Material.RED_DYE,1)));
        R.add(sl("magenta_dye","Magenta Dye",Material.MAGENTA_DYE,2,1,"Dyes",0.5,Map.of(Material.PURPLE_DYE,1,Material.PINK_DYE,1)));
        R.add(sl("orange_dye","Orange Dye",Material.ORANGE_DYE,2,1,"Dyes",0.5,Map.of(Material.RED_DYE,1,Material.YELLOW_DYE,1)));
        R.add(sl("lime_dye","Lime Dye",Material.LIME_DYE,2,1,"Dyes",0.5,Map.of(Material.GREEN_DYE,1,Material.WHITE_DYE,1)));
        R.add(sl("light_blue_dye","Light Blue Dye",Material.LIGHT_BLUE_DYE,2,1,"Dyes",0.5,Map.of(Material.BLUE_DYE,1,Material.WHITE_DYE,1)));
        R.add(sl("pink_dye","Pink Dye",Material.PINK_DYE,2,1,"Dyes",0.5,Map.of(Material.RED_DYE,1,Material.WHITE_DYE,1)));
        R.add(sl("light_gray_dye","Light Gray Dye",Material.LIGHT_GRAY_DYE,2,1,"Dyes",0.5,Map.of(Material.GRAY_DYE,1,Material.WHITE_DYE,1)));
        R.add(sl("gray_dye","Gray Dye",Material.GRAY_DYE,2,1,"Dyes",0.5,Map.of(Material.BLACK_DYE,1,Material.WHITE_DYE,1)));
        R.add(sl("white_dye","White Dye",Material.WHITE_DYE,3,1,"Dyes",0.3,Map.of(Material.BONE,1)));
        R.add(sl("yellow_dye","Yellow Dye",Material.YELLOW_DYE,2,1,"Dyes",0.3,Map.of(Material.DANDELION,1)));
        R.add(sl("red_dye","Red Dye",Material.RED_DYE,2,1,"Dyes",0.3,Map.of(Material.POPPY,1)));
        R.add(sl("blue_dye","Blue Dye",Material.BLUE_DYE,1,1,"Dyes",0.5,Map.of(Material.LAPIS_LAZULI,1)));
        R.add(sl("black_dye","Black Dye",Material.BLACK_DYE,1,1,"Dyes",0.5,Map.of(Material.INK_SAC,1)));
        R.add(sl("green_dye","Green Dye",Material.GREEN_DYE,2,1,"Dyes",0.3,Map.of(Material.CACTUS,1)));
        R.add(sl("brown_dye","Brown Dye",Material.BROWN_DYE,1,1,"Dyes",0.5,Map.of(Material.COCOA_BEANS,1)));


        // ── 1.16 NETHER UPDATE ──────────────────────────────────────────
        R.add(s("netherite_ingot_vanilla","Netherite Ingot",Material.NETHERITE_INGOT,1,30,"Metals",800.0,Map.of(Material.GOLD_INGOT,4,Material.NETHERITE_SCRAP,4)));
        R.add(s("netherite_sword_vanilla","Netherite Sword",Material.NETHERITE_SWORD,1,40,"Weapons",950.0,Map.of(Material.DIAMOND_SWORD,1,Material.NETHERITE_INGOT,1)));
        R.add(s("netherite_pickaxe_vanilla","Netherite Pickaxe",Material.NETHERITE_PICKAXE,1,40,"Tools",900.0,Map.of(Material.DIAMOND_PICKAXE,1,Material.NETHERITE_INGOT,1)));
        R.add(s("netherite_axe_vanilla","Netherite Axe",Material.NETHERITE_AXE,1,40,"Tools",920.0,Map.of(Material.DIAMOND_AXE,1,Material.NETHERITE_INGOT,1)));
        R.add(s("netherite_shovel_vanilla","Netherite Shovel",Material.NETHERITE_SHOVEL,1,35,"Tools",850.0,Map.of(Material.DIAMOND_SHOVEL,1,Material.NETHERITE_INGOT,1)));
        R.add(s("netherite_hoe_vanilla","Netherite Hoe",Material.NETHERITE_HOE,1,35,"Tools",860.0,Map.of(Material.DIAMOND_HOE,1,Material.NETHERITE_INGOT,1)));
        R.add(s("netherite_helmet_vanilla","Netherite Helmet",Material.NETHERITE_HELMET,1,40,"Armor",870.0,Map.of(Material.DIAMOND_HELMET,1,Material.NETHERITE_INGOT,1)));
        R.add(s("netherite_chestplate_vanilla","Netherite Chestplate",Material.NETHERITE_CHESTPLATE,1,45,"Armor",1200.0,Map.of(Material.DIAMOND_CHESTPLATE,1,Material.NETHERITE_INGOT,1)));
        R.add(s("netherite_leggings_vanilla","Netherite Leggings",Material.NETHERITE_LEGGINGS,1,45,"Armor",1100.0,Map.of(Material.DIAMOND_LEGGINGS,1,Material.NETHERITE_INGOT,1)));
        R.add(s("netherite_boots_vanilla","Netherite Boots",Material.NETHERITE_BOOTS,1,40,"Armor",900.0,Map.of(Material.DIAMOND_BOOTS,1,Material.NETHERITE_INGOT,1)));
        R.add(s("lodestone","Lodestone",Material.LODESTONE,1,10,"Misc",30.0,Map.of(Material.CHISELED_STONE_BRICKS,8,Material.NETHERITE_INGOT,1)));
        R.add(s("target_block","Target",Material.TARGET,1,3,"Redstone",5.0,Map.of(Material.HAY_BLOCK,1,Material.REDSTONE,1)));
        R.add(s("soul_torch","Soul Torch",Material.SOUL_TORCH,4,1,"Building",0.2,Map.of(Material.COAL,1,Material.STICK,1,Material.SOUL_SAND,1)));
        R.add(s("soul_lantern","Soul Lantern",Material.SOUL_LANTERN,1,2,"Building",3.0,Map.of(Material.IRON_NUGGET,8,Material.SOUL_TORCH,1)));
        R.add(s("netherite_block","Netherite Block",Material.NETHERITE_BLOCK,1,5,"Metals",7200.0,Map.of(Material.NETHERITE_INGOT,9)));
        R.add(s("respawn_anchor","Respawn Anchor",Material.RESPAWN_ANCHOR,1,10,"Misc",50.0,Map.of(Material.CRYING_OBSIDIAN,6,Material.GLOWSTONE,3)));
        R.add(s("crying_obsidian","Crying Obsidian",Material.CRYING_OBSIDIAN,1,5,"Building",20.0,Map.of(Material.OBSIDIAN,1,Material.GHAST_TEAR,1)));
        R.add(s("basalt","Basalt",Material.BASALT,4,2,"Building",0.5,Map.of(Material.SOUL_SOIL,1,Material.BLACKSTONE,2)));
        R.add(s("blackstone_slab","Blackstone Slab",Material.BLACKSTONE_SLAB,6,1,"Building",0.3,Map.of(Material.BLACKSTONE,3)));
        R.add(s("blackstone_stairs","Blackstone Stairs",Material.BLACKSTONE_STAIRS,4,1,"Building",0.5,Map.of(Material.BLACKSTONE,6)));
        R.add(s("blackstone_wall","Blackstone Wall",Material.BLACKSTONE_WALL,6,1,"Building",0.5,Map.of(Material.BLACKSTONE,6)));
        R.add(s("polished_blackstone","Polished Blackstone",Material.POLISHED_BLACKSTONE,4,1,"Building",0.6,Map.of(Material.BLACKSTONE,4)));
        R.add(s("polished_blackstone_bricks","Polished Blackstone Bricks",Material.POLISHED_BLACKSTONE_BRICKS,4,2,"Building",0.8,Map.of(Material.POLISHED_BLACKSTONE,4)));
        R.add(s("chiseled_polished_blackstone","Chiseled Polished Blackstone",Material.CHISELED_POLISHED_BLACKSTONE,2,2,"Building",0.8,Map.of(Material.POLISHED_BLACKSTONE_SLAB,2)));
        R.add(s("polished_blackstone_slab","Polished Blackstone Slab",Material.POLISHED_BLACKSTONE_SLAB,6,1,"Building",0.4,Map.of(Material.POLISHED_BLACKSTONE,3)));
        R.add(s("polished_blackstone_stairs","Polished Blackstone Stairs",Material.POLISHED_BLACKSTONE_STAIRS,4,1,"Building",0.5,Map.of(Material.POLISHED_BLACKSTONE,6)));
        R.add(s("chain","Chain",Material.CHAIN,1,3,"Building",2.0,Map.of(Material.IRON_NUGGET,2,Material.IRON_INGOT,1)));
        R.add(sl("crimson_planks","Crimson Planks",Material.CRIMSON_PLANKS,4,1,"Building",0.2,Map.of(Material.CRIMSON_STEM,1)));
        R.add(sl("warped_planks","Warped Planks",Material.WARPED_PLANKS,4,1,"Building",0.2,Map.of(Material.WARPED_STEM,1)));
        R.add(s("crimson_door","Crimson Door",Material.CRIMSON_DOOR,3,2,"Building",1.5,Map.of(Material.CRIMSON_PLANKS,6)));
        R.add(s("warped_door","Warped Door",Material.WARPED_DOOR,3,2,"Building",1.5,Map.of(Material.WARPED_PLANKS,6)));
        R.add(s("crimson_stairs","Crimson Stairs",Material.CRIMSON_STAIRS,4,1,"Building",0.4,Map.of(Material.CRIMSON_PLANKS,6)));
        R.add(s("warped_stairs","Warped Stairs",Material.WARPED_STAIRS,4,1,"Building",0.4,Map.of(Material.WARPED_PLANKS,6)));
        R.add(s("crimson_slab","Crimson Slab",Material.CRIMSON_SLAB,6,1,"Building",0.2,Map.of(Material.CRIMSON_PLANKS,3)));
        R.add(s("warped_slab","Warped Slab",Material.WARPED_SLAB,6,1,"Building",0.2,Map.of(Material.WARPED_PLANKS,3)));
        R.add(s("crimson_fence","Crimson Fence",Material.CRIMSON_FENCE,3,1,"Building",0.4,Map.of(Material.CRIMSON_PLANKS,4,Material.STICK,2)));
        R.add(s("warped_fence","Warped Fence",Material.WARPED_FENCE,3,1,"Building",0.4,Map.of(Material.WARPED_PLANKS,4,Material.STICK,2)));
        R.add(s("crimson_fence_gate","Crimson Fence Gate",Material.CRIMSON_FENCE_GATE,1,1,"Building",1.0,Map.of(Material.CRIMSON_PLANKS,2,Material.STICK,4)));
        R.add(s("warped_fence_gate","Warped Fence Gate",Material.WARPED_FENCE_GATE,1,1,"Building",1.0,Map.of(Material.WARPED_PLANKS,2,Material.STICK,4)));
        R.add(s("crimson_sign","Crimson Sign",Material.CRIMSON_SIGN,3,1,"Decorations",0.5,Map.of(Material.CRIMSON_PLANKS,6,Material.STICK,1)));
        R.add(s("warped_sign","Warped Sign",Material.WARPED_SIGN,3,1,"Decorations",0.5,Map.of(Material.WARPED_PLANKS,6,Material.STICK,1)));
        R.add(s("crimson_trapdoor","Crimson Trapdoor",Material.CRIMSON_TRAPDOOR,2,2,"Building",1.0,Map.of(Material.CRIMSON_PLANKS,6)));
        R.add(s("warped_trapdoor","Warped Trapdoor",Material.WARPED_TRAPDOOR,2,2,"Building",1.0,Map.of(Material.WARPED_PLANKS,6)));
        R.add(s("crimson_pressure_plate","Crimson Pressure Plate",Material.CRIMSON_PRESSURE_PLATE,1,1,"Redstone",0.5,Map.of(Material.CRIMSON_PLANKS,2)));
        R.add(s("warped_pressure_plate","Warped Pressure Plate",Material.WARPED_PRESSURE_PLATE,1,1,"Redstone",0.5,Map.of(Material.WARPED_PLANKS,2)));
        R.add(s("crimson_button","Crimson Button",Material.CRIMSON_BUTTON,1,1,"Redstone",0.3,Map.of(Material.CRIMSON_PLANKS,1)));
        R.add(s("warped_button","Warped Button",Material.WARPED_BUTTON,1,1,"Redstone",0.3,Map.of(Material.WARPED_PLANKS,1)));

        // ── 1.17 CAVES & CLIFFS ──────────────────────────────────────────
        R.add(s("tinted_glass","Tinted Glass",Material.TINTED_GLASS,2,4,"Building",5.0,Map.of(Material.AMETHYST_SHARD,4,Material.GLASS,1)));
        R.add(s("copper_block","Copper Block",Material.COPPER_BLOCK,1,3,"Metals",9.0,Map.of(Material.COPPER_INGOT,9)));
        R.add(sl("copper_ingot_from_block","Copper Ingot (Block)",Material.COPPER_INGOT,9,2,"Metals",1.0,Map.of(Material.COPPER_BLOCK,1)));
        R.add(s("cut_copper","Cut Copper",Material.CUT_COPPER,4,2,"Building",2.5,Map.of(Material.COPPER_BLOCK,4)));
        R.add(s("cut_copper_slab","Cut Copper Slab",Material.CUT_COPPER_SLAB,6,2,"Building",1.0,Map.of(Material.CUT_COPPER,3)));
        R.add(s("cut_copper_stairs","Cut Copper Stairs",Material.CUT_COPPER_STAIRS,4,2,"Building",1.5,Map.of(Material.CUT_COPPER,6)));
        R.add(s("lightning_rod","Lightning Rod",Material.LIGHTNING_ROD,1,5,"Redstone",15.0,Map.of(Material.COPPER_INGOT,3)));
        R.add(sl("amethyst_block","Amethyst Block",Material.AMETHYST_BLOCK,1,3,"Building",8.0,Map.of(Material.AMETHYST_SHARD,4)));
        R.add(s("spyglass","Spyglass",Material.SPYGLASS,1,5,"Tools",20.0,Map.of(Material.AMETHYST_SHARD,1,Material.COPPER_INGOT,2)));
        R.add(s("candle","Candle",Material.CANDLE,1,2,"Decorations",1.0,Map.of(Material.STRING,1,Material.HONEYCOMB,1)));
        R.add(sl("white_candle","White Candle",Material.WHITE_CANDLE,1,2,"Decorations",1.0,Map.of(Material.CANDLE,1,Material.WHITE_DYE,1)));
        R.add(sl("orange_candle","Orange Candle",Material.ORANGE_CANDLE,1,2,"Decorations",1.0,Map.of(Material.CANDLE,1,Material.ORANGE_DYE,1)));
        R.add(sl("yellow_candle","Yellow Candle",Material.YELLOW_CANDLE,1,2,"Decorations",1.0,Map.of(Material.CANDLE,1,Material.YELLOW_DYE,1)));
        R.add(sl("red_candle","Red Candle",Material.RED_CANDLE,1,2,"Decorations",1.0,Map.of(Material.CANDLE,1,Material.RED_DYE,1)));
        R.add(sl("blue_candle","Blue Candle",Material.BLUE_CANDLE,1,2,"Decorations",1.0,Map.of(Material.CANDLE,1,Material.BLUE_DYE,1)));
        R.add(sl("green_candle","Green Candle",Material.GREEN_CANDLE,1,2,"Decorations",1.0,Map.of(Material.CANDLE,1,Material.GREEN_DYE,1)));
        R.add(sl("purple_candle","Purple Candle",Material.PURPLE_CANDLE,1,2,"Decorations",1.0,Map.of(Material.CANDLE,1,Material.PURPLE_DYE,1)));
        R.add(sl("cyan_candle","Cyan Candle",Material.CYAN_CANDLE,1,2,"Decorations",1.0,Map.of(Material.CANDLE,1,Material.CYAN_DYE,1)));
        R.add(sl("pink_candle","Pink Candle",Material.PINK_CANDLE,1,2,"Decorations",1.0,Map.of(Material.CANDLE,1,Material.PINK_DYE,1)));
        R.add(sl("gray_candle","Gray Candle",Material.GRAY_CANDLE,1,2,"Decorations",1.0,Map.of(Material.CANDLE,1,Material.GRAY_DYE,1)));
        R.add(sl("black_candle","Black Candle",Material.BLACK_CANDLE,1,2,"Decorations",1.0,Map.of(Material.CANDLE,1,Material.BLACK_DYE,1)));
        R.add(sl("brown_candle","Brown Candle",Material.BROWN_CANDLE,1,2,"Decorations",1.0,Map.of(Material.CANDLE,1,Material.BROWN_DYE,1)));
        R.add(sl("light_blue_candle","Light Blue Candle",Material.LIGHT_BLUE_CANDLE,1,2,"Decorations",1.0,Map.of(Material.CANDLE,1,Material.LIGHT_BLUE_DYE,1)));
        R.add(sl("lime_candle","Lime Candle",Material.LIME_CANDLE,1,2,"Decorations",1.0,Map.of(Material.CANDLE,1,Material.LIME_DYE,1)));
        R.add(sl("light_gray_candle","Light Gray Candle",Material.LIGHT_GRAY_CANDLE,1,2,"Decorations",1.0,Map.of(Material.CANDLE,1,Material.LIGHT_GRAY_DYE,1)));
        R.add(sl("magenta_candle","Magenta Candle",Material.MAGENTA_CANDLE,1,2,"Decorations",1.0,Map.of(Material.CANDLE,1,Material.MAGENTA_DYE,1)));
        R.add(s("deepslate_bricks","Deepslate Bricks",Material.DEEPSLATE_BRICKS,4,2,"Building",1.5,Map.of(Material.COBBLED_DEEPSLATE,4)));
        R.add(s("cobbled_deepslate_slab","Cobbled Deepslate Slab",Material.COBBLED_DEEPSLATE_SLAB,6,1,"Building",0.4,Map.of(Material.COBBLED_DEEPSLATE,3)));
        R.add(s("cobbled_deepslate_stairs","Cobbled Deepslate Stairs",Material.COBBLED_DEEPSLATE_STAIRS,4,1,"Building",0.5,Map.of(Material.COBBLED_DEEPSLATE,6)));
        R.add(s("cobbled_deepslate_wall","Cobbled Deepslate Wall",Material.COBBLED_DEEPSLATE_WALL,6,1,"Building",0.5,Map.of(Material.COBBLED_DEEPSLATE,6)));
        R.add(s("polished_deepslate","Polished Deepslate",Material.POLISHED_DEEPSLATE,4,2,"Building",0.8,Map.of(Material.COBBLED_DEEPSLATE,4)));
        R.add(s("deepslate_tile_slab","Deepslate Tile Slab",Material.DEEPSLATE_TILE_SLAB,6,2,"Building",0.8,Map.of(Material.DEEPSLATE_TILES,3)));
        R.add(s("deepslate_tile_stairs","Deepslate Tile Stairs",Material.DEEPSLATE_TILE_STAIRS,4,2,"Building",1.0,Map.of(Material.DEEPSLATE_TILES,6)));
        R.add(s("deepslate_tile_wall","Deepslate Tile Wall",Material.DEEPSLATE_TILE_WALL,6,2,"Building",1.0,Map.of(Material.DEEPSLATE_TILES,6)));
        R.add(s("deepslate_brick_slab","Deepslate Brick Slab",Material.DEEPSLATE_BRICK_SLAB,6,2,"Building",0.8,Map.of(Material.DEEPSLATE_BRICKS,3)));
        R.add(s("deepslate_brick_stairs","Deepslate Brick Stairs",Material.DEEPSLATE_BRICK_STAIRS,4,2,"Building",1.0,Map.of(Material.DEEPSLATE_BRICKS,6)));
        R.add(s("deepslate_brick_wall","Deepslate Brick Wall",Material.DEEPSLATE_BRICK_WALL,6,2,"Building",1.0,Map.of(Material.DEEPSLATE_BRICKS,6)));
        R.add(s("chiseled_deepslate","Chiseled Deepslate",Material.CHISELED_DEEPSLATE,1,2,"Building",0.8,Map.of(Material.COBBLED_DEEPSLATE_SLAB,2)));
        R.add(s("deepslate_tiles","Deepslate Tiles",Material.DEEPSLATE_TILES,4,2,"Building",1.2,Map.of(Material.POLISHED_DEEPSLATE,4)));
        R.add(s("smooth_basalt","Smooth Basalt",Material.SMOOTH_BASALT,4,3,"Building",1.0,Map.of(Material.BASALT,4)));
        R.add(s("dripstone_block","Dripstone Block",Material.DRIPSTONE_BLOCK,1,2,"Building",1.0,Map.of(Material.POINTED_DRIPSTONE,4)));
        R.add(sl("rooted_dirt","Rooted Dirt",Material.ROOTED_DIRT,1,1,"Building",0.5,Map.of(Material.DIRT,1,Material.HANGING_ROOTS,1)));
        R.add(s("moss_block","Moss Block",Material.MOSS_BLOCK,1,2,"Building",1.0,Map.of(Material.MOSS_CARPET,9)));
        R.add(s("moss_carpet","Moss Carpet",Material.MOSS_CARPET,3,1,"Decorations",0.2,Map.of(Material.MOSS_BLOCK,2)));
        R.add(s("azalea_leaves","Azalea Leaves",Material.AZALEA_LEAVES,1,1,"Building",0.3,Map.of(Material.AZALEA,1)));
        R.add(s("powder_snow_bucket","Powder Snow Bucket",Material.POWDER_SNOW_BUCKET,1,2,"Misc",2.0,Map.of(Material.SNOW_BLOCK,4)));
        R.add(sl("bundle","Bundle",Material.BUNDLE,1,5,"Storage",10.0,Map.of(Material.RABBIT_HIDE,6,Material.STRING,2)));

        // ── 1.19 WILD UPDATE ─────────────────────────────────────────────
        R.add(s("mangrove_planks","Mangrove Planks",Material.MANGROVE_PLANKS,4,1,"Building",0.2,Map.of(Material.MANGROVE_LOG,1)));
        R.add(s("mangrove_door","Mangrove Door",Material.MANGROVE_DOOR,3,2,"Building",1.5,Map.of(Material.MANGROVE_PLANKS,6)));
        R.add(s("mangrove_stairs","Mangrove Stairs",Material.MANGROVE_STAIRS,4,1,"Building",0.4,Map.of(Material.MANGROVE_PLANKS,6)));
        R.add(s("mangrove_slab","Mangrove Slab",Material.MANGROVE_SLAB,6,1,"Building",0.2,Map.of(Material.MANGROVE_PLANKS,3)));
        R.add(s("mangrove_fence","Mangrove Fence",Material.MANGROVE_FENCE,3,1,"Building",0.4,Map.of(Material.MANGROVE_PLANKS,4,Material.STICK,2)));
        R.add(s("mangrove_fence_gate","Mangrove Fence Gate",Material.MANGROVE_FENCE_GATE,1,1,"Building",1.0,Map.of(Material.MANGROVE_PLANKS,2,Material.STICK,4)));
        R.add(s("mangrove_button","Mangrove Button",Material.MANGROVE_BUTTON,1,1,"Redstone",0.3,Map.of(Material.MANGROVE_PLANKS,1)));
        R.add(s("mangrove_pressure_plate","Mangrove Pressure Plate",Material.MANGROVE_PRESSURE_PLATE,1,1,"Redstone",0.5,Map.of(Material.MANGROVE_PLANKS,2)));
        R.add(s("mangrove_sign","Mangrove Sign",Material.MANGROVE_SIGN,3,1,"Decorations",0.5,Map.of(Material.MANGROVE_PLANKS,6,Material.STICK,1)));
        R.add(s("mangrove_trapdoor","Mangrove Trapdoor",Material.MANGROVE_TRAPDOOR,2,2,"Building",1.0,Map.of(Material.MANGROVE_PLANKS,6)));
        R.add(s("mud_bricks","Mud Bricks",Material.MUD_BRICKS,4,3,"Building",1.5,Map.of(Material.PACKED_MUD,4)));
        R.add(s("mud_brick_slab","Mud Brick Slab",Material.MUD_BRICK_SLAB,6,2,"Building",0.8,Map.of(Material.MUD_BRICKS,3)));
        R.add(s("mud_brick_stairs","Mud Brick Stairs",Material.MUD_BRICK_STAIRS,4,2,"Building",1.0,Map.of(Material.MUD_BRICKS,6)));
        R.add(s("mud_brick_wall","Mud Brick Wall",Material.MUD_BRICK_WALL,6,2,"Building",1.0,Map.of(Material.MUD_BRICKS,6)));
        R.add(sl("packed_mud","Packed Mud",Material.PACKED_MUD,1,3,"Building",1.0,Map.of(Material.MUD,1,Material.WHEAT,1)));
        R.add(s("sculk_sensor","Sculk Sensor",Material.SCULK_SENSOR,1,5,"Redstone",15.0,Map.of(Material.ECHO_SHARD,1,Material.AMETHYST_SHARD,2)));
        R.add(s("sculk_catalyst","Sculk Catalyst",Material.SCULK_CATALYST,1,8,"Misc",30.0,Map.of(Material.SCULK,4,Material.DIAMOND,1)));
        R.add(s("sculk_shrieker","Sculk Shrieker",Material.SCULK_SHRIEKER,1,8,"Misc",30.0,Map.of(Material.SCULK,4,Material.AMETHYST_SHARD,2)));

        // ── 1.20 TRAILS & TALES ──────────────────────────────────────────
        R.add(s("bamboo_planks","Bamboo Planks",Material.BAMBOO_PLANKS,2,1,"Building",0.2,Map.of(Material.BAMBOO,9)));
        R.add(s("bamboo_door","Bamboo Door",Material.BAMBOO_DOOR,3,2,"Building",1.5,Map.of(Material.BAMBOO_PLANKS,6)));
        R.add(s("bamboo_stairs","Bamboo Stairs",Material.BAMBOO_STAIRS,4,1,"Building",0.4,Map.of(Material.BAMBOO_PLANKS,6)));
        R.add(s("bamboo_slab","Bamboo Slab",Material.BAMBOO_SLAB,6,1,"Building",0.2,Map.of(Material.BAMBOO_PLANKS,3)));
        R.add(s("bamboo_fence","Bamboo Fence",Material.BAMBOO_FENCE,3,1,"Building",0.4,Map.of(Material.BAMBOO_PLANKS,4,Material.STICK,2)));
        R.add(s("bamboo_fence_gate","Bamboo Fence Gate",Material.BAMBOO_FENCE_GATE,1,1,"Building",1.0,Map.of(Material.BAMBOO_PLANKS,2,Material.STICK,4)));
        R.add(s("bamboo_button","Bamboo Button",Material.BAMBOO_BUTTON,1,1,"Redstone",0.3,Map.of(Material.BAMBOO_PLANKS,1)));
        R.add(s("bamboo_pressure_plate","Bamboo Pressure Plate",Material.BAMBOO_PRESSURE_PLATE,1,1,"Redstone",0.5,Map.of(Material.BAMBOO_PLANKS,2)));
        R.add(s("bamboo_sign","Bamboo Sign",Material.BAMBOO_SIGN,3,1,"Decorations",0.5,Map.of(Material.BAMBOO_PLANKS,6,Material.STICK,1)));
        R.add(s("bamboo_trapdoor","Bamboo Trapdoor",Material.BAMBOO_TRAPDOOR,2,2,"Building",1.0,Map.of(Material.BAMBOO_PLANKS,6)));
        R.add(s("bamboo_raft","Bamboo Raft",Material.BAMBOO_RAFT,1,3,"Transport",5.0,Map.of(Material.BAMBOO_PLANKS,5)));
        R.add(s("bamboo_mosaic","Bamboo Mosaic",Material.BAMBOO_MOSAIC,1,2,"Building",0.5,Map.of(Material.BAMBOO_SLAB,2)));
        R.add(s("bamboo_mosaic_slab","Bamboo Mosaic Slab",Material.BAMBOO_MOSAIC_SLAB,6,2,"Building",0.4,Map.of(Material.BAMBOO_MOSAIC,3)));
        R.add(s("bamboo_mosaic_stairs","Bamboo Mosaic Stairs",Material.BAMBOO_MOSAIC_STAIRS,4,2,"Building",0.5,Map.of(Material.BAMBOO_MOSAIC,6)));
        R.add(s("cherry_planks","Cherry Planks",Material.CHERRY_PLANKS,4,1,"Building",0.2,Map.of(Material.CHERRY_LOG,1)));
        R.add(s("cherry_door","Cherry Door",Material.CHERRY_DOOR,3,2,"Building",1.5,Map.of(Material.CHERRY_PLANKS,6)));
        R.add(s("cherry_stairs","Cherry Stairs",Material.CHERRY_STAIRS,4,1,"Building",0.4,Map.of(Material.CHERRY_PLANKS,6)));
        R.add(s("cherry_slab","Cherry Slab",Material.CHERRY_SLAB,6,1,"Building",0.2,Map.of(Material.CHERRY_PLANKS,3)));
        R.add(s("cherry_fence","Cherry Fence",Material.CHERRY_FENCE,3,1,"Building",0.4,Map.of(Material.CHERRY_PLANKS,4,Material.STICK,2)));
        R.add(s("cherry_fence_gate","Cherry Fence Gate",Material.CHERRY_FENCE_GATE,1,1,"Building",1.0,Map.of(Material.CHERRY_PLANKS,2,Material.STICK,4)));
        R.add(s("cherry_button","Cherry Button",Material.CHERRY_BUTTON,1,1,"Redstone",0.3,Map.of(Material.CHERRY_PLANKS,1)));
        R.add(s("cherry_pressure_plate","Cherry Pressure Plate",Material.CHERRY_PRESSURE_PLATE,1,1,"Redstone",0.5,Map.of(Material.CHERRY_PLANKS,2)));
        R.add(s("cherry_sign","Cherry Sign",Material.CHERRY_SIGN,3,1,"Decorations",0.5,Map.of(Material.CHERRY_PLANKS,6,Material.STICK,1)));
        R.add(s("cherry_trapdoor","Cherry Trapdoor",Material.CHERRY_TRAPDOOR,2,2,"Building",1.0,Map.of(Material.CHERRY_PLANKS,6)));
        R.add(s("cherry_boat","Cherry Boat",Material.CHERRY_BOAT,1,3,"Transport",5.0,Map.of(Material.CHERRY_PLANKS,5)));
        R.add(s("suspicious_stew","Suspicious Stew",Material.SUSPICIOUS_STEW,1,3,"Food",5.0,Map.of(Material.BROWN_MUSHROOM,1,Material.RED_MUSHROOM,1,Material.BOWL,1,Material.AZURE_BLUET,1)));
        R.add(sl("brush","Brush",Material.BRUSH,1,5,"Tools",10.0,Map.of(Material.FEATHER,1,Material.COPPER_INGOT,1,Material.STICK,1)));
        R.add(sl("decorated_pot","Decorated Pot",Material.DECORATED_POT,1,3,"Decorations",5.0,Map.of(Material.BRICK,4)));
        R.add(sl("chiseled_bookshelf","Chiseled Bookshelf",Material.CHISELED_BOOKSHELF,1,4,"Storage",8.0,Map.of(Material.OAK_PLANKS,6,Material.OAK_SLAB,3)));
        R.add(s("calibrated_sculk_sensor","Calibrated Sculk Sensor",Material.CALIBRATED_SCULK_SENSOR,1,8,"Redstone",25.0,Map.of(Material.AMETHYST_SHARD,3,Material.SCULK_SENSOR,1)));
        R.add(s("pitcher_plant","Pitcher Plant",Material.PITCHER_PLANT,1,3,"Decorations",3.0,Map.of(Material.PITCHER_POD,1,Material.BONE_MEAL,4)));

        // ── 1.21 TRICKY TRIALS ───────────────────────────────────────────
        R.add(s("copper_grate","Copper Grate",Material.COPPER_GRATE,4,3,"Building",3.0,Map.of(Material.COPPER_BLOCK,4)));
        R.add(s("chiseled_copper","Chiseled Copper",Material.CHISELED_COPPER,1,3,"Building",2.5,Map.of(Material.CUT_COPPER_SLAB,2)));
        R.add(s("copper_bulb","Copper Bulb",Material.COPPER_BULB,4,4,"Redstone",8.0,Map.of(Material.COPPER_BLOCK,3,Material.BLAZE_ROD,1,Material.REDSTONE,1)));
        R.add(s("copper_door","Copper Door",Material.COPPER_DOOR,3,4,"Building",4.0,Map.of(Material.COPPER_INGOT,6)));
        R.add(s("copper_trapdoor","Copper Trapdoor",Material.COPPER_TRAPDOOR,2,4,"Building",4.0,Map.of(Material.COPPER_INGOT,6)));
        R.add(s("tuff_bricks","Tuff Bricks",Material.TUFF_BRICKS,4,2,"Building",1.5,Map.of(Material.TUFF,4)));
        R.add(s("tuff_brick_slab","Tuff Brick Slab",Material.TUFF_BRICK_SLAB,6,2,"Building",0.8,Map.of(Material.TUFF_BRICKS,3)));
        R.add(s("tuff_brick_stairs","Tuff Brick Stairs",Material.TUFF_BRICK_STAIRS,4,2,"Building",1.0,Map.of(Material.TUFF_BRICKS,6)));
        R.add(s("tuff_brick_wall","Tuff Brick Wall",Material.TUFF_BRICK_WALL,6,2,"Building",1.0,Map.of(Material.TUFF_BRICKS,6)));
        R.add(s("polished_tuff","Polished Tuff",Material.POLISHED_TUFF,4,2,"Building",1.0,Map.of(Material.TUFF,4)));
        R.add(s("polished_tuff_slab","Polished Tuff Slab",Material.POLISHED_TUFF_SLAB,6,2,"Building",0.5,Map.of(Material.POLISHED_TUFF,3)));
        R.add(s("polished_tuff_stairs","Polished Tuff Stairs",Material.POLISHED_TUFF_STAIRS,4,2,"Building",0.8,Map.of(Material.POLISHED_TUFF,6)));
        R.add(s("polished_tuff_wall","Polished Tuff Wall",Material.POLISHED_TUFF_WALL,6,2,"Building",0.8,Map.of(Material.POLISHED_TUFF,6)));
        R.add(s("chiseled_tuff","Chiseled Tuff",Material.CHISELED_TUFF,1,2,"Building",1.0,Map.of(Material.TUFF_BRICK_SLAB,2)));
        R.add(s("heavy_core","Heavy Core",Material.HEAVY_CORE,1,30,"Misc",200.0,Map.of(Material.IRON_BLOCK,4,Material.OBSIDIAN,2)));
        R.add(sl("mace","Mace",Material.MACE,1,20,"Weapons",500.0,Map.of(Material.HEAVY_CORE,1,Material.BREEZE_ROD,1)));
        R.add(s("wind_charge","Wind Charge",Material.WIND_CHARGE,1,5,"Misc",10.0,Map.of(Material.BREEZE_ROD,1)));
        R.add(sl("ominous_bottle","Ominous Bottle",Material.OMINOUS_BOTTLE,1,8,"Misc",20.0,Map.of(Material.GLASS_BOTTLE,1,Material.OMINOUS_TRIAL_KEY,1)));
        R.add(s("trial_spawner","Trial Spawner",Material.TRIAL_SPAWNER,1,30,"Misc",100.0,Map.of(Material.CHISELED_STONE_BRICKS,8,Material.DIAMOND,1)));

        return R;
    }

    private static CraftingRecipe s(String id,String name,Material r,int amt,int t,String cat,double cv,Map<Material,Integer> ing){
        return new CraftingRecipe(id,name,RecipeType.SHAPED,ing,r,amt,t,0,null,0,null,Collections.emptyList(),Collections.emptyList(),false,cat,cv);}
    private static CraftingRecipe sl(String id,String name,Material r,int amt,int t,String cat,double cv,Map<Material,Integer> ing){
        return new CraftingRecipe(id,name,RecipeType.SHAPELESS,ing,r,amt,t,0,null,0,null,Collections.emptyList(),Collections.emptyList(),false,cat,cv);}
}
