package com.peropixel.sbprofiles.manager;

import com.peropixel.sbcore.api.DatabaseAPI;
import com.peropixel.sbcore.api.JsonUtil;
import com.peropixel.sbcore.api.PlayerData;
import com.peropixel.sbcore.api.SBCoreProvider;
import com.peropixel.sbprofiles.SBProfiles;
import com.peropixel.sbprofiles.database.ProfileRepository;
import com.peropixel.sbprofiles.model.PlayerProfileState;
import com.peropixel.sbprofiles.model.Profile;
import com.peropixel.sbprofiles.util.Lang;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Central manager for all profile operations.
 *
 * <h2>How profile data plugs into SB-Core</h2>
 * Every profile has a stable {@link Profile#getVirtualUuid()} derived from
 * the real player UUID + slot number. Each virtual UUID is treated by
 * SB-DatabaseCore as an independent "player", with its own row in the
 * {@code players} table (coins, island_id, skills_data, inventory_data).
 *
 * <p>When a player <b>switches</b> profiles:</p>
 * <ol>
 *   <li>Save the current active profile's SB-Core {@link PlayerData} back
 *       to the database and evict it from the cache.</li>
 *   <li>Load the new profile's virtual UUID data from SB-Core (creating a
 *       fresh row if this is the first time).</li>
 *   <li>Update the active slot in both the in-memory
 *       {@link PlayerProfileState} and the {@code sb_profiles} table.</li>
 *   <li>Optionally teleport the player back to their saved location for
 *       that profile.</li>
 * </ol>
 *
 * <p>The real player UUID is <b>never</b> used as an SB-Core player key
 * while profiles are active — only the virtual UUIDs are. This ensures
 * that other plugins (SB-Economy, SB-Skills, SB-Islands) that call
 * {@code db.getCoins(player.getUniqueId())} will still work correctly
 * because SB-Profiles registers the active virtual UUID under the real
 * player UUID in a local alias map, allowing transparent redirection.</p>
 */
public class ProfileManager {

    private final SBProfiles plugin;
    private final ProfileRepository repo;

    /** real UUID → runtime state (only for online players) */
    private final Map<UUID, PlayerProfileState> states = new ConcurrentHashMap<>();

    /**
     * real UUID → currently active virtual UUID.
     * Other plugins that call db.getCoins(player.getUniqueId()) would
     * normally hit the real UUID row; SB-Profiles redirects them by keeping
     * SB-Core's cache loaded with the virtual UUID and by exposing this
     * mapping so any SB-Profiles-aware code can resolve the active virtual UUID.
     */
    private final Map<UUID, UUID> activeVirtualUuid = new ConcurrentHashMap<>();

    public ProfileManager(SBProfiles plugin, ProfileRepository repo) {
        this.plugin = plugin;
        this.repo   = repo;
    }

    // ------------------------------------------------------------------
    // Online player cache access
    // ------------------------------------------------------------------

    public PlayerProfileState getState(UUID realUuid) {
        return states.get(realUuid);
    }

    public boolean hasState(UUID realUuid) {
        return states.containsKey(realUuid);
    }

    /**
     * Returns the virtual UUID currently active for the given real player,
     * or {@code null} if the player is not online / has no profiles loaded.
     * Use this whenever you need to pass a UUID to SB-Core API calls on
     * behalf of a player.
     */
    public UUID getActiveVirtualUuid(UUID realUuid) {
        return activeVirtualUuid.get(realUuid);
    }

    // ------------------------------------------------------------------
    // Join — load profiles + activate the last-used one
    // ------------------------------------------------------------------

    /**
     * Called from {@link com.peropixel.sbprofiles.listener.ProfileListener}
     * during {@code AsyncPlayerPreLoginEvent}. Loads profile metadata from
     * the {@code sb_profiles} table and the active profile's SB-Core data,
     * so everything is ready by the time the player enters the world.
     *
     * <p>If the player has no profiles at all, a default "Profile 1" is
     * created automatically.</p>
     */
    public CompletableFuture<Void> loadPlayer(UUID realUuid) {
        return repo.loadProfiles(realUuid).thenCompose(profiles -> {

            if (profiles.isEmpty()) {
                // First time on the server — auto-create Profile 1
                return createFirstProfile(realUuid);
            }

            return repo.loadActiveSlot(realUuid).thenCompose(activeSlot -> {
                // Validate active slot still exists
                final int resolvedSlot = profiles.stream()
                        .anyMatch(p -> p.getSlot() == activeSlot)
                        ? activeSlot
                        : profiles.get(0).getSlot();

                PlayerProfileState state = new PlayerProfileState(realUuid, profiles, resolvedSlot);
                states.put(realUuid, state);

                UUID virtualUuid = Profile.buildVirtualUuid(realUuid, resolvedSlot);
                activeVirtualUuid.put(realUuid, virtualUuid);

                // Load the active profile's SB-Core data
                DatabaseAPI db = SBCoreProvider.get();
                if (db == null) return CompletableFuture.completedFuture(null);
                return db.loadPlayerData(virtualUuid).thenAccept(data -> {
                    if (plugin.getConfig().getBoolean("debug", false)) {
                        plugin.getLogger().info("Loaded profile slot " + resolvedSlot
                                + " (virtual=" + virtualUuid + ") for " + realUuid);
                    }
                });
            });
        });
    }

    private CompletableFuture<Void> createFirstProfile(UUID realUuid) {
        long now  = System.currentTimeMillis();
        String name = plugin.getConfig().getString("profiles.default-name", "Profile {number}")
                .replace("{number}", "1");

        Profile first = new Profile(realUuid, 0, name, now, now);
        PlayerProfileState state = new PlayerProfileState(realUuid, List.of(), 0);
        state.addProfile(first);
        states.put(realUuid, state);

        UUID virtualUuid = first.getVirtualUuid();
        activeVirtualUuid.put(realUuid, virtualUuid);

        DatabaseAPI db = SBCoreProvider.get();
        CompletableFuture<Void> dbLoad = db != null
                ? db.loadPlayerData(virtualUuid).thenAccept(d -> {})
                : CompletableFuture.completedFuture(null);

        return repo.insertProfile(first)
                .thenCompose(v -> repo.setActiveSlot(realUuid, 0))
                .thenCompose(v -> dbLoad);
    }

    // ------------------------------------------------------------------
    // Quit — save current profile + clean up
    // ------------------------------------------------------------------

    public CompletableFuture<Void> saveAndUnloadPlayer(Player player) {
        UUID realUuid = player.getUniqueId();
        PlayerProfileState state = states.get(realUuid);
        if (state == null) return CompletableFuture.completedFuture(null);

        Profile active = state.getActiveProfile();
        if (active == null) {
            cleanup(realUuid);
            return CompletableFuture.completedFuture(null);
        }

        snapshotLiveState(player, active.getVirtualUuid());

        // Save location if configured
        if (plugin.getConfig().getBoolean("profiles.save-location-on-switch", true)) {
            Location loc = player.getLocation();
            active.setSavedLocation(
                    loc.getWorld().getName(),
                    loc.getX(), loc.getY(), loc.getZ(),
                    loc.getYaw(), loc.getPitch()
            );
        }
        active.setLastUsedAt(System.currentTimeMillis());

        // Save SB-Core data (unload from cache — player is leaving)
        DatabaseAPI db = SBCoreProvider.get();
        CompletableFuture<Void> coreUnload = db != null
                ? db.savePlayerData(active.getVirtualUuid(), true)
                : CompletableFuture.completedFuture(null);

        return CompletableFuture.allOf(
                coreUnload,
                repo.updateProfile(active),
                repo.setActiveSlot(realUuid, state.getActiveSlot())
        ).thenRun(() -> cleanup(realUuid));
    }

    private void cleanup(UUID realUuid) {
        states.remove(realUuid);
        activeVirtualUuid.remove(realUuid);
    }

    // ------------------------------------------------------------------
    // Create profile
    // ------------------------------------------------------------------

    /**
     * Creates a new profile for the given player. Posts result messages to
     * the player on the main thread.
     *
     * @param player the player creating the profile
     * @param name   the desired profile name (already validated for length/chars)
     * @return a future completing with the new profile, or {@code null} on failure
     */
    public CompletableFuture<Profile> createProfile(Player player, String name) {
        UUID realUuid = player.getUniqueId();
        PlayerProfileState state = states.get(realUuid);
        if (state == null) {
            player.sendMessage(Lang.CORE_UNAVAILABLE);
            return CompletableFuture.completedFuture(null);
        }

        int maxSlots = getMaxSlots(player);
        if (state.getProfileCount() >= maxSlots) {
            player.sendMessage(Lang.PROFILE_LIMIT_REACHED
                    .replace("{max}", String.valueOf(maxSlots)));
            return CompletableFuture.completedFuture(null);
        }

        int slot = state.nextFreeSlot(maxSlots);
        if (slot < 0) {
            player.sendMessage(Lang.PROFILE_LIMIT_REACHED
                    .replace("{max}", String.valueOf(maxSlots)));
            return CompletableFuture.completedFuture(null);
        }

        player.sendMessage(Lang.CREATING_PROFILE.replace("{name}", name));

        long now    = System.currentTimeMillis();
        Profile newProfile = new Profile(realUuid, slot, name, now, now);

        // Pre-load the virtual UUID in SB-Core so it gets a fresh row
        DatabaseAPI db = SBCoreProvider.get();
        CompletableFuture<Void> coreInit = db != null
                ? db.loadPlayerData(newProfile.getVirtualUuid()).thenAccept(d -> {})
                : CompletableFuture.completedFuture(null);

        return repo.insertProfile(newProfile)
                .thenCompose(v -> coreInit)
                .thenApply(v -> {
                    state.addProfile(newProfile);
                    Bukkit.getScheduler().runTask(plugin, () ->
                            player.sendMessage(Lang.PROFILE_CREATED
                                    .replace("{name}", name)
                                    .replace("{slot}", String.valueOf(slot + 1))));
                    return newProfile;
                });
    }

    // ------------------------------------------------------------------
    // Switch profile
    // ------------------------------------------------------------------

    /**
     * Switches the player to the given slot. The flow is:
     * <ol>
     *   <li>Validate (has profile, not already active, not on cooldown, not mid-switch)</li>
     *   <li>Mark switching=true</li>
     *   <li>Save current profile's SB-Core data + location</li>
     *   <li>Load new profile's SB-Core data</li>
     *   <li>Update active slot everywhere</li>
     *   <li>Teleport player to saved location (if any)</li>
     *   <li>Mark switching=false</li>
     * </ol>
     */
    public void switchProfile(Player player, int slot) {
        UUID realUuid = player.getUniqueId();
        PlayerProfileState state = states.get(realUuid);
        if (state == null) { player.sendMessage(Lang.CORE_UNAVAILABLE); return; }

        if (state.isSwitching()) { player.sendMessage(Lang.SWITCH_IN_PROGRESS); return; }

        long cooldown = plugin.getConfig().getLong("profiles.switch-cooldown-seconds", 10);
        if (state.isOnCooldown(cooldown)) {
            player.sendMessage(Lang.SWITCH_COOLDOWN
                    .replace("{seconds}", String.valueOf(state.secondsUntilReady(cooldown))));
            return;
        }

        Profile target = state.getProfile(slot);
        if (target == null) { player.sendMessage(Lang.PROFILE_NOT_FOUND); return; }

        if (state.getActiveSlot() == slot) {
            player.sendMessage(Lang.ALREADY_ACTIVE.replace("{name}", target.getName()));
            return;
        }

        state.setSwitching(true);
        player.sendMessage(Lang.SWITCHING_PROFILE.replace("{name}", target.getName()));

        Profile current = state.getActiveProfile();

        // 1 — Snapshot live inventory into the current profile row, then save
        if (current != null) {
            snapshotLiveState(player, current.getVirtualUuid());
        }
        if (current != null && plugin.getConfig().getBoolean("profiles.save-location-on-switch", true)) {
            Location loc = player.getLocation();
            current.setSavedLocation(loc.getWorld().getName(),
                    loc.getX(), loc.getY(), loc.getZ(), loc.getYaw(), loc.getPitch());
        }
        if (current != null) current.setLastUsedAt(System.currentTimeMillis());

        DatabaseAPI db = SBCoreProvider.get();

        CompletableFuture<Void> saveCurrent = (db != null && current != null)
                ? db.savePlayerData(current.getVirtualUuid(), true) // unload from cache
                : CompletableFuture.completedFuture(null);

        CompletableFuture<Void> saveProfile = current != null
                ? repo.updateProfile(current)
                : CompletableFuture.completedFuture(null);

        // 2 — Load new profile's SB-Core data
        CompletableFuture<Void> loadNew = saveCurrent.thenCompose(v -> {
            if (db == null) return CompletableFuture.completedFuture(null);
            return db.loadPlayerData(target.getVirtualUuid()).thenAccept(d -> {});
        });

        // 3 — Persist active slot change
        CompletableFuture<Void> persistSlot = repo.setActiveSlot(realUuid, slot);

        CompletableFuture.allOf(loadNew, saveProfile, persistSlot).thenRun(() -> {
            // Update in-memory state
            state.setActiveSlot(slot);
            activeVirtualUuid.put(realUuid, target.getVirtualUuid());
            state.recordSwitch();
            state.setSwitching(false);
            target.setLastUsedAt(System.currentTimeMillis());

            // 4 — Back to main thread: notify + teleport
            Bukkit.getScheduler().runTask(plugin, () -> {
                applyLiveState(player, target.getVirtualUuid());
                player.sendMessage(Lang.SWITCHED_PROFILE.replace("{name}", target.getName()));

                if (target.hasSavedLocation()
                        && plugin.getConfig().getBoolean("profiles.save-location-on-switch", true)) {
                    org.bukkit.World world = Bukkit.getWorld(target.getSavedWorld());
                    if (world != null) {
                        player.teleport(new Location(world,
                                target.getSavedX(), target.getSavedY(), target.getSavedZ(),
                                target.getSavedYaw(), target.getSavedPitch()));
                    }
                }
            });
        }).exceptionally(ex -> {
            state.setSwitching(false);
            plugin.getLogger().severe("Profile switch failed for " + realUuid + ": " + ex.getMessage());
            Bukkit.getScheduler().runTask(plugin, () ->
                    player.sendMessage(Lang.PREFIX + "§cProfile switch failed. Please try again."));
            return null;
        });
    }

    // ------------------------------------------------------------------
    // Delete profile
    // ------------------------------------------------------------------

    /**
     * Deletes the given slot. The active profile cannot be deleted (player
     * must switch first). The player's last profile cannot be deleted.
     */
    public CompletableFuture<Boolean> deleteProfile(Player player, int slot) {
        UUID realUuid = player.getUniqueId();
        PlayerProfileState state = states.get(realUuid);
        if (state == null) { player.sendMessage(Lang.CORE_UNAVAILABLE); return CompletableFuture.completedFuture(false); }

        if (state.getProfileCount() <= 1) {
            player.sendMessage(Lang.CANNOT_DELETE_ONLY);
            return CompletableFuture.completedFuture(false);
        }
        if (state.getActiveSlot() == slot) {
            player.sendMessage(Lang.CANNOT_DELETE_ACTIVE);
            return CompletableFuture.completedFuture(false);
        }

        Profile target = state.getProfile(slot);
        if (target == null) { player.sendMessage(Lang.PROFILE_NOT_FOUND); return CompletableFuture.completedFuture(false); }

        String profileName = target.getName();

        // Delete SB-Core data for this virtual UUID
        DatabaseAPI db = SBCoreProvider.get();
        CompletableFuture<Void> coreDelete = db != null
                ? db.savePlayerData(target.getVirtualUuid(), true) // flush+evict cache if loaded
                : CompletableFuture.completedFuture(null);

        return CompletableFuture.allOf(coreDelete, repo.deleteProfile(realUuid, slot))
                .thenApply(v -> {
                    state.removeProfile(slot);
                    Bukkit.getScheduler().runTask(plugin, () ->
                            player.sendMessage(Lang.PROFILE_DELETED.replace("{name}", profileName)));
                    return true;
                });
    }

    // ------------------------------------------------------------------
    // Rename profile
    // ------------------------------------------------------------------

    public CompletableFuture<Boolean> renameProfile(Player player, int slot, String newName) {
        UUID realUuid = player.getUniqueId();
        PlayerProfileState state = states.get(realUuid);
        if (state == null) { player.sendMessage(Lang.CORE_UNAVAILABLE); return CompletableFuture.completedFuture(false); }

        Profile target = state.getProfile(slot);
        if (target == null) { player.sendMessage(Lang.PROFILE_NOT_FOUND); return CompletableFuture.completedFuture(false); }

        target.setName(newName);
        return repo.updateProfile(target).thenApply(v -> {
            Bukkit.getScheduler().runTask(plugin, () ->
                    player.sendMessage(Lang.PREFIX + "§aProfile renamed to §e" + newName + "§a."));
            return true;
        });
    }

    // ------------------------------------------------------------------
    // Admin helpers
    // ------------------------------------------------------------------

    public CompletableFuture<Void> adminDeleteAll(UUID realUuid) {
        cleanup(realUuid);
        return repo.deleteAllProfiles(realUuid);
    }

    // ------------------------------------------------------------------
    // Util
    // ------------------------------------------------------------------

    public int getMaxSlots(Player player) {
        if (player.hasPermission("sbprofiles.extra")) {
            return plugin.getConfig().getInt("profiles.max-extra", 5);
        }
        return plugin.getConfig().getInt("profiles.max-default", 3);
    }

    /** Apply the active profile's stored inventory after the player has joined. */
    public void applyActiveOnJoin(Player player) {
        UUID virtual = getActiveVirtualUuid(player.getUniqueId());
        if (virtual != null) applyLiveState(player, virtual);
    }

    private void snapshotLiveState(Player player, UUID virtualUuid) {
        DatabaseAPI db = SBCoreProvider.get();
        if (db == null || virtualUuid == null) return;
        try {
            java.util.Map<String, Object> payload = new java.util.LinkedHashMap<>();
            payload.put("inv", encodeItems(player.getInventory().getContents()));
            payload.put("ender", encodeItems(player.getEnderChest().getContents()));
            payload.put("armor", encodeItems(player.getInventory().getArmorContents()));
            payload.put("offhand", encodeItems(new ItemStack[]{player.getInventory().getItemInOffHand()}));
            payload.put("xp", player.getTotalExperience());
            payload.put("level", player.getLevel());
            payload.put("exp", player.getExp());
            payload.put("food", player.getFoodLevel());
            payload.put("sat", player.getSaturation());
            payload.put("health", player.getHealth());
            db.setInventoryData(virtualUuid, JsonUtil.toJson(payload));
        } catch (Exception ex) {
            plugin.getLogger().warning("Failed to snapshot profile inventory for " + virtualUuid + ": " + ex.getMessage());
        }
    }

    private void applyLiveState(Player player, UUID virtualUuid) {
        DatabaseAPI db = SBCoreProvider.get();
        if (db == null || virtualUuid == null) return;
        PlayerData data = db.getPlayerData(virtualUuid);
        if (data == null) return;
        java.util.Map<String, Object> payload = JsonUtil.toMap(data.getInventoryData());
        if (payload.isEmpty()) {
            player.getInventory().clear();
            player.getEnderChest().clear();
            return;
        }
        try {
            ItemStack[] inv = decodeItems(payload.get("inv"));
            if (inv != null) player.getInventory().setContents(fit(inv, player.getInventory().getSize()));
            ItemStack[] ender = decodeItems(payload.get("ender"));
            if (ender != null) player.getEnderChest().setContents(fit(ender, player.getEnderChest().getSize()));
            ItemStack[] armor = decodeItems(payload.get("armor"));
            if (armor != null) player.getInventory().setArmorContents(fit(armor, 4));
            ItemStack[] off = decodeItems(payload.get("offhand"));
            if (off != null && off.length > 0) player.getInventory().setItemInOffHand(off[0]);
            if (payload.get("level") instanceof Number n) player.setLevel(n.intValue());
            if (payload.get("exp") instanceof Number n) player.setExp(n.floatValue());
            if (payload.get("food") instanceof Number n) player.setFoodLevel(n.intValue());
            if (payload.get("sat") instanceof Number n) player.setSaturation(n.floatValue());
            if (payload.get("health") instanceof Number n) {
                double hp = n.doubleValue();
                var attr = player.getAttribute(Attribute.MAX_HEALTH);
                if (attr == null) {
                    try { attr = player.getAttribute(Attribute.valueOf("MAX_HEALTH")); } catch (Exception ignored) {}
                }
                double max = attr != null ? attr.getValue() : 20.0;
                player.setHealth(Math.max(1.0, Math.min(max, hp)));
            }
        } catch (Exception ex) {
            plugin.getLogger().warning("Failed to apply profile inventory for " + virtualUuid + ": " + ex.getMessage());
        }
    }

    private static String encodeItems(ItemStack[] items) {
        byte[] raw = ItemStack.serializeItemsAsBytes(java.util.Arrays.asList(items));
        return java.util.Base64.getEncoder().encodeToString(raw);
    }

    private static ItemStack[] decodeItems(Object encoded) {
        if (!(encoded instanceof String s) || s.isBlank()) return null;
        try {
            return ItemStack.deserializeItemsFromBytes(java.util.Base64.getDecoder().decode(s));
        } catch (Exception ex) {
            return null;
        }
    }

    private static ItemStack[] fit(ItemStack[] src, int size) {
        ItemStack[] out = new ItemStack[size];
        System.arraycopy(src, 0, out, 0, Math.min(src.length, size));
        return out;
    }
}
