package com.peropixel.sbislands.util;

import com.peropixel.sbcore.api.IslandData;
import com.peropixel.sbislands.SBIslands;
import com.peropixel.sbislands.manager.IslandManager;
import com.peropixel.sbislands.model.IslandType;
import org.bukkit.Bukkit;
import org.bukkit.Difficulty;
import org.bukkit.GameRule;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.bukkit.WorldType;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

/**
 * Utility class for the dedicated island {@link World}.
 *
 * <h2>World layout</h2>
 * All islands share one void world (name configurable, default
 * {@code sb_islands}). Each island is assigned a unique grid cell on the
 * X/Z plane: cell {@code id} maps to
 * {@code (id % gridWidth * cellSize, id / gridWidth * cellSize)} in world
 * coordinates, where {@code gridWidth = 100} and {@code cellSize = 200}
 * (leaving 100 blocks of padding between islands).
 *
 * <h2>Island generation</h2>
 * Every island is a paste of the built-in island template
 * (see {@link IslandTemplate}); a plain platform is only used if that is disabled or missing.
 */
public final class IslandWorldUtil {

    private static final int GRID_WIDTH = 100;
    private static final int CELL_SIZE = 800;   // far enough that islands are not reachable
    private static final int SPAWN_Y = 64;
    private static final int PLATFORM_Y = SPAWN_Y - 1;
    private static final int PLATFORM_RADIUS = 3;

    private IslandWorldUtil() {}

    // ------------------------------------------------------------------
    // World access
    // ------------------------------------------------------------------

    public static String getConfiguredWorldName() {
        Plugin islands = Bukkit.getPluginManager().getPlugin("SB-Islands");
        if (islands != null) {
            return islands.getConfig().getString("island.world-name", "islands");
        }
        return "islands";
    }

    public static World getIslandWorld(SBIslands plugin) {
        String worldName = plugin.getConfig().getString("island.world-name", "islands");
        World world = Bukkit.getWorld(worldName);
        if (world == null) {
            // Always use the void generator: islands are pasted from the built-in template, so the
            // world itself must be empty (a leftover map folder would otherwise grow real terrain).
            WorldCreator creator = new WorldCreator(worldName);
            creator.generator(new VoidChunkGenerator());
            creator.type(WorldType.FLAT);
            creator.environment(World.Environment.NORMAL);
            creator.generateStructures(false);
            world = creator.createWorld();
            if (world != null) {
                configureIslandWorld(world);
            }
        }
        return world;
    }

    private static volatile IslandTemplate cachedTemplate;

    /** The island template (loaded once; see {@link #reloadTemplate}). */
    public static IslandTemplate template(SBIslands plugin) {
        IslandTemplate t = cachedTemplate;
        if (t == null) {
            t = IslandTemplate.load(plugin);
            cachedTemplate = t;
            if (t != null) {
                plugin.getLogger().info("Island template loaded: " + t.getName() + " (" + t.size() + " blocks).");
            } else {
                plugin.getLogger().warning("No island template available - new islands will use the plain fallback platform.");
            }
        }
        return t;
    }

    public static IslandTemplate reloadTemplate(SBIslands plugin) {
        cachedTemplate = null;
        return template(plugin);
    }

    public static void configureIslandWorld(World world) {
        if (world == null) return;
        world.setSpawnLocation(0, SPAWN_Y, 0);
        world.setKeepSpawnInMemory(true);
        world.setDifficulty(Difficulty.NORMAL);
        world.setGameRule(GameRule.DO_MOB_SPAWNING, false);
        world.setGameRule(GameRule.DO_DAYLIGHT_CYCLE, false);
        world.setGameRule(GameRule.DO_WEATHER_CYCLE, false);
        world.setGameRule(GameRule.ANNOUNCE_ADVANCEMENTS, false);
        world.setAutoSave(true);
    }

    // ------------------------------------------------------------------
    // Position helpers
    // ------------------------------------------------------------------

    private static int cellSize(SBIslands plugin) {
        return plugin.getConfig().getInt("island.cell-size", 800);
    }

    public static Location getIslandOrigin(SBIslands plugin, IslandData island) {
        World world = getIslandWorld(plugin);
        if (world == null) return null;
        int id = island.getId();
        int cell = cellSize(plugin);
        // Center the island inside its cell
        int gx = (id % GRID_WIDTH) * cell + (cell / 2);
        int gz = (id / GRID_WIDTH) * cell + (cell / 2);
        return new Location(world, gx, SPAWN_Y, gz);
    }

    public static Location getIslandSpawn(SBIslands plugin, IslandData island) {
        return getSafeSpawn(plugin, island);
    }

    public static boolean isInIslandWorld(Location location) {
        if (location == null || location.getWorld() == null) return false;
        String name = location.getWorld().getName();
        String configured = getConfiguredWorldName();
        return name.equalsIgnoreCase(configured) || name.startsWith("sb_islands");
    }

    /** Returns the island ID whose grid cell contains this location, or -1. */
    public static int getIslandIdAt(Location location) {
        if (!isInIslandWorld(location)) return -1;
        int cell = 800; // fallback; callers that have a plugin should prefer the overload
        int gx = (int) Math.floor(location.getX() / cell);
        int gz = (int) Math.floor(location.getZ() / cell);
        if (gx < 0 || gz < 0) return -1;
        return gz * GRID_WIDTH + gx;
    }

    public static int getIslandIdAt(SBIslands plugin, Location location) {
        if (!isInIslandWorld(location)) return -1;
        int cell = cellSize(plugin);
        int gx = (int) Math.floor(location.getX() / cell);
        int gz = (int) Math.floor(location.getZ() / cell);
        if (gx < 0 || gz < 0) return -1;
        return gz * GRID_WIDTH + gx;
    }

    /** Whether the location is within the island's build boundary. */
    public static boolean isWithinBoundary(SBIslands plugin, Location location, IslandData island) {
        Location origin = getIslandOrigin(plugin, island);
        if (origin == null || !isInIslandWorld(location)) return false;
        double dx = Math.abs(location.getX() - origin.getX());
        double dz = Math.abs(location.getZ() - origin.getZ());
        // Use the larger of configured size or a safe fraction of the cell
        double half = Math.max(island.getSize() / 2.0, cellSize(plugin) / 2.0 - 5);
        return dx <= half && dz <= half;
    }

    // ------------------------------------------------------------------
    // Island generation
    // ------------------------------------------------------------------

    /**
     * Builds a newly created island: pastes the island template (the Peropixel island map, built in)
     * and adds the starter chest and hub portal. Falls back to a plain 7x7 platform only when the
     * template is disabled or missing. Creating an island is free - there is no cost check here.
     */
    public static void generateIsland(SBIslands plugin, IslandData island, IslandType type) {
        Location origin = getIslandOrigin(plugin, island);
        if (origin == null) return;

        World world = origin.getWorld();
        if (world == null) return;
        int ox = origin.getBlockX();
        int oz = origin.getBlockZ();

        // Ensure the island chunks exist before we write blocks, otherwise
        // Paper can drop the edits and the player falls into the void.
        loadIslandChunks(world, ox, oz);

        var cfg = plugin.getConfig();
        boolean pasted = false;
        if (cfg.getBoolean("island.template.enabled", true)) {
            IslandTemplate tpl = template(plugin);
            if (tpl != null && !tpl.isEmpty()) {
                int n = tpl.paste(world, ox, PLATFORM_Y, oz);
                pasted = n > 0;
                if (cfg.getBoolean("debug", false)) {
                    plugin.getLogger().info("Island #" + island.getId() + ": pasted " + n + " blocks at " + ox + "," + oz);
                }
            }
        }

        int chestX, chestZ, portalX, portalZ;
        if (pasted) {
            chestX  = cfg.getInt("island.template.chest-offset-x", 2);
            chestZ  = cfg.getInt("island.template.chest-offset-z", 0);
            portalX = cfg.getInt("island.template.portal-offset-x", -3);
            portalZ = cfg.getInt("island.template.portal-offset-z", 6);
        } else {
            buildFallbackPlatform(world, ox, oz, type);
            chestX = 2; chestZ = 0;
            portalX = 12; portalZ = 0;
        }

        if (cfg.getBoolean("island.starter-chest", true)) {
            placeStarterChest(world, ox + chestX, PLATFORM_Y + 1, oz + chestZ);
        }
        if (cfg.getBoolean("island.hub-portal", true)) {
            placeHubPortal(world, ox + portalX, PLATFORM_Y, oz + portalZ);
        }
    }

    private static void buildFallbackPlatform(World world, int ox, int oz, IslandType type) {
        Material surface = switch (type) {
            case JUNGLE  -> Material.GRASS_BLOCK;
            case SNOWY   -> Material.SNOW_BLOCK;
            case DESERT  -> Material.SAND;
            case NORMAL  -> Material.GRASS_BLOCK;
        };
        Material base = switch (type) {
            case JUNGLE  -> Material.DIRT;
            case SNOWY   -> Material.ICE;
            case DESERT  -> Material.SANDSTONE;
            case NORMAL  -> Material.DIRT;
        };
        for (int x = -PLATFORM_RADIUS; x <= PLATFORM_RADIUS; x++) {
            for (int z = -PLATFORM_RADIUS; z <= PLATFORM_RADIUS; z++) {
                world.getBlockAt(ox + x, PLATFORM_Y - 1, oz + z).setType(base, false);
                world.getBlockAt(ox + x, PLATFORM_Y, oz + z).setType(surface, false);
            }
        }
        // Bedrock anchor under the centre so the platform cannot be mined out
        world.getBlockAt(ox, PLATFORM_Y - 2, oz).setType(Material.BEDROCK, false);
    }

    private static void placeStarterChest(World world, int x, int y, int z) {
        Block chestBlock = world.getBlockAt(x, y, z);
        chestBlock.setType(Material.CHEST, false);
        if (chestBlock.getState() instanceof org.bukkit.block.Chest chestState) {
            org.bukkit.inventory.Inventory inv = chestState.getBlockInventory();
            inv.clear();
            inv.addItem(new org.bukkit.inventory.ItemStack(Material.OAK_SAPLING, 4));
            inv.addItem(new org.bukkit.inventory.ItemStack(Material.BONE_MEAL, 16));
            inv.addItem(new org.bukkit.inventory.ItemStack(Material.WHEAT_SEEDS, 16));
            inv.addItem(new org.bukkit.inventory.ItemStack(Material.CARROT, 8));
            inv.addItem(new org.bukkit.inventory.ItemStack(Material.POTATO, 8));
            inv.addItem(new org.bukkit.inventory.ItemStack(Material.BREAD, 16));
            inv.addItem(new org.bukkit.inventory.ItemStack(Material.OAK_LOG, 16));
            inv.addItem(new org.bukkit.inventory.ItemStack(Material.COBBLESTONE, 32));
            inv.addItem(new org.bukkit.inventory.ItemStack(Material.DIRT, 32));
            inv.addItem(new org.bukkit.inventory.ItemStack(Material.WATER_BUCKET, 1));
            inv.addItem(new org.bukkit.inventory.ItemStack(Material.LAVA_BUCKET, 1));
            inv.addItem(new org.bukkit.inventory.ItemStack(Material.ICE, 2));
            inv.addItem(new org.bukkit.inventory.ItemStack(Material.WOODEN_PICKAXE, 1));
            inv.addItem(new org.bukkit.inventory.ItemStack(Material.WOODEN_AXE, 1));
            inv.addItem(new org.bukkit.inventory.ItemStack(Material.WOODEN_SHOVEL, 1));
            inv.addItem(new org.bukkit.inventory.ItemStack(Material.WOODEN_SWORD, 1));
            inv.addItem(new org.bukkit.inventory.ItemStack(Material.WOODEN_HOE, 1));
            inv.addItem(new org.bukkit.inventory.ItemStack(Material.TORCH, 16));
            chestState.update(true, false);
        }
    }

    /** Builds a protected nether-portal frame used as the island→hub gateway. */
    private static void placeHubPortal(World world, int px, int py, int pz) {
        // Small stone platform
        for (int x = -1; x <= 2; x++) {
            for (int z = -1; z <= 2; z++) {
                world.getBlockAt(px + x, py, pz + z).setType(Material.STONE_BRICKS, false);
            }
        }
        // Portal frame (X-axis frame, 4 wide x 5 tall)
        // Bottom and top
        for (int x = 0; x <= 3; x++) {
            world.getBlockAt(px + x, py + 1, pz).setType(Material.OBSIDIAN, false);
            world.getBlockAt(px + x, py + 5, pz).setType(Material.OBSIDIAN, false);
        }
        // Sides
        for (int y = 2; y <= 4; y++) {
            world.getBlockAt(px, py + y, pz).setType(Material.OBSIDIAN, false);
            world.getBlockAt(px + 3, py + y, pz).setType(Material.OBSIDIAN, false);
        }
        // Inner portal blocks
        for (int x = 1; x <= 2; x++) {
            for (int y = 2; y <= 4; y++) {
                world.getBlockAt(px + x, py + y, pz).setType(Material.NETHER_PORTAL, false);
            }
        }
        // Marker sign
        Block signBlock = world.getBlockAt(px + 1, py + 1, pz + 1);
        signBlock.setType(Material.OAK_SIGN, false);
    }

    public static void loadIslandChunks(World world, int blockX, int blockZ) {
        int cx = blockX >> 4;
        int cz = blockZ >> 4;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                var chunk = world.getChunkAt(cx + dx, cz + dz);
                if (!chunk.isLoaded()) {
                    world.loadChunk(cx + dx, cz + dz, true);
                    chunk = world.getChunkAt(cx + dx, cz + dz);
                }
                chunk.setForceLoaded(true);
            }
        }
    }

    public static Location getSafeSpawn(SBIslands plugin, IslandData island) {
        Location origin = getIslandOrigin(plugin, island);
        if (origin == null) return null;
        World world = origin.getWorld();
        if (world == null) return null;
        loadIslandChunks(world, origin.getBlockX(), origin.getBlockZ());
        // Stand on the grass surface in the centre of the platform
        return new Location(world,
                origin.getBlockX() + 0.5,
                PLATFORM_Y + 1,
                origin.getBlockZ() + 0.5,
                0f, 0f);
    }

    /**
     * Clears the island's build area (island radius, capped to its grid cell), one chunk per tick so
     * the server never stalls. Non-player entities in those chunks are removed too.
     */
    public static void deleteIslandRegion(SBIslands plugin, IslandData island) {
        Location origin = getIslandOrigin(plugin, island);
        if (origin == null) return;
        World world = origin.getWorld();
        if (world == null) return;

        int radius = Math.min(island.getSize() / 2, CELL_SIZE / 2);
        int minCx = (origin.getBlockX() - radius) >> 4, maxCx = (origin.getBlockX() + radius) >> 4;
        int minCz = (origin.getBlockZ() - radius) >> 4, maxCz = (origin.getBlockZ() + radius) >> 4;

        java.util.ArrayDeque<int[]> queue = new java.util.ArrayDeque<>();
        for (int cx = minCx; cx <= maxCx; cx++) {
            for (int cz = minCz; cz <= maxCz; cz++) queue.add(new int[]{cx, cz});
        }

        Bukkit.getScheduler().runTaskTimer(plugin, task -> {
            int[] c = queue.poll();
            if (c == null) { task.cancel(); return; }
            org.bukkit.Chunk chunk = world.getChunkAt(c[0], c[1]);
            for (org.bukkit.entity.Entity e : chunk.getEntities()) {
                if (!(e instanceof Player)) e.remove();
            }
            int minY = world.getMinHeight(), maxY = world.getMaxHeight();
            int bx = c[0] << 4, bz = c[1] << 4;
            for (int y = minY; y < maxY; y++) {
                for (int x = 0; x < 16; x++) {
                    for (int z = 0; z < 16; z++) {
                        Block b = chunk.getBlock(x, y, z);
                        if (!b.getType().isAir()) b.setType(Material.AIR, false);
                    }
                }
            }
        }, 1L, 1L);
    }

    // ------------------------------------------------------------------
    // Visitor protection
    // ------------------------------------------------------------------

    /**
     * @return true if the player is allowed to build at this location.
     * Visitors and players on someone else's island are blocked.
     */
    public static boolean canBuildAt(SBIslands plugin, Player player,
                                     Location location,
                                     IslandManager manager) {
        if (!isInIslandWorld(location)) return true;
        int id = getIslandIdAt(location);
        if (id < 0) return false;
        return manager.isMember(player.getUniqueId(), id);
    }
}
