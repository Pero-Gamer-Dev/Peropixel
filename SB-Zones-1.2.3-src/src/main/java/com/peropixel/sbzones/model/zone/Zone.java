package com.peropixel.sbzones.model.zone;

import com.peropixel.sbzones.model.flag.ZoneFlag;
import com.google.gson.*;
import com.google.gson.reflect.TypeToken;
import org.bukkit.Material;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Core zone object. Mutable (admin can edit flags/blocks live).
 * Thread-safe flag/block reads via ConcurrentHashMap.
 *
 * Persistence: all fields serialised by ZoneRepository.
 */
public class Zone {

    private static final Gson G = new Gson();

    private final String zoneId;
    private String displayName;
    private ZoneType type;
    private ZoneRegion region;
    private final Map<String, String>  flags         = new ConcurrentHashMap<>();
    private final Set<Material>        allowedBreak  = ConcurrentHashMap.newKeySet();
    private final Set<Material>        allowedPlace  = ConcurrentHashMap.newKeySet();
    private long createdAt;
    private long updatedAt;
    private String createdBy; // admin UUID or "CONSOLE"
    private String parentZoneId; // district of this parent zone, or null

    public Zone(String id, String name, ZoneType type, ZoneRegion region, String createdBy) {
        zoneId = id; displayName = name; this.type = type; this.region = region;
        this.createdBy = createdBy; createdAt = updatedAt = System.currentTimeMillis();
    }

    // ── Flag system ───────────────────────────────────────────────────

    public String getFlag(ZoneFlag flag) {
        return flags.getOrDefault(flag.getKey(), flag.getDefaultValue());
    }

    public boolean getFlagBool(ZoneFlag flag) {
        return Boolean.parseBoolean(getFlag(flag));
    }

    public int getFlagInt(ZoneFlag flag) {
        try { return Integer.parseInt(getFlag(flag)); } catch (NumberFormatException e) {
            try { return Integer.parseInt(flag.getDefaultValue()); } catch (NumberFormatException ex) { return 0; }
        }
    }

    public void setFlag(ZoneFlag flag, String value) {
        flags.put(flag.getKey(), value); touch();
    }

    public void setFlag(ZoneFlag flag, boolean value) { setFlag(flag, String.valueOf(value)); }
    public void setFlag(ZoneFlag flag, int value)     { setFlag(flag, String.valueOf(value)); }

    public void removeFlag(ZoneFlag flag) { flags.remove(flag.getKey()); touch(); }
    public Map<String, String> getAllFlags() { return Collections.unmodifiableMap(flags); }

    // ── Block rule system ─────────────────────────────────────────────

    public boolean canBreak(Material mat) {
        if (!getFlagBool(ZoneFlag.BLOCK_BREAK)) return false;
        return allowedBreak.isEmpty() || allowedBreak.contains(mat);
    }

    public boolean canPlace(Material mat) {
        if (!getFlagBool(ZoneFlag.BLOCK_PLACE)) return false;
        return allowedPlace.isEmpty() || allowedPlace.contains(mat);
    }

    public void addAllowedBreak(Material mat) { allowedBreak.add(mat); touch(); }
    public void removeAllowedBreak(Material mat) { allowedBreak.remove(mat); touch(); }
    public void addAllowedPlace(Material mat) { allowedPlace.add(mat); touch(); }
    public void removeAllowedPlace(Material mat) { allowedPlace.remove(mat); touch(); }
    public Set<Material> getAllowedBreak() { return Collections.unmodifiableSet(allowedBreak); }
    public Set<Material> getAllowedPlace() { return Collections.unmodifiableSet(allowedPlace); }
    public void clearAllowedBreak()       { allowedBreak.clear(); touch(); }
    public void clearAllowedPlace()       { allowedPlace.clear(); touch(); }

    // ── Convenience checks (used by ProtectionEngine) ─────────────────

    public boolean isEnabled()    { return getFlagBool(ZoneFlag.ENABLED); }
    public boolean isLocked()     { return getFlagBool(ZoneFlag.LOCKED); }
    public boolean isPvpAllowed() { return getFlagBool(ZoneFlag.PVP); }
    public boolean isPveAllowed() { return getFlagBool(ZoneFlag.PVE); }
    public boolean isFishingAllowed()  { return getFlagBool(ZoneFlag.FISHING); }
    public boolean isRegenEnabled()    { return getFlagBool(ZoneFlag.REGEN_ENABLED); }
    public boolean isTreeRegen()       { return getFlagBool(ZoneFlag.TREE_REGEN); }
    public int    getPriority()        { return getFlagInt(ZoneFlag.PRIORITY); }
    public int    getRegenDelayTicks() { return getFlagInt(ZoneFlag.REGEN_DELAY_TICKS); }
    public int    getRegenSpeedTicks() { return getFlagInt(ZoneFlag.REGEN_SPEED_TICKS); }
    public boolean isRegenRandom()     { return getFlagBool(ZoneFlag.REGEN_RANDOM); }
    public String getDenyMessage()     { return getFlag(ZoneFlag.DENY_MESSAGE); }
    public boolean useActionBar()      { return getFlagBool(ZoneFlag.ACTION_BAR); }
    public String getEntryMessage()    { return getFlag(ZoneFlag.ENTRY_MESSAGE); }
    public String getExitMessage()     { return getFlag(ZoneFlag.EXIT_MESSAGE); }
    public boolean showEntryTitle()    { return getFlagBool(ZoneFlag.SHOW_ENTRY_TITLE); }
    public String getBypassPermission(){ return getFlag(ZoneFlag.BYPASS_PERMISSION); }

    public boolean isOnlymatureCrops() { return getFlagBool(ZoneFlag.CROP_ONLY_MATURE); }

    // ── Identifiers / meta ─────────────────────────────────────────────

    public String getZoneId()          { return zoneId; }
    public String getDisplayName()     { return displayName; }
    public void setDisplayName(String n){ displayName = n; touch(); }
    public ZoneType getType()          { return type; }
    public void setType(ZoneType t)    { type = t; touch(); }
    public ZoneRegion getRegion()      { return region; }
    public void setRegion(ZoneRegion r){ region = r; touch(); }
    public long getCreatedAt()         { return createdAt; }
    public long getUpdatedAt()         { return updatedAt; }
    public String getCreatedBy()       { return createdBy; }
    private void touch()               { updatedAt = System.currentTimeMillis(); }

    /** Parent zone id when this zone is a district, otherwise null. */
    public String getParentZoneId()            { return parentZoneId; }
    public void setParentZoneId(String parent) { parentZoneId = (parent == null || parent.isBlank()) ? null : parent; touch(); }
    public boolean isDistrict()                { return parentZoneId != null; }

    // ── Serialization helpers ──────────────────────────────────────────

    public String serializeFlags() { return G.toJson(new HashMap<>(flags)); }

    @SuppressWarnings("unchecked")
    public void deserializeFlags(String json) {
        if (json == null || json.isBlank()) return;
        try { Map<String,String> m=G.fromJson(json,new TypeToken<Map<String,String>>(){}.getType()); if(m!=null) flags.putAll(m); } catch(Exception ignored){}
    }

    public String serializeAllowedBreak() {
        List<String> list = new ArrayList<>(); allowedBreak.forEach(m->list.add(m.name())); return G.toJson(list);
    }

    public void deserializeAllowedBreak(String json) {
        if (json==null||json.isBlank()) return;
        try { List<String> l=G.fromJson(json,new TypeToken<List<String>>(){}.getType()); if(l!=null) l.forEach(s->{ try{allowedBreak.add(Material.valueOf(s));}catch(Exception ignored){} }); } catch(Exception ignored){}
    }

    public String serializeAllowedPlace() {
        List<String> list = new ArrayList<>(); allowedPlace.forEach(m->list.add(m.name())); return G.toJson(list);
    }

    public void deserializeAllowedPlace(String json) {
        if (json==null||json.isBlank()) return;
        try { List<String> l=G.fromJson(json,new TypeToken<List<String>>(){}.getType()); if(l!=null) l.forEach(s->{ try{allowedPlace.add(Material.valueOf(s));}catch(Exception ignored){} }); } catch(Exception ignored){}
    }

    @Override public String toString() { return "Zone[" + zoneId + "," + type + "," + region.toCompactString() + "]"; }
}
