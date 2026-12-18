package com.peropixel.sbhub.engine;

import com.destroystokyo.paper.profile.PlayerProfile;
import com.destroystokyo.paper.profile.ProfileProperty;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.peropixel.sbhub.SBHub;
import com.peropixel.sbhub.engine.npc.CitizensBridge;
import com.peropixel.sbhub.model.npc.*;
import com.peropixel.sbhub.util.ColorUtil;
import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerInteractAtEntityEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.event.world.EntitiesLoadEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scheduler.BukkitTask;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.*;
// Locale via java.util.*
import java.util.concurrent.ConcurrentHashMap;

/**
 * Manages NPC definitions and in-world representation.
 *
 * Visual priority (same idea as Citizens / ZNPCs):
 *   1. Citizens player NPC  — full 1:1 body on every Paper 1.21.x (soft-depend)
 *   2. Mannequin entity     — full body on Minecraft 1.21.9+
 *   3. ArmorStand + skull   — head-only fallback
 *
 * Persistence: setPersistent(true) + ChunkLoadEvent + 30s watchdog so enabled NPCs
 * never vanish unless an admin runs /hub npc disable.
 *
 * Skins: SkinsRestorer (if installed) → Mojang session API → cache in DB.
 */
public class NpcManager implements Listener {

    private final SBHub plugin;
    private final Map<String, NpcDefinition> definitions  = new ConcurrentHashMap<>();
    private final Map<UUID, String>          entityToNpc = new ConcurrentHashMap<>();
    private final Map<String, UUID>          spawnedBase  = new ConcurrentHashMap<>();
    private final NamespacedKey              npcKey;
    private final boolean                    mannequinAvailable;
    private final CitizensBridge             citizens;
    private BukkitTask                       watchdogTask;
    private final Map<String, Long>          lastSpawnAttempt = new ConcurrentHashMap<>();
    private final Map<String, Long>          skinFailCooldown = new ConcurrentHashMap<>();
    private final Map<String, List<UUID>>    holograms        = new ConcurrentHashMap<>();
    private final Map<UUID, Long>            lastClick        = new ConcurrentHashMap<>();

    public NpcManager(SBHub plugin) {
        this.plugin = plugin;
        this.npcKey = new NamespacedKey(plugin, "npc_id");
        this.mannequinAvailable = detectMannequin();
        this.citizens = new CitizensBridge(plugin);

        if (CitizensBridge.isAvailable()) {
            plugin.getLogger().info("NpcManager: using Citizens for full 1:1 player NPCs.");
        } else if (mannequinAvailable) {
            plugin.getLogger().info("NpcManager: using Mannequin for full player body NPCs.");
        } else {
            plugin.getLogger().info("NpcManager: Citizens not found, Mannequin unavailable — ArmorStand head NPCs. "
                + "Install Citizens for full-body player NPCs on all 1.21.x versions.");
        }
    }

    private static boolean detectMannequin() {
        try {
            EntityType.valueOf("MANNEQUIN");
            return true;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    // ------------------------------------------------------------------
    // Load / Unload
    // ------------------------------------------------------------------

    public void loadAll() {
        sweepLeftoverNpcs();
        definitions.clear();
        spawnedBase.clear();
        entityToNpc.clear();
        plugin.getRepository().loadNpcs().forEach(npc -> {
            definitions.put(npc.getNpcId(), npc);
            if (npc.isEnabled()) spawnNpc(npc);
        });
        plugin.getLogger().info("NpcManager: loaded " + definitions.size() + " NPCs ("
            + spawnedBase.size() + " spawned).");
        startWatchdog();
    }

    public void reloadAll() {
        unloadAll();
        loadAll();
    }

    public void unloadAll() {
        stopWatchdog();
        new ArrayList<>(spawnedBase.keySet()).forEach(this::despawnNpc);
        if (citizens != null) citizens.destroyAll();
        sweepLeftoverNpcs();
        spawnedBase.clear();
        entityToNpc.clear();
    }

    private void sweepLeftoverNpcs() {
        for (World world : Bukkit.getWorlds()) {
            for (Entity entity : world.getEntities()) {
                if (entity.getPersistentDataContainer().has(npcKey, PersistentDataType.STRING)
                    || entity.hasMetadata("sbhub_npc")) {
                    if (entity instanceof ArmorStand as) {
                        as.getPassengers().forEach(Entity::remove);
                    }
                    entity.remove();
                }
            }
        }
    }

    private void startWatchdog() {
        stopWatchdog();
        watchdogTask = Bukkit.getScheduler().runTaskTimer(plugin, this::ensureAllSpawned, 20L * 15, 20L * 30);
    }

    private void stopWatchdog() {
        if (watchdogTask != null) {
            watchdogTask.cancel();
            watchdogTask = null;
        }
    }

    public void ensureAllSpawned() {
        for (NpcDefinition def : definitions.values()) ensureSpawned(def);
    }

    /** Re-creates whatever is missing for one NPC (only when its chunk is loaded). */
    private void ensureSpawned(NpcDefinition def) {
        if (!def.isEnabled()) return;
        World world = Bukkit.getWorld(def.getWorldName());
        if (world == null) return;
        int cx = (int) Math.floor(def.getX()) >> 4, cz = (int) Math.floor(def.getZ()) >> 4;
        if (!world.isChunkLoaded(cx, cz)) return;

        String id = def.getNpcId();
        if (CitizensBridge.isAvailable() && citizens.exists(id)) {
            // Citizens owns spawn/despawn with the chunk; we only refresh our id mapping + hologram.
            Entity cit = citizens.getEntity(id);
            if (cit != null && cit.isValid()) {
                spawnedBase.put(id, cit.getUniqueId());
                entityToNpc.put(cit.getUniqueId(), id);
            }
            ensureHologram(def, world);
            return;
        }
        UUID uuid = spawnedBase.get(id);
        Entity existing = uuid != null ? Bukkit.getEntity(uuid) : null;
        if (existing != null && existing.isValid()) { ensureHologram(def, world); return; }
        Long last = lastSpawnAttempt.get(id);
        if (last != null && System.currentTimeMillis() - last < 5000L) return;
        spawnedBase.remove(id);
        if (uuid != null) entityToNpc.remove(uuid);
        spawnNpc(def);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onWorldChange(PlayerChangedWorldEvent event) {
        Bukkit.getScheduler().runTaskLater(plugin, this::ensureAllSpawned, 10L);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onTeleport(PlayerTeleportEvent event) {
        if (event.getTo() == null || event.getFrom().getWorld() == event.getTo().getWorld()) return;
        Bukkit.getScheduler().runTaskLater(plugin, this::ensureAllSpawned, 10L);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        Bukkit.getScheduler().runTaskLater(plugin, this::ensureAllSpawned, 40L);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(org.bukkit.event.player.PlayerQuitEvent event) {
        lastClick.remove(event.getPlayer().getUniqueId());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onChunkLoad(ChunkLoadEvent event) {
        int cx = event.getChunk().getX();
        int cz = event.getChunk().getZ();
        String worldName = event.getWorld().getName();
        for (NpcDefinition def : definitions.values()) {
            if (!def.isEnabled() || !worldName.equals(def.getWorldName())) continue;
            if (((int) Math.floor(def.getX()) >> 4) != cx || ((int) Math.floor(def.getZ()) >> 4) != cz) continue;
            // Next tick: the chunk's entities are not fully loaded inside this event.
            Bukkit.getScheduler().runTask(plugin, () -> ensureSpawned(def));
        }
    }

    /**
     * Entities saved to disk by older SB-Hub versions (armor stands, mannequins, hologram lines) carry our
     * tag. Everything SB-Hub spawns now is non-persistent, so any tagged entity that is loaded from disk is
     * a leftover duplicate and is removed.
     */
    @EventHandler
    public void onEntitiesLoad(EntitiesLoadEvent event) {
        for (Entity e : event.getEntities()) {
            if (e instanceof Player) continue;
            if (e.getPersistentDataContainer().has(npcKey, PersistentDataType.STRING)
                && !entityToNpc.containsKey(e.getUniqueId())) {
                e.remove();
            }
        }
    }

    // ------------------------------------------------------------------
    // Spawn
    // ------------------------------------------------------------------

    public boolean spawnNpc(NpcDefinition def) {
        lastSpawnAttempt.put(def.getNpcId(), System.currentTimeMillis());
        if (!def.isEnabled()) return false;
        UUID existingUuid = spawnedBase.get(def.getNpcId());
        if (existingUuid != null) {
            Entity e = Bukkit.getEntity(existingUuid);
            if (e != null && e.isValid()) return true;
            spawnedBase.remove(def.getNpcId());
            entityToNpc.remove(existingUuid);
        }

        World world = Bukkit.getWorld(def.getWorldName());
        if (world == null) {
            plugin.getLogger().warning("NPC '" + def.getNpcId() + "': world '" + def.getWorldName() + "' not loaded.");
            return false;
        }
        Location loc = def.toLocation();
        if (loc.getWorld() == null) return false;

        // Never leave a second copy behind: clear anything of ours still registered for this id.
        removeHolograms(def.getNpcId());

        Entity root = null;
        boolean needSkinFetch = false;
        String cachedTex = def.getExtra("skin_texture");
        String cachedSig = def.getExtra("skin_signature");

        // 1) Citizens - full 1:1 player on any version (in-memory registry => no duplicates)
        if (CitizensBridge.isAvailable()) {
            root = citizens.createAndSpawn(def.getNpcId(), def.getDisplayName(), loc, def.getSkinName(),
                cachedTex, cachedSig, plugin.getConfig().getBoolean("npcs.look-at-players", true));
            if (root != null) {
                tagEntity(root, def, false);
                needSkinFetch = cachedTex.isBlank();
            }
        }

        // 2) Mannequin - full body on 1.21.9+
        if (root == null && mannequinAvailable) {
            root = spawnMannequin(world, loc, def);
        }

        // 3) ArmorStand fallback
        if (root == null) {
            root = spawnArmorStand(world, loc, def);
        }

        if (root == null) return false;
        entityToNpc.put(root.getUniqueId(), def.getNpcId());
        spawnedBase.put(def.getNpcId(), root.getUniqueId());
        spawnHologram(def, world);

        if (needSkinFetch) fetchSkinForCitizens(def);
        return true;
    }

    /** Tags an NPC entity. {@code showName} is false for every mode: the name is drawn by the hologram only. */
    private void tagEntity(Entity entity, NpcDefinition def, boolean showName) {
        try { entity.setPersistent(false); } catch (Exception ignored) {}   // never saved => no leftovers
        entity.setInvulnerable(true);
        try { entity.setSilent(true); } catch (Exception ignored) {}
        try { entity.setGravity(false); } catch (Exception ignored) {}
        entity.setMetadata("sbhub_npc", new org.bukkit.metadata.FixedMetadataValue(plugin, def.getNpcId()));
        entity.getPersistentDataContainer().set(npcKey, PersistentDataType.STRING, def.getNpcId());
        if (!showName) {
            try { entity.setCustomNameVisible(false); } catch (Exception ignored) {}
        }
    }

    private Entity spawnMannequin(World world, Location loc, NpcDefinition def) {
        try {
            EntityType type = EntityType.valueOf("MANNEQUIN");
            Entity entity = world.spawnEntity(loc, type);
            tagEntity(entity, def, false);
            if (entity instanceof LivingEntity le) {
                try { le.setCollidable(false); } catch (Exception ignored) {}
                try { le.setRemoveWhenFarAway(false); } catch (Exception ignored) {}
            }
            // Hide the default "NPC" description line the Mannequin draws under its name.
            invokeQuiet(entity, "setDescription", net.kyori.adventure.text.Component.empty());
            invokeQuiet(entity, "setHideDescription", true);
            invokeQuiet(entity, "setImmovable", true);
            applySkinToEntity(entity, def);
            return entity;
        } catch (Exception e) {
            plugin.getLogger().warning("Mannequin spawn failed for '" + def.getNpcId() + "': " + e.getMessage());
            return null;
        }
    }

    private Entity spawnArmorStand(World world, Location loc, NpcDefinition def) {
        ArmorStand stand = world.spawn(loc, ArmorStand.class, as -> {
            as.setVisible(false);
            as.setGravity(false);
            as.setInvulnerable(true);
            as.setPersistent(false);
            as.setRemoveWhenFarAway(false);
            as.setCollidable(false);
            as.setCanPickupItems(false);
            as.setCustomNameVisible(false);
            as.setSmall(false);
            as.setBasePlate(false);
            as.setArms(false);
            as.setDisabledSlots(EquipmentSlot.values());
            as.setMetadata("sbhub_npc", new org.bukkit.metadata.FixedMetadataValue(plugin, def.getNpcId()));
            as.getPersistentDataContainer().set(npcKey, PersistentDataType.STRING, def.getNpcId());
        });
        applySkullHead(stand, def);
        return stand;
    }

    /** Calls a public one-argument method by name if it exists; silently ignores everything else. */
    private static void invokeQuiet(Object target, String method, Object arg) {
        for (java.lang.reflect.Method m : target.getClass().getMethods()) {
            if (!m.getName().equals(method) || m.getParameterCount() != 1) continue;
            try {
                Class<?> p = m.getParameterTypes()[0];
                if (arg == null || p.isInstance(arg) || (p == boolean.class && arg instanceof Boolean)) {
                    m.setAccessible(true);
                    m.invoke(target, arg);
                    return;
                }
            } catch (Throwable ignored) { }
        }
    }

    /** Async skin lookup for a Citizens NPC that has no cached texture yet; result is cached in the NPC row. */
    private void fetchSkinForCitizens(NpcDefinition def) {
        String skinName = def.getSkinName();
        if (skinName == null || skinName.isBlank() || skinName.equalsIgnoreCase("default")) return;
        if (!plugin.getConfig().getBoolean("npcs.fetch-skins", true)) return;
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            SkinData data = resolveSkin(skinName);
            if (data == null) return;
            Bukkit.getScheduler().runTask(plugin, () -> {
                if (!definitions.containsKey(def.getNpcId()) || !skinName.equals(def.getSkinName())) return;
                citizens.setSkinTexture(def.getNpcId(), skinName, data.value, data.signature);
                def.setExtra("skin_texture", data.value);
                def.setExtra("skin_signature", data.signature);
                plugin.getRepository().saveNpc(def);
            });
        });
    }

    // ------------------------------------------------------------------
    // Skin
    // ------------------------------------------------------------------

    private void applySkullHead(ArmorStand stand, NpcDefinition def) {
        String skinName = def.getSkinName();
        if (skinName == null || skinName.isBlank() || skinName.equalsIgnoreCase("default")) {
            stand.getEquipment().setHelmet(new ItemStack(Material.PLAYER_HEAD));
            return;
        }
        String cached = def.getExtra("skin_texture");
        String cachedSig = def.getExtra("skin_signature");
        if (!cached.isBlank() && !cachedSig.isBlank()) {
            applyTextureToSkull(stand, skinName, cached, cachedSig);
        }
        if (!plugin.getConfig().getBoolean("npcs.fetch-skins", true)) {
            if (cached.isBlank()) stand.getEquipment().setHelmet(new ItemStack(Material.PLAYER_HEAD));
            return;
        }
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            SkinData data = resolveSkin(skinName);
            if (data == null) {
                plugin.getLogger().warning("Skin fetch failed for '" + skinName + "' — using default skull.");
                return;
            }
            Bukkit.getScheduler().runTask(plugin, () -> {
                if (!stand.isValid()) return;
                applyTextureToSkull(stand, skinName, data.value, data.signature);
                def.setExtra("skin_texture", data.value);
                def.setExtra("skin_signature", data.signature);
                plugin.getRepository().saveNpc(def);
            });
        });
    }

    private void applyTextureToSkull(ArmorStand stand, String skinName, String value, String signature) {
        ItemStack skull = new ItemStack(Material.PLAYER_HEAD);
        SkullMeta meta = (SkullMeta) skull.getItemMeta();
        PlayerProfile profile = Bukkit.createProfile(UUID.randomUUID(), skinName);
        profile.setProperty(new ProfileProperty("textures", value, signature));
        meta.setPlayerProfile(profile);
        skull.setItemMeta(meta);
        stand.getEquipment().setHelmet(skull);
    }

    private void applySkinToEntity(Entity entity, NpcDefinition def) {
        String skinName = def.getSkinName();
        if (skinName == null || skinName.isBlank() || skinName.equalsIgnoreCase("default")) return;
        String cached = def.getExtra("skin_texture");
        String cachedSig = def.getExtra("skin_signature");
        if (!cached.isBlank() && !cachedSig.isBlank()) {
            setEntityProfile(entity, skinName, cached, cachedSig);
            return;
        }
        if (!plugin.getConfig().getBoolean("npcs.fetch-skins", true)) return;
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            SkinData data = resolveSkin(skinName);
            if (data == null) return;
            Bukkit.getScheduler().runTask(plugin, () -> {
                if (!entity.isValid()) return;
                setEntityProfile(entity, skinName, data.value, data.signature);
                def.setExtra("skin_texture", data.value);
                def.setExtra("skin_signature", data.signature);
                plugin.getRepository().saveNpc(def);
            });
        });
    }

    private void setEntityProfile(Entity entity, String name, String value, String signature) {
        try {
            PlayerProfile profile = Bukkit.createProfile(UUID.randomUUID(), name);
            profile.setProperty(new ProfileProperty("textures", value, signature));
            // Mannequin (1.21.9+) takes a ResolvableProfile; older/other entities take a PlayerProfile.
            try {
                Class<?> rp = Class.forName("io.papermc.paper.datacomponent.item.ResolvableProfile");
                Object builder = rp.getMethod("resolvableProfile").invoke(null);
                java.lang.reflect.Method add = null;
                for (java.lang.reflect.Method m : builder.getClass().getMethods()) {
                    if (m.getName().equals("addProperty") && m.getParameterCount() == 1) { add = m; break; }
                }
                if (add != null) {
                    add.setAccessible(true);
                    add.invoke(builder, new ProfileProperty("textures", value, signature));
                    java.lang.reflect.Method build = builder.getClass().getMethod("build");
                    build.setAccessible(true);
                    Object resolvable = build.invoke(builder);
                    for (java.lang.reflect.Method m : entity.getClass().getMethods()) {
                        if ((m.getName().equals("setProfile") || m.getName().equals("setPlayerProfile"))
                            && m.getParameterCount() == 1 && m.getParameterTypes()[0].isInstance(resolvable)) {
                            m.setAccessible(true);
                            m.invoke(entity, resolvable);
                            return;
                        }
                    }
                }
            } catch (ClassNotFoundException | NoSuchMethodException ignored) { }
            for (java.lang.reflect.Method m : entity.getClass().getMethods()) {
                if ((m.getName().equals("setPlayerProfile") || m.getName().equals("setProfile"))
                    && m.getParameterCount() == 1 && m.getParameterTypes()[0].isInstance(profile)) {
                    m.setAccessible(true);
                    m.invoke(entity, profile);
                    return;
                }
            }
        } catch (Throwable e) {
            plugin.getLogger().warning("Could not apply profile to entity: " + e.getMessage());
        }
    }

    private static final class SkinData {
        final String value, signature;
        SkinData(String value, String signature) { this.value = value; this.signature = signature; }
    }

    private SkinData resolveSkin(String skinName) {
        SkinData fromSr = resolveViaSkinsRestorer(skinName);
        if (fromSr != null) return fromSr;
        return resolveViaMojang(skinName);
    }

    private SkinData resolveViaSkinsRestorer(String skinName) {
        try {
            if (Bukkit.getPluginManager().getPlugin("SkinsRestorer") == null) return null;
            Class<?> provider = Class.forName("net.skinsrestorer.api.SkinsRestorerProvider");
            Object api = provider.getMethod("get").invoke(null);
            if (api == null) return null;
            Object skinStorage = api.getClass().getMethod("getSkinStorage").invoke(api);
            java.lang.reflect.Method find = skinStorage.getClass().getMethod("findOrCreateSkinData", String.class);
            find.setAccessible(true);
            Object optional = find.invoke(skinStorage, skinName);
            if (optional == null) return null;
            if (!(boolean) optional.getClass().getMethod("isPresent").invoke(optional)) return null;
            Object skinData = optional.getClass().getMethod("get").invoke(optional);
            Object property;
            try {
                java.lang.reflect.Method gp = skinData.getClass().getMethod("getProperty");
                gp.setAccessible(true);
                property = gp.invoke(skinData);
            } catch (NoSuchMethodException e) { property = skinData; }
            if (property == null) return null;
            java.lang.reflect.Method gv = property.getClass().getMethod("getValue");
            java.lang.reflect.Method gs = property.getClass().getMethod("getSignature");
            gv.setAccessible(true); gs.setAccessible(true);
            String value = (String) gv.invoke(property);
            String signature = (String) gs.invoke(property);
            if (value == null || value.isBlank()) return null;
            plugin.getLogger().info("Skin resolved via SkinsRestorer for '" + skinName + "'.");
            return new SkinData(value, signature != null ? signature : "");
        } catch (Exception e) {
            return null;
        }
    }

    private SkinData resolveViaMojang(String skinName) {
        if (skinName == null || skinName.isBlank() || skinName.equalsIgnoreCase("default")) return null;
        Long failAt = skinFailCooldown.get(skinName.toLowerCase(Locale.ROOT));
        if (failAt != null && System.currentTimeMillis() - failAt < 300_000L) {
            return null; // don't hammer Mojang for 5 minutes after a failure
        }
        try {
            String encoded = java.net.URLEncoder.encode(skinName, StandardCharsets.UTF_8);
            String uuidJson = httpGet("https://api.mojang.com/users/profiles/minecraft/" + encoded);
            if (uuidJson == null || uuidJson.isBlank()) {
                skinFailCooldown.put(skinName.toLowerCase(Locale.ROOT), System.currentTimeMillis());
                plugin.getLogger().warning("Mojang skin fetch failed for '" + skinName + "': profile not found (using default until retry).");
                return null;
            }
            JsonObject uuidObj = JsonParser.parseString(uuidJson).getAsJsonObject();
            if (!uuidObj.has("id")) return null;
            String mojangUuid = uuidObj.get("id").getAsString();
            String profileJson = httpGet(
                "https://sessionserver.mojang.com/session/minecraft/profile/" + mojangUuid + "?unsigned=false");
            if (profileJson == null || profileJson.isBlank()) {
                skinFailCooldown.put(skinName.toLowerCase(Locale.ROOT), System.currentTimeMillis());
                plugin.getLogger().warning("Mojang skin fetch failed for '" + skinName + "': session server empty.");
                return null;
            }
            JsonObject profileObj = JsonParser.parseString(profileJson).getAsJsonObject();
            if (!profileObj.has("properties")) return null;
            JsonArray props = profileObj.getAsJsonArray("properties");
            String value = null, signature = null;
            for (int i = 0; i < props.size(); i++) {
                JsonObject p = props.get(i).getAsJsonObject();
                if ("textures".equals(p.get("name").getAsString())) {
                    value = p.get("value").getAsString();
                    if (p.has("signature")) signature = p.get("signature").getAsString();
                    break;
                }
            }
            if (value == null) return null;
            skinFailCooldown.remove(skinName.toLowerCase(Locale.ROOT));
            return new SkinData(value, signature != null ? signature : "");
        } catch (Exception e) {
            skinFailCooldown.put(skinName.toLowerCase(Locale.ROOT), System.currentTimeMillis());
            plugin.getLogger().warning("Mojang skin fetch failed for '" + skinName + "': " + e.getMessage());
            return null;
        }
    }

    private static String httpGet(String urlStr) throws Exception {
        HttpURLConnection conn = (HttpURLConnection) URI.create(urlStr).toURL().openConnection();
        conn.setRequestMethod("GET");
        conn.setConnectTimeout(8000);
        conn.setReadTimeout(8000);
        conn.setRequestProperty("User-Agent", "SB-Hub/1.0 (Peropixel Network)");
        conn.setRequestProperty("Accept", "application/json");
        if (conn.getResponseCode() != 200) return null;
        try (BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = br.readLine()) != null) sb.append(line);
            return sb.toString();
        }
    }

    /** Height above the NPC's feet where the lowest hologram line sits (just over the head). */
    private static final double HOLOGRAM_BASE_Y = 1.8;
    private static final double HOLOGRAM_LINE_GAP = 0.25;

    /** Lines shown above the NPC: custom hologram text if set, otherwise the coloured display name. */
    private String[] hologramLines(NpcDefinition def) {
        String text = def.getHologramText();
        if (text == null || text.isBlank()) {
            text = def.getDisplayName() != null && !def.getDisplayName().isBlank()
                ? def.getType().getColor() + def.getDisplayName()
                : def.getType().getColor() + def.getType().getDisplayName();
        }
        String[] lines = ColorUtil.translateLines(text);
        return lines.length == 0 ? new String[]{ColorUtil.translate(text)} : lines;
    }

    /** The one and only place the NPC's name is drawn: stacked marker armor stands above the head. */
    private void spawnHologram(NpcDefinition def, World world) {
        removeHolograms(def.getNpcId());
        Location base = def.toLocation();
        base.setWorld(world);
        String[] lines = hologramLines(def);
        List<UUID> ids = new ArrayList<>();
        for (int i = 0; i < lines.length; i++) {
            final String text = lines[i];
            // Line 0 is the top line.
            double y = HOLOGRAM_BASE_Y + HOLOGRAM_LINE_GAP * (lines.length - 1 - i);
            Location hLoc = base.clone().add(0, y, 0);
            ArmorStand line = world.spawn(hLoc, ArmorStand.class, as -> {
                as.setVisible(false);
                as.setGravity(false);
                as.setInvulnerable(true);
                as.setPersistent(false);
                as.setMarker(true);
                as.setSmall(true);
                as.setBasePlate(false);
                as.setCustomName(text);
                as.setCustomNameVisible(true);
                as.setCollidable(false);
                as.setRemoveWhenFarAway(false);
                as.getPersistentDataContainer().set(npcKey, PersistentDataType.STRING, def.getNpcId());
            });
            entityToNpc.put(line.getUniqueId(), def.getNpcId());
            ids.add(line.getUniqueId());
        }
        holograms.put(def.getNpcId(), ids);
    }

    private void ensureHologram(NpcDefinition def, World world) {
        List<UUID> ids = holograms.get(def.getNpcId());
        boolean ok = ids != null && !ids.isEmpty();
        if (ok) {
            for (UUID id : ids) {
                Entity e = Bukkit.getEntity(id);
                if (e == null || !e.isValid()) { ok = false; break; }
            }
        }
        if (!ok) spawnHologram(def, world);
    }

    private void removeHolograms(String npcId) {
        List<UUID> ids = holograms.remove(npcId);
        if (ids == null) return;
        for (UUID id : ids) {
            entityToNpc.remove(id);
            Entity e = Bukkit.getEntity(id);
            if (e != null) e.remove();
        }
    }

    /** Re-draws the hologram of a live NPC after /hub npc sethologram or setname. */
    public void refreshHologram(String npcId) {
        NpcDefinition def = definitions.get(npcId);
        if (def == null || !def.isEnabled()) return;
        World w = Bukkit.getWorld(def.getWorldName());
        if (w != null && w.isChunkLoaded((int) Math.floor(def.getX()) >> 4, (int) Math.floor(def.getZ()) >> 4)) {
            spawnHologram(def, w);
        }
    }

    // ------------------------------------------------------------------
    // Despawn
    // ------------------------------------------------------------------

    public void despawnNpc(String npcId) {
        removeHolograms(npcId);
        if (CitizensBridge.isAvailable()) {
            citizens.destroy(npcId);
        }
        UUID standUuid = spawnedBase.remove(npcId);
        if (standUuid != null) {
            entityToNpc.remove(standUuid);
            Entity e = Bukkit.getEntity(standUuid);
            if (e != null) {
                if (e instanceof ArmorStand as) {
                    as.getPassengers().forEach(pass -> {
                        entityToNpc.remove(pass.getUniqueId());
                        pass.remove();
                    });
                }
                e.remove();
            }
        }
        for (World world : Bukkit.getWorlds()) {
            for (Entity entity : world.getEntities()) {
                String tag = entity.getPersistentDataContainer().get(npcKey, PersistentDataType.STRING);
                if (npcId.equals(tag)) {
                    entityToNpc.remove(entity.getUniqueId());
                    entity.remove();
                }
            }
        }
    }

    /**
     * Removes NPCs that older SB-Hub versions saved into Citizens (the cause of duplicate NPCs).
     * @return removed count, or -1 if Citizens is missing / too old to separate the registries
     */
    public int cleanupCitizensDuplicates() {
        if (!CitizensBridge.isAvailable()) return -1;
        List<String> names = new ArrayList<>();
        for (NpcDefinition d : definitions.values()) {
            names.add(d.getDisplayName());
            names.add(ColorUtil.strip(d.getDisplayName()));
        }
        return citizens.removeLegacyDuplicates(names);
    }

    // ------------------------------------------------------------------
    // Admin CRUD
    // ------------------------------------------------------------------

    public NpcDefinition createNpc(String id, NpcType type, Location loc, String name) {
        NpcDefinition def = new NpcDefinition(id, type, loc, name);
        definitions.put(id, def);
        plugin.getRepository().saveNpc(def);
        spawnNpc(def);
        return def;
    }

    public void moveNpc(String id, Location loc) {
        NpcDefinition def = definitions.get(id);
        if (def == null) return;
        def.updateLocation(loc);
        despawnNpc(id);
        spawnNpc(def);
        plugin.getRepository().saveNpc(def);
    }

    public void setSkin(String id, String skinName) {
        NpcDefinition def = definitions.get(id);
        if (def == null) return;
        def.setSkinName(skinName);
        def.setExtra("skin_texture", "");
        def.setExtra("skin_signature", "");
        despawnNpc(id);
        spawnNpc(def);
        plugin.getRepository().saveNpc(def);
    }

    public void setCommand(String id, String command) {
        NpcDefinition def = definitions.get(id);
        if (def == null) return;
        def.setExtra("npc_command", command);
        plugin.getRepository().saveNpc(def);
    }

    public void deleteNpc(String id) {
        despawnNpc(id);
        definitions.remove(id);
        plugin.getRepository().deleteNpc(id);
    }

    public Optional<NpcDefinition> get(String id) { return Optional.ofNullable(definitions.get(id)); }
    public Collection<NpcDefinition> getAll() { return definitions.values(); }

    // ------------------------------------------------------------------
    // Interaction — dialogue has priority over bound command when type is DIALOGUE
    // ------------------------------------------------------------------

    /** Finds our NPC id for any entity: tracked map, PDC tag, then Citizens reverse lookup (new UUID after respawn). */
    private String resolveNpcId(Entity clicked) {
        String npcId = entityToNpc.get(clicked.getUniqueId());
        if (npcId == null) npcId = clicked.getPersistentDataContainer().get(npcKey, PersistentDataType.STRING);
        if (npcId == null && CitizensBridge.isAvailable()) npcId = citizens.ourIdOf(clicked);
        if (npcId != null) entityToNpc.put(clicked.getUniqueId(), npcId);
        return npcId;
    }

    private void handleNpcClick(Player player, Entity clicked) {
        String npcId = resolveNpcId(clicked);
        if (npcId == null) return;

        // Right-click fires InteractAt + Interact: only react once per click.
        long now = System.currentTimeMillis();
        Long prev = lastClick.put(player.getUniqueId(), now);
        if (prev != null && now - prev < 300L) return;

        NpcDefinition def = definitions.get(npcId);
        if (def == null || !def.isEnabled()) return;

        if (def.getPermission() != null && !player.hasPermission(def.getPermission())) {
            player.sendMessage("§c✦ You don't have permission to interact with this NPC.");
            return;
        }

        player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_YES, 0.5f, 1.1f);

        // DIALOGUE / TUTORIAL types: always start dialogue when linked (ignore bound cmd)
        if ((def.getType() == NpcType.DIALOGUE || def.getType() == NpcType.TUTORIAL)
            && def.getLinkedDialogueId() != null && !def.getLinkedDialogueId().isBlank()) {
            String dialogueId = def.getLinkedDialogueId();
            if (plugin.getHubRegistry().getDialogue(dialogueId).isEmpty()) {
                player.sendMessage("§c[Hub] Dialogue §e" + dialogueId + " §cnot found. "
                    + "Available: tutorial_guide, quest_giver_main, bazaar_npc_main");
                return;
            }
            plugin.getDialogueEngine().startDialogue(player, dialogueId);
            return;
        }

        // Bound command
        String boundCmd = def.getExtra("npc_command");
        if (boundCmd != null && !boundCmd.isBlank()) {
            Bukkit.getScheduler().runTask(plugin, () -> Bukkit.dispatchCommand(player, boundCmd));
            return;
        }

        // Type routing
        switch (def.getType()) {
            case BAZAAR -> plugin.getBazaarGUI().open(player);
            case SHOP -> plugin.getShopGUI().open(player,
                def.getLinkedShopId() != null ? def.getLinkedShopId() : "general");
            case ROTATING_SHOP -> plugin.getShopGUI().open(player, "rotating");
            case AUCTION -> Bukkit.dispatchCommand(player, "ah");
            case BANK -> Bukkit.dispatchCommand(player, "bank");
            case QUEST -> Bukkit.dispatchCommand(player, "quest");
            case SKILLS -> Bukkit.dispatchCommand(player, "skills");
            case COLLECTIONS -> Bukkit.dispatchCommand(player, "collection");
            case CRAFTING -> Bukkit.dispatchCommand(player, "crafting");
            case MINIONS -> Bukkit.dispatchCommand(player, "minion");
            case DIALOGUE, TUTORIAL ->
                player.sendMessage("§7[" + def.getDisplayName() + "] §fHello, " + player.getName()
                    + "! §7(No dialogue linked — use §e/hub npc setdialogue " + def.getNpcId() + " <id>§7)");
            default -> player.sendMessage("§7[" + ColorUtil.translate(def.getDisplayName()) + "] §fHello, " + player.getName() + "!");
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onInteractAtEntity(PlayerInteractAtEntityEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) return;
        Entity clicked = event.getRightClicked();
        if (resolveNpcId(clicked) == null) return;
        event.setCancelled(true);
        handleNpcClick(event.getPlayer(), clicked);
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onInteractEntity(PlayerInteractEntityEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) return;
        Entity clicked = event.getRightClicked();
        if (resolveNpcId(clicked) == null) return;
        event.setCancelled(true);
        handleNpcClick(event.getPlayer(), clicked);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onNpcDamage(EntityDamageEvent event) {
        if (resolveNpcId(event.getEntity()) != null) {
            event.setCancelled(true);
        }
    }
}
