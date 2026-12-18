package com.peropixel.sbcombat.mobs;

import com.peropixel.sbcombat.SBCombat;
import org.bukkit.entity.EntityType;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Stores all MobTemplate definitions and all live CustomMob instances.
 *
 * Templates are code-defined (loaded at startup).
 * Instances are runtime-only (cleared on server stop).
 *
 * Look up a CustomMob from a Bukkit entity via instanceId stored in PDC.
 */
public class MobRegistry {

    private final SBCombat plugin;
    private final Map<String, MobTemplate>  templates  = new LinkedHashMap<>();
    // instanceId → CustomMob
    private final Map<String, CustomMob>    instances  = new ConcurrentHashMap<>();
    // entityUUID → instanceId  (fast lookup from Bukkit events)
    private final Map<UUID, String>         entityIndex = new ConcurrentHashMap<>();

    public MobRegistry(SBCombat plugin) { this.plugin = plugin; }

    // ── Template registration ─────────────────────────────────────────

    public void registerTemplate(MobTemplate t) { templates.put(t.getTemplateId(), t); }
    public Optional<MobTemplate> getTemplate(String id) { return Optional.ofNullable(templates.get(id)); }
    public Collection<MobTemplate> getAllTemplates()     { return templates.values(); }

    public void loadDefaultTemplates() {
        // ── EARLY GAME ────────────────────────────────────────────────
        register(MobTemplate.builder("training_zombie", EntityType.ZOMBIE)
            .baseHealth(80).baseDamage(6).baseDefense(2).baseSpeed(0.20)
            .healthGrowth(0.10).damageGrowth(0.08).defenseGrowth(0.3)
            .allowedTiers(MobTier.COMMON, MobTier.UNCOMMON)
            .undead().build());

        register(MobTemplate.builder("forest_spider", EntityType.SPIDER)
            .baseHealth(60).baseDamage(8).baseDefense(1).baseSpeed(0.26)
            .baseAttackRange(1.5).detectionRange(12)
            .healthGrowth(0.08).damageGrowth(0.09).defenseGrowth(0.2)
            .allowedTiers(MobTier.COMMON, MobTier.UNCOMMON)
            .abilities("venom_bite").build());

        register(MobTemplate.builder("cave_bat", EntityType.BAT)
            .baseHealth(40).baseDamage(4).baseDefense(0).baseSpeed(0.30)
            .detectionRange(20).attackRange(1.5)
            .healthGrowth(0.06).damageGrowth(0.06).defenseGrowth(0.1)
            .allowedTiers(MobTier.COMMON).canFly().build());

        // ── MID GAME ──────────────────────────────────────────────────
        register(MobTemplate.builder("ashen_zombie", EntityType.ZOMBIE)
            .baseHealth(200).baseDamage(18).baseDefense(8).baseSpeed(0.22)
            .baseMagicResist(5).healthGrowth(0.18).damageGrowth(0.14).defenseGrowth(0.6)
            .allowedTiers(MobTier.COMMON, MobTier.UNCOMMON, MobTier.RARE, MobTier.ELITE)
            .abilities("ash_slam", "ember_breath").undead().build());

        register(MobTemplate.builder("cave_spider", EntityType.CAVE_SPIDER)
            .baseHealth(120).baseDamage(14).baseDefense(3).baseSpeed(0.28)
            .baseAttackRange(1.5).healthGrowth(0.12).damageGrowth(0.12).defenseGrowth(0.3)
            .abilities("venom_bite", "web_trap").build());

        register(MobTemplate.builder("skeleton_scout", EntityType.SKELETON)
            .baseHealth(150).baseDamage(16).baseDefense(4).baseSpeed(0.24)
            .baseDetectionRange(24).baseAttackRange(12)
            .healthGrowth(0.14).damageGrowth(0.13).defenseGrowth(0.4)
            .abilities("aimed_shot", "arrow_volley").undead().build());

        register(MobTemplate.builder("frost_wolf", EntityType.WOLF)
            .baseHealth(180).baseDamage(20).baseDefense(6).baseSpeed(0.32)
            .healthGrowth(0.16).damageGrowth(0.15).defenseGrowth(0.5)
            .abilities("frost_bite", "howl").build());

        // ── ADVANCED ──────────────────────────────────────────────────
        register(MobTemplate.builder("shadow_knight", EntityType.ZOMBIE)
            .baseHealth(500).baseDamage(35).baseDefense(20).baseSpeed(0.25)
            .baseMagicResist(15).baseCritResist(0.2)
            .healthGrowth(0.20).damageGrowth(0.18).defenseGrowth(1.0)
            .allowedTiers(MobTier.RARE, MobTier.ELITE, MobTier.MINI_BOSS)
            .abilities("shadow_dash", "dark_slash", "void_shield").undead().build());

        register(MobTemplate.builder("flame_mage", EntityType.BLAZE)
            .baseHealth(400).baseDamage(30).baseDefense(10).baseSpeed(0.22)
            .baseMagicResist(25).baseAttackRange(10)
            .healthGrowth(0.22).damageGrowth(0.20).defenseGrowth(0.8)
            .allowedTiers(MobTier.RARE, MobTier.ELITE)
            .abilities("fireball_barrage", "flame_wall", "inferno").canFly().build());

        register(MobTemplate.builder("crystal_guardian", EntityType.IRON_GOLEM)
            .baseHealth(800).baseDamage(40).baseDefense(35).baseSpeed(0.18)
            .baseMagicResist(20).baseKnockbackResist(0.5)
            .healthGrowth(0.25).damageGrowth(0.16).defenseGrowth(1.5)
            .allowedTiers(MobTier.ELITE, MobTier.MINI_BOSS)
            .abilities("crystal_shatter", "stone_slam").build());

        register(MobTemplate.builder("venom_spider", EntityType.CAVE_SPIDER)
            .baseHealth(350).baseDamage(28).baseDefense(8).baseSpeed(0.30)
            .healthGrowth(0.18).damageGrowth(0.16).defenseGrowth(0.5)
            .allowedTiers(MobTier.RARE, MobTier.ELITE)
            .abilities("venom_bite", "web_trap", "venom_spray").build());

        // ── MINI-BOSS ─────────────────────────────────────────────────
        register(MobTemplate.builder("gravekeeper", EntityType.WITHER_SKELETON)
            .baseHealth(3000).baseDamage(60).baseDefense(30).baseSpeed(0.24)
            .baseMagicResist(20).baseKnockbackResist(0.8)
            .healthGrowth(0.30).damageGrowth(0.25).defenseGrowth(2.0)
            .allowedTiers(MobTier.MINI_BOSS)
            .abilities("grave_curse", "soul_drain", "undead_summon", "death_mark").undead().build());

        register(MobTemplate.builder("forest_beast", EntityType.RAVAGER)
            .baseHealth(5000).baseDamage(80).baseDefense(25).baseSpeed(0.26)
            .baseKnockbackResist(0.9)
            .healthGrowth(0.28).damageGrowth(0.22).defenseGrowth(1.8)
            .allowedTiers(MobTier.MINI_BOSS)
            .abilities("savage_charge", "ground_slam", "roar").build());

        register(MobTemplate.builder("cave_warden", EntityType.WARDEN)
            .baseHealth(8000).baseDamage(100).baseDefense(40).baseSpeed(0.20)
            .baseMagicResist(30).baseKnockbackResist(1.0).baseCritResist(0.4)
            .healthGrowth(0.35).damageGrowth(0.28).defenseGrowth(2.5)
            .allowedTiers(MobTier.MINI_BOSS)
            .abilities("sonic_boom", "darkness_pulse", "seismic_slam").build());

        // ── BOSS ──────────────────────────────────────────────────────
        register(MobTemplate.builder("ashen_titan", EntityType.GIANT)
            .baseHealth(50000).baseDamage(150).baseDefense(60).baseSpeed(0.18)
            .baseMagicResist(40).baseKnockbackResist(1.0).baseCritResist(0.6)
            .healthGrowth(0.40).damageGrowth(0.30).defenseGrowth(3.0)
            .allowedTiers(MobTier.BOSS)
            .abilities("titan_smash","ash_wave","volcanic_eruption","ember_rain","titan_roar").undead().build());

        register(MobTemplate.builder("ancient_guardian", EntityType.ELDER_GUARDIAN)
            .baseHealth(75000).baseDamage(180).baseDefense(80).baseSpeed(0.15)
            .baseMagicResist(60).baseKnockbackResist(1.0).baseCritResist(0.7)
            .healthGrowth(0.45).damageGrowth(0.35).defenseGrowth(4.0)
            .allowedTiers(MobTier.BOSS)
            .abilities("laser_beam","tidal_wave","guardian_shield","mind_spike","ancient_curse").build());

        register(MobTemplate.builder("void_monarch", EntityType.WITHER)
            .baseHealth(100000).baseDamage(220).baseDefense(50).baseSpeed(0.22)
            .baseMagicResist(80).baseKnockbackResist(1.0).baseCritResist(0.8)
            .healthGrowth(0.50).damageGrowth(0.40).defenseGrowth(3.5)
            .allowedTiers(MobTier.BOSS)
            .abilities("void_explosion","wither_storm","reality_tear","void_portal","dark_meteor").canFly().build());

        // ── WORLD BOSS ────────────────────────────────────────────────
        register(MobTemplate.builder("celestial_devourer", EntityType.ENDER_DRAGON)
            .baseHealth(500000).baseDamage(400).baseDefense(100).baseSpeed(0.25)
            .baseMagicResist(100).baseKnockbackResist(1.0).baseCritResist(0.9)
            .healthGrowth(0.60).damageGrowth(0.50).defenseGrowth(5.0)
            .allowedTiers(MobTier.WORLD_BOSS)
            .abilities("celestial_beam","star_fall","galaxy_warp","cosmos_explosion","devourer_breath").canFly().build());

        register(MobTemplate.builder("abyssal_colossus", EntityType.IRON_GOLEM)
            .baseHealth(750000).baseDamage(500).baseDefense(150).baseSpeed(0.14)
            .baseMagicResist(80).baseKnockbackResist(1.0).baseCritResist(0.95)
            .healthGrowth(0.70).damageGrowth(0.55).defenseGrowth(6.0)
            .allowedTiers(MobTier.WORLD_BOSS)
            .abilities("abyss_wave","colossus_stomp","abyssal_rift","dark_comet","world_shatter").build());

        register(MobTemplate.builder("forgotten_king", EntityType.WITHER)
            .baseHealth(1000000).baseDamage(650).baseDefense(120).baseSpeed(0.20)
            .baseMagicResist(120).baseKnockbackResist(1.0).baseCritResist(1.0)
            .healthGrowth(0.80).damageGrowth(0.65).defenseGrowth(7.0)
            .allowedTiers(MobTier.WORLD_BOSS)
            .abilities("forgotten_wrath","crown_of_doom","kingdom_fall","time_reversal","final_judgment").canFly().undead().build());

        plugin.getLogger().info("MobRegistry: loaded " + templates.size() + " mob templates.");
    }

    private void register(MobTemplate t) { templates.put(t.getTemplateId(), t); }

    // ── Instance management ───────────────────────────────────────────

    public void addInstance(CustomMob mob) {
        instances.put(mob.getInstanceId(), mob);
        if (mob.getEntity() != null) entityIndex.put(mob.getEntity().getUniqueId(), mob.getInstanceId());
    }

    public void removeInstance(String instanceId) {
        CustomMob mob = instances.remove(instanceId);
        if (mob != null && mob.getEntity() != null) entityIndex.remove(mob.getEntity().getUniqueId());
    }

    public void indexEntity(UUID entityUuid, String instanceId) { entityIndex.put(entityUuid, instanceId); }
    public void deindexEntity(UUID entityUuid)                  { entityIndex.remove(entityUuid); }

    public Optional<CustomMob> getByEntity(UUID entityUuid) {
        String id = entityIndex.get(entityUuid);
        return id == null ? Optional.empty() : Optional.ofNullable(instances.get(id));
    }

    public Optional<CustomMob> getByInstance(String instanceId) { return Optional.ofNullable(instances.get(instanceId)); }
    public Collection<CustomMob> getAllInstances()               { return instances.values(); }
    public int instanceCount()                                   { return instances.size(); }

    /** Is this Bukkit entity one of ours? */
    public boolean isCustomMob(org.bukkit.entity.Entity entity) { return entityIndex.containsKey(entity.getUniqueId()); }
}
