package com.peropixel.sbhub.engine.npc;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.plugin.Plugin;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

/**
 * Soft-bridge to Citizens2 (no compile dependency) for true 1:1 player NPCs.
 *
 * <h2>What changed (NPC bug fixes)</h2>
 * <ul>
 *   <li><b>No more duplicates.</b> NPCs are created in a private, <i>in-memory</i> Citizens registry,
 *       so Citizens never writes them to its {@code saves.yml}. Before, every SB-Hub NPC was saved by
 *       Citizens <i>and</i> re-created by SB-Hub on the next start, giving 2, 3, 4... copies of each NPC.
 *       {@link #removeLegacyDuplicates} cleans up the copies that are already saved.</li>
 *   <li><b>One name only.</b> The Citizens nameplate is hidden; the name is drawn once by SB-Hub's own
 *       hologram, so the name no longer shows twice.</li>
 *   <li><b>Skins.</b> A resolved skin (SkinsRestorer or Mojang texture + signature) is applied directly with
 *       {@code SkinTrait#setSkinPersistent}, so custom SkinsRestorer skins work and no Mojang lookup by NPC name happens.</li>
 *   <li><b>Click detection.</b> {@link #ourIdOf(Entity)} maps any Citizens entity (even after Citizens
 *       respawned it with a new UUID) back to our NPC id.</li>
 * </ul>
 */
public final class CitizensBridge {

    private static final boolean AVAILABLE;
    private static boolean memoryRegistry;        // true = our NPCs are NOT saved by Citizens
    private static Object registry;               // NPCRegistry we create NPCs in
    private static Object legacyRegistry;         // Citizens' default (saved) registry, only for cleanup
    private static Method createNPC;              // NPCRegistry.createNPC(EntityType, String)
    private static Method spawn;                  // NPC.spawn(Location)
    private static Method destroy;                // NPC.destroy()
    private static Method getEntity;              // NPC.getEntity()
    private static Method isSpawned;              // NPC.isSpawned()
    private static Method setName;                // NPC.setName(String)
    private static Method getName;                // NPC.getName()
    private static Method data;                   // NPC.data()
    private static Method dataSet;                // MetadataStore.set(String, Object)
    private static Method getOrAddTrait;          // NPC.getOrAddTrait(Class)
    private static Class<?> skinTraitCls;
    private static Method setSkinPersistent;      // SkinTrait.setSkinPersistent(name, signature, texture)
    private static Method setSkinName;            // SkinTrait.setSkinName(String)
    private static Class<?> lookCloseCls;
    private static Method lookClose;              // LookClose.lookClose(boolean)

    private final Plugin plugin;
    private final Map<String, Object> npcById = new ConcurrentHashMap<>(); // our npcId -> Citizens NPC

    static {
        boolean ok = false;
        try {
            Plugin citizens = Bukkit.getPluginManager().getPlugin("Citizens");
            if (citizens != null && citizens.isEnabled()) {
                Class<?> api = Class.forName("net.citizensnpcs.api.CitizensAPI");
                Class<?> registryCls = Class.forName("net.citizensnpcs.api.npc.NPCRegistry");
                Class<?> npcCls = Class.forName("net.citizensnpcs.api.npc.NPC");

                legacyRegistry = api.getMethod("getNPCRegistry").invoke(null);

                // Private in-memory registry: never saved to Citizens' saves.yml.
                try {
                    Class<?> storeCls = Class.forName("net.citizensnpcs.api.npc.NPCDataStore");
                    Class<?> memCls = Class.forName("net.citizensnpcs.api.npc.MemoryNPCDataStore");
                    Object store = memCls.getConstructor().newInstance();
                    registry = api.getMethod("createAnonymousNPCRegistry", storeCls).invoke(null, store);
                    memoryRegistry = registry != null;
                } catch (Throwable t) {
                    registry = null;
                    memoryRegistry = false;
                }
                if (registry == null) registry = legacyRegistry; // old Citizens: fall back (we mark NPCs unsaved below)

                createNPC = registryCls.getMethod("createNPC", EntityType.class, String.class);
                spawn = npcCls.getMethod("spawn", Location.class);
                destroy = npcCls.getMethod("destroy");
                getEntity = npcCls.getMethod("getEntity");
                isSpawned = npcCls.getMethod("isSpawned");
                setName = npcCls.getMethod("setName", String.class);
                getName = npcCls.getMethod("getName");
                getOrAddTrait = npcCls.getMethod("getOrAddTrait", Class.class);

                try {
                    data = npcCls.getMethod("data");
                    Class<?> metaCls = Class.forName("net.citizensnpcs.api.npc.MetadataStore");
                    dataSet = metaCls.getMethod("set", String.class, Object.class);
                } catch (Throwable ignored) { /* metadata optional */ }

                try {
                    skinTraitCls = Class.forName("net.citizensnpcs.trait.SkinTrait");
                    try { setSkinPersistent = skinTraitCls.getMethod("setSkinPersistent", String.class, String.class, String.class); }
                    catch (NoSuchMethodException ignored) { }
                    setSkinName = skinTraitCls.getMethod("setSkinName", String.class);
                } catch (Throwable ignored) { /* SkinTrait optional */ }

                try {
                    lookCloseCls = Class.forName("net.citizensnpcs.trait.LookClose");
                    lookClose = lookCloseCls.getMethod("lookClose", boolean.class);
                } catch (Throwable ignored) { /* optional */ }
                ok = true;
            }
        } catch (Throwable e) {
            ok = false;
        }
        AVAILABLE = ok;
    }

    public CitizensBridge(Plugin plugin) {
        this.plugin = plugin;
        if (AVAILABLE) {
            plugin.getLogger().info("Citizens detected - NPCs use full player models ("
                    + (memoryRegistry ? "in-memory registry, nothing written to Citizens' saves.yml)"
                    : "default registry; NPCs flagged as not-saved") + ".");
        }
    }

    public static boolean isAvailable() { return AVAILABLE; }

    // ------------------------------------------------------------------
    // Create / lookup
    // ------------------------------------------------------------------

    /**
     * Creates and spawns a Citizens player NPC (replacing any previous one with the same id).
     *
     * @param texture   resolved skin texture value, or null/blank to leave the NPC with the default skin
     * @param signature signature that belongs to {@code texture}
     * @return the Bukkit entity, or null on failure
     */
    public Entity createAndSpawn(String ourId, String displayName, Location loc, String skinName,
                                 String texture, String signature, boolean lookAtPlayers) {
        if (!AVAILABLE) return null;
        try {
            destroy(ourId);

            String safeName = displayName != null ? displayName.replaceAll("(?i)[§&][0-9a-fk-or]", "") : "NPC";
            safeName = safeName.replaceAll("§x(§[0-9a-fA-F]){6}", "");
            if (safeName.isBlank()) safeName = "NPC";
            if (safeName.length() > 16) safeName = safeName.substring(0, 16);

            Object npc = createNPC.invoke(registry, EntityType.PLAYER, safeName);
            if (setName != null) setName.invoke(npc, safeName);

            if (data != null && dataSet != null) {
                Object md = data.invoke(npc);
                // Name is drawn by SB-Hub's hologram - hide Citizens' own nameplate (prevents the double name).
                dataSet.invoke(md, "nameplate-visible", false);
                if (!memoryRegistry) dataSet.invoke(md, "should-save", false);
            }

            applySkinTo(npc, skinName, texture, signature);

            if (lookAtPlayers && lookCloseCls != null && lookClose != null) {
                try {
                    Object trait = getOrAddTrait.invoke(npc, lookCloseCls);
                    lookClose.invoke(trait, true);
                } catch (Throwable ignored) { }
            }

            spawn.invoke(npc, loc);
            npcById.put(ourId, npc);

            Object entity = getEntity.invoke(npc);
            return entity instanceof Entity e ? e : null;
        } catch (Throwable e) {
            plugin.getLogger().log(Level.WARNING, "Citizens NPC create failed for " + ourId + ": " + e);
            return null;
        }
    }

    /** True if a Citizens NPC object exists for this id (it may be temporarily despawned with its chunk). */
    public boolean exists(String ourId) {
        return npcById.containsKey(ourId);
    }

    public Entity getEntity(String ourId) {
        Object npc = npcById.get(ourId);
        if (npc == null) return null;
        try {
            Object entity = getEntity.invoke(npc);
            return entity instanceof Entity e ? e : null;
        } catch (Throwable e) {
            return null;
        }
    }

    /** Maps a (possibly freshly respawned) Citizens entity back to our NPC id, or null. */
    public String ourIdOf(Entity entity) {
        if (!AVAILABLE || entity == null || npcById.isEmpty()) return null;
        UUID uuid = entity.getUniqueId();
        for (Map.Entry<String, Object> en : npcById.entrySet()) {
            try {
                Object e = getEntity.invoke(en.getValue());
                if (e instanceof Entity ent && ent.getUniqueId().equals(uuid)) return en.getKey();
            } catch (Throwable ignored) { }
        }
        return null;
    }

    // ------------------------------------------------------------------
    // Skin
    // ------------------------------------------------------------------

    /** Applies an already-resolved skin to a live NPC (used after the async skin lookup finishes). */
    public void setSkinTexture(String ourId, String skinName, String texture, String signature) {
        Object npc = npcById.get(ourId);
        if (npc == null) return;
        try {
            applySkinTo(npc, skinName, texture, signature);
        } catch (Throwable e) {
            plugin.getLogger().log(Level.WARNING, "Citizens setSkin failed: " + e);
        }
    }

    private static void applySkinTo(Object npc, String skinName, String texture, String signature) throws Exception {
        if (skinTraitCls == null || getOrAddTrait == null) return;
        boolean hasTexture = texture != null && !texture.isBlank();
        boolean named = skinName != null && !skinName.isBlank() && !skinName.equalsIgnoreCase("default");
        if (!hasTexture && !named) return;
        Object trait = getOrAddTrait.invoke(npc, skinTraitCls);
        if (hasTexture && setSkinPersistent != null) {
            setSkinPersistent.invoke(trait, named ? skinName : "sbhub", signature == null ? "" : signature, texture);
        } else if (named && setSkinName != null) {
            setSkinName.invoke(trait, skinName);
        }
    }

    // ------------------------------------------------------------------
    // Destroy / cleanup
    // ------------------------------------------------------------------

    public void destroy(String ourId) {
        Object npc = npcById.remove(ourId);
        if (npc == null) return;
        try {
            destroy.invoke(npc);
        } catch (Throwable e) {
            plugin.getLogger().log(Level.FINE, "Citizens destroy: " + e);
        }
    }

    public void destroyAll() {
        for (String id : new ArrayList<>(npcById.keySet())) destroy(id);
    }

    /**
     * Removes NPCs that older SB-Hub versions left in Citizens' saved registry (they are what caused
     * the duplicate NPCs). Only NPCs whose name matches one of {@code names} (colour codes stripped,
     * case-insensitive, first 16 chars) are removed. Run via {@code /hub npc cleanup}.
     *
     * @return how many saved Citizens NPCs were removed
     */
    public int removeLegacyDuplicates(Collection<String> names) {
        // Without a separate in-memory registry we cannot tell our live NPCs from old saved ones.
        if (!AVAILABLE || legacyRegistry == null || !memoryRegistry) return -1;
        List<String> wanted = new ArrayList<>();
        for (String n : names) {
            String s = n == null ? "" : n.replaceAll("(?i)[§&][0-9a-fk-or]", "").trim();
            if (s.length() > 16) s = s.substring(0, 16);
            if (!s.isEmpty()) wanted.add(s.toLowerCase(Locale.ROOT));
        }
        int removed = 0;
        try {
            List<Object> victims = new ArrayList<>();
            for (Object npc : (Iterable<?>) legacyRegistry) {
                String name = String.valueOf(getName.invoke(npc)).replaceAll("(?i)[§&][0-9a-fk-or]", "").trim();
                if (wanted.contains(name.toLowerCase(Locale.ROOT))) victims.add(npc);
            }
            for (Object npc : victims) {
                destroy.invoke(npc);
                removed++;
            }
        } catch (Throwable e) {
            plugin.getLogger().log(Level.WARNING, "Citizens legacy cleanup failed: " + e);
        }
        return removed;
    }
}
