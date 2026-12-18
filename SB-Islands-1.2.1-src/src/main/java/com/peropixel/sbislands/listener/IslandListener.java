package com.peropixel.sbislands.listener;

import com.peropixel.sbcore.api.IslandData;
import com.peropixel.sbislands.SBIslands;
import com.peropixel.sbislands.manager.BuildLimitManager;
import com.peropixel.sbislands.manager.IslandManager;
import com.peropixel.sbislands.manager.SkillManager;
import com.peropixel.sbislands.manager.TraitManager;
import com.peropixel.sbislands.model.ActiveIslandEvent;
import com.peropixel.sbislands.model.IslandEventType;
import com.peropixel.sbislands.model.IslandProfile;
import com.peropixel.sbislands.model.IslandRole;
import com.peropixel.sbislands.model.IslandTrait;
import com.peropixel.sbislands.model.SkillType;
import com.peropixel.sbislands.util.IslandWorldUtil;
import com.peropixel.sbislands.util.Lang;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.data.Ageable;
import org.bukkit.entity.Monster;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockGrowEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.block.BlockFace;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.player.PlayerPortalEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.UUID;

/**
 * Central Bukkit listener that connects all gameplay events to the island
 * systems:
 *
 * <ul>
 *   <li>Player join/quit: loads/unloads island data via {@link IslandManager}</li>
 *   <li>Block place/break: build limit enforcement + counter updates</li>
 *   <li>Block grow: trait farming bonus + GROWTH_BOOST event</li>
 *   <li>Entity death: skill XP grants, trait lucky/loot drops, event rewards</li>
 *   <li>Entity spawn: entity limit enforcement</li>
 *   <li>Entity damage: trait defensive reduction / aggressive mob damage boost</li>
 *   <li>Island protection: blocks non-members from building on private islands</li>
 * </ul>
 */
public class IslandListener implements Listener {

    private final SBIslands plugin;
    private final IslandManager islandManager;
    private final BuildLimitManager buildLimitManager;
    private final SkillManager skillManager;
    private final TraitManager traitManager;
    private final Random random = new Random();

    public IslandListener(SBIslands plugin) {
        this.plugin = plugin;
        this.islandManager    = plugin.getIslandManager();
        this.buildLimitManager = plugin.getBuildLimitManager();
        this.skillManager     = plugin.getSkillManager();
        this.traitManager     = plugin.getTraitManager();
    }

    // ------------------------------------------------------------------
    // Join / Quit
    // ------------------------------------------------------------------

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        islandManager.loadIslandForPlayer(event.getPlayer().getUniqueId());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        islandManager.unloadIslandForPlayer(event.getPlayer().getUniqueId());
    }

    // ------------------------------------------------------------------
    // Island protection – block placement / break
    // ------------------------------------------------------------------

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBlockPlace(BlockPlaceEvent event) {
        Player player = event.getPlayer();
        Location loc  = event.getBlock().getLocation();

        if (!IslandWorldUtil.isInIslandWorld(loc)) return;

        int islandId = IslandWorldUtil.getIslandIdAt(loc);
        if (islandId < 0) { event.setCancelled(true); return; }

        if (!canBuildOnIsland(player, islandId)) {
            player.sendMessage(Lang.ISLAND_PRIVATE);
            event.setCancelled(true);
            return;
        }

        // Protect hub portal blocks
        if (isProtectedPortalBlock(event.getBlock().getType())) {
            player.sendMessage("§c✦ You cannot place blocks that interfere with the hub portal.");
            event.setCancelled(true);
            return;
        }

        // Check build limits
        if (!buildLimitManager.canPlace(player, event.getBlock())) {
            event.setCancelled(true);
            return;
        }

        buildLimitManager.onBlockPlaced(player, event.getBlock());

        // Grant mining XP for placing (small builder reward)
        skillManager.grantSkillXp(player.getUniqueId(), SkillType.MINING, 1);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent event) {
        Player player = event.getPlayer();
        Location loc  = event.getBlock().getLocation();

        if (!IslandWorldUtil.isInIslandWorld(loc)) return;

        int islandId = IslandWorldUtil.getIslandIdAt(loc);
        if (islandId < 0) { event.setCancelled(true); return; }

        if (!canBuildOnIsland(player, islandId)) {
            player.sendMessage(Lang.ISLAND_PRIVATE);
            event.setCancelled(true);
            return;
        }

        // Protect hub portal / obsidian frame / bedrock anchor
        if (isProtectedPortalBlock(event.getBlock().getType())) {
            player.sendMessage("§c✦ You cannot break the hub portal.");
            event.setCancelled(true);
            return;
        }

        buildLimitManager.onBlockBroken(player, event.getBlock());

        // Bonus ore from Mining Haste trait
        if (isOre(event.getBlock().getType()) && traitManager.rollBonusOre(player.getUniqueId())) {
            for (ItemStack drop : event.getBlock().getDrops()) {
                player.getWorld().dropItemNaturally(loc, drop);
            }
        }

        // Grant mining XP
        int xp = isOre(event.getBlock().getType()) ? 15 : 2;
        skillManager.grantSkillXp(player.getUniqueId(), SkillType.MINING, xp);
    }

    private boolean isOre(Material mat) {
        return switch (mat) {
            case COAL_ORE, DEEPSLATE_COAL_ORE,
                    IRON_ORE, DEEPSLATE_IRON_ORE,
                    GOLD_ORE, DEEPSLATE_GOLD_ORE,
                    DIAMOND_ORE, DEEPSLATE_DIAMOND_ORE,
                    EMERALD_ORE, DEEPSLATE_EMERALD_ORE,
                    LAPIS_ORE, DEEPSLATE_LAPIS_ORE,
                    REDSTONE_ORE, DEEPSLATE_REDSTONE_ORE,
                    COPPER_ORE, DEEPSLATE_COPPER_ORE,
                    NETHER_GOLD_ORE, NETHER_QUARTZ_ORE,
                    ANCIENT_DEBRIS -> true;
            default -> false;
        };
    }

    // ------------------------------------------------------------------
    // Crop growth — farming trait + GROWTH_BOOST event
    // ------------------------------------------------------------------

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBlockGrow(BlockGrowEvent event) {
        Location loc = event.getBlock().getLocation();
        if (!IslandWorldUtil.isInIslandWorld(loc)) return;

        int islandId = IslandWorldUtil.getIslandIdAt(loc);
        if (islandId < 0) return;

        IslandData island = islandManager.getIslandData(islandId);
        if (island == null) return;

        UUID ownerUuid = island.getOwnerUuid();

        // GROWTH_BOOST event: cancel the event and re-schedule 3 extra growth ticks
        ActiveIslandEvent active = plugin.getEventManager().getActiveEvent(islandId);
        if (active != null && active.getType() == IslandEventType.GROWTH_BOOST) {
            // Allow the normal growth, then also queue 2 extra async ticks
            scheduleExtraGrowth(event.getBlock(), 2);
        }

        // Farming trait bonus-harvest on natural block growth reaching full crop stage
        if (traitManager.rollBonusHarvest(ownerUuid)) {
            List<ItemStack> bonusDrops = new ArrayList<>(event.getBlock().getDrops());
            for (ItemStack drop : bonusDrops) {
                event.getBlock().getWorld().dropItemNaturally(loc, drop);
            }
        }

        // Grant farming XP to island owner (they get the credit for the island's crops)
        skillManager.grantSkillXp(ownerUuid, SkillType.FARMING, 5);
    }

    private void scheduleExtraGrowth(Block block, int extraTicks) {
        for (int i = 1; i <= extraTicks; i++) {
            final int delay = i * 20;
            plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
                if (block.getBlockData() instanceof Ageable ageable) {
                    int age = ageable.getAge();
                    if (age < ageable.getMaximumAge()) {
                        ageable.setAge(age + 1);
                        block.setBlockData(ageable);
                    }
                }
            }, delay);
        }
    }

    // ------------------------------------------------------------------
    // Entity death — combat XP, lucky drops, MOB_INVASION event bonus
    // ------------------------------------------------------------------

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onEntityDeath(EntityDeathEvent event) {
        Player killer = event.getEntity().getKiller();
        if (killer == null) return;

        Location loc = event.getEntity().getLocation();
        if (!IslandWorldUtil.isInIslandWorld(loc)) return;

        int islandId = IslandWorldUtil.getIslandIdAt(loc);
        if (islandId < 0) return;

        // Grant combat XP
        int baseXp = event.getEntity() instanceof Monster ? 20 : 5;
        skillManager.grantSkillXp(killer.getUniqueId(), SkillType.COMBAT, baseXp);

        // Lucky Drops / Aggressive Mobs trait — multiply each existing drop
        List<ItemStack> drops = event.getDrops();
        List<ItemStack> bonusDrops = new ArrayList<>();

        for (ItemStack drop : drops) {
            int bonusAmount = traitManager.applyLootBonus(killer.getUniqueId(), drop.getAmount());
            if (bonusAmount > drop.getAmount()) {
                ItemStack bonus = drop.clone();
                bonus.setAmount(bonusAmount - drop.getAmount());
                bonusDrops.add(bonus);
            }
        }
        drops.addAll(bonusDrops);

        // MOB_INVASION event: extra XP bonus
        ActiveIslandEvent active = plugin.getEventManager().getActiveEvent(islandId);
        if (active != null && active.getType() == IslandEventType.MOB_INVASION) {
            skillManager.grantSkillXp(killer.getUniqueId(), SkillType.COMBAT, 40);
        }
    }

    // ------------------------------------------------------------------
    // Entity spawn — enforce entity limit
    // ------------------------------------------------------------------

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onCreatureSpawn(CreatureSpawnEvent event) {
        Location loc = event.getLocation();
        if (!IslandWorldUtil.isInIslandWorld(loc)) return;

        int islandId = IslandWorldUtil.getIslandIdAt(loc);
        if (islandId < 0) return;

        IslandData island = islandManager.getIslandData(islandId);
        if (island == null) return;

        UUID ownerUuid = island.getOwnerUuid();

        // Aggressive Mobs trait: allow extra hostile spawns past normal limit
        if (event.getEntity() instanceof Monster
                && plugin.getTraitManager().getTraitFor(ownerUuid) == IslandTrait.AGGRESSIVE_MOBS) {
            // Still check the limit but the limit itself is higher for hostile mobs
            // (build limit applies only to passive mobs / total)
        }

        if (!buildLimitManager.canSpawnEntity(ownerUuid)) {
            event.setCancelled(true);
            return;
        }

        buildLimitManager.onEntitySpawned(ownerUuid);
    }

    // ------------------------------------------------------------------
    // Entity damage — trait defensive reduction / aggressive mob damage
    // ------------------------------------------------------------------

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onEntityDamage(EntityDamageByEntityEvent event) {
        // Defensive Buffs: reduce damage dealt TO island members
        if (event.getEntity() instanceof Player victim) {
            Location loc = victim.getLocation();
            if (!IslandWorldUtil.isInIslandWorld(loc)) return;

            double reduced = traitManager.applyDefensiveReduction(victim.getUniqueId(), event.getDamage());
            event.setDamage(reduced);
        }

        // Aggressive Mobs: boost damage dealt BY mobs to players on the island
        if (event.getDamager() instanceof Monster && event.getEntity() instanceof Player victim) {
            Location loc = victim.getLocation();
            if (!IslandWorldUtil.isInIslandWorld(loc)) return;

            double boosted = traitManager.applyDamageMultiplier(victim.getUniqueId(), event.getDamage(), true);
            event.setDamage(boosted);
        }
    }

    // ------------------------------------------------------------------
    // Role-based build permission + portal protection
    // ------------------------------------------------------------------

    /** Owner / Co-owner / Member / Trusted may build; visitors may not.
     *  Island owners always have full access inside their island cell. */
    private boolean canBuildOnIsland(Player player, int islandId) {
        if (player.hasPermission("sbislands.admin.bypass")) return true;
        IslandData island = islandManager.getIslandData(islandId);
        if (island == null) {
            islandManager.loadIslandForPlayer(player.getUniqueId());
            island = islandManager.getIslandData(islandId);
        }
        if (island == null) return false;

        // Owner always has full access to their entire island cell
        if (island.getOwnerUuid().equals(player.getUniqueId())) return true;

        if (!islandManager.isMember(player.getUniqueId(), islandId)) return false;
        IslandProfile profile = islandManager.getProfile(islandId);
        if (profile == null) return true;
        IslandRole role = islandManager.getRole(player.getUniqueId(), island, profile);
        if (role == null || role == IslandRole.VISITOR) return false;
        return role.isAtLeast(IslandRole.MEMBER) || role.isAtLeast(IslandRole.TRUSTED);
    }

    private static boolean isProtectedPortalBlock(Material type) {
        return type == Material.NETHER_PORTAL
            || type == Material.OBSIDIAN
            || type == Material.BEDROCK
            || type == Material.END_PORTAL
            || type == Material.END_PORTAL_FRAME;
    }

    // ------------------------------------------------------------------
    // Death / void → respawn on island
    // ------------------------------------------------------------------

    @EventHandler(priority = EventPriority.HIGH)
    public void onPlayerDeath(PlayerDeathEvent event) {
        Player player = event.getEntity();
        Location loc = player.getLocation();
        if (!IslandWorldUtil.isInIslandWorld(loc) && loc.getY() > -64) return;
        // Keep inventory? leave default. Just mark for island respawn.
        player.setBedSpawnLocation(null, true);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPlayerRespawn(PlayerRespawnEvent event) {
        Player player = event.getPlayer();
        // Always prefer island home when the player has an island
        if (!islandManager.hasIsland(player.getUniqueId())) return;
        IslandData island = islandManager.getIslandDataForPlayer(player.getUniqueId());
        if (island == null) return;
        Location spawn = IslandWorldUtil.getSafeSpawn(plugin, island);
        if (spawn != null && spawn.getWorld() != null) {
            event.setRespawnLocation(spawn);
        }
    }

    /** Void fall in island world — teleport back to island spawn instead of dying in void. */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onVoidDamage(org.bukkit.event.entity.EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        if (event.getCause() != org.bukkit.event.entity.EntityDamageEvent.DamageCause.VOID) return;
        Location loc = player.getLocation();
        if (!IslandWorldUtil.isInIslandWorld(loc)) return;
        event.setCancelled(true);
        if (!islandManager.hasIsland(player.getUniqueId())) return;
        IslandData island = islandManager.getIslandDataForPlayer(player.getUniqueId());
        if (island == null) return;
        Location spawn = IslandWorldUtil.getSafeSpawn(plugin, island);
        if (spawn != null) {
            player.setFallDistance(0f);
            player.teleport(spawn);
            player.sendMessage("§e✦ You fell into the void and were returned to your island.");
        }
    }

    // ------------------------------------------------------------------
    // Island hub portal → teleport to SB-Hub spawn (world)
    // ------------------------------------------------------------------

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPortal(PlayerPortalEvent event) {
        if (event.getCause() != PlayerTeleportEvent.TeleportCause.NETHER_PORTAL) return;
        Player player = event.getPlayer();
        Location from = event.getFrom();
        if (!IslandWorldUtil.isInIslandWorld(from)) return;

        // Cancel vanilla nether routing — send to hub world spawn instead
        event.setCancelled(true);

        org.bukkit.plugin.Plugin hub = org.bukkit.Bukkit.getPluginManager().getPlugin("SB-Hub");
        Location hubSpawn = null;
        if (hub != null && hub.isEnabled()) {
            String worldName = hub.getConfig().getString("spawn.world", "world");
            World w = org.bukkit.Bukkit.getWorld(worldName);
            if (w != null) {
                double x = hub.getConfig().getDouble("spawn.x", 0.5);
                double y = hub.getConfig().getDouble("spawn.y", 64);
                double z = hub.getConfig().getDouble("spawn.z", 0.5);
                float yaw = (float) hub.getConfig().getDouble("spawn.yaw", 0);
                float pitch = (float) hub.getConfig().getDouble("spawn.pitch", 0);
                hubSpawn = new Location(w, x, y, z, yaw, pitch);
            }
        }
        if (hubSpawn == null) {
            World w = org.bukkit.Bukkit.getWorld("world");
            if (w != null) hubSpawn = w.getSpawnLocation();
        }
        if (hubSpawn != null) {
            Location dest = hubSpawn;
            org.bukkit.Bukkit.getScheduler().runTask(plugin, () -> {
                player.teleport(dest);
                player.sendMessage("§a✦ Welcome to the Hub!");
            });
        } else {
            player.sendMessage("§cHub spawn is not configured. Ask an admin to run /hub setspawn.");
        }
    }

}
