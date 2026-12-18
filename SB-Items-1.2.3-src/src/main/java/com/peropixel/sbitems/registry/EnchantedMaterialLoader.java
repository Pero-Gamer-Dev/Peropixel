package com.peropixel.sbitems.registry;

import com.peropixel.sbitems.model.*;
import org.bukkit.Material;

import java.util.List;
import java.util.Map;

/**
 * Loads all 50 Enchanted Materials (Tiers 1-4) and 30 Enchanted Gear items
 * (15 Enchanted Weapons + 15 Enchanted Armor) into the ItemRegistry.
 *
 * Enchanted Gear connects to SB-Enchanting:
 * - Items come pre-applied with base enchants from the SBEnchanting system.
 * - Their power SCALES when SB-Enchanting enchants are applied on top.
 * - Recipes registered via ItemRecipeRegistrar on startup.
 */
public class EnchantedMaterialLoader {

    public static void loadAll(ItemRegistry reg) {
        loadTier1Materials(reg);
        loadTier2Materials(reg);
        loadTier3Materials(reg);
        loadTier4Materials(reg);
        loadEnchantedWeapons(reg);
        loadEnchantedArmor(reg);
    }

    // ─────────────────────────── TIER 1 MATERIALS ───────────────────────

    private static void loadTier1Materials(ItemRegistry reg) {

        reg.register(mat("enchanted_iron_core", "Enchanted Iron Core 🔩", Material.IRON_INGOT, ItemRarity.UNCOMMON,
            ItemStats.builder().mine(10).str(5).build(),
            "Dense iron infused with energy. Used in machines and tools.", 200));

        reg.register(mat("enchanted_wheat_bundle", "Enchanted Wheat Bundle 🌾", Material.WHEAT, ItemRarity.UNCOMMON,
            ItemStats.builder().farm(15).build(),
            "Magically preserved wheat bundle. Boosts farming recipes.", 150));

        reg.register(mat("enchanted_coal_cluster", "Enchanted Coal Cluster 🔥", Material.COAL, ItemRarity.UNCOMMON,
            ItemStats.builder().intel(5).build(),
            "Compressed coal with extended burn time. Used in energy systems.", 100));

        reg.register(mat("enchanted_leather_patch", "Enchanted Leather Patch 🧵", Material.LEATHER, ItemRarity.UNCOMMON,
            ItemStats.builder().def(8).hp(5).build(),
            "Hardened leather treated with magic. Used in armor crafting.", 180));

        reg.register(mat("enchanted_bone_dust", "Enchanted Bone Dust 💀", Material.BONE_MEAL, ItemRarity.UNCOMMON,
            ItemStats.builder().farm(10).luck(5).build(),
            "Ground enchanted bones. Used in growth and alchemy systems.", 120));
    }

    // ─────────────────────────── TIER 2 MATERIALS ───────────────────────

    private static void loadTier2Materials(ItemRegistry reg) {

        reg.register(mat("compressed_iron_plate", "Compressed Iron Plate 🔧", Material.IRON_BLOCK, ItemRarity.RARE,
            ItemStats.builder().def(15).mine(10).build(),
            "Ultra-dense iron plate. Used for advanced tools and machines.", 600));

        reg.register(mat("bio_growth_essence", "Bio Growth Essence 🌱", Material.SLIME_BALL, ItemRarity.RARE,
            ItemStats.builder().farm(20).luck(8).build(),
            "Living essence that accelerates crop mutation. Rare farming catalyst.", 800));

        reg.register(mat("refined_redstone_core", "Refined Redstone Core ⚙", Material.REDSTONE_BLOCK, ItemRarity.RARE,
            ItemStats.builder().intel(15).spd(0.1).build(),
            "Pure refined redstone. Powers automation in minion systems.", 1000));

        reg.register(mat("hardened_stone_core", "Hardened Stone Core 🪨", Material.SMOOTH_STONE, ItemRarity.RARE,
            ItemStats.builder().def(20).hp(10).build(),
            "Magically compressed stone. Used for defensive gear and structures.", 700));

        reg.register(mat("enchanted_string_matrix", "Enchanted String Matrix 🕸", Material.STRING, ItemRarity.RARE,
            ItemStats.builder().crit(8).spd(0.15).build(),
            "Woven magical string. Key material in bows, traps, and ranged weapons.", 900));
    }

    // ─────────────────────────── TIER 3 MATERIALS ───────────────────────

    private static void loadTier3Materials(ItemRegistry reg) {

        reg.register(mat("void_crystal", "Void Crystal 🌌", Material.AMETHYST_SHARD, ItemRarity.EPIC,
            ItemStats.builder().dmg(10).intel(20).build(),
            "Crystal fragment from the void. Required for dark and void-type items and enchants.", 3000));

        reg.register(mat("solar_fragment", "Solar Fragment ☀", Material.GLOWSTONE_DUST, ItemRarity.EPIC,
            ItemStats.builder().dmg(12).str(10).build(),
            "Condensed solar energy. Boosts daytime items and solar enchants.", 3500));

        reg.register(mat("lunar_fragment", "Lunar Fragment 🌙", Material.PHANTOM_MEMBRANE, ItemRarity.EPIC,
            ItemStats.builder().crit(15).critDmg(30).build(),
            "Fragment of moonlight made solid. Boosts night items and lunar enchants.", 3500));

        reg.register(mat("dimensional_alloy", "Dimensional Alloy 🔀", Material.NETHERITE_SCRAP, ItemRarity.EPIC,
            ItemStats.builder().dmg(8).def(8).intel(8).build(),
            "Alloy forged across dimensions. Used in cross-system crafting.", 5000));

        reg.register(mat("energy_catalyst", "Energy Catalyst ⚡", Material.BLAZE_POWDER, ItemRarity.EPIC,
            ItemStats.builder().intel(25).spd(0.2).build(),
            "Concentrated energy catalyst. Used to upgrade minions and power advanced systems.", 4000));
    }

    // ─────────────────────────── TIER 4 MATERIALS ───────────────────────

    private static void loadTier4Materials(ItemRegistry reg) {

        reg.register(mat("reality_shard", "Reality Shard 💎", Material.PRISMARINE_CRYSTALS, ItemRarity.LEGENDARY,
            ItemStats.builder().dmg(20).intel(30).build(),
            "A shard that shouldn't exist. Required for mythic item crafting.", 15000));

        reg.register(mat("chaos_core", "Chaos Core 💥", Material.MAGMA_CREAM, ItemRarity.LEGENDARY,
            ItemStats.builder().dmg(25).crit(10).luck(10).build(),
            "Unstable core of chaotic energy. Crafting with it may produce unexpected bonuses.", 20000));

        reg.register(mat("time_fragment", "Time Fragment ⏳", Material.CLOCK, ItemRarity.LEGENDARY,
            ItemStats.builder().spd(0.3).intel(20).build(),
            "A fragment of crystallized time. Reduces crafting and ability cooldowns.", 18000));

        reg.register(mat("ancient_essence", "Ancient Essence 🏺", Material.GHAST_TEAR, ItemRarity.LEGENDARY,
            ItemStats.builder().hp(30).def(20).intel(20).build(),
            "Essence of an ancient civilization. Required for legendary item upgrades.", 25000));

        reg.register(mat("infinity_dust", "Infinity Dust ✨", Material.NETHER_STAR, ItemRarity.MYTHIC,
            ItemStats.builder().dmg(15).def(15).hp(20).str(15).intel(15).luck(15).build(),
            "Ultra-rare amplifying dust. Boosts any crafting outcome it touches.", 100000));
    }

    // ─────────────────────────── ENCHANTED WEAPONS ───────────────────────

    private static void loadEnchantedWeapons(ItemRegistry reg) {

        // Mid-tier enchanted weapons
        reg.register(SBItem.builder("enchanted_ember_blade")
            .name("Enchanted Ember Blade 🔥").type(ItemType.WEAPON).rarity(ItemRarity.RARE).material(Material.BLAZE_ROD)
            .stats(ItemStats.builder().dmg(22).str(16).intel(15).crit(10).critDmg(90).spd(1.0).build())
            .ability(abil("ember_strike","Ember Strike","§7Burns target for §c3s§7. Scales with Enchanting level.",AbilityTrigger.HIT_ENTITY,0,Map.of("fire_ticks",60.0)))
            .desc("Pre-enchanted ember blade. Enchanting boosts scale its fire damage further.")
            .value(2500).maxUpgrade(7).skillReq("COMBAT",12).build());

        reg.register(SBItem.builder("storm_infused_sword")
            .name("Storm Infused Sword ⚡").type(ItemType.WEAPON).rarity(ItemRarity.RARE).material(Material.IRON_SWORD)
            .stats(ItemStats.builder().dmg(24).str(18).intel(18).crit(8).critDmg(85).spd(0.95).build())
            .ability(abil("lightning_call","Lightning Call","§7§b15%§7 chance to strike lightning. Scales with Enchanting.",AbilityTrigger.HIT_ENTITY,0,Map.of("lightning_chance",0.15)))
            .desc("Sword infused with storm essence. Lightning frequency scales with enchant level.")
            .value(3000).maxUpgrade(7).skillReq("COMBAT",14).build());

        reg.register(SBItem.builder("frostbound_dagger")
            .name("Frostbound Dagger ❄").type(ItemType.WEAPON).rarity(ItemRarity.RARE).material(Material.WOODEN_AXE)
            .stats(ItemStats.builder().dmg(20).str(12).intel(16).crit(28).critDmg(160).spd(1.4).build())
            .ability(abil("frost_bite","Frost Bite","§7Freezes target. Duration scales with enchant level.",AbilityTrigger.HIT_ENTITY,0,Map.of("slow_ticks",80.0,"slow_amp",1.0)))
            .desc("Dagger carved from enchanted ice. Freeze duration increases with enchanting.")
            .value(2800).maxUpgrade(7).skillReq("COMBAT",14).build());

        reg.register(SBItem.builder("vampiric_edge")
            .name("Vampiric Edge 🩸").type(ItemType.WEAPON).rarity(ItemRarity.EPIC).material(Material.IRON_SWORD)
            .stats(ItemStats.builder().dmg(26).str(20).intel(12).crit(12).critDmg(100).spd(1.0).build())
            .ability(abil("lifesteal","Lifesteal","§7Heals §a18%§7 of damage dealt. Scales with Vampiric enchant.",AbilityTrigger.HIT_ENTITY,0,Map.of("steal_pct",0.18)))
            .desc("Vampiric enchanted blade. Lifesteal % increases with Vampiric enchant level.")
            .value(5000).maxUpgrade(7).skillReq("COMBAT",20).build());

        reg.register(SBItem.builder("echo_bow")
            .name("Echo Bow 🏹").type(ItemType.WEAPON).rarity(ItemRarity.EPIC).material(Material.BOW)
            .stats(ItemStats.builder().dmg(28).str(15).intel(12).crit(18).critDmg(130).spd(0.85).build())
            .ability(abil("phase_arrow","Echo Arrow","§7§a20%§7 chance to fire double arrows.",AbilityTrigger.PASSIVE,0,Map.of("double_chance",0.20,"pierce_count",1.0,"damage_pct",1.0)))
            .desc("Bow that echoes arrows through dimensions. Double-fire chance scales with enchanting.")
            .value(4500).maxUpgrade(7).skillReq("COMBAT",18).build());

        // Advanced tier
        reg.register(SBItem.builder("void_infused_blade")
            .name("Void Infused Blade 🌌").type(ItemType.WEAPON).rarity(ItemRarity.EPIC).material(Material.DIAMOND_SWORD)
            .stats(ItemStats.builder().dmg(32).str(22).intel(22).crit(15).critDmg(125).spd(0.9).build())
            .ability(abil("void_surge","Void Surge","§7§a+60%§7 damage in darkness. Requires Void Crystal enchants.",AbilityTrigger.PASSIVE,0,Map.of("dark_bonus",0.60,"light_threshold",7.0)))
            .desc("Blade infused with Void Crystal. Apply Void Strike enchant to unlock full power.")
            .value(8000).maxUpgrade(8).skillReq("COMBAT",25).build());

        reg.register(SBItem.builder("solar_wrath_sword")
            .name("Solar Wrath Sword ☀").type(ItemType.WEAPON).rarity(ItemRarity.EPIC).material(Material.GOLDEN_SWORD)
            .stats(ItemStats.builder().dmg(30).str(22).intel(18).crit(12).critDmg(110).spd(1.0).build())
            .ability(abil("solar_flare","Solar Wrath","§7§a+50%§7 damage in daylight. Blinds on crit.",AbilityTrigger.PASSIVE,0,Map.of("day_bonus",0.50)))
            .desc("Blade forged with Solar Fragments. Solar Charge enchant amplifies its power.")
            .value(8500).maxUpgrade(8).skillReq("COMBAT",26).build());

        reg.register(SBItem.builder("lunar_whisper_bow")
            .name("Lunar Whisper Bow 🌙").type(ItemType.WEAPON).rarity(ItemRarity.EPIC).material(Material.BOW)
            .stats(ItemStats.builder().dmg(26).str(16).intel(20).crit(30).critDmg(200).spd(0.8).build())
            .ability(abil("moonlight","Moonlight","§7Crit chance §a+35%§7 at night. Lunar Crit enchant stacks.",AbilityTrigger.PASSIVE,0,Map.of("night_bonus",0.35)))
            .desc("Bow woven from moonlight. Apply Lunar Crit enchant to reach devastating crit rates.")
            .value(9000).maxUpgrade(8).skillReq("COMBAT",26).build());

        reg.register(SBItem.builder("gravity_warhammer")
            .name("Gravity Warhammer ⚫").type(ItemType.WEAPON).rarity(ItemRarity.LEGENDARY).material(Material.IRON_AXE)
            .stats(ItemStats.builder().dmg(45).str(38).intel(10).crit(8).critDmg(90).spd(0.55).build())
            .ability(abil("gravity_slam","Gravity Slam","§7§e[Right Click]§7 Pull all enemies in §b8 blocks§7 and slam for §c15 damage§7.",AbilityTrigger.RIGHT_CLICK,10000,Map.of("pull_radius",8.0,"slam_damage",15.0,"knockback_mult",3.0)))
            .desc("Warhammer with Gravity Pull enchant pre-installed. Apply Tremor for AoE stacking.")
            .value(20000).maxUpgrade(8).skillReq("COMBAT",32).build());

        reg.register(SBItem.builder("arcane_staff")
            .name("Arcane Staff 🪄").type(ItemType.WEAPON).rarity(ItemRarity.LEGENDARY).material(Material.BLAZE_ROD)
            .stats(ItemStats.builder().dmg(18).str(8).intel(80).crit(20).critDmg(150).spd(0.6).build())
            .ability(abil("chain_lightning","Chain Lightning","§7§e[Right Click]§7 Chain lightning to §b6 targets§7 in §b8 blocks§7.",AbilityTrigger.RIGHT_CLICK,5000,Map.of("jump_count",6.0,"jump_range",8.0,"damage_per_jump",12.0)))
            .desc("Pure magical staff. Chain Lightning Enchant and Intelligence Surge stack with its power.")
            .value(25000).maxUpgrade(8).skillReq("COMBAT",33).build());

        // Endgame enchanted weapons
        reg.register(SBItem.builder("chaos_enforcer")
            .name("Chaos Enforcer 💥").type(ItemType.WEAPON).rarity(ItemRarity.LEGENDARY).material(Material.DIAMOND_SWORD)
            .stats(ItemStats.builder().dmg(42).str(32).intel(28).crit(18).critDmg(155).spd(0.95).build())
            .ability(abil("chaos_strike","Chaos Strike","§7Every hit applies a §dRANDOM§7 powerful effect. Chaos Touch enchant adds more effects.",AbilityTrigger.HIT_ENTITY,0,Map.of("num_effects",2.0)))
            .desc("Chaotic legendary blade. Chaos Touch enchant multiplies effect pool.")
            .value(35000).maxUpgrade(9).skillReq("COMBAT",36).build());

        reg.register(SBItem.builder("timebreaker_blade")
            .name("Timebreaker Blade ⏱").type(ItemType.WEAPON).rarity(ItemRarity.LEGENDARY).material(Material.DIAMOND_SWORD)
            .stats(ItemStats.builder().dmg(40).str(30).intel(35).crit(22).critDmg(145).spd(1.05).build())
            .ability(abil("time_split","Time Split","§7§b25%§7 double-hit chance. Time Warp enchant reduces all cooldowns.",AbilityTrigger.HIT_ENTITY,0,Map.of("double_chance",0.25,"second_pct",0.70)))
            .desc("Blade that cuts through time. Time Warp enchant further reduces cooldowns.")
            .value(40000).maxUpgrade(9).skillReq("COMBAT",37).build());

        reg.register(SBItem.builder("abyssal_reaper")
            .name("Abyssal Reaper ☠").type(ItemType.WEAPON).rarity(ItemRarity.LEGENDARY).material(Material.IRON_AXE)
            .stats(ItemStats.builder().dmg(48).str(36).intel(22).crit(15).critDmg(135).spd(0.7).build())
            .ability(abil("death_harvest","Death Harvest","§7§e[Right Click]§7 AoE §c8 dmg§7 in §b5 blocks§7, heals §a25%§7 of total dealt.",AbilityTrigger.RIGHT_CLICK,8000,Map.of("aoe_radius",5.0,"aoe_damage",8.0,"heal_pct",0.25)))
            .desc("Reaper enchanted with Vampiric and Tremor. Abyss Drain scales the lifesteal.")
            .value(45000).maxUpgrade(9).skillReq("COMBAT",38).build());

        reg.register(SBItem.builder("reality_splitter")
            .name("Reality Splitter ⚠").type(ItemType.WEAPON).rarity(ItemRarity.MYTHIC).material(Material.NETHERITE_SWORD)
            .stats(ItemStats.builder().dmg(55).str(45).intel(45).crit(22).critDmg(220).spd(0.95).build())
            .ability(abil("reality_rend","Reality Tear","§7§d5-120 bonus damage§7 randomly per hit. Reality Tear enchant increases ceiling.",AbilityTrigger.HIT_ENTITY,0,Map.of("min_bonus",5.0,"max_bonus",120.0)))
            .desc("Reality Shard forged weapon. Reality Tear enchant amplifies unstable damage range.")
            .value(80000).maxUpgrade(10).skillReq("COMBAT",42).build());

        reg.register(SBItem.builder("infinity_blade")
            .name("Infinity Blade ∞").type(ItemType.WEAPON).rarity(ItemRarity.MYTHIC).material(Material.NETHERITE_SWORD)
            .stats(ItemStats.builder().dmg(70).str(60).intel(60).crit(30).critDmg(300).spd(1.0).build())
            .ability(abil("chaos_strike","Infinity Strike","§7Gains §a+2% damage§7 permanently per kill. Stacks infinitely (tracked via item XP).",AbilityTrigger.KILL_ENTITY,0,Map.of("per_kill_bonus",0.02)))
            .desc("The ultimate weapon. Every kill makes it stronger. All enchants scale with it.")
            .value(500000).maxUpgrade(10).skillReq("COMBAT",50).build());
    }

    // ─────────────────────────── ENCHANTED ARMOR ─────────────────────────

    private static void loadEnchantedArmor(ItemRegistry reg) {

        // Mid-tier
        loadArmorSet(reg, "ember",   "Ember Armor+",   ItemRarity.RARE,    "EMBER_PLUS_SET",   70, 25, 12, Material.IRON_HELMET,        "COMBAT", 5,  2000,  "Upgraded Flame armor. Fiery Touch enchant stacks with burn aura.");
        loadArmorSet(reg, "frost_p", "Frost Armor+",   ItemRarity.RARE,    "FROST_PLUS_SET",   70, 28, 12, Material.IRON_HELMET,        "COMBAT", 6,  2200,  "Upgraded Frost armor. Frost Bite enchant extends attacker slow.");
        loadArmorSet(reg, "shadow_p","Shadow Armor+",  ItemRarity.RARE,    "SHADOW_PLUS_SET",  75, 22, 18, Material.CHAINMAIL_HELMET,   "COMBAT", 8,  3500,  "Upgraded Shadow armor. Critical Eye enchant stacks with set bonus.");
        loadArmorSet(reg, "ranger",  "Ranger Armor+",  ItemRarity.EPIC,    "RANGER_SET",       80, 20, 20, Material.CHAINMAIL_HELMET,   "COMBAT",10,  5000,  "Ranger set. Swift Strike enchant boosts bow damage and speed.");
        loadArmorSet(reg, "miner_p", "Miner Armor+",   ItemRarity.EPIC,    "MINER_PLUS_SET",   90, 30, 15, Material.IRON_HELMET,        "MINING",10,  4500,  "Upgraded Miner armor. Excavation enchant stacks with mining bonus.");

        // Advanced
        loadArmorSet(reg, "void_p",  "Voidwalker Armor+", ItemRarity.LEGENDARY,"VOIDWALKER_PLUS_SET",130,40,40,Material.DIAMOND_HELMET, "COMBAT",28, 18000, "Enhanced Voidwalker. Void Strike enchant multiplies dark damage.");
        loadArmorSet(reg, "solar_g", "Solar Guardian Armor",ItemRarity.LEGENDARY,"SOLAR_GUARD_SET",125,45,35,Material.DIAMOND_HELMET,  "COMBAT",26, 20000, "Solar armor. Solar Charge enchant boosts daytime defense.");
        loadArmorSet(reg, "storm_p", "Storm Armor+",    ItemRarity.LEGENDARY,"STORM_PLUS_SET",   135,50,45, Material.DIAMOND_HELMET,   "COMBAT",30, 22000, "Enhanced Storm armor. Thunderous enchant adds more lightning strikes.");
        loadArmorSet(reg, "phantom", "Phantom Armor+",  ItemRarity.LEGENDARY,"PHANTOM_SET",      110,38,45, Material.CHAINMAIL_HELMET, "COMBAT",28, 19000, "Phantom set. Dodge enchant stacks with innate evasion.");
        loadArmorSet(reg, "titan_p", "Titan Bluf Armor",ItemRarity.LEGENDARY,"TITAN_BLUF_SET",   200,80,30, Material.DIAMOND_HELMET,   "COMBAT",32, 30000, "Massive defensive armor. Guardian Ward enchant pushes it to extremes.");

        // Endgame
        loadArmorSet(reg, "chaos_a", "Chaos Armor",    ItemRarity.MYTHIC,  "CHAOS_ARMOR_SET",  150,60,50, Material.NETHERITE_HELMET,  "COMBAT",38, 60000, "Chaos Armor. Chaos Touch enchant adds random defensive buffs on hit.");
        loadArmorSet(reg, "time_a",  "Time Armor",     ItemRarity.MYTHIC,  "TIME_ARMOR_SET",   160,65,55, Material.NETHERITE_HELMET,  "COMBAT",40, 70000, "Time Armor. Time Warp enchant reduces ALL cooldowns by %.");
        loadArmorSet(reg, "abyss_a", "Abyss Armor",    ItemRarity.MYTHIC,  "ABYSS_ARMOR_SET",  145,55,60, Material.NETHERITE_HELMET,  "COMBAT",40, 65000, "Abyss Armor. Abyss Drain enchant creates a life-drain aura.");
        loadArmorSet(reg, "reality_a","Reality Armor",  ItemRarity.MYTHIC,  "REALITY_ARMOR_SET",155,70,50, Material.NETHERITE_HELMET,  "COMBAT",42, 75000, "Reality Armor. Retribution enchant amplifies damage reflection.");
        loadArmorSet(reg, "infinity_a","Infinity Armor",ItemRarity.MYTHIC,  "INFINITY_ARMOR_SET",200,100,80,Material.NETHERITE_HELMET, "COMBAT",50,200000, "Infinity Armor. All enchants scale infinitely with player stats.");

        // Register set bonuses for new sets
        reg.registerSetBonus(new ArmorSetBonus("EMBER_PLUS_SET","Ember+","Burn attackers + Fiery Touch enchant stacks.",ItemStats.builder().def(15).intel(15).build(),List.of()));
        reg.registerSetBonus(new ArmorSetBonus("FROST_PLUS_SET","Frost+","Slow attackers + Frost Bite enchant extends duration.",ItemStats.builder().def(18).build(),List.of()));
        reg.registerSetBonus(new ArmorSetBonus("SHADOW_PLUS_SET","Shadow+","Set Bonus: +30% Crit Chance, +60% Crit Damage.",ItemStats.builder().crit(30).critDmg(60).build(),List.of()));
        reg.registerSetBonus(new ArmorSetBonus("RANGER_SET","Ranger","Set Bonus: +40% bow damage, +20% attack speed.",ItemStats.builder().dmg(15).spd(0.2).build(),List.of()));
        reg.registerSetBonus(new ArmorSetBonus("MINER_PLUS_SET","Miner+","Set Bonus: +40% mining speed, Night Vision.",ItemStats.builder().mine(25).spd(0.4).build(),List.of()));
        reg.registerSetBonus(new ArmorSetBonus("VOIDWALKER_PLUS_SET","Voidwalker+","Set Bonus: +100% dark damage, permanent Night Vision.",ItemStats.builder().intel(40).build(),List.of()));
        reg.registerSetBonus(new ArmorSetBonus("SOLAR_GUARD_SET","Solar Guardian","Set Bonus: +50% daytime defense, immunity to fire.",ItemStats.builder().def(30).build(),List.of()));
        reg.registerSetBonus(new ArmorSetBonus("STORM_PLUS_SET","Storm+","Set Bonus: Lightning on each hit (40% chance).",ItemStats.builder().intel(50).crit(20).build(),List.of()));
        reg.registerSetBonus(new ArmorSetBonus("PHANTOM_SET","Phantom","Set Bonus: 25% dodge, +40% crit chance.",ItemStats.builder().crit(40).build(),List.of()));
        reg.registerSetBonus(new ArmorSetBonus("TITAN_BLUF_SET","Titan Bluf","Set Bonus: Permanent Resistance III, full knockback immunity.",ItemStats.builder().def(80).hp(80).build(),List.of()));
        reg.registerSetBonus(new ArmorSetBonus("CHAOS_ARMOR_SET","Chaos","Set Bonus: Random defensive buff every 10s.",ItemStats.builder().def(40).intel(40).build(),List.of()));
        reg.registerSetBonus(new ArmorSetBonus("TIME_ARMOR_SET","Time","Set Bonus: All cooldowns reduced by 40%.",ItemStats.builder().intel(60).spd(0.3).build(),List.of()));
        reg.registerSetBonus(new ArmorSetBonus("ABYSS_ARMOR_SET","Abyss","Set Bonus: Abyss Drain aura deals 1 dmg/s to all nearby enemies.",ItemStats.builder().hp(60).intel(50).build(),List.of()));
        reg.registerSetBonus(new ArmorSetBonus("REALITY_ARMOR_SET","Reality","Set Bonus: Reflects 30% of all incoming damage.",ItemStats.builder().def(60).build(),List.of()));
        reg.registerSetBonus(new ArmorSetBonus("INFINITY_ARMOR_SET","Infinity","Set Bonus: All stats scale with total kills. Truly infinite.",ItemStats.builder().dmg(20).def(20).hp(30).str(20).intel(20).luck(20).build(),List.of()));
    }

    // ─────────────────────────── HELPERS ─────────────────────────────────

    private static void loadArmorSet(ItemRegistry reg, String prefix, String setName,
            ItemRarity rarity, String setId, int hp, int def, int intel,
            Material baseMat, String skill, int skillLvl, int baseValue, String desc) {
        reg.register(armor(prefix+"_helmet",     setName+" Helmet",     baseMat,                             rarity, setId, hp, def,   intel, baseValue,     skill, skillLvl, desc));
        reg.register(armor(prefix+"_chestplate", setName+" Chestplate", chestFor(baseMat),                   rarity, setId, hp, (int)(def*1.6), intel, (int)(baseValue*1.7), skill, skillLvl, desc));
        reg.register(armor(prefix+"_leggings",   setName+" Leggings",   legsFor(baseMat),                    rarity, setId, hp, (int)(def*1.3), intel, (int)(baseValue*1.35),skill, skillLvl, desc));
        reg.register(armor(prefix+"_boots",      setName+" Boots",      bootsFor(baseMat),                   rarity, setId, hp, (int)(def*0.8), intel, (int)(baseValue*0.8), skill, skillLvl, desc));
    }

    private static SBItem armor(String id, String name, Material mat, ItemRarity rarity, String setId,
            int hp, int def, int intel, int value, String skill, int skillLvl, String desc) {
        return SBItem.builder(id).name(name).type(ItemType.ARMOR).rarity(rarity).material(mat).setId(setId)
            .stats(ItemStats.builder().hp(hp).def(def).intel(intel).build())
            .desc(desc).value(value).maxUpgrade(5)
            .skillReq(skill, skillLvl).build();
    }

    private static SBItem mat(String id, String name, Material mat, ItemRarity rarity, ItemStats stats, String desc, int value) {
        return SBItem.builder(id).name(name).type(ItemType.MATERIAL).rarity(rarity).material(mat)
            .stats(stats).desc(desc).value(value).build();
    }

    private static ItemAbility abil(String id, String name, String desc, AbilityTrigger trigger, long cd, Map<String,Double> params) {
        return new ItemAbility(id, name, desc, trigger, cd, params);
    }

    private static Material chestFor(Material helm) {
        return switch (helm) {
            case LEATHER_HELMET -> Material.LEATHER_CHESTPLATE;
            case IRON_HELMET    -> Material.IRON_CHESTPLATE;
            case CHAINMAIL_HELMET -> Material.CHAINMAIL_CHESTPLATE;
            case DIAMOND_HELMET -> Material.DIAMOND_CHESTPLATE;
            case NETHERITE_HELMET -> Material.NETHERITE_CHESTPLATE;
            default -> Material.IRON_CHESTPLATE;
        };
    }
    private static Material legsFor(Material helm) {
        return switch (helm) {
            case LEATHER_HELMET -> Material.LEATHER_LEGGINGS;
            case IRON_HELMET    -> Material.IRON_LEGGINGS;
            case CHAINMAIL_HELMET -> Material.CHAINMAIL_LEGGINGS;
            case DIAMOND_HELMET -> Material.DIAMOND_LEGGINGS;
            case NETHERITE_HELMET -> Material.NETHERITE_LEGGINGS;
            default -> Material.IRON_LEGGINGS;
        };
    }
    private static Material bootsFor(Material helm) {
        return switch (helm) {
            case LEATHER_HELMET -> Material.LEATHER_BOOTS;
            case IRON_HELMET    -> Material.IRON_BOOTS;
            case CHAINMAIL_HELMET -> Material.CHAINMAIL_BOOTS;
            case DIAMOND_HELMET -> Material.DIAMOND_BOOTS;
            case NETHERITE_HELMET -> Material.NETHERITE_BOOTS;
            default -> Material.IRON_BOOTS;
        };
    }
}
