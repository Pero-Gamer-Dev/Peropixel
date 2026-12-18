package com.peropixel.sbcombat;

import com.peropixel.sbcombat.spawn.AutoSpawnManager;

import com.peropixel.sbcombat.abilities.AbilityEngine;
import com.peropixel.sbcombat.ai.MobAI;
import com.peropixel.sbcombat.commands.CombatCommand;
import com.peropixel.sbcombat.damage.*;
import com.peropixel.sbcombat.display.DisplayEngine;
import com.peropixel.sbcombat.integrations.CombatIntegrations;
import com.peropixel.sbcombat.listeners.CombatListener;
import com.peropixel.sbcombat.loot.LootEngine;
import com.peropixel.sbcombat.mobs.MobRegistry;
import com.peropixel.sbcombat.spawn.*;
import org.bukkit.*;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * SB-Combat — Custom Mob, Damage and Boss System for Peropixel SkyBlock.
 *
 * <h2>Architecture</h2>
 * <pre>
 * MobRegistry        → template definitions + live instance index (PDC-based identity)
 * MobFactory         → spawns entities, stamps PDC, applies vanilla attributes
 * MobTickScheduler   → drives AI every 2 ticks for all live mobs
 * MobAI              → IDLE→TARGETING→ATTACKING→USING_ABILITY state machine
 * AbilityEngine      → 30 abilities with cooldowns/activation chances
 * DamageEngine       → defense/crit/effect pipeline
 * DamageApplier      → applies result to entity, syncs vanilla HP
 * MobLifecycleManager→ death, loot, XP, quest/collection tracking, kill broadcast
 * LootEngine         → tier-based loot distribution to top contributors
 * DisplayEngine      → damage indicators, health bars, boss bars, titles
 * CombatIntegrations → delegates to Economy/Skills/Collections/Quests/Items/Profiles
 * CombatListener     → routes Bukkit events into above systems
 * CombatCommand      → /combat spawn|kill|info|list|stats|reload
 * </pre>
 *
 * <h2>Custom Mob Identity</h2>
 * ALWAYS use PDC keys to identify custom mobs:
 *   sbcombat.mob         = "true"
 *   sbcombat.mob_id      = templateId (e.g. "ashen_zombie")
 *   sbcombat.instance_id = UUID string
 * NEVER use display name, entity type, or location alone.
 *
 * <h2>Load order</h2>
 * SB-DatabaseCore → SB-Economy → SB-Skills → SB-Items → SB-Collections → SB-Quests → SB-Combat (last)
 */
public final class SBCombat extends JavaPlugin {

    private MobRegistry          mobRegistry;
    private MobFactory           mobFactory;
    private AutoSpawnManager     autoSpawnManager;
    private MobTickScheduler     mobTickScheduler;
    private MobAI                mobAI;
    private MobLifecycleManager  mobLifecycleManager;
    private AbilityEngine        abilityEngine;
    private DamageEngine         damageEngine;
    private DamageApplier        damageApplier;
    private DisplayEngine        displayEngine;
    private LootEngine           lootEngine;
    private CombatIntegrations   integrations;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        // ── 1. Core systems ────────────────────────────────────────────
        integrations      = new CombatIntegrations(this);
        mobRegistry       = new MobRegistry(this);
        displayEngine     = new DisplayEngine(this);
        damageEngine      = new DamageEngine(this);
        damageApplier     = new DamageApplier(this);
        lootEngine        = new LootEngine(this);
        mobLifecycleManager = new MobLifecycleManager(this);
        mobFactory        = new MobFactory(this);
        autoSpawnManager  = new AutoSpawnManager(this);
        autoSpawnManager.start();
        mobAI             = new MobAI(this);
        abilityEngine     = new AbilityEngine(this);

        // ── 2. Load data ───────────────────────────────────────────────
        mobRegistry.loadDefaultTemplates();
        abilityEngine.registerAll();

        // ── 3. Tick scheduler ─────────────────────────────────────────
        mobTickScheduler = new MobTickScheduler(this);
        mobTickScheduler.start();

        // ── 4. Listener ────────────────────────────────────────────────
        Bukkit.getPluginManager().registerEvents(new CombatListener(this), this);

        // ── 5. Command ─────────────────────────────────────────────────
        CombatCommand cmd = new CombatCommand(this);
        var combatCmd = getCommand("combat");
        if (combatCmd != null) {
            combatCmd.setExecutor(cmd);
            combatCmd.setTabCompleter(cmd);
        } else {
            getLogger().severe("Command 'combat' missing from plugin.yml");
        }

        logIntegrations();
        getLogger().info("SB-Combat enabled — " + mobRegistry.getAllTemplates().size()
            + " templates, " + abilityEngine.getAll().size() + " abilities.");
    }

    @Override
    public void onDisable() {
        if (autoSpawnManager != null) autoSpawnManager.stop();
        if (mobTickScheduler != null) mobTickScheduler.stop();
        if (displayEngine    != null) displayEngine.cleanup();
        // Kill all live custom mobs cleanly
        if (mobRegistry != null) {
            new java.util.ArrayList<>(mobRegistry.getAllInstances()).forEach(mob -> {
                if (mob.getEntity() != null && mob.getEntity().isValid()) mob.getEntity().remove();
            });
        }
        getLogger().info("SB-Combat disabled. All custom mobs removed.");
    }

    private void logIntegrations() {
        getLogger().info("SB-Economy: "     + (Bukkit.getPluginManager().getPlugin("SB-Economy")     != null ? "ACTIVE (coin drops)" : "not installed"));
        getLogger().info("SB-Skills: "      + (Bukkit.getPluginManager().getPlugin("SB-Skills")      != null ? "ACTIVE (combat XP)"  : "not installed"));
        getLogger().info("SB-Items: "       + (Bukkit.getPluginManager().getPlugin("SB-Items")       != null ? "ACTIVE (player stats, custom drops)" : "not installed"));
        getLogger().info("SB-Collections: " + (Bukkit.getPluginManager().getPlugin("SB-Collections") != null ? "ACTIVE (combat collection XP)" : "not installed"));
        getLogger().info("SB-Quests: "      + (Bukkit.getPluginManager().getPlugin("SB-Quests")      != null ? "ACTIVE (kill tracking)" : "not installed"));
        getLogger().info("SB-Profiles: "    + (Bukkit.getPluginManager().getPlugin("SB-Profiles")    != null ? "ACTIVE (per-profile data)" : "not installed"));
    }

    // ── Helpers ────────────────────────────────────────────────────────
    public NamespacedKey getNamespacedKey() { return new NamespacedKey(this, "combat"); }

    // Accessors
    public MobRegistry         getMobRegistry()        { return mobRegistry; }
    public MobFactory          getMobFactory()         { return mobFactory; }
    public MobAI               getMobAI()              { return mobAI; }
    public MobLifecycleManager getMobLifecycleManager(){ return mobLifecycleManager; }
    public AbilityEngine       getAbilityEngine()      { return abilityEngine; }
    public DamageEngine        getDamageEngine()       { return damageEngine; }
    public DamageApplier       getDamageApplier()      { return damageApplier; }
    public DisplayEngine       getDisplayEngine()      { return displayEngine; }
    public LootEngine          getLootEngine()         { return lootEngine; }
    public CombatIntegrations  getIntegrations()       { return integrations; }

    public AutoSpawnManager getAutoSpawnManager() { return autoSpawnManager; }
}
