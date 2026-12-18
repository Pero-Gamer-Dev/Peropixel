package com.peropixel.sbislands.util;

import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.generator.WorldInfo;

import java.util.Random;

/**
 * A simple void chunk generator - every chunk is completely empty.
 * Used for the island world so islands float in empty space.
 */
public class VoidChunkGenerator extends ChunkGenerator {

    public boolean shouldGenerateSurface(WorldInfo worldInfo, Random random, int chunkX, int chunkZ) {
        return false;
    }

    public boolean shouldGenerateCaves(WorldInfo worldInfo, Random random, int chunkX, int chunkZ) {
        return false;
    }

    public boolean shouldGenerateMobs(WorldInfo worldInfo, Random random, int chunkX, int chunkZ) {
        return false;
    }

    public boolean canSpawn(World world, int x, int z) {
        return true;
    }

}
