package com.peropixel.sbzones.model.zone;

import org.bukkit.Location;
import org.bukkit.World;
import java.util.*;

/**
 * Axis-aligned bounding box defining a zone's physical region.
 * Always stored as min/max (corner-normalised) for fast containment checks.
 * Chunk indexing keys: "cx:cz" for spatial lookup.
 */
public class ZoneRegion {

    private final String worldName;
    private final int minX, minY, minZ;
    private final int maxX, maxY, maxZ;

    public ZoneRegion(String world, int x1, int y1, int z1, int x2, int y2, int z2) {
        worldName = world;
        minX = Math.min(x1,x2); minY = Math.min(y1,y2); minZ = Math.min(z1,z2);
        maxX = Math.max(x1,x2); maxY = Math.max(y1,y2); maxZ = Math.max(z1,z2);
    }

    public static ZoneRegion fromLocations(Location pos1, Location pos2) {
        if (pos1.getWorld() == null || !pos1.getWorld().equals(pos2.getWorld()))
            throw new IllegalArgumentException("Positions must be in the same world.");
        return new ZoneRegion(pos1.getWorld().getName(),
            pos1.getBlockX(), pos1.getBlockY(), pos1.getBlockZ(),
            pos2.getBlockX(), pos2.getBlockY(), pos2.getBlockZ());
    }

    /** Fast containment check — no world comparison (caller ensures same world). */
    public boolean contains(int x, int y, int z) {
        return x >= minX && x <= maxX && y >= minY && y <= maxY && z >= minZ && z <= maxZ;
    }

    public boolean contains(Location loc) {
        return loc.getWorld() != null && loc.getWorld().getName().equals(worldName)
            && contains(loc.getBlockX(), loc.getBlockY(), loc.getBlockZ());
    }

    public boolean overlaps(ZoneRegion other) {
        if (!worldName.equals(other.worldName)) return false;
        return minX <= other.maxX && maxX >= other.minX
            && minY <= other.maxY && maxY >= other.minY
            && minZ <= other.maxZ && maxZ >= other.minZ;
    }

    /** Returns all chunk keys ("cx,cz") that this region spans.
     *  Oversized regions (whole-world) return empty so the registry handles them specially. */
    public Set<String> getChunkKeys() {
        int cx1 = minX >> 4, cx2 = maxX >> 4;
        int cz1 = minZ >> 4, cz2 = maxZ >> 4;
        long count = (long)(cx2 - cx1 + 1) * (cz2 - cz1 + 1);
        if (count > 8192) return Set.of(); // too large — treat as whole-world
        Set<String> keys = new LinkedHashSet<>();
        for (int cx = cx1; cx <= cx2; cx++)
            for (int cz = cz1; cz <= cz2; cz++)
                keys.add(cx + "," + cz);
        return keys;
    }

    public boolean isWholeWorld() {
        return (maxX - minX) > 100000 || (maxZ - minZ) > 100000;
    }

    public long volume() { return (long)(maxX-minX+1) * (maxY-minY+1) * (maxZ-minZ+1); }

    // Getters
    public String getWorldName() { return worldName; }
    public int getMinX() { return minX; } public int getMinY() { return minY; } public int getMinZ() { return minZ; }
    public int getMaxX() { return maxX; } public int getMaxY() { return maxY; } public int getMaxZ() { return maxZ; }
    public int getSizeX() { return maxX - minX + 1; }
    public int getSizeY() { return maxY - minY + 1; }
    public int getSizeZ() { return maxZ - minZ + 1; }
    public Location getCenter(World world) {
        return new Location(world, (minX+maxX)/2.0, (minY+maxY)/2.0, (minZ+maxZ)/2.0);
    }
    public String toCompactString() {
        return worldName + " [" + minX+","+minY+","+minZ + " → " + maxX+","+maxY+","+maxZ + "]";
    }
}
