package com.peropixel.sbitems.registry;

import com.peropixel.sbitems.model.*;
import com.peropixel.sbitems.registry.EnchantedMaterialLoader;
import org.bukkit.Material;
import java.util.*;

/**
 * Defines all 62 SBItems across every category specified in the design doc.
 * All items are unbreakable, stat-driven, and ability-coded.
 *
 * Stat philosophy (per design note):
 *   Weapons: DMG, STRENGTH, INTELLIGENCE, CRIT_CHANCE, CRIT_DAMAGE, ATTACK_SPEED
 *   Tools:   MINING_POWER / FARMING_FORTUNE / LUCK + specific active abilities
 *   Armor:   HEALTH, DEFENSE, INTELLIGENCE (per-piece); DAMAGE via set bonus
 *   Artifacts/Special: LUCK, FARMING_FORTUNE, MINING_POWER, cosmetic buffs
 *
 * Rarity colors automatically applied by SBItem.buildItemStack().
 * Every ability with an active trigger has a cooldown.
 */
public class ItemDefinitionLoader {

    public static void loadAll(ItemRegistry reg) {
        EnchantedMaterialLoader.loadAll(reg); // 50 enchanted materials + 30 enchanted gear
        loadWeapons(reg);
        loadMiningTools(reg);
        loadFarmingTools(reg);
        loadForagingTools(reg);
        loadFishingTools(reg);
        loadArmorSets(reg);
        loadArtifacts(reg);
        loadSpecialItems(reg);
        loadSynergies(reg);
    }

    // ─────────────────────────── WEAPONS ────────────────────────────

    private static void loadWeapons(ItemRegistry reg) {

        // 1. Rusty Blade — COMMON early sword
        reg.register(SBItem.builder("rusty_blade")
            .name("Rusty Blade").type(ItemType.WEAPON).rarity(ItemRarity.COMMON).material(Material.IRON_SWORD)
            .stats(ItemStats.builder().dmg(8).str(4).intel(0).crit(5).critDmg(20).spd(1.0).build())
            .ability(abil("blade_break","Brittle Metal","§7Has a 10% chance to lose §c1 durability§7 on each hit (visual effect).","Rusty, but deadly... sometimes.",AbilityTrigger.HIT_ENTITY,0,Map.of("break_chance",0.10)))
            .desc("A worn iron blade scavenged from a chest. Still cuts.").value(50).maxUpgrade(3).build());

        // 2. Wooden Fang — COMMON fast dagger
        reg.register(SBItem.builder("wooden_fang")
            .name("Wooden Fang").type(ItemType.WEAPON).rarity(ItemRarity.COMMON).material(Material.WOODEN_SWORD)
            .stats(ItemStats.builder().dmg(5).str(2).intel(0).crit(12).critDmg(25).spd(1.5).build())
            .desc("Lightweight splinter. Attacks incredibly fast, deals little.").value(30).maxUpgrade(2).build());

        // 3. Stonebreaker Sword — COMMON vs stone mobs
        reg.register(SBItem.builder("stonebreaker_sword")
            .name("Stonebreaker Sword").type(ItemType.WEAPON).rarity(ItemRarity.COMMON).material(Material.STONE_SWORD)
            .stats(ItemStats.builder().dmg(10).str(6).intel(0).crit(5).critDmg(20).spd(0.9).build())
            .ability(abil("stone_slayer","Stone Slayer","§7Deals §a+30%§7 damage to stone-type mobs (Silverfish, Guardians, Golems).","",AbilityTrigger.PASSIVE,0,Map.of("stone_bonus",0.30)))
            .desc("Chipped stone blade infused with anti-rock minerals.").value(80).maxUpgrade(3).build());

        // 4. Scrap Dagger — UNCOMMON high-crit
        reg.register(SBItem.builder("scrap_dagger")
            .name("Scrap Dagger").type(ItemType.WEAPON).rarity(ItemRarity.UNCOMMON).material(Material.WOODEN_AXE)
            .stats(ItemStats.builder().dmg(7).str(3).intel(0).crit(30).critDmg(180).spd(1.4).build())
            .desc("Razor-sharp scrap metal. Low base damage, devastating crits.").value(120).maxUpgrade(4).build());

        // 5. Hunter's Bow — UNCOMMON animal bonus
        reg.register(SBItem.builder("hunters_bow")
            .name("Hunter's Bow").type(ItemType.WEAPON).rarity(ItemRarity.UNCOMMON).material(Material.BOW)
            .stats(ItemStats.builder().dmg(12).str(5).intel(0).crit(10).critDmg(50).spd(0.7).build())
            .ability(abil("prey_mark","Prey Mark","§7Deals §a+40%§7 damage to passive animals.","",AbilityTrigger.PASSIVE,0,Map.of("animal_bonus",0.40)))
            .desc("Crafted by an island ranger. Passive creatures beware.").value(200).maxUpgrade(4).build());

        // 6. Ember Sword — RARE burn
        reg.register(SBItem.builder("ember_sword")
            .name("Ember Sword").type(ItemType.WEAPON).rarity(ItemRarity.RARE).material(Material.BLAZE_ROD)
            .stats(ItemStats.builder().dmg(18).str(12).intel(8).crit(10).critDmg(80).spd(1.0).build())
            .ability(abil("ember_strike","Ember Strike","§7Sets target on fire for §c3 seconds§7 on hit, dealing §c1.5 damage/sec§7.",
                "Lights 'em up.",AbilityTrigger.HIT_ENTITY,0,Map.of("fire_ticks",60.0,"fire_damage",1.5)))
            .desc("Forged in volcanic stone. Applies burn on every strike.").value(800).maxUpgrade(5).skillReq("COMBAT",10).build());

        // 7. Thunder Strike Blade — RARE lightning
        reg.register(SBItem.builder("thunder_strike_blade")
            .name("Thunder Strike Blade").type(ItemType.WEAPON).rarity(ItemRarity.RARE).material(Material.IRON_SWORD)
            .stats(ItemStats.builder().dmg(20).str(14).intel(10).crit(8).critDmg(90).spd(0.9).build())
            .ability(abil("lightning_call","Lightning Call","§7§b10%§7 chance to strike lightning at the enemy on hit.",
                "Thunder rolls.",AbilityTrigger.HIT_ENTITY,0,Map.of("lightning_chance",0.10)))
            .desc("Crackles with static energy. Enemies fear the storm.").value(1200).maxUpgrade(5).skillReq("COMBAT",12).build());

        // 8. Frost Fang — RARE slow
        reg.register(SBItem.builder("frost_fang")
            .name("Frost Fang").type(ItemType.WEAPON).rarity(ItemRarity.RARE).material(Material.DIAMOND_SWORD)
            .stats(ItemStats.builder().dmg(19).str(13).intel(12).crit(12).critDmg(75).spd(0.95).build())
            .ability(abil("frost_bite","Frost Bite","§7Applies §9Slowness II§7 to the target for §95 seconds§7 on hit.",
                "Ice to meet you.",AbilityTrigger.HIT_ENTITY,0,Map.of("slow_ticks",100.0,"slow_amp",1.0)))
            .desc("A blade carved from glacial ice. Never fully melts.").value(1100).maxUpgrade(5).skillReq("COMBAT",11).build());

        // 9. Blood Drinker — EPIC lifesteal
        reg.register(SBItem.builder("blood_drinker")
            .name("Blood Drinker").type(ItemType.WEAPON).rarity(ItemRarity.EPIC).material(Material.IRON_SWORD)
            .stats(ItemStats.builder().dmg(24).str(18).intel(5).crit(15).critDmg(100).spd(1.0).build())
            .ability(abil("lifesteal","Lifesteal","§7Restores §a15%§7 of damage dealt as HP on each hit.",
                "What you take, you keep.",AbilityTrigger.HIT_ENTITY,0,Map.of("steal_pct",0.15)))
            .desc("Vampiric edge that hungers for vitality.").value(3000).maxUpgrade(5).skillReq("COMBAT",18).build());

        // 10. Shadow Dagger — EPIC back damage
        reg.register(SBItem.builder("shadow_dagger")
            .name("Shadow Dagger").type(ItemType.WEAPON).rarity(ItemRarity.EPIC).material(Material.WOODEN_AXE)
            .stats(ItemStats.builder().dmg(22).str(10).intel(18).crit(25).critDmg(200).spd(1.4).build())
            .ability(abil("backstab","Backstab","§7§a+80%§7 damage if the target isn't looking at you.",
                "Strike from the shadow.",AbilityTrigger.HIT_ENTITY,0,Map.of("backstab_bonus",0.80)))
            .desc("Forged in shadow. Most dangerous when unseen.").value(3500).maxUpgrade(5).skillReq("COMBAT",20).build());

        // 11. Void Reaver — EPIC darkness bonus
        reg.register(SBItem.builder("void_reaver")
            .name("Void Reaver").type(ItemType.WEAPON).rarity(ItemRarity.EPIC).material(Material.DIAMOND_SWORD)
            .stats(ItemStats.builder().dmg(28).str(20).intel(15).crit(15).critDmg(120).spd(0.9).build())
            .ability(abil("void_surge","Void Surge","§7Deals §a+50%§7 extra damage in dark areas (sky light ≤ 7).",
                "Darkness fuels its hunger.",AbilityTrigger.PASSIVE,0,Map.of("dark_bonus",0.50,"light_threshold",7.0)))
            .desc("Carved from the void. Thrives in darkness.").value(5000).maxUpgrade(7).skillReq("COMBAT",22).build());

        // 12. Solar Blade — EPIC daytime
        reg.register(SBItem.builder("solar_blade")
            .name("Solar Blade").type(ItemType.WEAPON).rarity(ItemRarity.EPIC).material(Material.GOLDEN_SWORD)
            .stats(ItemStats.builder().dmg(30).str(22).intel(12).crit(12).critDmg(110).spd(1.0).build())
            .ability(abil("solar_flare","Solar Flare","§7§a+40%§7 damage and blinds target for §c2s§7 during daytime.",
                "Channel the sun.",AbilityTrigger.PASSIVE,0,Map.of("day_bonus",0.40)))
            .desc("Radiant blade. Weakens under moonlight.").value(5500).maxUpgrade(7).skillReq("COMBAT",23).build());

        // 13. Sonic Blade — EPIC sonic boom
        reg.register(SBItem.builder("sonic_blade")
            .name("Sonic Blade").type(ItemType.WEAPON).rarity(ItemRarity.EPIC).material(Material.IRON_SWORD)
            .stats(ItemStats.builder().dmg(26).str(18).intel(20).crit(14).critDmg(130).spd(1.1).build())
            .ability(abil("sonic_boom","Sonic Boom","§7§e[Right Click]§7 Release a sonic shockwave dealing §c8 damage§7 in a §b5-block radius§7 and applying §cNausea§7 for §b3s§7.",
                "Warden-class sonic technology.",AbilityTrigger.RIGHT_CLICK,8000,Map.of("aoe_radius",5.0,"aoe_damage",8.0,"nausea_ticks",60.0)))
            .desc("Reverberates with warden frequency. Deafening on impact.").value(6000).maxUpgrade(7).skillReq("COMBAT",24).build());

        // 14. Bloody Blade — EPIC bleeding swipe
        reg.register(SBItem.builder("bloody_blade")
            .name("Bloody Blade 🔪").type(ItemType.WEAPON).rarity(ItemRarity.EPIC).material(Material.IRON_SWORD)
            .stats(ItemStats.builder().dmg(25).str(18).intel(10).crit(18).critDmg(140).spd(1.0).build())
            .ability(abil("bleeding_swipe","Bleeding Swipe",
                "§7§e[Right Click]§7 Enemies in §b5 blocks§7 start §cbleeding§7 — lose §c1% max HP/sec§7 for §c10 seconds§7.",
                "They won't stop bleeding.",AbilityTrigger.RIGHT_CLICK,60000,Map.of("range",5.0,"bleed_ticks",200.0,"hp_pct_per_tick",0.01)))
            .desc("Once it draws blood, it craves more.").value(5800).maxUpgrade(7).skillReq("COMBAT",22).build());

        // 15. Lunar Edge — EPIC night
        reg.register(SBItem.builder("lunar_edge")
            .name("Lunar Edge").type(ItemType.WEAPON).rarity(ItemRarity.EPIC).material(Material.GOLDEN_SWORD)
            .stats(ItemStats.builder().dmg(29).str(21).intel(14).crit(14).critDmg(115).spd(1.0).build())
            .ability(abil("moonlight","Moonlight","§7§a+50%§7 damage at night, restores §a2 HP§7 per kill.",
                "The moon lends its power.",AbilityTrigger.PASSIVE,0,Map.of("night_bonus",0.50,"hp_regen",2.0)))
            .desc("Pale silver blade. Awakens under moonlight.").value(5500).maxUpgrade(7).skillReq("COMBAT",23).build());

        // 16. Gravity Hammer — LEGENDARY AoE knockback
        reg.register(SBItem.builder("gravity_hammer")
            .name("Gravity Hammer").type(ItemType.WEAPON).rarity(ItemRarity.LEGENDARY).material(Material.IRON_AXE)
            .stats(ItemStats.builder().dmg(40).str(35).intel(8).crit(8).critDmg(80).spd(0.6).build())
            .ability(abil("gravity_slam","Gravity Slam","§7§e[Right Click]§7 Pull enemies in §b6 blocks§7 toward you, then fling them §c3 blocks§7 away and deal §c12 damage§7.",
                "Physics is a suggestion.",AbilityTrigger.RIGHT_CLICK,12000,Map.of("pull_radius",6.0,"knockback_mult",3.0,"slam_damage",12.0)))
            .desc("Unnaturally heavy. Bends the physics of space nearby.").value(15000).maxUpgrade(7).skillReq("COMBAT",28).build());

        // 17. Phantom Bow — LEGENDARY pierce
        reg.register(SBItem.builder("phantom_bow")
            .name("Phantom Bow").type(ItemType.WEAPON).rarity(ItemRarity.LEGENDARY).material(Material.BOW)
            .stats(ItemStats.builder().dmg(35).str(20).intel(15).crit(20).critDmg(160).spd(0.8).build())
            .ability(abil("phase_arrow","Phase Arrow","§7Arrows pass through up to §b3 enemies§7, dealing §a80%§7 damage per entity.",
                "It does not stop.",AbilityTrigger.PASSIVE,0,Map.of("pierce_count",3.0,"damage_pct",0.80)))
            .desc("Spectral arrows that pass through the living.").value(18000).maxUpgrade(8).skillReq("COMBAT",30).build());

        // 18. Chaos Blade — LEGENDARY random effect
        reg.register(SBItem.builder("chaos_blade")
            .name("Chaos Blade").type(ItemType.WEAPON).rarity(ItemRarity.LEGENDARY).material(Material.DIAMOND_SWORD)
            .stats(ItemStats.builder().dmg(38).str(30).intel(25).crit(18).critDmg(150).spd(0.95).build())
            .ability(abil("chaos_strike","Chaos Strike","§7Each hit applies a §dRANDOM§7 effect: fire, ice, lightning, bleed, poison, or heal.",
                "Order is a lie.",AbilityTrigger.HIT_ENTITY,0,Map.of("num_effects",1.0)))
            .desc("Unstable legendary. No two hits are the same.").value(20000).maxUpgrade(8).skillReq("COMBAT",32).build());

        // 19. Time Cutter — LEGENDARY double hit
        reg.register(SBItem.builder("time_cutter")
            .name("Time Cutter").type(ItemType.WEAPON).rarity(ItemRarity.LEGENDARY).material(Material.DIAMOND_SWORD)
            .stats(ItemStats.builder().dmg(36).str(28).intel(30).crit(22).critDmg(140).spd(1.1).build())
            .ability(abil("time_split","Time Split","§7§b20%§7 chance to hit twice in one attack (second hit deals §a60%§7 damage).",
                "Cut through seconds.",AbilityTrigger.HIT_ENTITY,0,Map.of("double_chance",0.20,"second_pct",0.60)))
            .desc("Edges exist in two timelines simultaneously.").value(22000).maxUpgrade(8).skillReq("COMBAT",33).build());

        // 20. Abyssal Scythe — LEGENDARY AoE lifesteal
        reg.register(SBItem.builder("abyssal_scythe")
            .name("Abyssal Scythe").type(ItemType.WEAPON).rarity(ItemRarity.LEGENDARY).material(Material.IRON_AXE)
            .stats(ItemStats.builder().dmg(42).str(32).intel(20).crit(15).critDmg(130).spd(0.75).build())
            .ability(abil("death_harvest","Death Harvest","§7§e[Right Click]§7 Swing dealing §c6 damage§7 to ALL entities in §b4 blocks§7, healing you for §a20%§7 of total damage.",
                "Harvest the living.",AbilityTrigger.RIGHT_CLICK,10000,Map.of("aoe_radius",4.0,"aoe_damage",6.0,"heal_pct",0.20)))
            .desc("Reaps life from any it cuts.").value(25000).maxUpgrade(8).skillReq("COMBAT",35).build());

        // 21. Stormcaller Staff — LEGENDARY magic chain lightning
        reg.register(SBItem.builder("stormcaller_staff")
            .name("Stormcaller Staff").type(ItemType.WEAPON).rarity(ItemRarity.LEGENDARY).material(Material.BLAZE_ROD)
            .stats(ItemStats.builder().dmg(20).str(10).intel(60).crit(15).critDmg(120).spd(0.6).build())
            .ability(abil("chain_lightning","Chain Lightning","§7§e[Right Click]§7 Fire chain lightning that §bjumps§7 to §b5 enemies§7 within §b6 blocks§7, dealing §c10 damage§7 per jump.",
                "The storm obeys.",AbilityTrigger.RIGHT_CLICK,5000,Map.of("jump_count",5.0,"jump_range",6.0,"damage_per_jump",10.0)))
            .desc("Staff infused with storm essence. Pure magical devastation.").value(28000).maxUpgrade(8).skillReq("COMBAT",35).build());

        // 22. Reality Breaker — MYTHIC unstable
        reg.register(SBItem.builder("reality_breaker")
            .name("Reality Breaker").type(ItemType.WEAPON).rarity(ItemRarity.MYTHIC).material(Material.NETHERITE_SWORD)
            .stats(ItemStats.builder().dmg(60).str(50).intel(50).crit(25).critDmg(250).spd(1.0).build())
            .ability(abil("reality_rend","Reality Rend","§7Each attack deals §d10-100 bonus damage§7 randomly — truly unstable.",
                "The fabric tears.",AbilityTrigger.HIT_ENTITY,0,Map.of("min_bonus",10.0,"max_bonus",100.0)))
            .ability(abil("dimension_shift","Dimension Shift","§7§e[Right Click]§7 Teleport §b10 blocks§7 in your facing direction and deal §c25 damage§7 to any entity you pass through.",
                "Step between worlds.",AbilityTrigger.RIGHT_CLICK,15000,Map.of("distance",10.0,"pass_damage",25.0)))
            .desc("A weapon that shouldn't exist. Damage fluctuates wildly.").value(100000).maxUpgrade(10).skillReq("COMBAT",40).build());
    }

    // ─────────────────────────── MINING TOOLS ───────────────────────

    private static void loadMiningTools(ItemRegistry reg) {

        // 23. Iron Drill
        reg.register(SBItem.builder("iron_drill")
            .name("Iron Drill").type(ItemType.TOOL).rarity(ItemRarity.UNCOMMON).material(Material.IRON_PICKAXE)
            .stats(ItemStats.builder().mine(20).spd(1.2).build())
            .ability(abil("drill_speed","Drill Speed","§7Mines stone-type blocks §a30%§7 faster.",
                "",AbilityTrigger.PASSIVE,0,Map.of("speed_bonus",0.30)))
            .desc("Mechanical drill head. Cuts through rock efficiently.").value(400).maxUpgrade(5).build());

        // 24. Crystal Pickaxe
        reg.register(SBItem.builder("crystal_pickaxe")
            .name("Crystal Pickaxe").type(ItemType.TOOL).rarity(ItemRarity.RARE).material(Material.DIAMOND_PICKAXE)
            .stats(ItemStats.builder().mine(35).luck(10).build())
            .ability(abil("crystal_luck","Crystal Fortune","§7§a15%§7 chance to receive §adouble drops§7 from ore.",
                "",AbilityTrigger.BLOCK_BREAK,0,Map.of("double_chance",0.15)))
            .desc("Crystalline edge refracts light and luck.").value(2000).maxUpgrade(6).skillReq("MINING",10).build());

        // 25. Deepcore Breaker
        reg.register(SBItem.builder("deepcore_breaker")
            .name("Deepcore Breaker").type(ItemType.TOOL).rarity(ItemRarity.RARE).material(Material.DIAMOND_PICKAXE)
            .stats(ItemStats.builder().mine(40).build())
            .ability(abil("cave_mastery","Cave Mastery","§7§a+50%§7 mining speed and §a+20%§7 drops when underground (Y < 0).",
                "",AbilityTrigger.PASSIVE,0,Map.of("speed_bonus",0.50,"drop_bonus",0.20)))
            .desc("Designed for the deep. Gets stronger the lower you go.").value(2500).maxUpgrade(6).skillReq("MINING",12).build());

        // 26. Seismic Pickaxe
        reg.register(SBItem.builder("seismic_pickaxe")
            .name("Seismic Pickaxe").type(ItemType.TOOL).rarity(ItemRarity.EPIC).material(Material.DIAMOND_PICKAXE)
            .stats(ItemStats.builder().mine(50).str(10).build())
            .ability(abil("seismic_blast","Seismic Blast","§7§e[Right Click]§7 Breaks a §b3×3 area§7 of blocks in front of you instantly.",
                "The earth trembles.",AbilityTrigger.RIGHT_CLICK,20000,Map.of("radius",1.0)))
            .desc("Creates shockwaves that mine in a radius.").value(8000).maxUpgrade(7).skillReq("MINING",20).build());

        // 27. Void Extractor
        reg.register(SBItem.builder("void_extractor")
            .name("Void Extractor").type(ItemType.TOOL).rarity(ItemRarity.LEGENDARY).material(Material.NETHERITE_PICKAXE)
            .stats(ItemStats.builder().mine(80).luck(25).build())
            .ability(abil("void_pull","Void Pull","§7§b5%§7 chance per ore to extract a §5rare material§7 (Dimensional Shard, Ancient Fragment).",
                "Pull riches from the void.",AbilityTrigger.BLOCK_BREAK,0,Map.of("rare_chance",0.05)))
            .desc("Tears rare materials from the fabric of stone.").value(30000).maxUpgrade(8).skillReq("MINING",30).build());
    }

    // ─────────────────────────── FARMING TOOLS ──────────────────────

    private static void loadFarmingTools(ItemRegistry reg) {

        // 28. Harvest Scythe
        reg.register(SBItem.builder("harvest_scythe")
            .name("Harvest Scythe").type(ItemType.TOOL).rarity(ItemRarity.RARE).material(Material.IRON_AXE)
            .stats(ItemStats.builder().farm(25).build())
            .ability(abil("aoe_harvest","AoE Harvest","§7Harvests all mature crops in a §b3×3§7 area when you break one.",
                "One swing, many yields.",AbilityTrigger.BLOCK_BREAK,0,Map.of("radius",1.0)))
            .desc("Enchanted scythe that sweeps through crops.").value(1500).maxUpgrade(5).skillReq("FARMING",10).build());

        // 29. Growth Wand
        reg.register(SBItem.builder("growth_wand")
            .name("Growth Wand").type(ItemType.TOOL).rarity(ItemRarity.RARE).material(Material.BLAZE_ROD)
            .stats(ItemStats.builder().farm(20).intel(15).build())
            .ability(abil("growth_burst","Growth Burst","§7§e[Right Click]§7 Instantly grows all crops in a §b5×5§7 area around you by §b1 growth stage§7.",
                "Life in bloom.",AbilityTrigger.RIGHT_CLICK,30000,Map.of("radius",2.0,"stages",1.0)))
            .desc("Radiates life energy that accelerates plant growth.").value(2000).maxUpgrade(5).skillReq("FARMING",12).build());

        // 30. Rancher Stick
        reg.register(SBItem.builder("rancher_stick")
            .name("Rancher Stick").type(ItemType.TOOL).rarity(ItemRarity.UNCOMMON).material(Material.STICK)
            .stats(ItemStats.builder().farm(15).luck(8).build())
            .ability(abil("rancher_luck","Rancher Luck","§7Animals killed while holding this drop §a+50%§7 more loot.",
                "Happy animals, better drops.",AbilityTrigger.PASSIVE,0,Map.of("drop_bonus",0.50)))
            .desc("Magical herding staff that blesses animal drops.").value(500).maxUpgrade(4).build());

        // 31. Mutator Hoe
        reg.register(SBItem.builder("mutator_hoe")
            .name("Mutator Hoe").type(ItemType.TOOL).rarity(ItemRarity.EPIC).material(Material.GOLDEN_HOE)
            .stats(ItemStats.builder().farm(30).intel(20).build())
            .ability(abil("mutation_seed","Mutation Seed","§7§b10%§7 chance to produce a §5mutated crop§7 variant with §a+100%§7 yield when harvested.",
                "Nature... finds a way.",AbilityTrigger.BLOCK_BREAK,0,Map.of("mutate_chance",0.10)))
            .desc("Channeling unstable energy into the soil.").value(5000).maxUpgrade(6).skillReq("FARMING",20).build());

        // 32. Golden Seeder
        reg.register(SBItem.builder("golden_seeder")
            .name("Golden Seeder").type(ItemType.TOOL).rarity(ItemRarity.LEGENDARY).material(Material.GOLDEN_HOE)
            .stats(ItemStats.builder().farm(50).luck(20).build())
            .ability(abil("auto_replant","Auto Replant","§7Automatically replants crops after harvesting. Consumes seeds from inventory.",
                "The land renews itself.",AbilityTrigger.BLOCK_BREAK,0,Map.of("auto_replant",1.0)))
            .desc("Legendary farming tool. Endless cycle of growth.").value(20000).maxUpgrade(7).skillReq("FARMING",30).build());
    }

    // ─────────────────────────── FORAGING TOOLS ─────────────────────

    private static void loadForagingTools(ItemRegistry reg) {

        // 33. Jungle Axe
        reg.register(SBItem.builder("jungle_axe")
            .name("Jungle Axe").type(ItemType.TOOL).rarity(ItemRarity.RARE).material(Material.DIAMOND_AXE)
            .stats(ItemStats.builder().mine(20).spd(1.3).build())
            .ability(abil("tree_topple","Tree Topple","§7§e[Right Click]§7 Fells all connected logs in a tree within §b10 blocks§7 instantly.",
                "The whole tree falls.",AbilityTrigger.RIGHT_CLICK,10000,Map.of("range",10.0)))
            .ability(abil("fast_chop","Fast Chop","§7Chops logs §a40%§7 faster than Diamond Axe.",
                "",AbilityTrigger.PASSIVE,0,Map.of("speed_bonus",0.40)))
            .desc("Enchanted axe that fells entire trees with one swing.").value(2500).maxUpgrade(5).skillReq("FORAGING",10).build());

        // 34. Golden Axe
        reg.register(SBItem.builder("golden_axe")
            .name("Golden Axe").type(ItemType.TOOL).rarity(ItemRarity.RARE).material(Material.GOLDEN_AXE)
            .stats(ItemStats.builder().mine(18).luck(15).build())
            .ability(abil("golden_log","Golden Log","§7§b20%§7 chance to get §adouble drops§7 from logs.",
                "",AbilityTrigger.BLOCK_BREAK,0,Map.of("double_chance",0.20)))
            .desc("Lucky golden axe blessed with log-doubling magic.").value(2000).maxUpgrade(5).skillReq("FORAGING",8).build());

        // 35. Giant Axe
        reg.register(SBItem.builder("giant_axe")
            .name("Giant Axe").type(ItemType.TOOL).rarity(ItemRarity.EPIC).material(Material.NETHERITE_AXE)
            .stats(ItemStats.builder().mine(40).str(20).build())
            .ability(abil("titan_sweep","Titan Sweep","§7Breaks all logs within §b50 blocks§7 in a massive area sweep.",
                "Nothing stands before it.",AbilityTrigger.RIGHT_CLICK,30000,Map.of("range",50.0)))
            .desc("Colossal axe of legendary foragers. Massive range.").value(12000).maxUpgrade(7).skillReq("FORAGING",25).build());

        // 36. Stack Bag (three sizes)
        reg.register(SBItem.builder("stack_bag_small")
            .name("Stack Bag (Small)").type(ItemType.SPECIAL).rarity(ItemRarity.UNCOMMON).material(Material.BROWN_SHULKER_BOX)
            .stats(ItemStats.builder().luck(5).build())
            .ability(abil("backpack_small","Backpack (Small)","§7Opens a §b9-slot§7 personal backpack inventory.",
                "More space to carry.",AbilityTrigger.RIGHT_CLICK,0,Map.of("slots",9.0)))
            .desc("Small backpack. Opens a personal 9-slot storage.").value(500).build());

        reg.register(SBItem.builder("stack_bag_medium")
            .name("Stack Bag (Medium)").type(ItemType.SPECIAL).rarity(ItemRarity.RARE).material(Material.PURPLE_SHULKER_BOX)
            .stats(ItemStats.builder().luck(8).build())
            .ability(abil("backpack_medium","Backpack (Medium)","§7Opens a §b18-slot§7 personal backpack inventory.",
                "",AbilityTrigger.RIGHT_CLICK,0,Map.of("slots",18.0)))
            .desc("Medium backpack. 18 personal inventory slots.").value(2000).build());

        reg.register(SBItem.builder("stack_bag_large")
            .name("Stack Bag (Large)").type(ItemType.SPECIAL).rarity(ItemRarity.EPIC).material(Material.CYAN_SHULKER_BOX)
            .stats(ItemStats.builder().luck(12).build())
            .ability(abil("backpack_large","Backpack (Large)","§7Opens a §b27-slot§7 personal backpack inventory.",
                "",AbilityTrigger.RIGHT_CLICK,0,Map.of("slots",27.0)))
            .desc("Large backpack. Full 27-slot personal storage.").value(8000).build());
    }

    // ─────────────────────────── FISHING TOOLS ──────────────────────

    private static void loadFishingTools(ItemRegistry reg) {

        // 37. Fisher Pie — consumable
        reg.register(SBItem.builder("fisher_pie")
            .name("Fisher Pie 🥧").type(ItemType.CONSUMABLE).rarity(ItemRarity.UNCOMMON).material(Material.PUMPKIN_PIE)
            .ability(abil("fishing_boost","Fishing Boost","§7Gives §eLuck of the Sea III§7 effect and §a+30%§7 reel speed for §b10 minutes§7.",
                "Tastes like the sea.",AbilityTrigger.CONSUME,0,Map.of("duration_ticks",12000.0,"lure_amp",2.0,"speed_bonus",0.30)))
            .desc("Baked with sea crystals. Greatly boosts fishing speed for 10 min.").value(300).build());

        // 38. Superior Rod
        reg.register(SBItem.builder("superior_rod")
            .name("Superior Rod").type(ItemType.TOOL).rarity(ItemRarity.RARE).material(Material.FISHING_ROD)
            .stats(ItemStats.builder().luck(20).spd(1.3).build())
            .ability(abil("fast_reel","Fast Reel","§7Reel speed §a+40%§7. Bobber reaches hook point §c30%§7 faster.",
                "Blink and you'll miss it.",AbilityTrigger.PASSIVE,0,Map.of("reel_bonus",0.40)))
            .desc("Engineered for speed. The fastest fishing rod available.").value(1500).maxUpgrade(5).skillReq("FISHING",10).build());

        // 39. Golden Rod
        reg.register(SBItem.builder("golden_rod")
            .name("Golden Rod").type(ItemType.TOOL).rarity(ItemRarity.EPIC).material(Material.FISHING_ROD)
            .stats(ItemStats.builder().luck(40).farm(10).build())
            .ability(abil("golden_catch","Golden Catch","§7§b25%§7 chance to catch §adouble fish§7 and §a15%§7 chance for §5rare treasure§7.",
                "Fortune favors the golden hook.",AbilityTrigger.PASSIVE,0,Map.of("double_chance",0.25,"rare_chance",0.15)))
            .desc("Gilded rod blessed with luck. Doubles catches often.").value(6000).maxUpgrade(6).skillReq("FISHING",20).build());
    }

    // ─────────────────────────── ARMOR SETS ─────────────────────────

    private static void loadArmorSets(ItemRegistry reg) {

        // 40. Stone Guard Set — COMMON
        String stoneSet = "STONE_GUARD_SET";
        reg.register(armor("stone_guard_helmet",   "Stone Guard Helmet",   Material.LEATHER_HELMET,     ItemRarity.COMMON, stoneSet, 30, 10, 0, 150));
        reg.register(armor("stone_guard_chestplate","Stone Guard Chestplate",Material.LEATHER_CHESTPLATE,ItemRarity.COMMON, stoneSet, 30, 15, 0, 250));
        reg.register(armor("stone_guard_leggings",  "Stone Guard Leggings",  Material.LEATHER_LEGGINGS,  ItemRarity.COMMON, stoneSet, 30, 12, 0, 200));
        reg.register(armor("stone_guard_boots",     "Stone Guard Boots",     Material.LEATHER_BOOTS,     ItemRarity.COMMON, stoneSet, 30, 8,  0, 120));
        reg.registerSetBonus(new ArmorSetBonus(stoneSet,"Stone Guard","Reduces all incoming damage by 10%.",
            ItemStats.builder().def(20).build(),List.of()));

        // 41. Farmer Set — UNCOMMON
        String farmerSet = "FARMER_SET";
        reg.register(armor("farmer_hat",            "Farmer Hat",            Material.LEATHER_HELMET,     ItemRarity.UNCOMMON, farmerSet, 35, 8, 5,  200));
        reg.register(armor("farmer_vest",           "Farmer Vest",           Material.LEATHER_CHESTPLATE, ItemRarity.UNCOMMON, farmerSet, 35, 10, 5, 320));
        reg.register(armor("farmer_trousers",       "Farmer Trousers",       Material.LEATHER_LEGGINGS,   ItemRarity.UNCOMMON, farmerSet, 35, 8, 5,  260));
        reg.register(armor("farmer_boots",          "Farmer Boots",          Material.LEATHER_BOOTS,      ItemRarity.UNCOMMON, farmerSet, 35, 6, 5,  150));
        reg.registerSetBonus(new ArmorSetBonus(farmerSet,"Farmer","Set Bonus: +25% crop yield and +15 Farming Fortune.",
            ItemStats.builder().farm(15).luck(5).build(),List.of()));

        // 42. Miner Set — UNCOMMON
        String minerSet = "MINER_SET";
        reg.register(armor("miner_helmet",          "Miner Helmet",          Material.IRON_HELMET,        ItemRarity.UNCOMMON, minerSet, 40, 12, 0, 300));
        reg.register(armor("miner_chestplate",      "Miner Chestplate",      Material.IRON_CHESTPLATE,    ItemRarity.UNCOMMON, minerSet, 40, 18, 0, 500));
        reg.register(armor("miner_leggings",        "Miner Leggings",        Material.IRON_LEGGINGS,      ItemRarity.UNCOMMON, minerSet, 40, 15, 0, 400));
        reg.register(armor("miner_boots",           "Miner Boots",           Material.IRON_BOOTS,         ItemRarity.UNCOMMON, minerSet, 40, 10, 0, 220));
        reg.registerSetBonus(new ArmorSetBonus(minerSet,"Miner","Set Bonus: +30% mining speed and +20 Mining Power.",
            ItemStats.builder().mine(20).spd(0.3).build(),List.of()));

        // 43. Flame Armor — RARE
        String flameSet = "FLAME_SET";
        reg.register(armor("flame_helmet",          "Flame Helmet",          Material.IRON_HELMET,        ItemRarity.RARE, flameSet, 60, 20, 10, 800));
        reg.register(armor("flame_chestplate",      "Flame Chestplate",      Material.IRON_CHESTPLATE,    ItemRarity.RARE, flameSet, 60, 30, 10, 1400));
        reg.register(armor("flame_leggings",        "Flame Leggings",        Material.IRON_LEGGINGS,      ItemRarity.RARE, flameSet, 60, 25, 10, 1100));
        reg.register(armor("flame_boots",           "Flame Boots",           Material.IRON_BOOTS,         ItemRarity.RARE, flameSet, 60, 15, 10, 700));
        reg.registerSetBonus(new ArmorSetBonus(flameSet,"Flame","Set Bonus: Fire immunity + burn aura deals 2 dmg/s to attackers.",
            ItemStats.builder().def(15).intel(15).build(),List.of(
                abil("burn_aura","Burn Aura","§7Attackers are set on fire for §c2 seconds§7.",
                    "",AbilityTrigger.TAKE_DAMAGE,0,Map.of("fire_ticks",40.0)))));

        // 44. Frost Armor — RARE
        String frostSet = "FROST_SET";
        reg.register(armor("frost_helmet",          "Frost Helmet",          Material.IRON_HELMET,        ItemRarity.RARE, frostSet, 65, 22, 12, 900));
        reg.register(armor("frost_chestplate",      "Frost Chestplate",      Material.IRON_CHESTPLATE,    ItemRarity.RARE, frostSet, 65, 32, 12, 1600));
        reg.register(armor("frost_leggings",        "Frost Leggings",        Material.IRON_LEGGINGS,      ItemRarity.RARE, frostSet, 65, 28, 12, 1300));
        reg.register(armor("frost_boots",           "Frost Boots",           Material.IRON_BOOTS,         ItemRarity.RARE, frostSet, 65, 18, 12, 800));
        reg.registerSetBonus(new ArmorSetBonus(frostSet,"Frost","Set Bonus: Attackers get Slowness II for 3 seconds.",
            ItemStats.builder().def(20).build(),List.of(
                abil("ice_reflect","Ice Reflect","§7Slows attackers on hit.",
                    "",AbilityTrigger.TAKE_DAMAGE,0,Map.of("slow_ticks",60.0,"slow_amp",1.0)))));

        // 45. Shadow Set — EPIC
        String shadowSet = "SHADOW_SET";
        reg.register(armor("shadow_helmet",         "Shadow Helmet",         Material.CHAINMAIL_HELMET,   ItemRarity.EPIC, shadowSet, 80, 18, 20, 3000));
        reg.register(armor("shadow_chestplate",     "Shadow Chestplate",     Material.CHAINMAIL_CHESTPLATE,ItemRarity.EPIC, shadowSet, 80, 28, 20, 5000));
        reg.register(armor("shadow_leggings",       "Shadow Leggings",       Material.CHAINMAIL_LEGGINGS, ItemRarity.EPIC, shadowSet, 80, 22, 20, 4000));
        reg.register(armor("shadow_boots",          "Shadow Boots",          Material.CHAINMAIL_BOOTS,    ItemRarity.EPIC, shadowSet, 80, 14, 20, 2500));
        reg.registerSetBonus(new ArmorSetBonus(shadowSet,"Shadow","Set Bonus: +25% Crit Chance and +50% Crit Damage.",
            ItemStats.builder().crit(25).critDmg(50).build(),List.of()));

        // 46. Voidwalker Set — LEGENDARY
        String voidSet = "VOIDWALKER_SET";
        reg.register(armor("void_helmet",           "Void Helmet",           Material.DIAMOND_HELMET,     ItemRarity.LEGENDARY, voidSet, 120, 35, 35, 12000));
        reg.register(armor("void_chestplate",       "Void Chestplate",       Material.DIAMOND_CHESTPLATE, ItemRarity.LEGENDARY, voidSet, 120, 55, 35, 20000));
        reg.register(armor("void_leggings",         "Void Leggings",         Material.DIAMOND_LEGGINGS,   ItemRarity.LEGENDARY, voidSet, 120, 45, 35, 16000));
        reg.register(armor("void_boots",            "Void Boots",            Material.DIAMOND_BOOTS,      ItemRarity.LEGENDARY, voidSet, 120, 30, 35, 10000));
        reg.registerSetBonus(new ArmorSetBonus(voidSet,"Voidwalker","Set Bonus: +80% damage in dark (sky light ≤ 7). Night vision effect.",
            ItemStats.builder().dmg(0).intel(30).build(),List.of()));

        // 47. Titan Armor — LEGENDARY
        String titanSet = "TITAN_SET";
        reg.register(armor("titan_helmet",          "Titan Helmet",          Material.DIAMOND_HELMET,     ItemRarity.LEGENDARY, titanSet, 150, 50, 25, 15000));
        reg.register(armor("titan_chestplate",      "Titan Chestplate",      Material.DIAMOND_CHESTPLATE, ItemRarity.LEGENDARY, titanSet, 150, 80, 25, 25000));
        reg.register(armor("titan_leggings",        "Titan Leggings",        Material.DIAMOND_LEGGINGS,   ItemRarity.LEGENDARY, titanSet, 150, 65, 25, 20000));
        reg.register(armor("titan_boots",           "Titan Boots",           Material.DIAMOND_BOOTS,      ItemRarity.LEGENDARY, titanSet, 150, 40, 25, 12000));
        reg.registerSetBonus(new ArmorSetBonus(titanSet,"Titan","Set Bonus: Permanent Resistance II and Knockback Resistance. Immune to knockback.",
            ItemStats.builder().def(50).hp(50).build(),List.of()));

        // 48. Storm Set — MYTHIC
        String stormSet = "STORM_SET";
        reg.register(armor("storm_helmet",          "Storm Helmet",          Material.NETHERITE_HELMET,   ItemRarity.MYTHIC, stormSet, 200, 70, 50, 50000));
        reg.register(armor("storm_chestplate",      "Storm Chestplate",      Material.NETHERITE_CHESTPLATE,ItemRarity.MYTHIC, stormSet, 200,110, 50, 80000));
        reg.register(armor("storm_leggings",        "Storm Leggings",        Material.NETHERITE_LEGGINGS, ItemRarity.MYTHIC, stormSet, 200, 90, 50, 65000));
        reg.register(armor("storm_boots",           "Storm Boots",           Material.NETHERITE_BOOTS,    ItemRarity.MYTHIC, stormSet, 200, 55, 50, 40000));
        reg.registerSetBonus(new ArmorSetBonus(stormSet,"Storm","Set Bonus: Lightning strikes enemy on each hit (30% chance). You glow.",
            ItemStats.builder().intel(50).crit(15).critDmg(80).build(),List.of(
                abil("storm_strike","Storm Strike","§b30%§7 chance to strike enemy with lightning on hit.",
                    "",AbilityTrigger.HIT_ENTITY,0,Map.of("lightning_chance",0.30)))));
    }

    // ─────────────────────────── ARTIFACTS ──────────────────────────

    private static void loadArtifacts(ItemRegistry reg) {

        // 49. Lucky Charm
        reg.register(SBItem.builder("lucky_charm")
            .name("Lucky Charm 🍀").type(ItemType.ARTIFACT).rarity(ItemRarity.RARE).material(Material.EMERALD).artifact()
            .stats(ItemStats.builder().luck(20).build())
            .ability(abil("luck_aura","Luck Aura","§7Passively increases all luck-based outcomes by §a20%§7.",
                "Fortune follows you.",AbilityTrigger.PASSIVE,0,Map.of("luck_bonus",0.20)))
            .desc("An ancient charm. Just holding it feels lucky.").value(3000).build());

        // 50. Miner Core
        reg.register(SBItem.builder("miner_core")
            .name("Miner Core ⛏").type(ItemType.ARTIFACT).rarity(ItemRarity.EPIC).material(Material.COAL).artifact()
            .stats(ItemStats.builder().mine(30).luck(10).build())
            .ability(abil("ore_sense","Ore Sense","§7Highlights nearby ores within §b8 blocks§7 (glowing outline).",
                "Feel the ore.",AbilityTrigger.PASSIVE,0,Map.of("range",8.0)))
            .desc("Dense core of mining energy. Boosts all ore extraction.").value(6000).build());

        // 51. Farmer Soul
        reg.register(SBItem.builder("farmer_soul")
            .name("Farmer Soul 🌾").type(ItemType.ARTIFACT).rarity(ItemRarity.EPIC).material(Material.WHEAT_SEEDS).artifact()
            .stats(ItemStats.builder().farm(35).luck(10).build())
            .ability(abil("harvest_soul","Harvest Soul","§7Crop yield §a+35%§7 globally while held. Nearby crops grow §a20%§7 faster.",
                "The soul of the land.",AbilityTrigger.PASSIVE,0,Map.of("yield_bonus",0.35,"growth_speed",0.20)))
            .desc("Soul fragment of an ancient farmer. Land thrives in its presence.").value(8000).build());

        // 52. Energy Orb
        reg.register(SBItem.builder("energy_orb")
            .name("Energy Orb ⚡").type(ItemType.ARTIFACT).rarity(ItemRarity.RARE).material(Material.GLOWSTONE_DUST).artifact()
            .ability(abil("minion_charge","Minion Charge","§7§e[Right Click]§7 Instantly recharges all nearby minions in §b10 blocks§7.",
                "Energy never runs out.",AbilityTrigger.RIGHT_CLICK,120000,Map.of("range",10.0)))
            .desc("Orb of raw energy. Instantly recharges minions.").value(4000).build());

        // 53. Time Relic
        reg.register(SBItem.builder("time_relic")
            .name("Time Relic ⏱").type(ItemType.ARTIFACT).rarity(ItemRarity.EPIC).material(Material.CLOCK).artifact()
            .ability(abil("time_warp","Time Warp","§7Reduces all active crafting queue timers by §a20%§7 passively.",
                "Time moves differently here.",AbilityTrigger.PASSIVE,0,Map.of("speed_bonus",0.20)))
            .desc("Relic from another time. Speeds up crafting passively.").value(10000).build());
    }

    // ─────────────────────────── SPECIAL ITEMS ──────────────────────

    private static void loadSpecialItems(ItemRegistry reg) {

        // 54. Blueprint Fragment
        reg.register(SBItem.builder("blueprint_fragment")
            .name("Blueprint Fragment 📜").type(ItemType.MATERIAL).rarity(ItemRarity.RARE).material(Material.PAPER)
            .desc("Fragment of a lost recipe blueprint. Collect 3 to assemble a full Blueprint.").value(500).build());

        // 55. Compressed Core
        reg.register(SBItem.builder("compressed_core")
            .name("Compressed Core 🔮").type(ItemType.MATERIAL).rarity(ItemRarity.EPIC).material(Material.MAGMA_CREAM)
            .desc("Hyper-compressed crafting core. Required for Tier 4+ recipes.").value(2000).build());

        // 56. Mutation Essence
        reg.register(SBItem.builder("mutation_essence")
            .name("Mutation Essence 🧬").type(ItemType.MATERIAL).rarity(ItemRarity.EPIC).material(Material.FERMENTED_SPIDER_EYE)
            .desc("Unstable essence that enables item upgrading and evolution.").value(1500).build());

        // 57. AI Chip
        reg.register(SBItem.builder("ai_chip")
            .name("AI Chip 🧠").type(ItemType.MATERIAL).rarity(ItemRarity.RARE).material(Material.COMPARATOR)
            .desc("Advanced silicon chip. Upgrades minion intelligence when installed.").value(800).build());

        // 58. Overclock Module
        reg.register(SBItem.builder("overclock_module")
            .name("Overclock Module 🔥").type(ItemType.MATERIAL).rarity(ItemRarity.EPIC).material(Material.REDSTONE)
            .ability(abil("overclock_risk","Overclock Warning","§c§lRISK§7: Minion speed §a×2§7 but 5% chance to break each cycle.",
                "Push it past its limits.",AbilityTrigger.PASSIVE,0,Map.of("speed_mult",2.0,"break_chance",0.05)))
            .desc("Pushes minion speed to dangerous limits. May cause malfunction.").value(3000).build());

        // 59. Dimensional Shard
        reg.register(SBItem.builder("dimensional_shard")
            .name("Dimensional Shard 💎").type(ItemType.MATERIAL).rarity(ItemRarity.LEGENDARY).material(Material.PRISMARINE_CRYSTALS)
            .desc("A shard from another dimension. Key ingredient in endgame crafting.").value(5000).build());

        // 60. Glitched Fragment
        reg.register(SBItem.builder("glitched_fragment")
            .name("Glitched Fragment ⚠").type(ItemType.SPECIAL).rarity(ItemRarity.EPIC).material(Material.NETHER_STAR)
            .ability(abil("glitch_use","Glitch Effect","§7§e[Right Click]§7 Activates a random effect: §5teleport§7, §ahealing§7, §cexplosion§7, §bspeed§7, or §ditem drop§7.",
                "Unpredictable. Handle with care.",AbilityTrigger.RIGHT_CLICK,30000,Map.of("num_effects",1.0)))
            .desc("A fragment that exists in multiple states simultaneously.").value(8000).build());

        // 61. Ancient Relic
        reg.register(SBItem.builder("ancient_relic")
            .name("Ancient Relic 🏺").type(ItemType.MATERIAL).rarity(ItemRarity.MYTHIC).material(Material.DRAGON_EGG)
            .desc("An impossibly old relic. The cornerstone of all endgame crafting.").value(50000).build());

        // 62. God Potion — consumable 24h buff
        reg.register(SBItem.builder("god_potion")
            .name("God Potion 🌟").type(ItemType.CONSUMABLE).rarity(ItemRarity.MYTHIC).material(Material.POTION)
            .stats(ItemStats.builder().hp(100).def(30).str(20).intel(20).luck(20).build())
            .ability(abil("divine_blessing","Divine Blessing",
                "§7Grants §fall positive vanilla effects§7 for §e24 hours§7: Speed, Haste, Strength, Resistance, Jump Boost, Night Vision, Water Breathing, Fire Resistance.",
                "For the worthy.",AbilityTrigger.CONSUME,0,Map.of("duration_ticks",1728000.0)))
            .desc("A legendary potion brewed by gods. All positive effects for 24 hours.").value(100000).build());
    }

    // ─────────────────────────── SYNERGIES ──────────────────────────

    private static void loadSynergies(ItemRegistry reg) {
        reg.registerSynergy(new AbilitySynergy("ember_strike","lightning_call","fire_lightning",
            "⚡🔥 Thunderfire","Burns AND electrocutes: fire spreads, lightning jumps to adjacent mobs."));
        reg.registerSynergy(new AbilitySynergy("frost_bite","backstab","frozen_shadow",
            "❄🗡 Frozen Backstab","Frozen enemies take +150% backstab damage."));
        reg.registerSynergy(new AbilitySynergy("lifesteal","death_harvest","sanguine_reaper",
            "🩸☠ Sanguine Reaper","Life Steal applies to AoE harvest — heal from every enemy hit."));
        reg.registerSynergy(new AbilitySynergy("chain_lightning","sonic_boom","storm_burst",
            "⚡💥 Storm Burst","Chain lightning adds nausea; sonic boom adds chain jump."));
    }

    // ─────────────────────────── HELPERS ────────────────────────────

    private static SBItem armor(String id, String name, Material mat, ItemRarity rarity, String setId, int hp, int def, int intel, int value) {
        return SBItem.builder(id).name(name).type(ItemType.ARMOR).rarity(rarity).material(mat).setId(setId)
            .stats(ItemStats.builder().hp(hp).def(def).intel(intel).build())
            .value(value).maxUpgrade(5).build();
    }

    private static ItemAbility abil(String id, String name, String desc, String flavorIgnored,
                                    AbilityTrigger trigger, long cooldownMs, Map<String,Double> params) {
        return new ItemAbility(id, name, desc, trigger, cooldownMs, params);
    }
}
