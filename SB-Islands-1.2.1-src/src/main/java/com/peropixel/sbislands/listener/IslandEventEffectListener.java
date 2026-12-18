package com.peropixel.sbislands.listener;

import com.peropixel.sbcore.api.IslandData;
import com.peropixel.sbislands.SBIslands;
import com.peropixel.sbislands.manager.IslandEventManager;
import com.peropixel.sbislands.manager.IslandManager;
import com.peropixel.sbislands.manager.MeteorManager;
import com.peropixel.sbislands.model.ActiveIslandEvent;
import com.peropixel.sbislands.model.IslandEventType;
import com.peropixel.sbislands.model.IslandProfile;
import com.peropixel.sbislands.model.SkillType;
import com.peropixel.sbislands.util.IslandWorldUtil;
import com.peropixel.sbislands.util.Lang;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.entity.Monster;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Applies the specific gameplay effects for each {@link IslandEventType}
 * when that event is active on an island:
 *
 * <ul>
 *   <li>{@link IslandEventType#METEOR_DROP} — spawns a meteor on start (via
 *       {@link IslandEventManager}), grants +3× mining XP and bonus ore drops
 *       while active.</li>
 *   <li>{@link IslandEventType#MOB_INVASION} — spawns waves every 30 s,
 *       grants +3× combat XP, plays horn sounds.</li>
 *   <li>{@link IslandEventType#TREASURE_EVENT} — buries a chest on start,
 *       broadcasts its rough coordinates, cleans up on expiry.</li>
 *   <li>{@link IslandEventType#GROWTH_BOOST} — crop growth speed is handled
 *       in {@link IslandListener#onBlockGrow}; this listener plays the
 *       visual/sound effects on start.</li>
 * </ul>
 *
 * <p>Event start effects are triggered by
 * {@link com.peropixel.sbislands.manager.IslandEventManager} calling
 * {@link #onEventStart(IslandData, IslandEventType)} after it creates each
 * active event.</p>
 */
public class IslandEventEffectListener implements Listener {

    private final SBIslands plugin;
    private final IslandManager islandManager;
    private final IslandEventManager eventManager;
    private final MeteorManager meteorManager;

    public IslandEventEffectListener(SBIslands plugin) {
        this.plugin = plugin;
        this.islandManager = plugin.getIslandManager();
        this.eventManager  = plugin.getEventManager();
        this.meteorManager = plugin.getMeteorManager();
    }

    // ------------------------------------------------------------------
    // Called by IslandEventManager when an event fires
    // ------------------------------------------------------------------

    /**
     * Entry point called (on main thread) by
     * {@link IslandEventManager#fireEvent} immediately after the event is
     * stored. Triggers the one-time start effects.
     */
    public void onEventStart(IslandData island, IslandEventType type) {
        switch (type) {
            case METEOR_DROP    -> handleMeteorStart(island);
            case MOB_INVASION   -> handleInvasionStart(island);
            case TREASURE_EVENT -> handleTreasureStart(island);
            case GROWTH_BOOST   -> handleGrowthBoostStart(island);
        }
    }

    // ------------------------------------------------------------------
    // METEOR_DROP
    // ------------------------------------------------------------------

    private void handleMeteorStart(IslandData island) {
        meteorManager.spawnMeteor(island);
        // Schedule a second wave halfway through
        long halfDuration = (IslandEventType.METEOR_DROP.getDurationSeconds() / 2) * 20L;
        plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            if (eventManager.hasActiveEvent(island.getId())) {
                meteorManager.spawnMeteor(island);
            }
        }, halfDuration);
    }

    /** +3× mining XP and bonus ore drops while METEOR_DROP is active. */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBlockBreakDuringMeteor(BlockBreakEvent event) {
        Player player = event.getPlayer();
        if (!IslandWorldUtil.isInIslandWorld(player.getLocation())) return;

        int id = IslandWorldUtil.getIslandIdAt(player.getLocation());
        if (id < 0) return;

        ActiveIslandEvent active = eventManager.getActiveEvent(id);
        if (active == null || active.getType() != IslandEventType.METEOR_DROP) return;

        // Grant bonus mining XP (on top of normal XP from IslandListener)
        plugin.getSkillManager().grantSkillXp(player.getUniqueId(), SkillType.MINING, 30);

        // Extra drops — duplicate every drop once
        List<ItemStack> bonusDrops = new ArrayList<>(event.getBlock().getDrops(player.getInventory().getItemInMainHand()));
        for (ItemStack drop : bonusDrops) {
            event.getBlock().getWorld().dropItemNaturally(event.getBlock().getLocation(), drop);
        }

        // Small particle burst
        event.getBlock().getLocation().getWorld().spawnParticle(
                Particle.CRIT, event.getBlock().getLocation().add(0.5, 0.5, 0.5), 5, 0.2, 0.2, 0.2, 0.05);
    }

    // ------------------------------------------------------------------
    // MOB_INVASION
    // ------------------------------------------------------------------

    private void handleInvasionStart(IslandData island) {
        meteorManager.spawnInvasionWave(island);

        // Spawn follow-up waves every 30 seconds while the invasion is active
        int waves = IslandEventType.MOB_INVASION.getDurationSeconds() / 30;
        for (int i = 1; i <= waves; i++) {
            final long delay = i * 30L * 20L;
            plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
                if (eventManager.hasActiveEvent(island.getId())) {
                    meteorManager.spawnInvasionWave(island);
                }
            }, delay);
        }
    }

    /** +3× combat XP for kills during MOB_INVASION. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onKillDuringInvasion(EntityDeathEvent event) {
        if (!(event.getEntity() instanceof Monster)) return;
        Player killer = event.getEntity().getKiller();
        if (killer == null) return;
        if (!IslandWorldUtil.isInIslandWorld(killer.getLocation())) return;

        int id = IslandWorldUtil.getIslandIdAt(killer.getLocation());
        if (id < 0) return;

        ActiveIslandEvent active = eventManager.getActiveEvent(id);
        if (active == null || active.getType() != IslandEventType.MOB_INVASION) return;

        // Bonus XP (stacks with normal XP from IslandListener)
        plugin.getSkillManager().grantSkillXp(killer.getUniqueId(), SkillType.COMBAT, 60);

        // Visual
        killer.getWorld().spawnParticle(Particle.CRIT,
                event.getEntity().getLocation(), 8, 0.3, 0.3, 0.3, 0.05);
    }

    // ------------------------------------------------------------------
    // TREASURE_EVENT
    // ------------------------------------------------------------------

    private void handleTreasureStart(IslandData island) {
        Location chestLoc = meteorManager.spawnTreasureChest(island);
        if (chestLoc == null) return;

        // Broadcast rough location to island members
        String hint = String.format("§6X: ~%d, Z: ~%d (Y: %d)",
                (chestLoc.getBlockX() / 10) * 10,
                (chestLoc.getBlockZ() / 10) * 10,
                chestLoc.getBlockY());

        broadcastToIsland(island,
                Lang.PREFIX + "§e💎 The treasure is buried near " + hint + "§e. Find it!");
    }

    // ------------------------------------------------------------------
    // GROWTH_BOOST — visual only here, actual growth handled in IslandListener
    // ------------------------------------------------------------------

    private void handleGrowthBoostStart(IslandData island) {
        Location origin = IslandWorldUtil.getIslandOrigin(plugin, island);
        if (origin == null) return;

        // Rain particles over the island for 3 seconds
        plugin.getServer().getScheduler().runTaskTimer(plugin, new Runnable() {
            int ticks = 0;
            @Override
            public void run() {
                if (ticks >= 60) return;
                origin.getWorld().spawnParticle(Particle.HAPPY_VILLAGER,
                        origin.clone().add(
                                plugin.getMeteorManager().getRandom().nextInt(20) - 10,
                                3,
                                plugin.getMeteorManager().getRandom().nextInt(20) - 10),
                        3, 0.5, 0.5, 0.5, 0);
                ticks += 5;
            }
        }, 0L, 5L);

        origin.getWorld().playSound(origin, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1.5f, 1.2f);
    }

    // ------------------------------------------------------------------
    // Helper
    // ------------------------------------------------------------------

    private void broadcastToIsland(IslandData island, String message) {
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (islandManager.isMember(player.getUniqueId(), island.getId())) {
                player.sendMessage(message);
            }
        }
    }
}
