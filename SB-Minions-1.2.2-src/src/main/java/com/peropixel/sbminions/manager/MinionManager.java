package com.peropixel.sbminions.manager;

import com.peropixel.sbeconomy.api.EconomyProvider;
import com.peropixel.sbminions.SBMinions;
import com.peropixel.sbminions.api.MinionAPI;
import com.peropixel.sbminions.api.MinionEventSystem;
import com.peropixel.sbminions.database.MinionRepository;
import com.peropixel.sbminions.model.BehaviorMode;
import com.peropixel.sbminions.model.MinionInstance;
import com.peropixel.sbminions.model.MinionType;
import com.peropixel.sbminions.model.MinionUpgradeModule;
import org.bukkit.Bukkit;
import org.bukkit.Location;

import java.util.*;
import java.util.concurrent.*;

/**
 * Global minion registry implementing {@link MinionAPI}. Owns the in-memory
 * cache (minionId → MinionInstance) and coordinates with
 * {@link MinionRepository} for persistence and {@link IslandMinionManager}
 * for per-island tracking.
 */
public class MinionManager implements MinionAPI {

    private final SBMinions plugin;
    private final MinionRepository repo;
    private final IslandMinionManager islandManager;

    private final Map<String, MinionInstance> byId       = new ConcurrentHashMap<>();
    private final Map<UUID, Set<String>>      byOwner    = new ConcurrentHashMap<>();
    private final Map<String, String>         byLocation = new ConcurrentHashMap<>();

    public MinionManager(SBMinions plugin, MinionRepository repo, IslandMinionManager islandManager) {
        this.plugin        = plugin;
        this.repo          = repo;
        this.islandManager = islandManager;
    }

    // ------------------------------------------------------------------
    // Cache helpers
    // ------------------------------------------------------------------

    private String locKey(MinionInstance m) {
        return m.getWorldName() + ":" + m.getBlockX() + ":" + m.getBlockY() + ":" + m.getBlockZ();
    }

    private void cacheAdd(MinionInstance m) {
        byId.put(m.getMinionId(), m);
        byOwner.computeIfAbsent(m.getOwnerUuid(), k -> ConcurrentHashMap.newKeySet()).add(m.getMinionId());
        byLocation.put(locKey(m), m.getMinionId());
        islandManager.register(m);
    }

    private void cacheRemove(MinionInstance m) {
        byId.remove(m.getMinionId());
        Set<String> set = byOwner.get(m.getOwnerUuid());
        if (set != null) set.remove(m.getMinionId());
        byLocation.remove(locKey(m));
        islandManager.unregister(m);
    }

    // ------------------------------------------------------------------
    // Load / unload
    // ------------------------------------------------------------------

    public void loadForPlayer(UUID ownerUuid) {
        repo.loadByOwner(ownerUuid).thenAccept(list -> {
            for (MinionInstance m : list) {
                cacheAdd(m);
                // Spawn Mini-NPC visual on main thread
                org.bukkit.Bukkit.getScheduler().runTask(plugin, () ->
                        plugin.getMiniNPCManager().spawnOrUpdate(m));
            }
            if (plugin.getConfig().getBoolean("debug", false))
                plugin.getLogger().info("Loaded " + list.size() + " minions for " + ownerUuid);
        });
    }

    public void unloadForPlayer(UUID ownerUuid) {
        Set<String> ids = byOwner.get(ownerUuid);
        if (ids == null) return;
        for (String id : ids) {
            MinionInstance m = byId.remove(id);
            if (m != null) {
                byLocation.remove(locKey(m));
                if (m.isDirty()) repo.save(m);
                islandManager.unregister(m);
            }
        }
        byOwner.remove(ownerUuid);
    }

    public void saveAllDirty() {
        for (MinionInstance m : byId.values()) {
            if (m.isDirty()) repo.save(m);
        }
    }

    public Map<String, MinionInstance> getCache() { return Collections.unmodifiableMap(byId); }

    public java.util.Optional<MinionInstance> getById(String id) {
        return java.util.Optional.ofNullable(byId.get(id));
    }

    // ------------------------------------------------------------------
    // MinionAPI — Query
    // ------------------------------------------------------------------

    @Override public Collection<MinionInstance> getMinionsByOwner(UUID uuid) {
        Set<String> ids = byOwner.get(uuid);
        if (ids == null) return Collections.emptyList();
        List<MinionInstance> out = new ArrayList<>();
        for (String id : ids) { MinionInstance m = byId.get(id); if (m != null) out.add(m); }
        return out;
    }

    @Override public Collection<MinionInstance> getMinionsByIsland(UUID uuid) {
        return islandManager.getMinions(uuid);
    }

    @Override public Optional<MinionInstance> getMinionAt(Location loc) {
        String key = loc.getWorld().getName() + ":" + loc.getBlockX() + ":" + loc.getBlockY() + ":" + loc.getBlockZ();
        String id  = byLocation.get(key);
        return id != null ? Optional.ofNullable(byId.get(id)) : Optional.empty();
    }

    @Override public Optional<MinionInstance> getMinionById(String id) {
        return Optional.ofNullable(byId.get(id));
    }

    @Override public boolean isAtMinionLimit(UUID uuid)  { return getMinionCount(uuid) >= getMinionLimit(uuid); }
    @Override public int getMinionCount(UUID uuid)       { Set<String> s = byOwner.get(uuid); return s != null ? s.size() : 0; }
    @Override public int getMinionLimit(UUID uuid) {
        int base     = plugin.getConfig().getInt("minions.default-max-per-island", 5);
        int perLevel = plugin.getConfig().getInt("minions.slots-per-island-level", 1);
        int hardCap  = plugin.getConfig().getInt("minions.hard-cap-per-island", 25);
        int islandLvl = 1;
        if (com.peropixel.sbislands.api.SBIslandsProvider.isAvailable())
            islandLvl = com.peropixel.sbislands.api.SBIslandsProvider.get().getIslandLevel(uuid);
        return Math.min(hardCap, base + (islandLvl - 1) * perLevel);
    }

    // ------------------------------------------------------------------
    // MinionAPI — Lifecycle
    // ------------------------------------------------------------------

    @Override public CompletableFuture<Optional<MinionInstance>> createMinion(
            UUID ownerUuid, UUID islandOwnerUuid, MinionType type, Location location) {
        if (isAtMinionLimit(ownerUuid))
            return CompletableFuture.completedFuture(Optional.empty());

        int maxStorage = plugin.getConfig().getInt("minions.default-storage-capacity", 15);
        MinionInstance minion = MinionInstance.create(ownerUuid, islandOwnerUuid, type, location, maxStorage);

        var event = new MinionEventSystem.MinionPlaceEvent(minion);
        Bukkit.getPluginManager().callEvent(event);
        if (event.isCancelled()) return CompletableFuture.completedFuture(Optional.empty());

        cacheAdd(minion);
        return repo.save(minion).thenApply(v -> {
            org.bukkit.Bukkit.getScheduler().runTask(plugin, () ->
                    plugin.getMiniNPCManager().spawnOrUpdate(minion));
            return Optional.of(minion);
        });
    }

    @Override public CompletableFuture<Boolean> removeMinion(String id) {
        MinionInstance m = byId.get(id);
        if (m == null) return CompletableFuture.completedFuture(false);

        var event = new MinionEventSystem.MinionBreakEvent(m);
        Bukkit.getPluginManager().callEvent(event);
        if (event.isCancelled()) return CompletableFuture.completedFuture(false);

        cacheRemove(m);
        org.bukkit.Bukkit.getScheduler().runTask(plugin, () ->
                plugin.getMiniNPCManager().despawn(id));
        return repo.delete(id).thenApply(v -> true);
    }

    // ------------------------------------------------------------------
    // MinionAPI — Upgrades
    // ------------------------------------------------------------------

    @Override public CompletableFuture<Boolean> upgradeTier(String id) {
        MinionInstance m = byId.get(id);
        if (m == null) return CompletableFuture.completedFuture(false);

        double cost = plugin.getConfig().getDouble("upgrades.base-tier-cost", 1000.0)
                * Math.pow(plugin.getConfig().getDouble("upgrades.tier-cost-multiplier", 2.0), m.getTier() - 1);

        if (EconomyProvider.isAvailable()) {
            var result = EconomyProvider.get().withdraw(m.getOwnerUuid(), cost, "Minion tier upgrade");
            if (!result.isSuccess()) return CompletableFuture.completedFuture(false);
        }

        m.setTier(m.getTier() + 1);
        Bukkit.getPluginManager().callEvent(new MinionEventSystem.MinionLevelUpEvent(m, m.getTier()));
        return repo.save(m).thenApply(v -> true);
    }

    @Override public boolean installModule(String id, MinionUpgradeModule module) {
        MinionInstance m = byId.get(id);
        if (m == null) return false;
        boolean ok = m.installModule(module);
        if (ok) repo.save(m);
        return ok;
    }

    @Override public CompletableFuture<Boolean> unlockModuleSlot(String id) {
        MinionInstance m = byId.get(id);
        if (m == null) return CompletableFuture.completedFuture(false);
        double cost = plugin.getConfig().getDouble("upgrades.module-slot-unlock-cost", 5000.0);
        if (EconomyProvider.isAvailable()) {
            var result = EconomyProvider.get().withdraw(m.getOwnerUuid(), cost, "Minion module slot");
            if (!result.isSuccess()) return CompletableFuture.completedFuture(false);
        }
        m.unlockModuleSlot();
        return repo.save(m).thenApply(v -> true);
    }

    // ------------------------------------------------------------------
    // Collecting stored items
    // ------------------------------------------------------------------

    /** Result of a collect: items moved to the inventory and items that did not fit. */
    public record CollectResult(int moved, int left) {}

    /**
     * Moves everything the minion has stored into the player's inventory (main thread only).
     * Whatever does not fit stays in the minion's storage.
     */
    public CollectResult collect(org.bukkit.entity.Player player, MinionInstance minion) {
        int moved = 0, left = 0;
        var storage = minion.getStorage();
        for (Map.Entry<org.bukkit.Material, Integer> e : new ArrayList<>(storage.getItems().entrySet())) {
            org.bukkit.Material mat = e.getKey();
            int remaining = e.getValue();
            while (remaining > 0) {
                int give = Math.min(remaining, mat.getMaxStackSize());
                var leftovers = player.getInventory().addItem(new org.bukkit.inventory.ItemStack(mat, give));
                int notFit = leftovers.values().stream().mapToInt(org.bukkit.inventory.ItemStack::getAmount).sum();
                int accepted = give - notFit;
                if (accepted > 0) { storage.remove(mat, accepted); moved += accepted; remaining -= accepted; }
                if (notFit > 0) { left += remaining; break; }
            }
        }
        if (moved > 0) { minion.markDirty(); repo.save(minion); }
        return new CollectResult(moved, left);
    }

    /** Collects from every minion the player owns. */
    public CollectResult collectAll(org.bukkit.entity.Player player) {
        int moved = 0, left = 0;
        for (MinionInstance m : getMinionsByOwner(player.getUniqueId())) {
            CollectResult r = collect(player, m);
            moved += r.moved();
            left += r.left();
        }
        return new CollectResult(moved, left);
    }

    /** Total number of items currently waiting in all of the player's minions. */
    public int storedItemCount(UUID owner) {
        int n = 0;
        for (MinionInstance m : getMinionsByOwner(owner))
            for (int c : m.getStorage().getItems().values()) n += c;
        return n;
    }

    public void persist(MinionInstance m) { m.markDirty(); repo.save(m); }

    // ------------------------------------------------------------------
    // MinionAPI — Runtime
    // ------------------------------------------------------------------

    @Override public void setBehaviorMode(String id, BehaviorMode mode) {
        MinionInstance m = byId.get(id);
        if (m != null) { m.setBehaviorMode(mode); repo.save(m); }
    }

    @Override public int addEnergy(String id, int amount) {
        MinionInstance m = byId.get(id);
        if (m == null) return -1;
        m.addEnergy(amount);
        repo.save(m);
        return m.getEnergy();
    }

    @Override public boolean isReady() { return true; }
}
