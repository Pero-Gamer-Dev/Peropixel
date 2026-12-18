package com.peropixel.sbcollections.registry;

import com.peropixel.sbcollections.SBCollections;
import com.peropixel.sbcollections.model.*;
import java.util.*;

public class CollectionRegistry {

    private final SBCollections plugin;
    private final Map<CollectionCategory,List<CollectionTier>> tiers = new EnumMap<>(CollectionCategory.class);
    private static final long[] XP = {0,1_000,5_000,20_000,75_000,250_000};

    public CollectionRegistry(SBCollections plugin) { this.plugin = plugin; }

    public void load() {
        tiers.clear();
        loadMining(); loadFarming(); loadCombat(); loadForaging(); loadFishing();
        loadArmor(); loadArtifact(); loadUtility(); loadMagic(); loadSpecial();
        plugin.getLogger().info("CollectionRegistry: " + tiers.values().stream().mapToInt(List::size).sum() + " tiers across " + tiers.size() + " categories.");
    }

    public List<CollectionTier> getTiers(CollectionCategory c){return tiers.getOrDefault(c,List.of());}
    public Optional<CollectionTier> getTier(CollectionCategory c,int t){return getTiers(c).stream().filter(x->x.getTier()==t).findFirst();}
    public Map<CollectionCategory,List<CollectionTier>> getAll(){return Collections.unmodifiableMap(tiers);}

    private static CollectionReward iu(String id,String name,String iid){return CollectionReward.itemUnlock(id,name,iid);}
    private static CollectionReward sb(String id,String name,String stat,double v){return CollectionReward.statBonus(id,name,stat,v);}
    private static CollectionReward cb(String id,String name,double p){return CollectionReward.craftingSpeedBonus(id,name,p);}
    private static CollectionReward mb(String id,String name,double p){return CollectionReward.minionBonus(id,name,p);}
    private static CollectionReward xb(String id,String name,String skill,double p){return CollectionReward.skillXpBonus(id,name,skill,p);}
    private static CollectionReward eu(String id,String name,String eid){return CollectionReward.enchantUnlock(id,name,eid);}
    private CollectionTier t(int n,String title,List<CollectionReward> r,List<String> rec,boolean choice){return new CollectionTier(n,XP[n],title,r,rec,choice);}

    private void loadMining(){
        tiers.put(CollectionCategory.MINING,List.of(
            t(1,"Stone Novice",    List.of(iu("m1a","Stone Guard Helmet","stone_guard_helmet"),iu("m1b","Stone Guard Set","stone_guard_chestplate"),iu("m1c","Iron Drill","iron_drill"),sb("m1d","+10 Mining Power","MINING_POWER",10),xb("m1e","+10% Mining XP","MINING",0.10)),List.of("sbitem_stone_guard_helmet","sbitem_stone_guard_chestplate","sbitem_stone_guard_leggings","sbitem_stone_guard_boots","sbitem_iron_drill"),false),
            t(2,"Ore Hunter",      List.of(iu("m2a","Crystal Pickaxe","crystal_pickaxe"),iu("m2b","Miner Set","miner_helmet"),iu("m2c","Enchanted Iron Core","enchanted_iron_core"),sb("m2d","+20 Mining Power","MINING_POWER",20),cb("m2e","+5% Crafting Speed",0.05)),List.of("sbitem_crystal_pickaxe","sbitem_miner_helmet","sbitem_miner_chestplate","sbitem_miner_leggings","sbitem_miner_boots","sbitem_enchanted_iron_core"),false),
            t(3,"Deep Miner",      List.of(iu("m3a","Deepcore Breaker","deepcore_breaker"),iu("m3b","Miner Core","miner_core"),iu("m3c","Compressed Core","compressed_core"),sb("m3d","+35 Mining Power","MINING_POWER",35),mb("m3e","+15% Minion Ore Output",0.15)),List.of("sbitem_deepcore_breaker","sbitem_miner_core","sbitem_compressed_core","sbitem_enchanted_coal_cluster"),false),
            t(4,"Titan Digger",    List.of(iu("m4a","Seismic Pickaxe","seismic_pickaxe"),iu("m4b","Titan Armor","titan_helmet"),sb("m4c","+15 Luck","LUCK",15),sb("m4d","+50 Mining Power","MINING_POWER",50),cb("m4e","+10% Crafting Speed",0.10)),List.of("sbitem_seismic_pickaxe","sbitem_titan_helmet","sbitem_titan_chestplate","sbitem_titan_leggings","sbitem_titan_boots"),true),
            t(5,"Void Miner",      List.of(iu("m5a","Void Extractor","void_extractor"),iu("m5b","Dimensional Shard","dimensional_shard"),iu("m5c","Ancient Relic","ancient_relic"),sb("m5d","+100 Mining Power","MINING_POWER",100),mb("m5e","+30% Minion Ore Output",0.30)),List.of("sbitem_void_extractor","sbitem_dimensional_shard","sbitem_ancient_relic"),false)));
    }

    private void loadFarming(){
        tiers.put(CollectionCategory.FARMING,List.of(
            t(1,"Seedling",        List.of(iu("fa1a","Farmer Hat","farmer_hat"),iu("fa1b","Rancher Stick","rancher_stick"),sb("fa1c","+15 Farming Fortune","FARMING_FORTUNE",15),xb("fa1d","+10% Farming XP","FARMING",0.10)),List.of("sbitem_farmer_hat","sbitem_farmer_vest","sbitem_farmer_trousers","sbitem_farmer_boots","sbitem_rancher_stick"),false),
            t(2,"Crop Master",     List.of(iu("fa2a","Harvest Scythe","harvest_scythe"),iu("fa2b","Golden Seeder","golden_seeder"),iu("fa2c","Enchanted Wheat Bundle","enchanted_wheat_bundle"),sb("fa2d","+25 Farming Fortune","FARMING_FORTUNE",25),mb("fa2e","+15% Minion Crop Output",0.15)),List.of("sbitem_harvest_scythe","sbitem_golden_seeder","sbitem_enchanted_wheat_bundle"),false),
            t(3,"Growth Sage",     List.of(iu("fa3a","Growth Wand","growth_wand"),iu("fa3b","Farmer Soul","farmer_soul"),iu("fa3c","Bio Growth Essence","bio_growth_essence"),sb("fa3d","+10 Luck","LUCK",10),cb("fa3e","+5% Crafting Speed",0.05)),List.of("sbitem_growth_wand","sbitem_farmer_soul","sbitem_bio_growth_essence"),false),
            t(4,"Mutant Farmer",   List.of(iu("fa4a","Mutator Hoe","mutator_hoe"),iu("fa4b","Mutation Essence","mutation_essence"),sb("fa4c","+50 Farming Fortune","FARMING_FORTUNE",50),mb("fa4d","+25% Minion Crop Output",0.25)),List.of("sbitem_mutator_hoe","sbitem_mutation_essence"),true),
            t(5,"Eternal Harvest", List.of(sb("fa5a","+100 Farming Fortune","FARMING_FORTUNE",100),iu("fa5b","Ancient Essence","ancient_essence"),mb("fa5c","+50% Minion Crop Output",0.50),xb("fa5d","+25% Farming XP","FARMING",0.25)),List.of("sbitem_ancient_essence"),false)));
    }

    private void loadCombat(){
        tiers.put(CollectionCategory.COMBAT,List.of(
            t(1,"Brawler",         List.of(iu("co1a","Rusty Blade","rusty_blade"),iu("co1b","Wooden Fang","wooden_fang"),iu("co1c","Stonebreaker Sword","stonebreaker_sword"),sb("co1d","+5 Damage","DAMAGE",5),xb("co1e","+10% Combat XP","COMBAT",0.10)),List.of("sbitem_rusty_blade","sbitem_wooden_fang","sbitem_stonebreaker_sword"),false),
            t(2,"Warrior",         List.of(iu("co2a","Scrap Dagger","scrap_dagger"),iu("co2b","Hunter's Bow","hunters_bow"),iu("co2c","Enchanted Leather Patch","enchanted_leather_patch"),sb("co2d","+10 Strength","STRENGTH",10),sb("co2e","+5% Crit Chance","CRIT_CHANCE",5)),List.of("sbitem_scrap_dagger","sbitem_hunters_bow","sbitem_enchanted_leather_patch"),false),
            t(3,"Slayer",          List.of(iu("co3a","Ember Sword","ember_sword"),iu("co3b","Thunder Strike Blade","thunder_strike_blade"),iu("co3c","Frost Fang","frost_fang"),iu("co3d","Flame Armor","flame_helmet"),sb("co3e","+20 Strength","STRENGTH",20)),List.of("sbitem_ember_sword","sbitem_thunder_strike_blade","sbitem_frost_fang","sbitem_flame_helmet","sbitem_flame_chestplate","sbitem_flame_leggings","sbitem_flame_boots"),false),
            t(4,"Champion",        List.of(iu("co4a","Blood Drinker","blood_drinker"),iu("co4b","Shadow Set","shadow_helmet"),iu("co4c","Void Reaver","void_reaver"),sb("co4d","+15% Crit Damage","CRIT_DAMAGE",15),sb("co4e","+20 Intelligence","INTELLIGENCE",20)),List.of("sbitem_blood_drinker","sbitem_shadow_helmet","sbitem_shadow_chestplate","sbitem_shadow_leggings","sbitem_shadow_boots","sbitem_void_reaver"),true),
            t(5,"Legendary Warrior",List.of(iu("co5a","Chaos Blade","chaos_blade"),iu("co5b","Abyssal Scythe","abyssal_scythe"),iu("co5c","Reality Breaker","reality_breaker"),sb("co5d","+50 Damage","DAMAGE",50),sb("co5e","+50 Strength","STRENGTH",50)),List.of("sbitem_chaos_blade","sbitem_abyssal_scythe","sbitem_reality_breaker","sbitem_time_cutter","sbitem_stormcaller_staff","sbitem_gravity_hammer","sbitem_phantom_bow"),false)));
    }

    private void loadForaging(){
        tiers.put(CollectionCategory.FORAGING,List.of(
            t(1,"Woodcutter",      List.of(sb("fo1a","+10 Mining Power","MINING_POWER",10),xb("fo1b","+10% Foraging XP","FORAGING",0.10)),List.of(),false),
            t(2,"Lumberjack",      List.of(iu("fo2a","Jungle Axe","jungle_axe"),iu("fo2b","Stack Bag (Small)","stack_bag_small"),sb("fo2c","+8 Luck","LUCK",8)),List.of("sbitem_jungle_axe","sbitem_stack_bag_small"),false),
            t(3,"Forest Sage",     List.of(iu("fo3a","Golden Axe","golden_axe"),iu("fo3b","Stack Bag (Medium)","stack_bag_medium"),sb("fo3c","+15 Luck","LUCK",15),mb("fo3d","+15% Minion Wood Output",0.15)),List.of("sbitem_golden_axe","sbitem_stack_bag_medium"),false),
            t(4,"Titan Feller",    List.of(iu("fo4a","Giant Axe","giant_axe"),iu("fo4b","Stack Bag (Large)","stack_bag_large"),sb("fo4c","+30 Mining Power","MINING_POWER",30)),List.of("sbitem_giant_axe","sbitem_stack_bag_large"),true),
            t(5,"Ancient Forager", List.of(sb("fo5a","+30 Luck","LUCK",30),mb("fo5b","+30% Minion Wood Output",0.30),iu("fo5c","Energy Catalyst","energy_catalyst")),List.of("sbitem_energy_catalyst"),false)));
    }

    private void loadFishing(){
        tiers.put(CollectionCategory.FISHING,List.of(
            t(1,"Angler",          List.of(iu("fi1a","Fisher Pie","fisher_pie"),sb("fi1b","+10 Luck","LUCK",10),xb("fi1c","+10% Fishing XP","FISHING",0.10)),List.of("sbitem_fisher_pie"),false),
            t(2,"Deep Fisher",     List.of(iu("fi2a","Superior Rod","superior_rod"),sb("fi2b","+20 Luck","LUCK",20)),List.of("sbitem_superior_rod"),false),
            t(3,"Sea Master",      List.of(iu("fi3a","Golden Rod","golden_rod"),sb("fi3b","+35 Luck","LUCK",35),mb("fi3c","+20% Minion Fish Output",0.20)),List.of("sbitem_golden_rod"),false),
            t(4,"Leviathan",       List.of(sb("fi4a","+50 Luck","LUCK",50),cb("fi4b","+10% Crafting Speed",0.10)),List.of(),true),
            t(5,"Ocean God",       List.of(sb("fi5a","+100 Luck","LUCK",100),mb("fi5b","+50% Minion Fish Output",0.50),iu("fi5c","Dimensional Alloy","dimensional_alloy")),List.of("sbitem_dimensional_alloy"),false)));
    }

    private void loadArmor(){
        tiers.put(CollectionCategory.ARMOR,List.of(
            t(1,"Armorer",         List.of(sb("ar1a","+15 Defense","DEFENSE",15)),List.of("sbitem_stone_guard_helmet","sbitem_stone_guard_chestplate","sbitem_stone_guard_leggings","sbitem_stone_guard_boots"),false),
            t(2,"Guardian",        List.of(sb("ar2a","+20 HP","HEALTH",20),iu("ar2b","Frost Armor","frost_helmet")),List.of("sbitem_frost_helmet","sbitem_frost_chestplate","sbitem_frost_leggings","sbitem_frost_boots"),false),
            t(3,"Iron Wall",       List.of(sb("ar3a","+30 Defense","DEFENSE",30),iu("ar3b","Shadow Set","shadow_helmet")),List.of("sbitem_shadow_helmet","sbitem_shadow_chestplate","sbitem_shadow_leggings","sbitem_shadow_boots"),false),
            t(4,"Titan Defender",  List.of(sb("ar4a","+50 Defense","DEFENSE",50),iu("ar4b","Voidwalker Set","void_helmet")),List.of("sbitem_void_helmet","sbitem_void_chestplate","sbitem_void_leggings","sbitem_void_boots"),true),
            t(5,"Legendary Defender",List.of(sb("ar5a","+100 Defense","DEFENSE",100),sb("ar5b","+100 HP","HEALTH",100),iu("ar5c","Storm Set","storm_helmet")),List.of("sbitem_storm_helmet","sbitem_storm_chestplate","sbitem_storm_leggings","sbitem_storm_boots","sbitem_titan_helmet","sbitem_titan_chestplate","sbitem_titan_leggings","sbitem_titan_boots"),false)));
    }

    private void loadArtifact(){
        tiers.put(CollectionCategory.ARTIFACT,List.of(
            t(1,"Relic Seeker",    List.of(iu("at1a","Lucky Charm","lucky_charm"),sb("at1b","+10 Luck","LUCK",10)),List.of("sbitem_lucky_charm"),false),
            t(2,"Artifact Hunter", List.of(iu("at2a","Blueprint Fragment","blueprint_fragment"),sb("at2b","+15 Luck","LUCK",15)),List.of("sbitem_blueprint_fragment"),false),
            t(3,"Relic Master",    List.of(iu("at3a","Energy Orb","energy_orb"),mb("at3b","+20% Minion Energy",0.20)),List.of("sbitem_energy_orb"),false),
            t(4,"Ancient Keeper",  List.of(iu("at4a","Time Relic","time_relic"),cb("at4b","+20% Crafting Speed",0.20)),List.of("sbitem_time_relic"),true),
            t(5,"Myth Collector",  List.of(iu("at5a","Ancient Relic","ancient_relic"),iu("at5b","Glitched Fragment","glitched_fragment"),iu("at5c","God Potion","god_potion")),List.of("sbitem_ancient_relic","sbitem_glitched_fragment","sbitem_god_potion"),false)));
    }

    private void loadUtility(){
        tiers.put(CollectionCategory.UTILITY,List.of(
            t(1,"Handyman",        List.of(cb("ut1a","+5% Crafting Speed",0.05)),List.of(),false),
            t(2,"Engineer",        List.of(iu("ut2a","Refined Redstone Core","refined_redstone_core"),mb("ut2b","+10% Minion Speed",0.10)),List.of("sbitem_refined_redstone_core"),false),
            t(3,"Automation Expert",List.of(iu("ut3a","Energy Orb","energy_orb"),mb("ut3b","+20% Minion Speed",0.20)),List.of("sbitem_energy_catalyst"),false),
            t(4,"Technician",      List.of(iu("ut4a","AI Chip","ai_chip"),cb("ut4b","+15% Crafting Speed",0.15)),List.of("sbitem_ai_chip","sbitem_overclock_module"),true),
            t(5,"Master Engineer", List.of(iu("ut5a","Overclock Module","overclock_module"),mb("ut5b","+50% Minion Speed",0.50)),List.of("sbitem_overclock_module"),false)));
    }

    private void loadMagic(){
        tiers.put(CollectionCategory.MAGIC,List.of(
            t(1,"Apprentice",      List.of(sb("mg1a","+10 Intelligence","INTELLIGENCE",10),xb("mg1b","+10% Combat XP","COMBAT",0.10)),List.of(),false),
            t(2,"Arcanist",        List.of(iu("mg2a","Enchanted Coal Cluster","enchanted_coal_cluster"),eu("mg2b","Fiery Touch","fiery_touch"),sb("mg2c","+20 Intelligence","INTELLIGENCE",20)),List.of("sbitem_enchanted_coal_cluster"),false),
            t(3,"Sorcerer",        List.of(iu("mg3a","Void Crystal","void_crystal"),iu("mg3b","Solar Fragment","solar_fragment"),iu("mg3c","Lunar Fragment","lunar_fragment"),eu("mg3d","Thunderous","thunderous")),List.of("sbitem_void_crystal","sbitem_solar_fragment","sbitem_lunar_fragment"),false),
            t(4,"Archmage",        List.of(iu("mg4a","Time Relic","time_relic"),iu("mg4b","Voidwalker Set","void_helmet"),eu("mg4c","Vampiric","vampiric")),List.of("sbitem_enchanted_string_matrix","sbitem_hardened_stone_core"),true),
            t(5,"Legendary Mage",  List.of(iu("mg5a","Dimensional Alloy","dimensional_alloy"),iu("mg5b","Reality Shard","reality_shard"),iu("mg5c","Reality Breaker","reality_breaker"),eu("mg5d","Chaos Touch","chaos_touch")),List.of("sbitem_dimensional_alloy","sbitem_reality_shard","sbitem_reality_breaker"),false)));
    }

    private void loadSpecial(){
        tiers.put(CollectionCategory.SPECIAL,List.of(
            t(1,"Collector",       List.of(sb("sp1a","+5 Luck","LUCK",5)),List.of(),false),
            t(2,"Material Expert", List.of(iu("sp2a","Compressed Iron Plate","compressed_iron_plate"),iu("sp2b","Enchanted Bone Dust","enchanted_bone_dust")),List.of("sbitem_compressed_iron_plate","sbitem_enchanted_bone_dust"),false),
            t(3,"Rare Finder",     List.of(iu("sp3a","Chaos Core","chaos_core"),iu("sp3b","Time Fragment","time_fragment"),cb("sp3c","+10% Crafting Speed",0.10)),List.of("sbitem_chaos_core","sbitem_time_fragment"),false),
            t(4,"Ancient Scholar", List.of(iu("sp4a","Ancient Essence","ancient_essence"),iu("sp4b","Energy Catalyst","energy_catalyst")),List.of("sbitem_ancient_essence","sbitem_energy_catalyst"),true),
            t(5,"Infinity Seeker", List.of(iu("sp5a","Infinity Dust","infinity_dust"),sb("sp5b","+50 Luck","LUCK",50),mb("sp5c","+50% All Minion Output",0.50)),List.of("sbitem_infinity_dust"),false)));
    }
}
