package com.peropixel.sbzones.engine.regen;

import com.peropixel.sbzones.SBZones;
import com.peropixel.sbzones.model.regen.*;
import com.peropixel.sbzones.model.zone.Zone;
import org.bukkit.*;
import org.bukkit.block.*;
import org.bukkit.block.data.BlockData;
import org.bukkit.scheduler.BukkitTask;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedDeque;

/**
 * Handles block and tree regeneration for zones with REGEN_ENABLED=true.
 *
 * Per-zone queues hold broken blocks ordered by regenAt timestamp.
 * A single repeating task (every REGEN_SPEED_TICKS) pops ready blocks
 * from all queues and restores them on the main thread.
 *
 * Tree regen: captures the full tree structure before the first log breaks,
 * then replaces it entirely after REGEN_DELAY.
 *
 * Deduplication: blockKey() prevents the same block being queued twice
 * (handles rapid re-breaking).
 */
public class RegenEngine {

    private final SBZones plugin;
    private final Map<String, Deque<RegenBlock>>   blockQueues  = new ConcurrentHashMap<>();
    private final Map<String, List<TreeSnapshot>>  treeQueues   = new ConcurrentHashMap<>();
    private final Set<String>                       pendingKeys  = ConcurrentHashMap.newKeySet();
    private BukkitTask task;

    public RegenEngine(SBZones plugin) { this.plugin = plugin; }

    public void start() {
        task = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 20L, 20L);
        plugin.getLogger().info("RegenEngine started.");
    }

    public void stop() {
        if (task != null) task.cancel();
        flush();
    }

    /** Restores every pending block/tree immediately (shutdown, so nothing stays broken after a restart). */
    public void flush() {
        try {
            for (Deque<RegenBlock> q : blockQueues.values()) {
                for (RegenBlock rb : q) { if (!rb.isRestored()) { restoreBlock(rb); rb.setRestored(true); } }
                q.clear();
            }
            for (List<TreeSnapshot> snaps : treeQueues.values()) {
                synchronized (snaps) { for (TreeSnapshot snap : snaps) restoreTree(snap); snaps.clear(); }
            }
            pendingKeys.clear();
        } catch (Exception e) {
            plugin.getLogger().warning("Regen flush failed: " + e.getMessage());
        }
    }

    /** Restores and forgets everything queued for one zone. Returns how many entries were flushed. */
    public int clearZone(String zoneId) {
        int n = 0;
        Deque<RegenBlock> q = blockQueues.remove(zoneId);
        if (q != null) { for (RegenBlock rb : q) { if (!rb.isRestored()) { restoreBlock(rb); rb.setRestored(true); } pendingKeys.remove(rb.blockKey()); n++; } }
        List<TreeSnapshot> snaps = treeQueues.remove(zoneId);
        if (snaps != null) { synchronized (snaps) { for (TreeSnapshot snap : snaps) { restoreTree(snap); n++; } } }
        return n;
    }

    // ------------------------------------------------------------------
    // Queue a broken block for regen
    // ------------------------------------------------------------------

    public void queueBlock(Zone zone, Block block) {
        if (!zone.isRegenEnabled()) return;

        String key = block.getWorld().getName() + ":" + block.getX() + ":" + block.getY() + ":" + block.getZ();
        if (pendingKeys.contains(key)) return; // already queued
        pendingKeys.add(key);

        long now = System.currentTimeMillis();
        long regenAt = now + (zone.getRegenDelayTicks() * 50L); // ticks → ms

        RegenBlock rb = new RegenBlock(zone.getZoneId(), block.getWorld().getName(),
            block.getX(), block.getY(), block.getZ(),
            block.getType(), block.getBlockData(), now, regenAt);

        blockQueues.computeIfAbsent(zone.getZoneId(), k -> new ConcurrentLinkedDeque<>()).addLast(rb);
    }

    // ------------------------------------------------------------------
    // Queue a tree snapshot for full tree regen
    // ------------------------------------------------------------------

    public void queueTree(Zone zone, Block logBlock) {
        if (!zone.isRegenEnabled() || !zone.isTreeRegen()) return;

        String rootKey = logBlock.getWorld().getName() + ":" + logBlock.getX() + ":" + logBlock.getY() + ":" + logBlock.getZ();
        // Only snapshot if not already pending
        if (pendingKeys.contains(rootKey)) return;

        TreeSnapshot snapshot = captureTree(zone, logBlock);
        if (snapshot == null || snapshot.size() == 0) {
            queueBlock(zone, logBlock); // fallback to single-block regen
            return;
        }

        // Mark all blocks in tree as pending
        snapshot.getBlocks().forEach(b -> pendingKeys.add(snapshot.getWorldName() + ":" + b.x() + ":" + b.y() + ":" + b.z()));

        treeQueues.computeIfAbsent(zone.getZoneId(), k -> Collections.synchronizedList(new ArrayList<>())).add(snapshot);
    }

    private TreeSnapshot captureTree(Zone zone, Block rootBlock) {
        long delay = zone.getRegenDelayTicks() * 50L;
        TreeSnapshot snap = new TreeSnapshot(zone.getZoneId(), rootBlock.getWorld().getName(), delay);

        Set<String> visited = new HashSet<>();
        Queue<Block> toVisit = new LinkedList<>();
        toVisit.add(rootBlock);

        int maxBlocks = 200; // cap scan size (even jungle trees < 200 blocks)

        while (!toVisit.isEmpty() && snap.size() < maxBlocks) {
            Block b = toVisit.poll();
            String key = b.getX() + "," + b.getY() + "," + b.getZ();
            if (visited.contains(key)) continue;
            visited.add(key);

            Material mat = b.getType();
            if (!isTreeMaterial(mat)) continue;

            snap.addBlock(b.getX(), b.getY(), b.getZ(), mat, b.getBlockData().clone());

            // Scan 6 faces + diagonals for leaves
            for (int dx = -1; dx <= 1; dx++)
                for (int dy = -1; dy <= 1; dy++)
                    for (int dz = -1; dz <= 1; dz++) {
                        if (dx==0&&dy==0&&dz==0) continue;
                        Block next = b.getRelative(dx, dy, dz);
                        if (isTreeMaterial(next.getType()) && !visited.contains(next.getX()+","+next.getY()+","+next.getZ()))
                            toVisit.add(next);
                    }
        }
        return snap;
    }

    private boolean isTreeMaterial(Material mat) {
        if (mat == null) return false;
        String n = mat.name();
        return n.endsWith("_LOG") || n.endsWith("_WOOD") || n.endsWith("_LEAVES")
            || mat == Material.BAMBOO || mat == Material.BAMBOO_BLOCK
            || mat == Material.MUSHROOM_STEM || mat == Material.RED_MUSHROOM_BLOCK
            || mat == Material.BROWN_MUSHROOM_BLOCK;
    }

    // ------------------------------------------------------------------
    // Tick — restore ready blocks
    // ------------------------------------------------------------------

    private void tick() {
        long now = System.currentTimeMillis();

        // Individual blocks
        for (var entry : blockQueues.entrySet()) {
            String zoneId = entry.getKey();
            Zone zone = plugin.getZoneRegistry().get(zoneId).orElse(null);
            if (zone == null) { entry.getValue().clear(); continue; }

            int speedTicks = zone.getRegenSpeedTicks();
            boolean random = zone.isRegenRandom();
            Deque<RegenBlock> queue = entry.getValue();

            // Process up to (20 / speedTicks) blocks per tick to match speed setting
            int maxPerTick = Math.max(1, 20 / Math.max(1, speedTicks));
            int restored = 0;

            // Pop from front (ordered) or random
            List<RegenBlock> readyBlocks = new ArrayList<>();
            for (RegenBlock rb : queue) {
                if (rb.isReadyToRegen()) readyBlocks.add(rb);
                if (readyBlocks.size() >= maxPerTick * 4) break;
            }

            if (random) Collections.shuffle(readyBlocks);

            for (RegenBlock rb : readyBlocks) {
                if (restored >= maxPerTick) break;
                if (!rb.isReadyToRegen() || rb.isRestored()) continue;
                restoreBlock(rb);
                rb.setRestored(true);
                queue.remove(rb);
                pendingKeys.remove(rb.blockKey());
                restored++;
            }
        }

        // Trees
        for (var entry : treeQueues.entrySet()) {
            List<TreeSnapshot> snaps = entry.getValue();
            synchronized (snaps) {
                Iterator<TreeSnapshot> it = snaps.iterator();
                while (it.hasNext()) {
                    TreeSnapshot snap = it.next();
                    if (!snap.isReady()) continue;
                    restoreTree(snap);
                    it.remove();
                }
            }
        }
    }

    private void restoreBlock(RegenBlock rb) {
        World world = Bukkit.getWorld(rb.getWorldName());
        if (world == null) return;
        Block block = world.getBlockAt(rb.getX(), rb.getY(), rb.getZ());
        // Only restore if currently air/broken (don't overwrite player placements)
        if (block.getType() == Material.AIR || block.getType() == Material.CAVE_AIR
                || block.getType() == Material.VOID_AIR) {
            block.setBlockData(rb.getOriginalData(), false);
            // Particles
            world.spawnParticle(Particle.BLOCK, block.getLocation().add(0.5,0.5,0.5),
                10, 0.3, 0.3, 0.3, rb.getOriginalData());
        }
    }

    private void restoreTree(TreeSnapshot snap) {
        World world = Bukkit.getWorld(snap.getWorldName());
        if (world == null) return;

        int restored = 0;
        for (TreeSnapshot.BlockEntry b : snap.getBlocks()) {
            Block block = world.getBlockAt(b.x(), b.y(), b.z());
            if (block.getType() == Material.AIR || block.getType() == Material.CAVE_AIR) {
                block.setBlockData(b.data(), false);
                restored++;
            }
            // Clear pending key
            pendingKeys.remove(snap.getWorldName() + ":" + b.x() + ":" + b.y() + ":" + b.z());
        }

        if (restored > 0) {
            Location center = new Location(world,
                snap.getBlocks().stream().mapToInt(TreeSnapshot.BlockEntry::x).average().orElse(0),
                snap.getBlocks().stream().mapToInt(TreeSnapshot.BlockEntry::y).average().orElse(0),
                snap.getBlocks().stream().mapToInt(TreeSnapshot.BlockEntry::z).average().orElse(0));
            world.spawnParticle(Particle.HAPPY_VILLAGER, center, 20, 1,1,1,0.1);
        }
    }

    public int getPendingCount(String zoneId) {
        return blockQueues.getOrDefault(zoneId, new ConcurrentLinkedDeque<>()).size()
            + treeQueues.getOrDefault(zoneId, List.of()).size();
    }

    public int getTotalPending() {
        return blockQueues.values().stream().mapToInt(Deque::size).sum()
            + treeQueues.values().stream().mapToInt(List::size).sum();
    }
}
