package com.peropixel.sbcombat.mobs;

import com.peropixel.sbcombat.combat.CombatState;
import com.peropixel.sbcombat.effects.*;
import org.bukkit.Location;
import org.bukkit.entity.LivingEntity;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Runtime instance of a custom mob.
 *
 * Identity stored in PersistentDataContainer on the entity:
 *   sbcombat.mob      = "true"
 *   sbcombat.mob_id   = "ashen_zombie"
 *   sbcombat.instance = instanceId (UUID string)
 *
 * This allows reconstruction of the CustomMob after chunk reload.
 *
 * NEVER identify a custom mob by display name, entity type, or location alone.
 */
public class CustomMob {

    // PDC keys (registered in SBCombat plugin)
    public static final String PDC_IS_CUSTOM   = "sbcombat.mob";
    public static final String PDC_MOB_ID      = "sbcombat.mob_id";
    public static final String PDC_INSTANCE_ID = "sbcombat.instance";
    public static final String PDC_LEVEL       = "sbcombat.level";
    public static final String PDC_TIER        = "sbcombat.tier";

    private final String instanceId;        // unique per-spawn UUID string
    private final String mobId;             // template ID e.g. "ashen_zombie"
    private final MobTemplate template;
    private final MobStats stats;
    private final MobTier tier;
    private final MobDifficulty difficulty;
    private final int level;
    private final Location spawnLocation;
    private final long spawnTimestamp;

    // Mutable runtime state
    private LivingEntity entity;            // null if chunk unloaded
    private double currentHealth;
    private CombatState combatState = CombatState.IDLE;
    private UUID currentTarget;            // player UUID currently targeted
    private int bossPhase = 0;

    // Active effects: effectType → [remainingTicks, magnitude]
    private final Map<EffectType, long[]> activeEffects = new ConcurrentHashMap<>();

    // Ability cooldowns: abilityId → System.currentTimeMillis() of last use
    private final Map<String, Long> abilityCooldowns = new ConcurrentHashMap<>();

    // Damage contribution tracking: playerUUID → total damage dealt
    private final Map<UUID, Double> damageContribution = new ConcurrentHashMap<>();

    // Active ability IDs (can differ from template defaults per instance)
    private final List<String> activeAbilityIds;

    public CustomMob(String instanceId, String mobId, MobTemplate template, MobStats stats,
                     MobTier tier, MobDifficulty difficulty, int level, Location spawnLoc) {
        this.instanceId=instanceId; this.mobId=mobId; this.template=template;
        this.stats=stats; this.tier=tier; this.difficulty=difficulty;
        this.level=level; this.spawnLocation=spawnLoc.clone();
        spawnTimestamp=System.currentTimeMillis();
        currentHealth=stats.getMaxHealth();
        activeAbilityIds=new ArrayList<>(template.getDefaultAbilities());
    }

    // ── Identity ──────────────────────────────────────────────────────
    public String getInstanceId()    { return instanceId; }
    public String getMobId()         { return mobId; }
    public MobTemplate getTemplate() { return template; }
    public MobStats getStats()       { return stats; }
    public MobTier getTier()         { return tier; }
    public MobDifficulty getDifficulty() { return difficulty; }
    public int getLevel()            { return level; }
    public Location getSpawnLocation(){ return spawnLocation.clone(); }
    public long getSpawnTimestamp()  { return spawnTimestamp; }

    // ── Entity handle ─────────────────────────────────────────────────
    public LivingEntity getEntity()               { return entity; }
    public void setEntity(LivingEntity e)         { entity=e; }
    public boolean isLoaded()                     { return entity != null && entity.isValid(); }
    public boolean isAlive()                      { return isLoaded() && currentHealth > 0; }

    // ── Health ────────────────────────────────────────────────────────
    public double getCurrentHealth()              { return currentHealth; }
    public double getMaxHealth()                  { return stats.getMaxHealth(); }
    public double getHealthPercent()              { return currentHealth / stats.getMaxHealth(); }
    public void setCurrentHealth(double hp)       { currentHealth = Math.max(0, Math.min(stats.getMaxHealth(), hp)); }
    public void applyDamage(double dmg, UUID attacker) {
        currentHealth = Math.max(0, currentHealth - dmg);
        if (attacker != null) damageContribution.merge(attacker, dmg, Double::sum);
    }
    public void applyHeal(double amount)          { currentHealth = Math.min(stats.getMaxHealth(), currentHealth + amount); }

    // ── Combat state ──────────────────────────────────────────────────
    public CombatState getCombatState()           { return combatState; }
    public void setCombatState(CombatState s)     { combatState=s; }
    public UUID getCurrentTarget()                { return currentTarget; }
    public void setCurrentTarget(UUID uid)        { currentTarget=uid; }
    public int getBossPhase()                     { return bossPhase; }
    public void setBossPhase(int p)               { bossPhase=p; }

    // ── Abilities ─────────────────────────────────────────────────────
    public List<String> getActiveAbilityIds()     { return activeAbilityIds; }
    public void addAbility(String id)             { if(!activeAbilityIds.contains(id)) activeAbilityIds.add(id); }
    public void removeAbility(String id)          { activeAbilityIds.remove(id); }

    public boolean isAbilityReady(String abilityId, long cooldownMs) {
        Long last = abilityCooldowns.get(abilityId);
        return last == null || System.currentTimeMillis() - last >= cooldownMs;
    }
    public void useAbility(String abilityId)      { abilityCooldowns.put(abilityId, System.currentTimeMillis()); }

    // ── Effects ───────────────────────────────────────────────────────
    public void applyEffect(EffectType type, long durationTicks, double magnitude) {
        activeEffects.put(type, new long[]{durationTicks, (long)magnitude});
    }
    public void removeEffect(EffectType type)     { activeEffects.remove(type); }
    public boolean hasEffect(EffectType type)     { return activeEffects.containsKey(type); }
    public Map<EffectType, long[]> getActiveEffects(){ return Collections.unmodifiableMap(activeEffects); }
    public void tickEffects() {
        activeEffects.entrySet().removeIf(e -> { e.getValue()[0]--; return e.getValue()[0] <= 0; });
    }

    // ── Contribution ──────────────────────────────────────────────────
    public Map<UUID, Double> getDamageContribution() { return Collections.unmodifiableMap(damageContribution); }
    public UUID getTopContributor() {
        return damageContribution.entrySet().stream()
            .max(Map.Entry.comparingByValue()).map(Map.Entry::getKey).orElse(null);
    }
    public double getTotalDamageDealt() { return damageContribution.values().stream().mapToDouble(d->d).sum(); }

    // ── Display ───────────────────────────────────────────────────────
    public String getDisplayName() {
        return tier.getColor() + tier.getPrefix()
            + "§fLv." + level + " §e" + mobId.replace("_"," ")
                .substring(0,1).toUpperCase() + mobId.replace("_"," ").substring(1);
    }

    public String getHealthBar() {
        double pct = getHealthPercent();
        int filled = (int)(pct * 20);
        String color = pct > 0.6 ? "§a" : pct > 0.3 ? "§e" : "§c";
        return color + "█".repeat(filled) + "§8█".repeat(20-filled)
            + " " + color + (int)currentHealth + "§7/§f" + (int)stats.getMaxHealth() + " ❤";
    }

    @Override public String toString() { return "CustomMob[" + mobId + "#" + instanceId.substring(0,8) + " Lv." + level + " " + tier + "]"; }
}
