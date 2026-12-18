package com.peropixel.sbzones.model.regen;

import org.bukkit.Material;

/**
 * Represents one block that was broken and needs to regenerate.
 * Stored in the RegenQueue per zone.
 */
public class RegenBlock {
    private final String worldName;
    private final int x, y, z;
    private final Material originalMaterial;
    private final org.bukkit.block.data.BlockData originalData;
    private final long brokenAt;
    private final long regenAt;      // absolute millis when this block should restore
    private final String zoneId;
    private boolean restored;

    public RegenBlock(String zoneId, String world, int x, int y, int z,
                      Material mat, org.bukkit.block.data.BlockData data,
                      long brokenAt, long regenAt) {
        this.zoneId=zoneId; worldName=world; this.x=x; this.y=y; this.z=z;
        originalMaterial=mat; originalData=data;
        this.brokenAt=brokenAt; this.regenAt=regenAt; restored=false;
    }

    public String getZoneId()                             { return zoneId; }
    public String getWorldName()                          { return worldName; }
    public int getX()                                     { return x; }
    public int getY()                                     { return y; }
    public int getZ()                                     { return z; }
    public Material getOriginalMaterial()                 { return originalMaterial; }
    public org.bukkit.block.data.BlockData getOriginalData(){ return originalData; }
    public long getBrokenAt()                             { return brokenAt; }
    public long getRegenAt()                              { return regenAt; }
    public boolean isRestored()                           { return restored; }
    public void setRestored(boolean r)                    { restored = r; }
    public boolean isReadyToRegen()                       { return !restored && System.currentTimeMillis() >= regenAt; }

    /** Unique key for deduplication: prevents same block being queued twice. */
    public String blockKey() { return worldName + ":" + x + ":" + y + ":" + z; }
}
