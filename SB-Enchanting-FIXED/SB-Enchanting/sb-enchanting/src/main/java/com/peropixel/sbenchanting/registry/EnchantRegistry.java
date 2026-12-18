package com.peropixel.sbenchanting.registry;

import com.peropixel.sbenchanting.SBEnchanting;
import com.peropixel.sbenchanting.model.*;
import org.bukkit.Material;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * All 40 custom enchant definitions — covering Stat, Ability, and Special types.
 * Loaded on startup. Enchants span 5 tiers: Basic, Refined, Advanced, Master, Mythic.
 */
public class EnchantRegistry {

    private final SBEnchanting plugin;
    private final Map<String, EnchantDefinition> byId = new ConcurrentHashMap<>();

    public EnchantRegistry(SBEnchanting plugin) { this.plugin = plugin; }

    public void load() {
        byId.clear();
        loadStatEnchants();
        loadAbilityEnchants();
        loadSpecialEnchants();
        plugin.getLogger().info("EnchantRegistry: loaded " + byId.size() + " enchant definitions.");
    }

    public void register(EnchantDefinition e) { byId.put(e.getEnchantId(), e); }
    public Optional<EnchantDefinition> get(String id) { return Optional.ofNullable(byId.get(id)); }
    public Collection<EnchantDefinition> getAll()     { return byId.values(); }
    public int size()                                  { return byId.size(); }

    // ── STAT ENCHANTS ─────────────────────────────────────────────────
    private void loadStatEnchants() {

        // S1. Sharpness — +Damage, weapons only
        register(EnchantDefinition.builder("sharpness")
            .name("§cSharpness").desc("Increases weapon damage scaling with level.")
            .type(EnchantType.STAT).stat("DAMAGE").statValue(3.0).formula(ScalingFormula.LINEAR)
            .maxLevel(10).overMax(30).successRate(0.85).restrict("WEAPON")
            .material(Material.IRON_INGOT, 2).material(Material.REDSTONE, 1)
            .incompatible("smite","bane_of_arthropods").build());

        // S2. Fortify — +Defense, armor only
        register(EnchantDefinition.builder("fortify")
            .name("§bFortify").desc("Increases armor defense.")
            .type(EnchantType.STAT).stat("DEFENSE").statValue(4.0).formula(ScalingFormula.LINEAR)
            .maxLevel(10).overMax(30).successRate(0.82).restrict("ARMOR")
            .material(Material.IRON_INGOT, 3).material(Material.OBSIDIAN, 1).build());

        // S3. Vitality — +Health
        register(EnchantDefinition.builder("vitality")
            .name("§aVitality").desc("Increases max HP.")
            .type(EnchantType.STAT).stat("HEALTH").statValue(5.0).formula(ScalingFormula.LINEAR)
            .maxLevel(10).overMax(30).successRate(0.80)
            .material(Material.GOLDEN_APPLE, 1).material(Material.REDSTONE, 2).build());

        // S4. Critical Eye — +Crit Chance
        register(EnchantDefinition.builder("critical_eye")
            .name("§dCritical Eye").desc("Boosts critical hit chance.")
            .type(EnchantType.STAT).stat("CRIT_CHANCE").statValue(2.0).formula(ScalingFormula.LINEAR)
            .maxLevel(10).overMax(25).successRate(0.78).restrict("WEAPON")
            .material(Material.ENDER_PEARL, 1).material(Material.REDSTONE, 2)
            .incompatible("berserker").build());

        // S5. Death Blow — +Crit Damage
        register(EnchantDefinition.builder("death_blow")
            .name("§4Death Blow").desc("Massive crit damage scaling.")
            .type(EnchantType.STAT).stat("CRIT_DAMAGE").statValue(8.0).formula(ScalingFormula.EXPONENTIAL)
            .maxLevel(10).overMax(25).successRate(0.70).restrict("WEAPON").minRarity("RARE")
            .material(Material.WITHER_SKELETON_SKULL, 1).material(Material.GOLD_INGOT, 4)
            .incompatible("guardian_ward").penalty(0.5).build());

        // S6. Berserk — +Strength, -Defense
        register(EnchantDefinition.builder("berserker")
            .name("§6Berserker").desc("Huge strength bonus. Reduces defense.")
            .type(EnchantType.STAT).stat("STRENGTH").statValue(6.0).formula(ScalingFormula.EXPONENTIAL)
            .maxLevel(10).overMax(20).successRate(0.72).restrict("WEAPON").minRarity("RARE")
            .material(Material.MAGMA_CREAM, 3).material(Material.BLAZE_POWDER, 2)
            .incompatible("critical_eye","guardian_ward").penalty(0.3).build());

        // S7. Swift Strike — +Attack Speed
        register(EnchantDefinition.builder("swift_strike")
            .name("§eSwift Strike").desc("Attack speed boost.")
            .type(EnchantType.STAT).stat("ATTACK_SPEED").statValue(0.1).formula(ScalingFormula.LINEAR)
            .maxLevel(10).overMax(20).successRate(0.80).restrict("WEAPON")
            .material(Material.FEATHER, 4).material(Material.GOLD_INGOT, 1).build());

        // S8. Excavation — +Mining Power
        register(EnchantDefinition.builder("excavation")
            .name("§7Excavation").desc("Mining power and speed boost.")
            .type(EnchantType.STAT).stat("MINING_POWER").statValue(5.0).formula(ScalingFormula.LINEAR)
            .maxLevel(10).overMax(30).successRate(0.82).restrict("TOOL")
            .material(Material.IRON_PICKAXE, 1).material(Material.REDSTONE, 2).build());

        // S9. Harvest — +Farming Fortune
        register(EnchantDefinition.builder("harvest")
            .name("§2Harvest").desc("Farming fortune and yield boost.")
            .type(EnchantType.STAT).stat("FARMING_FORTUNE").statValue(5.0).formula(ScalingFormula.LINEAR)
            .maxLevel(10).overMax(30).successRate(0.82).restrict("TOOL")
            .material(Material.WHEAT, 8).material(Material.BONE_MEAL, 4).build());

        // S10. Fortune's Favor — +Luck
        register(EnchantDefinition.builder("fortune_favor")
            .name("§aFortune's Favor").desc("Luck bonus affects all RNG outcomes.")
            .type(EnchantType.STAT).stat("LUCK").statValue(3.0).formula(ScalingFormula.LINEAR)
            .maxLevel(10).overMax(20).successRate(0.85)
            .material(Material.RABBIT_FOOT, 2).material(Material.EMERALD, 1).build());

        // S11. Guardian Ward — +Defense, +HP (armor only, EPIC+)
        register(EnchantDefinition.builder("guardian_ward")
            .name("§bGuardian Ward").desc("Massive defensive ward.")
            .type(EnchantType.STAT).stat("DEFENSE").statValue(8.0).formula(ScalingFormula.EXPONENTIAL)
            .maxLevel(7).overMax(15).successRate(0.65).restrict("ARMOR").minRarity("EPIC")
            .material(Material.OBSIDIAN, 4).material(Material.DIAMOND, 2).material(Material.ENCHANTED_GOLDEN_APPLE, 1)
            .incompatible("berserker","death_blow").penalty(0.5).build());

        // S12. Intelligence Surge — +Intelligence
        register(EnchantDefinition.builder("intelligence_surge")
            .name("§5Intelligence Surge").desc("Intelligence boost for ability power scaling.")
            .type(EnchantType.STAT).stat("INTELLIGENCE").statValue(4.0).formula(ScalingFormula.LINEAR)
            .maxLevel(10).overMax(25).successRate(0.80)
            .material(Material.BOOK, 3).material(Material.LAPIS_LAZULI, 4).build());

        // S13. Smite — extra damage vs undead
        register(EnchantDefinition.builder("smite")
            .name("§fSmite").desc("Bonus damage to undead mobs. Scales strongly.")
            .type(EnchantType.STAT).stat("DAMAGE").statValue(5.0).formula(ScalingFormula.CONDITIONAL)
            .maxLevel(10).overMax(25).successRate(0.80).restrict("WEAPON")
            .material(Material.BONE, 4).material(Material.GOLD_INGOT, 2)
            .incompatible("sharpness","bane_of_arthropods").build());

        // S14. Bane of Arthropods — extra vs bugs
        register(EnchantDefinition.builder("bane_of_arthropods")
            .name("§aBane").desc("Bonus damage to arthropods (spiders, silverfish).")
            .type(EnchantType.STAT).stat("DAMAGE").statValue(5.0).formula(ScalingFormula.CONDITIONAL)
            .maxLevel(10).overMax(25).successRate(0.80).restrict("WEAPON")
            .material(Material.SPIDER_EYE, 4).material(Material.IRON_INGOT, 2)
            .incompatible("sharpness","smite").build());

        // S15. Featherweight — +Speed on boots
        register(EnchantDefinition.builder("featherweight")
            .name("§eFeatherweight").desc("Movement speed boost.")
            .type(EnchantType.STAT).stat("SPEED").statValue(0.02).formula(ScalingFormula.LINEAR)
            .maxLevel(5).overMax(15).successRate(0.85).restrict("ARMOR")
            .material(Material.FEATHER, 6).material(Material.RABBIT_HIDE, 2).build());
    }

    // ── ABILITY ENCHANTS ──────────────────────────────────────────────
    private void loadAbilityEnchants() {

        // A1. Fiery Touch — fire on hit
        register(EnchantDefinition.builder("fiery_touch")
            .name("§6Fiery Touch").desc("Sets target on fire. Duration scales with level.")
            .type(EnchantType.ABILITY).ability("enchant_fire").formula(ScalingFormula.LINEAR)
            .maxLevel(10).overMax(30).successRate(0.78).restrict("WEAPON")
            .material(Material.BLAZE_POWDER, 3).material(Material.MAGMA_CREAM, 1)
            .synergy("thunderous","fire_lightning")
            .build());

        // A2. Thunderous — lightning on hit
        register(EnchantDefinition.builder("thunderous")
            .name("§eThunderous").desc("Chance to strike lightning. Chance scales with level.")
            .type(EnchantType.ABILITY).ability("enchant_lightning").formula(ScalingFormula.LINEAR)
            .maxLevel(10).overMax(25).successRate(0.75).restrict("WEAPON")
            .material(Material.LIGHTNING_ROD, 1).material(Material.GOLD_INGOT, 2)
            .synergy("fiery_touch","fire_lightning")
            .build());

        // A3. Vampiric — lifesteal
        register(EnchantDefinition.builder("vampiric")
            .name("§4Vampiric").desc("Lifesteal percentage scales with level.")
            .type(EnchantType.ABILITY).ability("enchant_lifesteal").formula(ScalingFormula.LINEAR)
            .maxLevel(10).overMax(20).successRate(0.72).restrict("WEAPON").minRarity("RARE")
            .material(Material.GHAST_TEAR, 2).material(Material.REDSTONE, 4).penalty(0.3).build());

        // A4. Tremor — AoE damage on hit
        register(EnchantDefinition.builder("tremor")
            .name("§cTremor").desc("AoE knockback+damage around target on hit.")
            .type(EnchantType.ABILITY).ability("enchant_aoe").formula(ScalingFormula.LINEAR)
            .maxLevel(7).overMax(15).successRate(0.68).restrict("WEAPON").minRarity("EPIC")
            .material(Material.OBSIDIAN, 3).material(Material.TNT, 1).penalty(0.2).build());

        // A5. Frost Bite — slow on hit
        register(EnchantDefinition.builder("frost_bite_enchant")
            .name("§9Frost Bite").desc("Slows target. Duration and strength scale with level.")
            .type(EnchantType.ABILITY).ability("enchant_slow").formula(ScalingFormula.LINEAR)
            .maxLevel(10).overMax(25).successRate(0.78).restrict("WEAPON")
            .material(Material.PACKED_ICE, 4).material(Material.BLUE_ICE, 1).build());

        // A6. Void Strike — bonus in dark
        register(EnchantDefinition.builder("void_strike")
            .name("§8Void Strike").desc("Extra damage in darkness. Scales with level.")
            .type(EnchantType.ABILITY).ability("enchant_void_dmg").formula(ScalingFormula.EXPONENTIAL)
            .maxLevel(10).overMax(25).successRate(0.72).restrict("WEAPON").minRarity("RARE")
            .material(Material.OBSIDIAN, 4).material(Material.ENDER_PEARL, 2).build());

        // A7. Solar Charge — bonus in daylight
        register(EnchantDefinition.builder("solar_charge")
            .name("§6Solar Charge").desc("Extra damage during day. Scales with level.")
            .type(EnchantType.ABILITY).ability("enchant_solar_dmg").formula(ScalingFormula.CONDITIONAL)
            .maxLevel(10).overMax(25).successRate(0.75).restrict("WEAPON")
            .material(Material.GLOWSTONE, 4).material(Material.GOLD_INGOT, 2).build());

        // A8. Lunar Crit — crit at night
        register(EnchantDefinition.builder("lunar_crit")
            .name("§5Lunar Crit").desc("Crit chance bonus at night. Scales exponentially.")
            .type(EnchantType.ABILITY).ability("enchant_night_crit").formula(ScalingFormula.EXPONENTIAL)
            .maxLevel(10).overMax(25).successRate(0.72).restrict("WEAPON")
            .material(Material.PHANTOM_MEMBRANE, 3).material(Material.LAPIS_LAZULI, 4).build());

        // A9. Retribution — damage reflect on armor
        register(EnchantDefinition.builder("retribution")
            .name("§cRetribution").desc("Reflects % of damage back to attacker.")
            .type(EnchantType.ABILITY).ability("enchant_reflect").formula(ScalingFormula.LINEAR)
            .maxLevel(7).overMax(15).successRate(0.70).restrict("ARMOR").minRarity("EPIC")
            .material(Material.SHIELD, 1).material(Material.OBSIDIAN, 3).penalty(0.3).build());

        // A10. Dodge — chance to dodge
        register(EnchantDefinition.builder("dodge")
            .name("§7Dodge").desc("Chance to dodge incoming attacks.")
            .type(EnchantType.ABILITY).ability("enchant_dodge").formula(ScalingFormula.LINEAR)
            .maxLevel(7).overMax(15).successRate(0.70).restrict("ARMOR").minRarity("EPIC")
            .material(Material.FEATHER, 8).material(Material.ENDER_PEARL, 2).penalty(0.2).build());

        // A11. Miner's Touch — ore XP bonus (tool)
        register(EnchantDefinition.builder("miners_touch")
            .name("§7Miner's Touch").desc("Extra skill XP and double drop chance from ores.")
            .type(EnchantType.ABILITY).ability("enchant_ore_bonus").formula(ScalingFormula.LINEAR)
            .maxLevel(10).overMax(20).successRate(0.82).restrict("TOOL")
            .material(Material.IRON_PICKAXE, 1).material(Material.LAPIS_LAZULI, 4).build());

        // A12. Auto Harvest — auto collect crops
        register(EnchantDefinition.builder("auto_harvest")
            .name("§2Auto Harvest").desc("Auto-collects crops in range when breaking one.")
            .type(EnchantType.ABILITY).ability("enchant_auto_harvest").formula(ScalingFormula.LINEAR)
            .maxLevel(5).overMax(10).successRate(0.80).restrict("TOOL")
            .material(Material.WHEAT, 16).material(Material.EMERALD, 1).build());

        // A13. Chain Lightning (ABILITY synergy unlocked via enchant combo)
        register(EnchantDefinition.builder("chain_lightning_enchant")
            .name("§eChain Lightning").desc("On hit: chain lightning jumps to nearby enemies. Requires Thunderous L5+.")
            .type(EnchantType.ABILITY).ability("enchant_chain_lightning").formula(ScalingFormula.EXPONENTIAL)
            .maxLevel(5).overMax(10).successRate(0.60).restrict("WEAPON").minRarity("EPIC")
            .material(Material.LIGHTNING_ROD, 3).material(Material.NETHER_STAR, 1).penalty(0.5)
            .noOverEnchant().build());

        // A14. Fire Explosion (synergy: Fiery Touch + Thunderous → unlock)
        register(EnchantDefinition.builder("fire_lightning")
            .name("§4Fire Lightning").desc("SYNERGY: Fire + Lightning → targets explode in flames. Auto-unlocked by synergy.")
            .type(EnchantType.SPECIAL).ability("enchant_fire_lightning").formula(ScalingFormula.EXPONENTIAL)
            .maxLevel(3).overMax(5).successRate(0.50).restrict("WEAPON").minRarity("LEGENDARY")
            .material(Material.NETHER_STAR, 1).material(Material.BLAZE_POWDER, 4).material(Material.LIGHTNING_ROD, 2)
            .penalty(0.8).noOverEnchant().build());
    }

    // ── SPECIAL ENCHANTS ──────────────────────────────────────────────
    private void loadSpecialEnchants() {

        // SP1. Time Warp — reduce cooldowns
        register(EnchantDefinition.builder("time_warp")
            .name("§dTime Warp").desc("Reduces all ability cooldowns by % per level.")
            .type(EnchantType.SPECIAL).ability("enchant_cd_reduce").formula(ScalingFormula.LINEAR)
            .maxLevel(5).overMax(10).successRate(0.65).minRarity("EPIC")
            .material(Material.CLOCK, 3).material(Material.DIAMOND, 2).penalty(0.4).build());

        // SP2. Chaos Touch — random effect per hit
        register(EnchantDefinition.builder("chaos_touch")
            .name("§5Chaos Touch").desc("Random effect on each hit. More chaos at higher levels.")
            .type(EnchantType.SPECIAL).ability("enchant_chaos").formula(ScalingFormula.LINEAR)
            .maxLevel(5).overMax(10).successRate(0.60).restrict("WEAPON").minRarity("LEGENDARY")
            .material(Material.NETHER_STAR, 1).material(Material.MAGMA_CREAM, 4).penalty(0.6).build());

        // SP3. Gravity Pull — pull enemies
        register(EnchantDefinition.builder("gravity_pull")
            .name("§8Gravity Pull").desc("On hit: pulls nearby enemies toward target.")
            .type(EnchantType.SPECIAL).ability("enchant_gravity").formula(ScalingFormula.LINEAR)
            .maxLevel(5).overMax(10).successRate(0.68).restrict("WEAPON").minRarity("EPIC")
            .material(Material.OBSIDIAN, 6).material(Material.ENDER_EYE, 2).penalty(0.3).build());

        // SP4. Reality Tear — random mega bonus damage (unstable)
        register(EnchantDefinition.builder("reality_tear")
            .name("§cReality Tear").desc("Each hit has a small chance to deal massive bonus damage.")
            .type(EnchantType.SPECIAL).ability("enchant_reality").formula(ScalingFormula.EXPONENTIAL)
            .maxLevel(3).overMax(5).successRate(0.55).restrict("WEAPON").minRarity("MYTHIC")
            .material(Material.DRAGON_BREATH, 4).material(Material.NETHER_STAR, 2).penalty(0.8)
            .noOverEnchant().build());

        // SP5. Abyss Drain — AoE lifesteal aura (armor)
        register(EnchantDefinition.builder("abyss_drain")
            .name("§5Abyss Drain").desc("Passive: drains HP from nearby enemies over time.")
            .type(EnchantType.SPECIAL).ability("enchant_abyss_drain").formula(ScalingFormula.LINEAR)
            .maxLevel(5).overMax(10).successRate(0.62).restrict("ARMOR").minRarity("LEGENDARY")
            .material(Material.WITHER_SKELETON_SKULL, 1).material(Material.OBSIDIAN, 4).penalty(0.5).build());

        // SP6. Over-Enchant Seal — removes failure penalty for one attempt (consumable slot)
        register(EnchantDefinition.builder("over_enchant_seal")
            .name("§6Over-Enchant Seal").desc("Guarantees no critical fail on next over-enchant attempt.")
            .type(EnchantType.SPECIAL)
            .maxLevel(1).successRate(1.0)
            .material(Material.NETHER_STAR, 2).material(Material.OBSIDIAN, 4).noOverEnchant().build());
    }
}
