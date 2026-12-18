package com.peropixel.sbhub.model.npc;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.Bukkit;
import java.util.*;

/**
 * Immutable-ish definition of a placed NPC.
 * Persisted in sb_hub_npcs table via SB-DatabaseCore pool.
 * Updated via NpcManager when admin edits it.
 */
public class NpcDefinition {

    private static final Gson G = new Gson();

    private final String npcId;
    private String displayName;
    private NpcType type;
    private String worldName;
    private double x, y, z;
    private float yaw, pitch;
    private String skinName;          // player name for skin lookup
    private String hologramText;      // multi-line split by \n
    private String linkedDialogueId;  // null if no dialogue
    private String linkedShopId;      // null if not a shop NPC
    private String permission;        // null = no permission required
    private boolean enabled;
    private Map<String,String> extraConfig; // flexible future config

    public NpcDefinition(String id, NpcType type, Location loc, String displayName) {
        npcId = id; this.type = type; this.displayName = displayName;
        worldName = loc.getWorld() != null ? loc.getWorld().getName() : "world";
        x = loc.getX(); y = loc.getY(); z = loc.getZ();
        yaw = loc.getYaw(); pitch = loc.getPitch();
        // "default" = no skin lookup (the old per-type names like "guide" were random real accounts).
        // Set a real skin with /hub npc skin <id> <name> (SkinsRestorer custom skins work too).
        skinName = "default";
        hologramText = autoHologram();
        // hologramText stored with & codes; ColorUtil.translate() applied on spawn
        enabled = true; extraConfig = new LinkedHashMap<>();
    }

    // Getters
    public String getNpcId()           { return npcId; }
    public String getDisplayName()     { return displayName; }
    public NpcType getType()           { return type; }
    public String getWorldName()       { return worldName; }
    public String getSkinName()        { return skinName; }
    public String getHologramText()    { return hologramText; }
    public String getLinkedDialogueId(){ return linkedDialogueId; }
    public String getLinkedShopId()    { return linkedShopId; }
    public String getPermission()      { return permission; }
    public boolean isEnabled()         { return enabled; }
    public double getX(){return x;} public double getY(){return y;} public double getZ(){return z;}
    public float getYaw(){return yaw;} public float getPitch(){return pitch;}
    public Map<String,String> getExtraConfig(){ return extraConfig; }
    public String getExtra(String k)   { return extraConfig.getOrDefault(k,""); }

    // Setters
    /** Hologram text derived from type colour + display name. */
    public String autoHologram() {
        return type.getColor().replace("§", "&") + displayName;
    }
    public void setDisplayName(String n) {
        // Keep the hologram in sync unless an admin set custom hologram text.
        boolean auto = hologramText == null || hologramText.isBlank() || hologramText.equals(autoHologram());
        displayName = n;
        if (auto) hologramText = autoHologram();
    }
    public void setType(NpcType t)       { type = t; }
    public void setSkinName(String s)    { skinName = s; }
    public void setHologramText(String h){ hologramText = h; }
    public void setLinkedDialogueId(String d){ linkedDialogueId = d; }
    public void setLinkedShopId(String s){ linkedShopId = s; }
    public void setPermission(String p)  { permission = p; }
    public void setEnabled(boolean e)    { enabled = e; }
    public void setWorldName(String w)   { if (w != null && !w.isBlank()) worldName = w; }
    public void setExtra(String k,String v){ extraConfig.put(k,v); }

    public Location toLocation() {
        World w = Bukkit.getWorld(worldName);
        return new Location(w, x, y, z, yaw, pitch);
    }

    public void updateLocation(Location loc) {
        worldName = loc.getWorld() != null ? loc.getWorld().getName() : worldName;
        x = loc.getX(); y = loc.getY(); z = loc.getZ(); yaw = loc.getYaw(); pitch = loc.getPitch();
    }

    public String serializeExtra() { return G.toJson(extraConfig); }

    @SuppressWarnings("unchecked")
    public void deserializeExtra(String json) {
        if (json==null||json.isBlank()) return;
        try { Map<String,String> m=G.fromJson(json,new TypeToken<Map<String,String>>(){}.getType()); if(m!=null) extraConfig.putAll(m); } catch(Exception ignored){}
    }
}
