package com.peropixel.sbzones.api;

import com.peropixel.sbzones.model.flag.ZoneFlag;
import com.peropixel.sbzones.model.zone.*;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import java.util.*;

/** Public API registered in Bukkit ServicesManager. */
public interface ZonesAPI {
    /** Get the highest-priority zone at a location, or empty. */
    Optional<Zone> getPrimaryZone(Location loc);

    /** Get all zones at a location, sorted by priority descending. */
    List<Zone> getZonesAt(Location loc);

    /** Check if a player can break a block (all protection rules applied). */
    boolean canBreak(Player player, Location loc, org.bukkit.Material mat);

    /** Check if a player can place a block. */
    boolean canPlace(Player player, Location loc, org.bukkit.Material mat);

    /** Check if PvP is allowed at a location. */
    boolean isPvpAllowed(Location loc);

    /** Get a flag value for the primary zone at a location. */
    String getFlag(Location loc, ZoneFlag flag);

    /** Get all zones (all types, all worlds). */
    Collection<Zone> getAllZones();

    /** Get all zones of a specific type. */
    List<Zone> getByType(ZoneType type);

    /** Get all zones in a world. */
    List<Zone> getByWorld(String worldName);

    /** Get zone by ID. */
    Optional<Zone> getZone(String zoneId);

    /** Check if a player has the bypass permission for the primary zone at their location. */
    boolean hasBypass(Player player, Location loc);
}
