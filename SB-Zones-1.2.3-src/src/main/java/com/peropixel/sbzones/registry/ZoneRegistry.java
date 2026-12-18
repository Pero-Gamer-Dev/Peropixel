package com.peropixel.sbzones.registry;

import com.peropixel.sbzones.SBZones;
import com.peropixel.sbzones.model.zone.*;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * In-memory store of all zones.
 * Spatial lookup: chunkKey ("cx,cz@world") → list of zone IDs in that chunk.
 * On overlap, highest priority zone wins (ties resolved alphabetically).
 */
public class ZoneRegistry {

    private final SBZones plugin;
    private final Map<String, Zone>       zones     = new ConcurrentHashMap<>();
    // "world:cx,cz" → set of zoneIds that overlap that chunk
    private final Map<String, Set<String>> chunkIndex = new ConcurrentHashMap<>();

    public ZoneRegistry(SBZones plugin) { this.plugin = plugin; }

    public void load() {
        zones.clear(); chunkIndex.clear();
        List<Zone> loaded = plugin.getRepository().loadAll();
        loaded.forEach(this::register);
        plugin.getLogger().info("ZoneRegistry: loaded " + zones.size() + " zones.");
    }

    public void register(Zone zone) {
        zones.put(zone.getZoneId(), zone);
        indexZone(zone);
    }

    public void unregister(String id) {
        Zone z = zones.remove(id);
        if (z != null) deindexZone(z);
    }

    public Optional<Zone> get(String id) { return Optional.ofNullable(zones.get(id)); }
    public Collection<Zone> getAll()     { return zones.values(); }
    public int size()                    { return zones.size(); }
    public boolean exists(String id)     { return zones.containsKey(id); }

    public List<Zone> getByType(ZoneType type) {
        return zones.values().stream().filter(z -> z.getType() == type).collect(Collectors.toList());
    }

    /**
     * Get all zones containing the given block position.
     * Returns sorted by priority descending (highest priority first).
     */
    public List<Zone> getZonesAt(String world, int x, int y, int z) {
        String chunkKey = world + ":" + (x >> 4) + "," + (z >> 4);
        Set<String> candidates = chunkIndex.getOrDefault(chunkKey, Set.of());
        List<Zone> result = candidates.stream()
            .map(zones::get).filter(Objects::nonNull)
            .filter(zone -> zone.isEnabled() && zone.getRegion().contains(x, y, z))
            .collect(Collectors.toList());
        // Include whole-world zones (not chunk-indexed)
        for (Zone wz : zones.values()) {
            if (wz.isEnabled() && wz.getRegion().isWholeWorld()
                && wz.getRegion().getWorldName().equals(world)
                && wz.getRegion().contains(x, y, z)
                && !result.contains(wz)) {
                result.add(wz);
            }
        }
        result.sort(Comparator.comparingInt(Zone::getPriority).reversed()
            .thenComparing(Zone::getZoneId));
        return result;
    }

    /**
     * Get the highest-priority zone at a location.
     * Returns empty if no zone covers that block.
     */
    public Optional<Zone> getPrimaryZone(String world, int x, int y, int z) {
        List<Zone> at = getZonesAt(world, x, y, z);
        return at.isEmpty() ? Optional.empty() : Optional.of(at.get(0));
    }

    public Optional<Zone> getPrimaryZone(org.bukkit.Location loc) {
        if (loc.getWorld() == null) return Optional.empty();
        return getPrimaryZone(loc.getWorld().getName(), loc.getBlockX(), loc.getBlockY(), loc.getBlockZ());
    }

    public List<Zone> getZonesAt(org.bukkit.Location loc) {
        if (loc.getWorld() == null) return List.of();
        return getZonesAt(loc.getWorld().getName(), loc.getBlockX(), loc.getBlockY(), loc.getBlockZ());
    }

    /** Returns all zones in a given world. */
    public List<Zone> getByWorld(String world) {
        return zones.values().stream().filter(z -> z.getRegion().getWorldName().equals(world)).collect(Collectors.toList());
    }

    // ------------------------------------------------------------------
    // Chunk index management
    // ------------------------------------------------------------------

    private void indexZone(Zone zone) {
        ZoneRegion r = zone.getRegion();
        for (String ck : r.getChunkKeys())
            chunkIndex.computeIfAbsent(r.getWorldName() + ":" + ck, k -> ConcurrentHashMap.newKeySet()).add(zone.getZoneId());
    }

    private void deindexZone(Zone zone) {
        ZoneRegion r = zone.getRegion();
        for (String ck : r.getChunkKeys()) {
            Set<String> set = chunkIndex.get(r.getWorldName() + ":" + ck);
            if (set != null) set.remove(zone.getZoneId());
        }
    }

    /** Update index when a zone's region changes. */
    public void reindex(Zone zone) {
        deindexZone(zone);
        indexZone(zone);
    }
}
