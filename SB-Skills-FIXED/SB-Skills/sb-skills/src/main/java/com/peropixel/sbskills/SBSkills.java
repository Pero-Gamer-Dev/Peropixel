package com.peropixel.sbskills;

import com.peropixel.sbcore.api.SBCoreProvider;
import com.peropixel.sbskills.command.SkillAdminCommand;
import com.peropixel.sbskills.command.SkillCommand;
import com.peropixel.sbskills.gui.MissionGUI;
import com.peropixel.sbskills.gui.PathChoiceGUI;
import com.peropixel.sbskills.gui.SkillDetailGUI;
import com.peropixel.sbskills.gui.SkillMenuGUI;
import com.peropixel.sbskills.listener.SkillDeathListener;
import com.peropixel.sbskills.listener.SkillGainListener;
import com.peropixel.sbskills.listener.SkillJoinQuitListener;
import com.peropixel.sbskills.listener.SkillPerkListener;
import com.peropixel.sbskills.manager.AbilityStateTracker;
import com.peropixel.sbskills.manager.SkillAbilityManager;
import com.peropixel.sbskills.manager.SkillManager;
import com.peropixel.sbskills.manager.SkillMissionManager;
import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * SB-Skills - the Peropixel Unique Skills System.
 *
 * <h2>Design summary</h2>
 * <ul>
 *   <li><b>Dual progression</b>: every skill has a normal XP/level track
 *       PLUS a one-time specialization choice (Path) at level 10 that
 *       fundamentally changes how the skill plays.</li>
 *   <li><b>Active abilities</b>: each skill unlocks one cooldown-based
 *       active ability at level 15.</li>
 *   <li><b>Synergy</b>: certain skill pairs boost each other based on
 *       their combined levels, optionally amplified by the player's
 *       SB-Islands trait.</li>
 *   <li><b>Missions</b>: objective-based alternatives to pure grinding,
 *       rewarding bonus XP and skill tokens.</li>
 *   <li><b>Tokens</b>: earned on level-up, spent on a small per-path perk
 *       tree (5 levels, +10% per level to that path's perks).</li>
 * </ul>
 *
 * <h2>Data storage</h2>
 * All skill data lives in SB-DatabaseCore's {@code skills_data} JSON field
 * via {@link com.peropixel.sbskills.model.SkillProfile}. SB-Skills never
 * connects to MySQL directly.
 *
 * <h2>Profile integration</h2>
 * Every SB-Core lookup goes through {@link SkillManager#resolveDataUuid},
 * which asks SB-Profiles (if installed) for the player's currently active
 * profile's virtual UUID. This makes skill progression automatically
 * per-profile with zero extra code in the gameplay listeners.
 */
public final class SBSkills extends JavaPlugin {

    // Managers
    private SkillManager         skillManager;
    private SkillAbilityManager  abilityManager;
    private SkillMissionManager  missionManager;
    private AbilityStateTracker  abilityStateTracker;

    // GUIs
    private SkillMenuGUI    skillMenuGUI;
    private SkillDetailGUI  skillDetailGUI;
    private PathChoiceGUI   pathChoiceGUI;
    private MissionGUI      missionGUI;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        // ── 1. Verify SB-DatabaseCore ──────────────────────────────────
        if (!SBCoreProvider.isAvailable()) {
            getLogger().severe("SB-DatabaseCore is not available or not connected.");
            getLogger().severe("SB-Skills requires SB-DatabaseCore. Disabling.");
            Bukkit.getPluginManager().disablePlugin(this);
            return;
        }

        // ── 2. Managers ─────────────────────────────────────────────────
        skillManager        = new SkillManager(this);
        abilityStateTracker = new AbilityStateTracker();
        abilityManager       = new SkillAbilityManager(this);
        missionManager       = new SkillMissionManager(this);

        // ── 3. GUIs (also Bukkit listeners for click handling) ─────────
        skillMenuGUI   = new SkillMenuGUI(this);
        skillDetailGUI = new SkillDetailGUI(this);
        pathChoiceGUI  = new PathChoiceGUI(this);
        missionGUI     = new MissionGUI(this);

        Bukkit.getPluginManager().registerEvents(skillMenuGUI,   this);
        Bukkit.getPluginManager().registerEvents(skillDetailGUI, this);
        Bukkit.getPluginManager().registerEvents(pathChoiceGUI,  this);
        Bukkit.getPluginManager().registerEvents(missionGUI,     this);

        // ── 4. Gameplay listeners ───────────────────────────────────────
        Bukkit.getPluginManager().registerEvents(new SkillGainListener(this),    this);
        Bukkit.getPluginManager().registerEvents(new SkillPerkListener(this),    this);
        Bukkit.getPluginManager().registerEvents(new SkillDeathListener(this),   this);
        Bukkit.getPluginManager().registerEvents(new SkillJoinQuitListener(this), this);

        // ── 5. Commands ────────────────────────────────────────────────
        SkillCommand skillCmd = new SkillCommand(this);
        getCommand("skill").setExecutor(skillCmd);
        getCommand("skill").setTabCompleter(skillCmd);

        SkillAdminCommand adminCmd = new SkillAdminCommand(this);
        getCommand("skilladmin").setExecutor(adminCmd);
        getCommand("skilladmin").setTabCompleter(adminCmd);

        // Log soft-dependency status
        getLogger().info("SB-Profiles integration: "
                + (com.peropixel.sbprofiles.api.SBProfilesProvider.isAvailable() ? "ACTIVE" : "not installed (using real UUIDs)"));
        getLogger().info("SB-Islands integration: "
                + (com.peropixel.sbislands.api.SBIslandsProvider.isAvailable() ? "ACTIVE" : "not installed (no trait synergy bonus)"));

        getLogger().info("SB-Skills enabled successfully.");
    }

    @Override
    public void onDisable() {
        getLogger().info("SB-Skills disabled.");
    }

    // ------------------------------------------------------------------
    // Accessors
    // ------------------------------------------------------------------

    public SkillManager        getSkillManager()        { return skillManager; }
    public SkillAbilityManager getAbilityManager()       { return abilityManager; }
    public SkillMissionManager getMissionManager()       { return missionManager; }
    public AbilityStateTracker getAbilityStateTracker()  { return abilityStateTracker; }

    public SkillMenuGUI    getSkillMenuGUI()   { return skillMenuGUI; }
    public SkillDetailGUI  getSkillDetailGUI() { return skillDetailGUI; }
    public PathChoiceGUI   getPathChoiceGUI()  { return pathChoiceGUI; }
    public MissionGUI      getMissionGUI()     { return missionGUI; }
}
