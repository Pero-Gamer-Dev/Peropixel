package com.peropixel.sbislands.manager;

import com.peropixel.sbcore.api.IslandData;
import com.peropixel.sbislands.SBIslands;
import com.peropixel.sbislands.model.IslandEventType;
import com.peropixel.sbislands.util.IslandWorldUtil;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.ExperienceOrb;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Handles the physical gameplay effects of {@link IslandEventType#METEOR_DROP}
 * and {@link IslandEventType#TREASURE_EVENT}.
 *
 * <h2>Meteor Drop</h2>
 * A cluster of random valuable ores is placed near the island centre,
 * accompanied by fire/smoke particles and an impact sound. A temporary
 * bonus-mining zone lingers for the event duration (tracked by
 * {@link IslandEventManager} via {@code getActiveEvent}).
 *
 * <h2>Treasure Event</h2>
 * A buried treasure chest (filled with random loot) is placed somewhere
 * random within the island boundary. Its location is broadcast to island
 * members as a rough hint so they have to hunt for it.
 */
public class MeteorManager {

    private static final Material[] METEOR_ORES = {
        Material.DIAMOND_ORE,
        Material.EMERALD_ORE,
        Material.GOLD_ORE,
        Material.IRON_ORE,
        Material.COAL_ORE,
        Material.LAPIS_ORE,
        Material.REDSTONE_ORE,
        Material.COPPER_ORE
    };

    private static final Material[] TREASURE_LOOT = {
        Material.DIAMOND,
        Material.EMERALD,
        Material.GOLDEN_APPLE,
        Material.IRON_INGOT,
        Material.GOLD_INGOT,
        Material.ENCHANTED_GOLDEN_APPLE,
        Material.NETHERITE_SCRAP,
        Material.EXPERIENCE_BOTTLE
    };

    private final SBIslands plugin;
    private final Random random = new Random();

    public MeteorManager(SBIslands plugin) {
        this.plugin = plugin;
    }

    /** Shared Random instance, exposed for use by effect listeners. */
    public Random getRandom() {
        return random;
    }

    // ------------------------------------------------------------------
    // Meteor Drop
    // ------------------------------------------------------------------

    /**
     * Spawns a meteor ore cluster near the island centre and plays impact
     * effects. Called by {@link IslandEventEffectListener} when a
     * {@code METEOR_DROP} event starts.
     */
    public void spawnMeteor(IslandData island) {
        Location origin = IslandWorldUtil.getIslandOrigin(plugin, island);
        if (origin == null) return;

        World world = origin.getWorld();
        int cx = origin.getBlockX() + random.nextInt(21) - 10;
        int cz = origin.getBlockZ() + random.nextInt(21) - 10;

        // Find the highest block at the impact point
        int cy = world.getHighestBlockYAt(cx, cz) + 1;
        Location impact = new Location(world, cx, cy, cz);

        // Animate the meteor falling with particles over 3 seconds
        new BukkitRunnable() {
            double y = cy + 40;
            int ticks = 0;

            @Override
            public void run() {
                if (ticks >= 40) {  // 2 seconds of falling
                    cancel();
                    placeMeteorCrater(world, cx, cy, cz);
                    impact.getWorld().playSound(impact, Sound.ENTITY_GENERIC_EXPLODE, 3f, 0.5f);
                    spawnImpactParticles(impact);
                    return;
                }
                y -= 1.0;
                world.spawnParticle(Particle.FLAME, cx + 0.5, y, cz + 0.5, 5, 0.2, 0.2, 0.2, 0.02);
                world.spawnParticle(Particle.SMOKE, cx + 0.5, y, cz + 0.5, 3, 0.1, 0.1, 0.1, 0.01);
                ticks++;
            }
        }.runTaskTimer(plugin, 0L, 2L);
    }

    private void placeMeteorCrater(World world, int cx, int cy, int cz) {
        // Place 6–12 random ore blocks in a small cluster
        int oreCount = 6 + random.nextInt(7);
        for (int i = 0; i < oreCount; i++) {
            int ox = cx + random.nextInt(5) - 2;
            int oy = cy + random.nextInt(3) - 1;
            int oz = cz + random.nextInt(5) - 2;
            Block block = world.getBlockAt(ox, oy, oz);
            if (block.getType() == Material.AIR || block.getType() == Material.GRASS_BLOCK) {
                block.setType(METEOR_ORES[random.nextInt(METEOR_ORES.length)]);
            }
        }

        // Spawn some experience orbs at the impact site
        world.spawn(new Location(world, cx + 0.5, cy + 1, cz + 0.5), ExperienceOrb.class,
                orb -> orb.setExperience(30 + random.nextInt(50)));
    }

    private void spawnImpactParticles(Location loc) {
        World world = loc.getWorld();
        world.spawnParticle(Particle.EXPLOSION, loc, 3, 1, 1, 1, 0);
        world.spawnParticle(Particle.LAVA, loc, 20, 2, 2, 2, 0.1);
        world.spawnParticle(Particle.SMOKE, loc, 40, 2, 4, 2, 0.05);
    }

    // ------------------------------------------------------------------
    // Treasure Event
    // ------------------------------------------------------------------

    /**
     * Buries a treasure chest somewhere random within the island boundary
     * and returns its approximate location hint for broadcasting to members.
     */
    public Location spawnTreasureChest(IslandData island) {
        Location origin = IslandWorldUtil.getIslandOrigin(plugin, island);
        if (origin == null) return null;

        World world = origin.getWorld();
        int halfSize = Math.max(10, island.getSize() / 2 - 5);

        // Pick a random spot within the island
        int tx = origin.getBlockX() + random.nextInt(halfSize * 2) - halfSize;
        int tz = origin.getBlockZ() + random.nextInt(halfSize * 2) - halfSize;
        int ty = world.getHighestBlockYAt(tx, tz);

        Block chestBlock = world.getBlockAt(tx, ty, tz);
        chestBlock.setType(Material.CHEST);

        // Fill the chest with random loot
        if (chestBlock.getState() instanceof org.bukkit.block.Chest chest) {
            org.bukkit.inventory.Inventory inv = chest.getBlockInventory();
            int lootItems = 4 + random.nextInt(5);
            List<Integer> slots = new ArrayList<>();
            for (int i = 0; i < 27; i++) slots.add(i);
            java.util.Collections.shuffle(slots, random);

            for (int i = 0; i < lootItems && i < slots.size(); i++) {
                Material mat = TREASURE_LOOT[random.nextInt(TREASURE_LOOT.length)];
                int amount = mat == Material.DIAMOND || mat == Material.EMERALD
                        ? 1 + random.nextInt(4)
                        : 1 + random.nextInt(8);
                inv.setItem(slots.get(i), new org.bukkit.inventory.ItemStack(mat, amount));
            }
        }

        // Particles to subtly hint at the area
        world.spawnParticle(Particle.ENCHANT, chestBlock.getLocation().add(0.5, 1, 0.5),
                20, 1, 1, 1, 0.1);
        world.playSound(chestBlock.getLocation(), Sound.BLOCK_NOTE_BLOCK_CHIME, 1f, 1.5f);

        // Auto-remove chest after event ends
        long durationTicks = IslandEventType.TREASURE_EVENT.getDurationSeconds() * 20L;
        org.bukkit.block.Block finalChest = chestBlock;
        plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            if (finalChest.getType() == Material.CHEST) {
                finalChest.setType(Material.AIR);
            }
        }, durationTicks);

        return chestBlock.getLocation();
    }

    // ------------------------------------------------------------------
    // Mob Invasion helpers
    // ------------------------------------------------------------------

    /**
     * Spawns a wave of hostile mobs at the island centre for the
     * {@link IslandEventType#MOB_INVASION} event.
     */
    public void spawnInvasionWave(IslandData island) {
        Location origin = IslandWorldUtil.getIslandOrigin(plugin, island);
        if (origin == null) return;

        World world = origin.getWorld();
        int waveSize = 5 + random.nextInt(6); // 5–10 mobs per wave

        EntityType[] hostileMobs = {
            EntityType.ZOMBIE, EntityType.SKELETON, EntityType.SPIDER,
            EntityType.CREEPER, EntityType.PILLAGER
        };

        for (int i = 0; i < waveSize; i++) {
            int ox = origin.getBlockX() + random.nextInt(21) - 10;
            int oz = origin.getBlockZ() + random.nextInt(21) - 10;
            int oy = world.getHighestBlockYAt(ox, oz) + 1;

            EntityType type = hostileMobs[random.nextInt(hostileMobs.length)];
            world.spawnEntity(new Location(world, ox + 0.5, oy, oz + 0.5), type);
        }

        world.playSound(origin, Sound.EVENT_RAID_HORN, 2f, 0.8f);
        world.spawnParticle(Particle.SMOKE, origin, 20, 3, 1, 3, 0.05);
    }
}
