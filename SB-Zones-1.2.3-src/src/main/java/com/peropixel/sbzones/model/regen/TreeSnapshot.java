package com.peropixel.sbzones.model.regen;

import org.bukkit.Material;
import org.bukkit.block.data.BlockData;
import java.util.*;

/**
 * Snapshot of a full tree structure taken before the first log is broken.
 * Used by RegenEngine to restore entire trees in foraging zones.
 *
 * Captured by scanning connected logs + leaves from the broken log.
 * Max scan radius: 8 blocks (handles even large jungle trees).
 */
public class TreeSnapshot {

    public record BlockEntry(int x, int y, int z, Material material, BlockData data) {}

    private final String zoneId;
    private final String worldName;
    private final List<BlockEntry> blocks = new ArrayList<>();
    private final long capturedAt;
    private long regenAt;

    public TreeSnapshot(String zoneId, String world, long regenDelayMs) {
        this.zoneId=zoneId; worldName=world;
        capturedAt=System.currentTimeMillis(); regenAt=capturedAt+regenDelayMs;
    }

    public void addBlock(int x, int y, int z, Material mat, BlockData data) {
        blocks.add(new BlockEntry(x, y, z, mat, data));
    }

    public String getZoneId()            { return zoneId; }
    public String getWorldName()         { return worldName; }
    public List<BlockEntry> getBlocks()  { return Collections.unmodifiableList(blocks); }
    public long getCapturedAt()          { return capturedAt; }
    public long getRegenAt()             { return regenAt; }
    public boolean isReady()             { return System.currentTimeMillis() >= regenAt; }
    public int size()                    { return blocks.size(); }
}
