package com.peropixel.sbislands.manager;

import com.peropixel.sbcore.api.DatabaseAPI;
import com.peropixel.sbcore.api.IslandData;
import com.peropixel.sbcore.api.SBCoreProvider;
import com.peropixel.sbislands.SBIslands;
import com.peropixel.sbislands.model.IslandProfile;
import com.peropixel.sbislands.model.IslandRole;
import com.peropixel.sbislands.model.IslandTrait;
import com.peropixel.sbislands.model.IslandType;
import com.peropixel.sbislands.util.IslandWorldUtil;
import com.peropixel.sbislands.util.Lang;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Primary manager for island lifecycle: create, load, delete, cache lookups,
 * home/warp teleportation, and member/role management.
 *
 * <p>Every CompletableFuture returned here resolves on SB-Core's async
 * worker pool. When callers need to touch Bukkit API (e.g. teleport a
 * player) they must schedule back onto the main thread.</p>
 */
public class IslandManager {

    private final SBIslands plugin;

    /** islandId → IslandData; kept in sync with SB-Core's island cache. */
    private final Map<Integer, IslandData> islandById = new ConcurrentHashMap<>();
    /** playerUuid → islandId; built from SB-Core's player island_id field. */
    private final Map<UUID, Integer> playerIslandIndex = new ConcurrentHashMap<>();

    private final Random random = new Random();

    public IslandManager(SBIslands plugin) {
        this.plugin = plugin;
    }

    // ------------------------------------------------------------------
    // Lookup helpers
    // ------------------------------------------------------------------

    public IslandData getIslandData(int id) {
        return islandById.get(id);
    }

    public IslandData getIslandDataForPlayer(UUID uuid) {
        Integer id = playerIslandIndex.get(uuid);
        return id != null ? islandById.get(id) : null;
    }

    public IslandProfile getProfile(int islandId) {
        IslandData data = islandById.get(islandId);
        return data != null ? IslandProfile.from(data) : null;
    }

    public IslandProfile getProfileForPlayer(UUID uuid) {
        IslandData data = getIslandDataForPlayer(uuid);
        return data != null ? IslandProfile.from(data) : null;
    }

    public boolean hasIsland(UUID uuid) {
        return playerIslandIndex.containsKey(uuid);
    }

    /** Returns whether the given player is a member (any role) of the given island. */
    public boolean isMember(UUID uuid, int islandId) {
        IslandData data = islandById.get(islandId);
        if (data == null) return false;
        if (data.getOwnerUuid().equals(uuid)) return true;
        return data.getMembers().contains(uuid);
    }

    // ------------------------------------------------------------------
    // Load island (called when a player joins)
    // ------------------------------------------------------------------

    /**
     * Loads the island for the given player from SB-Core into our local
     * index. Safe to call for players who have no island — does nothing in
     * that case.
     */
    public CompletableFuture<Void> loadIslandForPlayer(UUID uuid) {
        DatabaseAPI db = SBCoreProvider.get();
        if (db == null) return CompletableFuture.completedFuture(null);

        Integer existingId = db.getIslandId(uuid);
        if (existingId == null) return CompletableFuture.completedFuture(null);

        return db.loadIslandData(existingId).thenAccept(opt -> opt.ifPresent(island -> {
            islandById.put(island.getId(), island);
            playerIslandIndex.put(uuid, island.getId());
            // also index all members
            for (UUID member : island.getMembers()) {
                playerIslandIndex.put(member, island.getId());
            }
        }));
    }

    public void unloadIslandForPlayer(UUID uuid) {
        // Keep island data in islandById cache so protection / build checks still work
        // for other players standing on the island. Only drop the player→island index.
        playerIslandIndex.remove(uuid);
    }

    // ------------------------------------------------------------------
    // Create
    // ------------------------------------------------------------------

    /**
     * Creates a brand-new island for {@code player} with the given type and
     * a random trait. Posts a success/failure message to the player on the
     * main thread.
     */
    public CompletableFuture<Optional<IslandData>> createIsland(Player player, IslandType type) {
        DatabaseAPI db = SBCoreProvider.get();
        if (db == null) {
            player.sendMessage(Lang.DB_UNAVAILABLE);
            return CompletableFuture.completedFuture(Optional.empty());
        }

        if (hasIsland(player.getUniqueId())) {
            player.sendMessage(Lang.ISLAND_ALREADY_EXISTS);
            return CompletableFuture.completedFuture(Optional.empty());
        }

        int defaultSize = plugin.getConfig().getInt("island.default-size", 100);

        return db.createIsland(player.getUniqueId(), defaultSize).thenApply(island -> {
            if (island == null) {
                Bukkit.getScheduler().runTask(plugin, () ->
                        player.sendMessage(Lang.ISLAND_CREATE_FAILED));
                return Optional.<IslandData>empty();
            }

            // Assign type + random trait, persist into extraData
            IslandProfile profile = new IslandProfile();
            profile.setType(type);
            profile.setTrait(randomTrait());
            profile.save(island);

            islandById.put(island.getId(), island);
            playerIslandIndex.put(player.getUniqueId(), island.getId());

            // Link island_id in player record
            db.setIslandId(player.getUniqueId(), island.getId());

            // Generate the schematic / void platform in the island world
            Bukkit.getScheduler().runTask(plugin, () -> {
                IslandWorldUtil.getIslandWorld(plugin);
                IslandWorldUtil.generateIsland(plugin, island, type);
                player.sendMessage(Lang.ISLAND_CREATED
                        .replace("{type}", type.getDisplayName())
                        .replace("{trait}", profile.getTrait().getDisplayName()));

                // Delay teleport until chunks have been sent to the client
                Bukkit.getScheduler().runTaskLater(plugin, () -> teleportHome(player), 10L);
            });

            db.saveIslandData(island);
            return Optional.of(island);
        });
    }

    private IslandTrait randomTrait() {
        IslandTrait[] traits = IslandTrait.values();
        return traits[random.nextInt(traits.length)];
    }

    // ------------------------------------------------------------------
    // Delete
    // ------------------------------------------------------------------

    public CompletableFuture<Boolean> deleteIsland(Player player) {
        DatabaseAPI db = SBCoreProvider.get();
        if (db == null) {
            player.sendMessage(Lang.DB_UNAVAILABLE);
            return CompletableFuture.completedFuture(false);
        }

        IslandData island = getIslandDataForPlayer(player.getUniqueId());
        if (island == null) {
            player.sendMessage(Lang.NO_ISLAND);
            return CompletableFuture.completedFuture(false);
        }

        if (!island.getOwnerUuid().equals(player.getUniqueId())) {
            player.sendMessage(Lang.NOT_OWNER);
            return CompletableFuture.completedFuture(false);
        }

        int id = island.getId();

        // Kick all online members out of the island world first
        Bukkit.getScheduler().runTask(plugin, () -> {
            Location safeSpawn = Bukkit.getWorlds().get(0).getSpawnLocation();
            for (Player online : Bukkit.getOnlinePlayers()) {
                if (playerIslandIndex.getOrDefault(online.getUniqueId(), -1).equals(id)) {
                    if (IslandWorldUtil.isInIslandWorld(online.getLocation())) {
                        online.teleport(safeSpawn);
                    }
                    playerIslandIndex.remove(online.getUniqueId());
                }
            }
        });

        // Remove island world region
        IslandWorldUtil.deleteIslandRegion(plugin, island);

        // Unlink player records
        db.setIslandId(player.getUniqueId(), null);
        for (UUID member : island.getMembers()) {
            db.setIslandId(member, null);
        }
        islandById.remove(id);

        return db.deleteIsland(id).thenApply(ok -> {
            Bukkit.getScheduler().runTask(plugin, () ->
                    player.sendMessage(ok ? Lang.ISLAND_DELETED : Lang.ISLAND_DELETE_FAILED));
            return ok;
        });
    }

    // ------------------------------------------------------------------
    // Teleportation
    // ------------------------------------------------------------------

    public void teleportHome(Player player) {
        IslandData island = getIslandDataForPlayer(player.getUniqueId());
        if (island == null) {
            player.sendMessage(Lang.NO_ISLAND);
            return;
        }
        Location home = IslandWorldUtil.getIslandSpawn(plugin, island);
        if (home != null && home.getWorld() != null) {
            IslandWorldUtil.loadIslandChunks(home.getWorld(), home.getBlockX(), home.getBlockZ());
            // Rebuild the starter platform if a previous generation dropped the blocks
            if (home.getWorld().getBlockAt(home.getBlockX(), 63, home.getBlockZ()).getType().isAir()
                    && home.getWorld().getBlockAt(home.getBlockX(), 62, home.getBlockZ()).getType().isAir()) {
                IslandProfile profile = IslandProfile.from(island);
                IslandWorldUtil.generateIsland(plugin, island,
                        profile.getType() != null ? profile.getType() : IslandType.NORMAL);
                home = IslandWorldUtil.getIslandSpawn(plugin, island);
            }
            if (home != null) player.teleport(home);
        }
    }

    public void teleportToWarp(Player visitor, UUID ownerUuid) {
        IslandData island = getIslandDataForPlayer(ownerUuid);
        if (island == null) {
            visitor.sendMessage(Lang.ISLAND_NOT_FOUND);
            return;
        }
        IslandProfile profile = IslandProfile.from(island);
        if (!profile.isWarpSet()) {
            visitor.sendMessage(Lang.NO_WARP);
            return;
        }
        if (!profile.isPublic() && !isMember(visitor.getUniqueId(), island.getId())) {
            visitor.sendMessage(Lang.ISLAND_PRIVATE);
            return;
        }
        World world = Bukkit.getWorld(profile.getWarpWorld());
        if (world == null) {
            visitor.sendMessage(Lang.ISLAND_NOT_FOUND);
            return;
        }
        visitor.teleport(new Location(world, profile.getWarpX(), profile.getWarpY(), profile.getWarpZ()));
        visitor.sendMessage(Lang.TELEPORTED_TO_WARP.replace("{owner}", ownerUuid.toString()));
    }

    // ------------------------------------------------------------------
    // Member management
    // ------------------------------------------------------------------

    public boolean invitePlayer(Player sender, Player target) {
        IslandData island = getIslandDataForPlayer(sender.getUniqueId());
        if (island == null) { sender.sendMessage(Lang.NO_ISLAND); return false; }

        IslandProfile profile = IslandProfile.from(island);
        IslandRole senderRole = getRole(sender.getUniqueId(), island, profile);
        if (!senderRole.isAtLeast(IslandRole.TRUSTED)) {
            sender.sendMessage(Lang.NO_PERMISSION);
            return false;
        }

        if (isMember(target.getUniqueId(), island.getId())) {
            sender.sendMessage(Lang.ALREADY_MEMBER);
            return false;
        }

        profile.addPendingInvite(target.getUniqueId());
        profile.save(island);
        saveIsland(island);

        sender.sendMessage(Lang.INVITE_SENT.replace("{player}", target.getName()));
        target.sendMessage(Lang.INVITE_RECEIVED.replace("{player}", sender.getName()));
        return true;
    }

    public boolean acceptInvite(Player player, int islandId) {
        IslandData island = islandById.get(islandId);
        if (island == null) return false;

        IslandProfile profile = IslandProfile.from(island);
        if (!profile.getPendingInvites().contains(player.getUniqueId())) return false;

        profile.removePendingInvite(player.getUniqueId());
        profile.setMemberRole(player.getUniqueId(), IslandRole.MEMBER);
        profile.save(island);
        island.addMember(player.getUniqueId());
        playerIslandIndex.put(player.getUniqueId(), islandId);

        DatabaseAPI db = SBCoreProvider.get();
        if (db != null) db.setIslandId(player.getUniqueId(), islandId);

        saveIsland(island);
        player.sendMessage(Lang.JOINED_ISLAND);
        return true;
    }

    public boolean kickMember(Player sender, Player target) {
        IslandData island = getIslandDataForPlayer(sender.getUniqueId());
        if (island == null) { sender.sendMessage(Lang.NO_ISLAND); return false; }

        IslandProfile profile = IslandProfile.from(island);
        IslandRole senderRole = getRole(sender.getUniqueId(), island, profile);
        IslandRole targetRole = getRole(target.getUniqueId(), island, profile);

        if (!senderRole.isAtLeast(IslandRole.TRUSTED) || senderRole.getRank() <= targetRole.getRank()) {
            sender.sendMessage(Lang.NO_PERMISSION);
            return false;
        }

        profile.removeMemberRole(target.getUniqueId());
        profile.save(island);
        island.removeMember(target.getUniqueId());
        playerIslandIndex.remove(target.getUniqueId());

        DatabaseAPI db = SBCoreProvider.get();
        if (db != null) db.setIslandId(target.getUniqueId(), null);

        saveIsland(island);
        sender.sendMessage(Lang.KICKED_PLAYER.replace("{player}", target.getName()));
        target.sendMessage(Lang.YOU_WERE_KICKED.replace("{island}", island.getOwnerUuid().toString()));

        // Teleport them out if on the island
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (IslandWorldUtil.isInIslandWorld(target.getLocation())) {
                target.teleport(Bukkit.getWorlds().get(0).getSpawnLocation());
            }
        });
        return true;
    }

    public boolean leaveIsland(Player player) {
        IslandData island = getIslandDataForPlayer(player.getUniqueId());
        if (island == null) { player.sendMessage(Lang.NO_ISLAND); return false; }
        if (island.getOwnerUuid().equals(player.getUniqueId())) {
            player.sendMessage(Lang.OWNER_CANNOT_LEAVE);
            return false;
        }

        IslandProfile profile = IslandProfile.from(island);
        profile.removeMemberRole(player.getUniqueId());
        profile.save(island);
        island.removeMember(player.getUniqueId());
        playerIslandIndex.remove(player.getUniqueId());

        DatabaseAPI db = SBCoreProvider.get();
        if (db != null) db.setIslandId(player.getUniqueId(), null);

        saveIsland(island);
        player.sendMessage(Lang.LEFT_ISLAND);
        if (IslandWorldUtil.isInIslandWorld(player.getLocation())) {
            player.teleport(Bukkit.getWorlds().get(0).getSpawnLocation());
        }
        return true;
    }

    public boolean promotePlayer(Player sender, Player target) {
        return changeRole(sender, target, true);
    }

    public boolean demotePlayer(Player sender, Player target) {
        return changeRole(sender, target, false);
    }

    private boolean changeRole(Player sender, Player target, boolean promote) {
        IslandData island = getIslandDataForPlayer(sender.getUniqueId());
        if (island == null) { sender.sendMessage(Lang.NO_ISLAND); return false; }

        IslandProfile profile = IslandProfile.from(island);
        IslandRole senderRole = getRole(sender.getUniqueId(), island, profile);
        IslandRole targetRole = getRole(target.getUniqueId(), island, profile);

        if (targetRole == null || targetRole == IslandRole.VISITOR) {
            sender.sendMessage(Lang.NOT_A_MEMBER);
            return false;
        }
        if (!senderRole.isAtLeast(IslandRole.CO_OWNER) || senderRole.getRank() <= targetRole.getRank()) {
            sender.sendMessage(Lang.NO_PERMISSION);
            return false;
        }

        IslandRole newRole = promote ? targetRole.promote() : targetRole.demote();
        if (newRole == null || newRole == IslandRole.OWNER || newRole == IslandRole.VISITOR) {
            sender.sendMessage(Lang.CANNOT_CHANGE_ROLE);
            return false;
        }

        profile.setMemberRole(target.getUniqueId(), newRole);
        profile.save(island);
        saveIsland(island);

        sender.sendMessage((promote ? Lang.PROMOTED_PLAYER : Lang.DEMOTED_PLAYER)
                .replace("{player}", target.getName())
                .replace("{role}", newRole.getDisplayName()));
        target.sendMessage(Lang.YOUR_ROLE_CHANGED.replace("{role}", newRole.getDisplayName()));
        return true;
    }

    /** Returns the role of {@code uuid} on the given island (OWNER if owner, etc.). */
    public IslandRole getRole(UUID uuid, IslandData island, IslandProfile profile) {
        if (island.getOwnerUuid().equals(uuid)) return IslandRole.OWNER;
        if (!island.getMembers().contains(uuid)) return IslandRole.VISITOR;
        IslandRole r = profile.getMemberRole(uuid);
        return r != null ? r : IslandRole.MEMBER;
    }

    /** Returns all currently cached island records (used by invite accept/deny scan). */
    public Collection<IslandData> getIslandCache() {
        return islandById.values();
    }

    /** Delegates to SB-Core's leaderboard query. */
    public CompletableFuture<List<IslandData>> getTopIslands(int limit) {
        DatabaseAPI db = SBCoreProvider.get();
        if (db == null) return CompletableFuture.completedFuture(List.of());
        return db.getTopIslands(limit);
    }

    // ------------------------------------------------------------------
    // Persistence helper
    // ------------------------------------------------------------------

    public void saveIsland(IslandData island) {
        DatabaseAPI db = SBCoreProvider.get();
        if (db != null) db.saveIslandData(island);
    }

    /** Called from SBIslands#onDisable to flush everything synchronously. */
    public void saveAll() {
        DatabaseAPI db = SBCoreProvider.get();
        if (db == null) return;
        for (IslandData island : islandById.values()) {
            if (island.isDirty()) {
                db.saveIslandData(island);
            }
        }
    }
}
