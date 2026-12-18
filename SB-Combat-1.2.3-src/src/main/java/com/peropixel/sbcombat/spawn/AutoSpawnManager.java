package com.peropixel.sbcombat.spawn;

import com.peropixel.sbcombat.SBCombat;
import com.peropixel.sbcombat.mobs.CustomMob;
import com.peropixel.sbcombat.mobs.MobDifficulty;
import com.peropixel.sbcombat.mobs.MobTier;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.io.File;
import java.io.IOException;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Zone-based auto-spawn:
 * - maxAlive (1-30)
 * - maintains up to half immediately, rest after refill delay
 * - individual mobs respawn ~60s after death
 */
public final class AutoSpawnManager {

    public static final class SpawnPoint {
        public final String id;
        public final String templateId;
        public final String world;
        public final double x, y, z;
        public final int level;
        public final int maxAlive;
        public final MobTier tier;
        public final MobDifficulty difficulty;
        public boolean enabled;

        public SpawnPoint(String id, String templateId, String world, double x, double y, double z,
                          int level, int maxAlive, MobTier tier, MobDifficulty difficulty, boolean enabled) {
            this.id = id;
            this.templateId = templateId;
            this.world = world;
            this.x = x; this.y = y; this.z = z;
            this.level = Math.max(1, level);
            this.maxAlive = Math.max(1, Math.min(30, maxAlive));
            this.tier = tier == null ? MobTier.COMMON : tier;
            this.difficulty = difficulty == null ? MobDifficulty.NORMAL : difficulty;
            this.enabled = enabled;
        }
    }

    private final SBCombat plugin;
    private final Map<String, SpawnPoint> points = new ConcurrentHashMap<>();
    private final Map<String, Set<String>> live = new ConcurrentHashMap<>(); // pointId -> instanceIds
    private final Map<String, String> instanceToPoint = new ConcurrentHashMap<>();
    private final Map<String, Deque<Long>> pending = new ConcurrentHashMap<>();   // pointId -> respawn due times
    private final Map<String, Long> lastWarn = new ConcurrentHashMap<>();
    private BukkitTask task;
    private File file;

    public AutoSpawnManager(SBCombat plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "autospawn.yml");
        load();
    }

    public void start() {
        if (task != null) task.cancel();
        task = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 40L, 40L); // every 2s
    }

    public void stop() {
        if (task != null) task.cancel();
        task = null;
        save();
    }

    public Collection<SpawnPoint> all() { return points.values(); }

    public Optional<SpawnPoint> get(String id) { return Optional.ofNullable(points.get(id.toLowerCase(Locale.ROOT))); }

    public SpawnPoint createAt(String id, String templateId, Location loc, int level, int maxAlive) {
        SpawnPoint sp = new SpawnPoint(
            id.toLowerCase(Locale.ROOT), templateId,
            loc.getWorld().getName(), loc.getX(), loc.getY(), loc.getZ(),
            level, maxAlive, MobTier.COMMON, MobDifficulty.NORMAL, true
        );
        points.put(sp.id, sp);
        live.put(sp.id, ConcurrentHashMap.newKeySet());
        save();
        return sp;
    }

    public boolean setEnabled(String id, boolean on) {
        SpawnPoint sp = points.get(id.toLowerCase(Locale.ROOT));
        if (sp == null) return false;
        sp.enabled = on;
        save();
        return true;
    }

    public boolean remove(String id) {
        id = id.toLowerCase(Locale.ROOT);
        SpawnPoint sp = points.remove(id);
        if (sp == null) return false;
        // Despawn live
        Set<String> set = live.remove(id);
        if (set != null) {
            for (String inst : set) {
                plugin.getMobRegistry().getByInstance(inst).ifPresent(m -> {
                    try {
                        plugin.getDisplayEngine().removeHealthBar(inst);
                        plugin.getDisplayEngine().removeBossBar(inst);
                        if (m.getEntity() != null) m.getEntity().remove();
                    } catch (Exception ignored) {}
                    plugin.getMobRegistry().removeInstance(inst);
                });
                instanceToPoint.remove(inst);
            }
        }
        save();
        return true;
    }

    /** Called when a custom mob dies. */
    public void onMobDeath(String instanceId) {
        String pointId = instanceToPoint.remove(instanceId);
        if (pointId == null) return;
        Set<String> set = live.get(pointId);
        if (set != null) set.remove(instanceId);
        long respawnMs = Math.max(1, plugin.getConfig().getLong("autospawn.respawn-seconds", 60)) * 1000L;
        pending.computeIfAbsent(pointId, k -> new ArrayDeque<>()).addLast(System.currentTimeMillis() + respawnMs);
    }

    private void tick() {
        long now = System.currentTimeMillis();
        long respawnMs = Math.max(1, plugin.getConfig().getLong("autospawn.respawn-seconds", 60)) * 1000L;
        double radius = plugin.getConfig().getDouble("autospawn.activation-radius", 48.0);
        int perTick = Math.max(1, plugin.getConfig().getInt("autospawn.max-spawns-per-tick", 3));
        int spawnedThisTick = 0;

        for (SpawnPoint sp : points.values()) {
            if (!sp.enabled) continue;
            Set<String> set = live.computeIfAbsent(sp.id, k -> ConcurrentHashMap.newKeySet());
            Deque<Long> ready = pending.computeIfAbsent(sp.id, k -> new ArrayDeque<>());

            // Prune dead/invalid mobs and queue a respawn for each one that went missing.
            set.removeIf(inst -> {
                var opt = plugin.getMobRegistry().getByInstance(inst);
                boolean gone;
                if (opt.isEmpty()) {
                    gone = true;                                   // killed through MobLifecycleManager
                } else {
                    CustomMob m = opt.get();
                    gone = m.getEntity() == null || !m.getEntity().isValid() || m.getCurrentHealth() <= 0;
                    if (gone) discard(m);                          // despawned / chunk unloaded: clean registry too
                }
                if (gone) {
                    instanceToPoint.remove(inst);
                    ready.addLast(now + respawnMs);
                }
                return gone;
            });

            // Only run points a player is actually near, in a loaded chunk.
            World world = Bukkit.getWorld(sp.world);
            if (world == null) continue;
            if (!world.isChunkLoaded(((int) Math.floor(sp.x)) >> 4, ((int) Math.floor(sp.z)) >> 4)) continue;
            if (!playerNear(world, sp, radius)) continue;

            int max = sp.maxAlive;
            int half = Math.max(1, max / 2);

            // 1) Fill to half straight away (first visit / after a wipe).
            while (set.size() < half && spawnedThisTick < perTick) {
                if (!spawnOne(sp, set)) break;
                spawnedThisTick++;
            }
            // 2) Everything above half (and every replacement) waits for its respawn timer.
            while (set.size() < max && spawnedThisTick < perTick) {
                Long due = ready.peekFirst();
                if (due == null) {
                    // Nothing queued but we are under max: queue one top-up after the delay.
                    if (set.size() >= half) ready.addLast(now + respawnMs);
                    break;
                }
                if (due > now) break;
                ready.pollFirst();
                if (!spawnOne(sp, set)) { ready.addFirst(now + 10_000L); break; }
                spawnedThisTick++;
            }
            // Never keep more timers than free slots.
            while (ready.size() > Math.max(0, max - set.size())) ready.pollLast();
        }
    }

    private boolean playerNear(World world, SpawnPoint sp, double radius) {
        double r2 = radius * radius;
        for (Player p : world.getPlayers()) {
            if (p.isDead()) continue;
            Location l = p.getLocation();
            double dx = l.getX() - sp.x, dz = l.getZ() - sp.z;
            if (dx * dx + dz * dz <= r2 && Math.abs(l.getY() - sp.y) <= 64) return true;
        }
        return false;
    }

    /** Removes a stale instance (entity gone/unloaded) from every index so nothing leaks. */
    private void discard(CustomMob m) {
        try {
            plugin.getDisplayEngine().removeHealthBar(m.getInstanceId());
            plugin.getDisplayEngine().removeBossBar(m.getInstanceId());
            if (m.getEntity() != null) m.getEntity().remove();
        } catch (Exception ignored) { }
        plugin.getMobRegistry().removeInstance(m.getInstanceId());
    }

    private boolean spawnOne(SpawnPoint sp, Set<String> set) {
        World world = Bukkit.getWorld(sp.world);
        if (world == null) return false;
        Location loc = findSpawnLocation(world, sp);
        if (loc == null) return false;
        try {
            CustomMob mob = plugin.getMobFactory().spawn(sp.templateId, sp.level, sp.tier, sp.difficulty, loc);
            if (mob == null) return false;
            set.add(mob.getInstanceId());
            instanceToPoint.put(mob.getInstanceId(), sp.id);
            return true;
        } catch (Exception e) {
            long now = System.currentTimeMillis();
            Long last = lastWarn.get(sp.id);
            if (last == null || now - last > 60_000L) {          // don't spam the console every 2s
                lastWarn.put(sp.id, now);
                plugin.getLogger().warning("AutoSpawn " + sp.id + " could not spawn '" + sp.templateId + "': " + e.getMessage());
            }
            return false;
        }
    }

    /** Picks a random spot around the point with solid ground and 2 free blocks of headroom. */
    private Location findSpawnLocation(World world, SpawnPoint sp) {
        for (int attempt = 0; attempt < 8; attempt++) {
            double x = sp.x + (Math.random() - 0.5) * 6;
            double z = sp.z + (Math.random() - 0.5) * 6;
            int bx = (int) Math.floor(x), bz = (int) Math.floor(z);
            int by = (int) Math.floor(sp.y);
            for (int dy = 3; dy >= -3; dy--) {
                var feet = world.getBlockAt(bx, by + dy, bz);
                var head = feet.getRelative(0, 1, 0);
                var below = feet.getRelative(0, -1, 0);
                if (feet.isPassable() && !feet.isLiquid() && head.isPassable() && !head.isLiquid()
                        && (below.getType().isSolid() || sp.templateId.contains("bat"))) {
                    return new Location(world, bx + 0.5, by + dy, bz + 0.5);
                }
            }
        }
        // fall back to the exact point the admin stood on
        return new Location(world, sp.x, sp.y, sp.z);
    }

    public void load() {
        points.clear();
        live.clear();
        if (!file.exists()) return;
        FileConfiguration cfg = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection sec = cfg.getConfigurationSection("points");
        if (sec == null) return;
        for (String id : sec.getKeys(false)) {
            ConfigurationSection s = sec.getConfigurationSection(id);
            if (s == null) continue;
            MobTier tier = MobTier.COMMON;
            MobDifficulty diff = MobDifficulty.NORMAL;
            try { tier = MobTier.valueOf(s.getString("tier", "COMMON").toUpperCase(Locale.ROOT)); } catch (Exception ignored) {}
            try { diff = MobDifficulty.valueOf(s.getString("difficulty", "NORMAL").toUpperCase(Locale.ROOT)); } catch (Exception ignored) {}
            SpawnPoint sp = new SpawnPoint(
                id,
                s.getString("template", "zombie"),
                s.getString("world", "world"),
                s.getDouble("x"), s.getDouble("y"), s.getDouble("z"),
                s.getInt("level", 1),
                s.getInt("maxAlive", 5),
                tier, diff,
                s.getBoolean("enabled", true)
            );
            points.put(sp.id, sp);
            live.put(sp.id, ConcurrentHashMap.newKeySet());
        }
        plugin.getLogger().info("Loaded " + points.size() + " auto-spawn points.");
    }

    public void save() {
        FileConfiguration cfg = new YamlConfiguration();
        for (SpawnPoint sp : points.values()) {
            String path = "points." + sp.id + ".";
            cfg.set(path + "template", sp.templateId);
            cfg.set(path + "world", sp.world);
            cfg.set(path + "x", sp.x);
            cfg.set(path + "y", sp.y);
            cfg.set(path + "z", sp.z);
            cfg.set(path + "level", sp.level);
            cfg.set(path + "maxAlive", sp.maxAlive);
            cfg.set(path + "tier", sp.tier.name());
            cfg.set(path + "difficulty", sp.difficulty.name());
            cfg.set(path + "enabled", sp.enabled);
        }
        try {
            cfg.save(file);
        } catch (IOException e) {
            plugin.getLogger().warning("Failed to save autospawn.yml: " + e.getMessage());
        }
    }
}
