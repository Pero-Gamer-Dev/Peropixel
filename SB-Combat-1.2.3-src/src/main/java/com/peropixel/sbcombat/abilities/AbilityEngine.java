package com.peropixel.sbcombat.abilities;

import com.peropixel.sbcombat.SBCombat;
import com.peropixel.sbcombat.abilities.impl.*;
import com.peropixel.sbcombat.combat.CombatState;
import com.peropixel.sbcombat.damage.DamageType;
import com.peropixel.sbcombat.mobs.CustomMob;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Manages ability registration, cooldown tracking, and execution.
 * Called by MobAI.tickAttacking() to attempt an ability use.
 */
public class AbilityEngine {

    private final SBCombat plugin;
    private final Map<String, Ability> abilities = new ConcurrentHashMap<>();

    public AbilityEngine(SBCombat plugin) { this.plugin = plugin; }

    public void registerAll() {
        register(new VenomBite(plugin));
        register(new AshSlam(plugin));
        register(new EmberBreath(plugin));
        register(new FrostBite(plugin));
        register(new Howl(plugin));
        register(new ShadowDash(plugin));
        register(new DarkSlash(plugin));
        register(new VoidShield(plugin));
        register(new FireballBarrage(plugin));
        register(new CrystalShatter(plugin));
        register(new SonicBoom(plugin));
        register(new GraveCurse(plugin));
        register(new SoulDrain(plugin));
        register(new SavageCharge(plugin));
        register(new GroundSlam(plugin));
        register(new TitanSmash(plugin));
        register(new AshWave(plugin));
        register(new VolcanicEruption(plugin));
        register(new LaserBeam(plugin));
        register(new TidalWave(plugin));
        register(new VoidExplosion(plugin));
        register(new CelestialBeam(plugin));
        register(new StarFall(plugin));
        register(new CosmosExplosion(plugin));
        register(new AbyssWave(plugin));
        register(new WorldShatter(plugin));
        register(new ForgottenWrath(plugin));
        register(new WebTrap(plugin));
        register(new AimedShot(plugin));
        register(new DeathMark(plugin));

        // Template IDs that never got dedicated classes (generator leftovers)
        pulse("arrow_volley", "Arrow Volley", 8000, 0.30, 1.2, DamageType.PHYSICAL, Particle.CRIT, Sound.ENTITY_ARROW_SHOOT);
        pulse("flame_wall", "Flame Wall", 10000, 0.25, 1.4, DamageType.FIRE, Particle.FLAME, Sound.ITEM_FIRECHARGE_USE);
        pulse("inferno", "Inferno", 14000, 0.20, 1.8, DamageType.FIRE, Particle.LAVA, Sound.ENTITY_BLAZE_SHOOT);
        pulse("stone_slam", "Stone Slam", 12000, 0.25, 1.6, DamageType.PHYSICAL, Particle.CRIT, Sound.ENTITY_IRON_GOLEM_ATTACK);
        pulse("venom_spray", "Venom Spray", 9000, 0.30, 1.3, DamageType.POISON, Particle.SNEEZE, Sound.ENTITY_SPIDER_AMBIENT);
        pulse("undead_summon", "Undead Summon", 18000, 0.18, 1.1, DamageType.VOID, Particle.SOUL, Sound.ENTITY_WITHER_SKELETON_AMBIENT);
        pulse("roar", "Roar", 10000, 0.28, 1.2, DamageType.PHYSICAL, Particle.CLOUD, Sound.ENTITY_RAVAGER_ROAR);
        pulse("darkness_pulse", "Darkness Pulse", 12000, 0.22, 1.5, DamageType.VOID, Particle.SQUID_INK, Sound.ENTITY_WARDEN_SONIC_BOOM);
        pulse("seismic_slam", "Seismic Slam", 14000, 0.20, 1.7, DamageType.PHYSICAL, Particle.EXPLOSION, Sound.ENTITY_GENERIC_EXPLODE);
        pulse("ember_rain", "Ember Rain", 16000, 0.20, 1.6, DamageType.FIRE, Particle.LAVA, Sound.ENTITY_BLAZE_SHOOT);
        pulse("titan_roar", "Titan Roar", 18000, 0.18, 1.5, DamageType.PHYSICAL, Particle.CLOUD, Sound.ENTITY_ENDER_DRAGON_GROWL);
        pulse("guardian_shield", "Guardian Shield", 16000, 0.20, 1.0, DamageType.MAGIC, Particle.ENCHANT, Sound.BLOCK_BEACON_ACTIVATE);
        pulse("mind_spike", "Mind Spike", 10000, 0.25, 1.4, DamageType.MAGIC, Particle.WITCH, Sound.ENTITY_ELDER_GUARDIAN_CURSE);
        pulse("ancient_curse", "Ancient Curse", 20000, 0.15, 1.8, DamageType.VOID, Particle.SOUL, Sound.ENTITY_WITHER_AMBIENT);
        pulse("wither_storm", "Wither Storm", 18000, 0.18, 1.7, DamageType.VOID, Particle.SMOKE, Sound.ENTITY_WITHER_SHOOT);
        pulse("reality_tear", "Reality Tear", 20000, 0.15, 2.0, DamageType.VOID, Particle.PORTAL, Sound.ENTITY_ENDERMAN_TELEPORT);
        pulse("void_portal", "Void Portal", 22000, 0.12, 1.6, DamageType.VOID, Particle.REVERSE_PORTAL, Sound.BLOCK_END_PORTAL_SPAWN);
        pulse("dark_meteor", "Dark Meteor", 18000, 0.16, 2.0, DamageType.VOID, Particle.LARGE_SMOKE, Sound.ENTITY_GENERIC_EXPLODE);
        pulse("galaxy_warp", "Galaxy Warp", 16000, 0.18, 1.5, DamageType.MAGIC, Particle.PORTAL, Sound.ENTITY_ENDERMAN_TELEPORT);
        pulse("devourer_breath", "Devourer Breath", 14000, 0.22, 1.8, DamageType.FIRE, Particle.DRAGON_BREATH, Sound.ENTITY_ENDER_DRAGON_GROWL);
        pulse("colossus_stomp", "Colossus Stomp", 14000, 0.22, 1.8, DamageType.PHYSICAL, Particle.EXPLOSION, Sound.ENTITY_IRON_GOLEM_ATTACK);
        pulse("abyssal_rift", "Abyssal Rift", 18000, 0.16, 1.9, DamageType.VOID, Particle.SQUID_INK, Sound.ENTITY_WITHER_SPAWN);
        pulse("dark_comet", "Dark Comet", 16000, 0.18, 1.7, DamageType.VOID, Particle.SMOKE, Sound.ENTITY_FIREWORK_ROCKET_BLAST);
        pulse("crown_of_doom", "Crown of Doom", 20000, 0.14, 2.0, DamageType.MAGIC, Particle.WITCH, Sound.ENTITY_WITHER_AMBIENT);
        pulse("kingdom_fall", "Kingdom Fall", 22000, 0.12, 2.2, DamageType.PHYSICAL, Particle.EXPLOSION, Sound.ENTITY_GENERIC_EXPLODE);
        pulse("time_reversal", "Time Reversal", 25000, 0.10, 1.3, DamageType.MAGIC, Particle.ENCHANT, Sound.BLOCK_BEACON_POWER_SELECT);
        pulse("final_judgment", "Final Judgment", 28000, 0.10, 2.5, DamageType.TRUE, Particle.END_ROD, Sound.ENTITY_WITHER_DEATH);

        plugin.getLogger().info("AbilityEngine: registered " + abilities.size() + " abilities.");
    }

    private void pulse(String id, String name, long cd, double chance, double mult,
                       DamageType type, Particle particle, Sound sound) {
        if (abilities.containsKey(id)) return;
        register(new GenericPulseAbility(plugin, id, name, cd, chance, mult, type, particle, sound));
    }

    public void register(Ability a)              { abilities.put(a.getId(), a); }
    public Optional<Ability> get(String id)      { return Optional.ofNullable(abilities.get(id)); }
    public Collection<Ability> getAll()          { return abilities.values(); }

    /**
     * Attempts to use one ability. Returns true if an ability was triggered.
     * Respects cooldowns and activation chances.
     */
    public boolean tryUseAbility(CustomMob mob, Player target) {
        if (mob == null || !mob.isLoaded() || target == null) return false;
        List<String> ids = new ArrayList<>(mob.getActiveAbilityIds());
        Collections.shuffle(ids);
        for (String id : ids) {
            Ability ability = abilities.get(id);
            if (ability == null) continue;
            if (!mob.isAbilityReady(id, ability.getCooldownMs())) continue;
            if (Math.random() > ability.getActivationChance()) continue;
            if (!ability.canUse(mob, target)) continue;
            mob.useAbility(id);
            mob.setCombatState(CombatState.USING_ABILITY);
            org.bukkit.Bukkit.getScheduler().runTask(plugin, () -> {
                try {
                    if (mob.isLoaded() && target.isOnline()) ability.execute(mob, target);
                } catch (Exception e) {
                    plugin.getLogger().warning("Ability " + id + " error: " + e.getMessage());
                } finally {
                    if (mob.getCombatState() == CombatState.USING_ABILITY)
                        mob.setCombatState(CombatState.ATTACKING);
                }
            });
            return true;
        }
        return false;
    }
}
