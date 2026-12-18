package com.peropixel.sbminions.model;

import org.bukkit.Location;
import org.bukkit.World;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;
import java.util.UUID;

/**
 * Represents a single placed minion instance with all its state.
 */
public class MinionInstance {

    private final String    minionId;
    private final UUID      ownerUuid;
    private final UUID      islandOwnerUuid;
    private final MinionType type;

    private volatile int    tier;
    private volatile int    level;
    private volatile int    intelligence;
    private volatile int    energy;
    private volatile EnergyState energyState = EnergyState.ACTIVE;
    private volatile BehaviorMode behaviorMode;
    private final   MinionStorage storage;
    private final   Set<MinionUpgradeModule> installedModules;
    private volatile int    moduleSlots;

    private final String worldName;
    private final int    blockX, blockY, blockZ;

    private volatile boolean active   = true;
    private volatile boolean dirty    = false;
    private volatile long    lastTickMs = 0L;
    private volatile long    nextTickMs = 0L;
    private volatile String skin = "default"; // Mini-NPC skin id (from SB-VIPs cosmetics)

    // ... existing fields ...

    public MinionInstance(String minionId, UUID ownerUuid, UUID islandOwnerUuid,
                          MinionType type, int tier, int level, int intelligence,
                          int energy, BehaviorMode behaviorMode,
                          MinionStorage storage, Set<MinionUpgradeModule> installedModules,
                          int moduleSlots, String worldName, int blockX, int blockY, int blockZ) {
        this.minionId        = minionId;
        this.ownerUuid       = ownerUuid;
        this.islandOwnerUuid = islandOwnerUuid;
        this.type            = type;
        this.tier            = tier;
        this.level           = level;
        this.intelligence    = intelligence;
        this.energy          = energy;
        this.behaviorMode    = behaviorMode;
        this.storage         = storage;
        this.installedModules = (installedModules == null || installedModules.isEmpty())
                ? EnumSet.noneOf(MinionUpgradeModule.class)
                : EnumSet.copyOf(installedModules);
        this.moduleSlots     = moduleSlots;
        this.worldName       = worldName;
        this.blockX          = blockX;
        this.blockY          = blockY;
        this.blockZ          = blockZ;
    }

    public static MinionInstance create(UUID ownerUuid, UUID islandOwnerUuid,
                                        MinionType type, Location location, int maxStorage) {
        return new MinionInstance(
                UUID.randomUUID().toString(),
                ownerUuid, islandOwnerUuid, type,
                1, 1, 0, 1000, BehaviorMode.BALANCED,
                new MinionStorage(maxStorage),
                EnumSet.noneOf(MinionUpgradeModule.class),
                0,
                location.getWorld().getName(),
                location.getBlockX(), location.getBlockY(), location.getBlockZ()
        );
    }

    // Identity
    public String     getMinionId()        { return minionId; }
    public UUID       getOwnerUuid()       { return ownerUuid; }
    public UUID       getIslandOwnerUuid() { return islandOwnerUuid; }
    public MinionType getType()            { return type; }

    // Tier / Level / Intelligence
    public int  getTier()         { return tier; }
    public void setTier(int t)    { this.tier = Math.max(1, t); dirty = true; }
    public int  getLevel()        { return level; }
    public void setLevel(int l)   { this.level = Math.max(1, Math.min(50, l)); dirty = true; }
    public int  getIntelligence() { return intelligence; }
    public void addIntelligence(int amount) {
        this.intelligence = Math.max(0, Math.min(100, intelligence + amount));
        dirty = true;
    }
    public double getIntelligenceMultiplier() { return 1.0 + (intelligence / 200.0); }

    // Energy
    public int         getEnergy()           { return energy; }
    public EnergyState getEnergyState()      { return energyState; }
    public void setEnergy(int e) {
        this.energy = Math.max(0, e);
        this.energyState = EnergyState.fromEnergy(this.energy, 1000, 200);
        dirty = true;
    }
    public void addEnergy(int amount)    { setEnergy(energy + amount); }
    public void consumeEnergy(int cost)  { setEnergy(energy - cost); }

    // Behavior
    public BehaviorMode getBehaviorMode()       { return behaviorMode; }
    public void setBehaviorMode(BehaviorMode m) { this.behaviorMode = m; dirty = true; }

    // Storage
    public MinionStorage getStorage() { return storage; }

    // Modules
    public Set<MinionUpgradeModule> getInstalledModules() {
        return Collections.unmodifiableSet(installedModules);
    }
    public boolean hasModule(MinionUpgradeModule module) { return installedModules.contains(module); }
    public boolean installModule(MinionUpgradeModule module) {
        if (installedModules.size() >= moduleSlots) return false;
        if (installedModules.contains(module)) return false;
        installedModules.add(module);
        dirty = true;
        return true;
    }
    public boolean removeModule(MinionUpgradeModule module) {
        if (!installedModules.remove(module)) return false;
        dirty = true;
        return true;
    }
    public int  getModuleSlots()     { return moduleSlots; }
    public void unlockModuleSlot()   { moduleSlots++; dirty = true; }
    public int  getFreeModuleSlots() { return moduleSlots - installedModules.size(); }

    // Location
    public String   getWorldName() { return worldName; }
    public int      getBlockX()    { return blockX; }
    public int      getBlockY()    { return blockY; }
    public int      getBlockZ()    { return blockZ; }
    public Location getLocation(World world) {
        return new Location(world, blockX + 0.5, blockY, blockZ + 0.5);
    }

    // Runtime
    public boolean isActive()          { return active; }
    public void    setActive(boolean a){ this.active = a; }
    public boolean isDirty()           { return dirty; }
    public void    markDirty()         { this.dirty = true; }
    public void    markClean()         { this.dirty = false; }
    public long    getLastTickMs()     { return lastTickMs; }
    public long    getNextTickMs()     { return nextTickMs; }
    public boolean isDueForTick()      { return active && System.currentTimeMillis() >= nextTickMs; }

    public void scheduleNextTick(long effectiveIntervalMs) {
        this.lastTickMs = System.currentTimeMillis();
        this.nextTickMs = this.lastTickMs + effectiveIntervalMs;
    }

    // Mini-NPC skin
    public String getSkin() { return skin == null ? "default" : skin; }
    public void setSkin(String skin) {
        this.skin = (skin == null || skin.isBlank()) ? "default" : skin;
        this.dirty = true;
    }

    @Override
    public String toString() {
        return "MinionInstance{id=" + minionId + ", type=" + type.name()
                + ", tier=" + tier + ", level=" + level + ", energy=" + energy
                + ", skin=" + getSkin() + '}';
    }
}
