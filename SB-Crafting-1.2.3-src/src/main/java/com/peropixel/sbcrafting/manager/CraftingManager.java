package com.peropixel.sbcrafting.manager;

import com.peropixel.sbcrafting.SBCrafting;
import com.peropixel.sbcrafting.api.CraftingAPI;
import com.peropixel.sbcrafting.engine.RecipeEngine;
import com.peropixel.sbcrafting.model.*;
import com.peropixel.sbcrafting.util.Lang;
import com.peropixel.sbeconomy.api.EconomyProvider;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitTask;

import java.util.*;
import java.util.concurrent.*;

public class CraftingManager implements CraftingAPI {

    private final SBCrafting plugin;
    private final RecipeEngine engine;
    private final Map<UUID, PlayerCraftingProfile> profiles  = new ConcurrentHashMap<>();
    private final Map<String, CraftingStation>     byLoc     = new ConcurrentHashMap<>();
    private final Map<UUID, List<CraftingStation>> byOwner   = new ConcurrentHashMap<>();
    private final Map<UUID, UUID> owners = new ConcurrentHashMap<>();   // crafting profile id -> online player
    private BukkitTask queueTask;

    public CraftingManager(SBCrafting plugin) {
        this.plugin = plugin;
        this.engine = new RecipeEngine(plugin);
    }

    public void start() {
        plugin.getRepository().loadAllStations().thenAccept(list -> list.forEach(s -> {
            byLoc.put(s.locationKey(), s);
            byOwner.computeIfAbsent(s.getOwnerUuid(), k -> new ArrayList<>()).add(s);
        }));
        int tick = plugin.getConfig().getInt("crafting.queue-process-interval-ticks", 20);
        queueTask = Bukkit.getScheduler().runTaskTimer(plugin, this::processQueues, tick, tick);
        plugin.getLogger().info("Crafting queue processor started.");
    }

    public void stop() {
        if (queueTask != null) queueTask.cancel();
        profiles.values().forEach(p -> plugin.getRepository().saveProfile(p).join());
    }

    // --- Profile ---
    public CompletableFuture<PlayerCraftingProfile> loadProfile(UUID pid) {
        if (profiles.containsKey(pid)) return CompletableFuture.completedFuture(profiles.get(pid));
        return plugin.getRepository().loadProfile(pid).thenCompose(profile ->
            plugin.getRepository().loadQueue(pid).thenApply(queue -> {
                queue.forEach(profile::addToQueue);
                profiles.put(pid, profile);
                return profile;
            }));
    }

    /** Remembers which online player owns a profile (the profile id can be a virtual SB-Profiles UUID). */
    public RecipeEngine getEngine() { return engine; }

    public void bindOwner(UUID profileId, UUID playerId) { owners.put(profileId, playerId); }

    public void unloadProfile(UUID pid) {
        owners.remove(pid);
        PlayerCraftingProfile p = profiles.remove(pid);
        if (p != null) plugin.getRepository().saveProfile(p);
    }

    public PlayerCraftingProfile getProfile(UUID pid) { return profiles.get(pid); }

    // --- CraftingAPI: Unlock ---
    @Override public boolean unlockRecipe(Player player, String recipeId) {
        UUID pid = res(player); PlayerCraftingProfile profile = profiles.get(pid);
        if (profile == null) return false;
        if (profile.hasUnlocked(recipeId)) { player.sendMessage(Lang.PREFIX + "§7Already known."); return false; }
        Optional<CraftingRecipe> opt = plugin.getRecipeRegistry().get(recipeId);
        if (opt.isEmpty()) { player.sendMessage(Lang.RECIPE_NOT_FOUND.replace("{id}", recipeId)); return false; }
        if (!engine.meetsRequirements(player, opt.get(), profile)) {
            player.sendMessage(Lang.REQUIREMENTS_NOT_MET.replace("{name}", opt.get().getDisplayName())); return false; }
        profile.unlock(recipeId);
        plugin.getRepository().saveProfile(profile);
        player.sendMessage(Lang.RECIPE_UNLOCKED.replace("{name}", opt.get().getDisplayName()));
        return true;
    }

    @Override public void forceUnlock(UUID pid, String recipeId) {
        PlayerCraftingProfile p = profiles.get(pid);
        if (p != null) { p.unlock(recipeId); plugin.getRepository().saveProfile(p); }
    }

    // --- CraftingAPI: Instant craft ---
    @Override public CraftResult craftItem(Player player, String recipeId) {
        UUID pid = res(player); PlayerCraftingProfile profile = profiles.get(pid);
        if (profile == null) return CraftResult.failure();
        Optional<CraftingRecipe> opt = plugin.getRecipeRegistry().get(recipeId);
        if (opt.isEmpty()) { player.sendMessage(Lang.RECIPE_NOT_FOUND.replace("{id}", recipeId)); return CraftResult.failure(); }
        CraftingRecipe recipe = opt.get();
        if (!ensureAccess(player, recipe, profile)) return CraftResult.failure();
        if (!engine.hasIngredients(player, recipe)) {
            player.sendMessage(Lang.NO_INGREDIENTS); return CraftResult.failure(); }
        CraftingStation station = nearbyStation(player, recipe);
        if (recipe.requiresStation() && station == null) {
            player.sendMessage(Lang.STATION_REQUIRED.replace("{station}", recipe.getStationRequired())); return CraftResult.failure(); }
        engine.consumeIngredients(player, recipe);
        CraftResult result = engine.resolveOutcome(recipe, profile, player);
        handleResult(player, recipe, profile, result);
        return result;
    }

    /**
     * Unlocked recipes pass. Locked ones unlock themselves when the player already meets the requirements
     * (skill level); otherwise the player is told what is missing.
     */
    private boolean ensureAccess(Player player, CraftingRecipe recipe, PlayerCraftingProfile profile) {
        if (player.hasPermission("sbcrafting.bypass.unlock") || profile.hasUnlocked(recipe.getRecipeId())) return true;
        if (engine.canAccess(player, recipe, profile)) {
            profile.unlock(recipe.getRecipeId());
            plugin.getRepository().saveProfile(profile);
            return true;
        }
        if (recipe.isBlueprint()) player.sendMessage(Lang.RECIPE_NOT_UNLOCKED.replace("{name}", recipe.getDisplayName()));
        else player.sendMessage(Lang.REQUIREMENTS_NOT_MET.replace("{name}", recipe.getDisplayName())
            + (recipe.getSkillRequired() != null ? " §7(" + recipe.getSkillRequired() + " level " + recipe.getSkillLevelRequired() + ")" : ""));
        return false;
    }

    // --- CraftingAPI: Queue ---
    @Override public boolean queueCrafting(Player player, String recipeId, int amount) {
        UUID pid = res(player); PlayerCraftingProfile profile = profiles.get(pid);
        if (profile == null) return false;
        amount = Math.max(1, amount);
        int max = plugin.getConfig().getInt("crafting.max-queue-size", 10);
        if (profile.getQueueSize() >= max) { player.sendMessage(Lang.QUEUE_FULL.replace("{max}", String.valueOf(max))); return false; }
        Optional<CraftingRecipe> opt = plugin.getRecipeRegistry().get(recipeId);
        if (opt.isEmpty()) { player.sendMessage(Lang.RECIPE_NOT_FOUND.replace("{id}", recipeId)); return false; }
        CraftingRecipe recipe = opt.get();
        if (!ensureAccess(player, recipe, profile)) return false;
        CraftingStation station = nearbyStation(player, recipe);
        if (recipe.requiresStation() && station == null) {
            player.sendMessage(Lang.STATION_REQUIRED.replace("{station}", recipe.getStationRequired())); return false; }
        // Queued crafts are paid for up-front (they used to be free) and refunded if cancelled.
        if (!engine.hasIngredients(player, recipe, amount)) { player.sendMessage(Lang.NO_INGREDIENTS); return false; }
        engine.consumeIngredients(player, recipe, amount);
        int ms = engine.computeCraftTimeMs(player, recipe, profile, station);
        QueueEntry e = new QueueEntry(UUID.randomUUID().toString(), pid, recipeId, amount, ms);
        profile.addToQueue(e);
        plugin.getRepository().saveQueueEntry(e);
        player.sendMessage(Lang.QUEUE_ADDED.replace("{amount}", String.valueOf(amount)).replace("{name}", recipe.getDisplayName()));
        return true;
    }

    /** Cancels a queue entry and gives back the ingredients of every batch that has not finished. */
    public void cancelQueueEntry(Player player, QueueEntry e) {
        PlayerCraftingProfile profile = profiles.get(e.getProfileId());
        if (profile != null) profile.removeFromQueue(e.getQueueId());
        plugin.getRepository().deleteQueueEntry(e.getQueueId());
        int remaining = e.getAmountRemaining();
        Optional<CraftingRecipe> opt = plugin.getRecipeRegistry().get(e.getRecipeId());
        if (remaining <= 0 || opt.isEmpty() || player == null) return;
        for (Map.Entry<org.bukkit.Material, Integer> ing : opt.get().getIngredients().entrySet()) {
            int left = ing.getValue() * remaining;
            while (left > 0) {
                int n = Math.min(left, ing.getKey().getMaxStackSize());
                ItemStack back = new ItemStack(ing.getKey(), n);
                player.getInventory().addItem(back).values()
                    .forEach(rest -> player.getWorld().dropItemNaturally(player.getLocation(), rest));
                left -= n;
            }
        }
    }

    // --- Queue processor ---
    private void processQueues() {
        for (PlayerCraftingProfile profile : profiles.values()) {
            if (profile.getQueue().isEmpty()) continue;
            for (QueueEntry entry : List.copyOf(profile.getQueue())) {
                if (entry.getStatus() == QueueEntry.Status.DONE || entry.getStatus() == QueueEntry.Status.FAILED) {
                    profile.removeFromQueue(entry.getQueueId());
                    plugin.getRepository().deleteQueueEntry(entry.getQueueId());
                    continue;
                }
                Optional<CraftingRecipe> opt = plugin.getRecipeRegistry().get(entry.getRecipeId());
                if (opt.isEmpty()) { entry.setStatus(QueueEntry.Status.FAILED); continue; }
                CraftingRecipe recipe = opt.get();
                if (entry.getStatus() == QueueEntry.Status.PENDING) { entry.startBatch(); plugin.getRepository().saveQueueEntry(entry); }
                if (entry.isBatchComplete()) {
                    Player player = Bukkit.getPlayer(owners.getOrDefault(profile.getProfileId(), profile.getProfileId()));
                    if (player == null) break;             // owner offline: finish the batch when they are back
                    CraftResult result = engine.resolveOutcome(recipe, profile, player);
                    handleResult(player, recipe, profile, result);
                    entry.completeBatch();
                    plugin.getRepository().saveQueueEntry(entry);
                    if (entry.getStatus() == QueueEntry.Status.DONE) {
                        profile.removeFromQueue(entry.getQueueId());
                        plugin.getRepository().deleteQueueEntry(entry.getQueueId());
                    }
                }
                break;
            }
        }
    }

    private void handleResult(Player player, CraftingRecipe recipe, PlayerCraftingProfile profile, CraftResult result) {
        if (result.getMessage() != null) player.sendMessage(Lang.PREFIX + result.getMessage());
        if (result.hasResult()) {
            ItemStack output = result.getOutcome() == CraftResult.Outcome.MUTATION
                ? new ItemStack(result.getResultMaterial(), result.getResultAmount())
                : plugin.getResultFactory().create(recipe, result.getResultAmount());
            if (player.getInventory().firstEmpty() == -1) {
                player.sendMessage(Lang.INVENTORY_FULL);
                player.getWorld().dropItemNaturally(player.getLocation(), output);
            } else {
                player.getInventory().addItem(output);
                if (result.getMessage() == null)
                    player.sendMessage(Lang.CRAFTING_DONE.replace("{amount}", String.valueOf(result.getResultAmount())).replace("{name}", recipe.getDisplayName()));
            }
            if (profile.isAutoCraftEnabled() && EconomyProvider.isAvailable()) {
                double coins = recipe.getBaseCoinValue() * result.getResultAmount() * plugin.getConfig().getDouble("crafting.auto-sell-fraction", 0.90);
                EconomyProvider.get().depositAsync(player.getUniqueId(), coins, "Crafting auto-sell: " + recipe.getDisplayName(), null);
            }
        }
        profile.incrementCraftCount(recipe.getRecipeId());
        List<Integer> thresholds = plugin.getConfig().getIntegerList("crafting.mastery.thresholds");
        if (thresholds.isEmpty()) thresholds = List.of(10, 50, 150, 400, 1000);
        if (profile.recalculateMastery(recipe.getRecipeId(), thresholds))
            player.sendMessage(Lang.MASTERY_UP.replace("{name}", recipe.getDisplayName()).replace("{level}", String.valueOf(profile.getMasteryLevel(recipe.getRecipeId()))));
        plugin.getRepository().saveProfile(profile);
    }

    // --- Stations ---
    @Override public CraftingStation placeStation(UUID owner, StationType type, Location loc) {
        CraftingStation s = CraftingStation.create(owner, type, loc);
        byLoc.put(s.locationKey(), s); byOwner.computeIfAbsent(owner, k -> new ArrayList<>()).add(s);
        plugin.getRepository().saveStation(s); return s;
    }
    @Override public void removeStation(String key) {
        CraftingStation s = byLoc.remove(key);
        if (s != null) { List<CraftingStation> l = byOwner.get(s.getOwnerUuid()); if (l != null) l.removeIf(x -> x.getStationId().equals(s.getStationId())); plugin.getRepository().deleteStation(s.getStationId()); }
    }
    @Override public Optional<CraftingStation> getStationAt(Location loc) {
        String key = loc.getWorld().getName()+":"+loc.getBlockX()+":"+loc.getBlockY()+":"+loc.getBlockZ();
        return Optional.ofNullable(byLoc.get(key));
    }
    @Override public boolean upgradeStation(String key) {
        CraftingStation s = byLoc.get(key); if (s == null) return false;
        int max = plugin.getConfig().getInt("crafting.stations."+s.getType().getConfigKey()+".max-level", 5);
        if (s.getLevel() >= max) return false; s.upgrade(); plugin.getRepository().saveStation(s); return true;
    }
    @Override public void setAutoCraft(UUID pid, boolean enabled) {
        PlayerCraftingProfile p = profiles.get(pid);
        if (p != null) { p.setAutoCraftEnabled(enabled); plugin.getRepository().saveProfile(p); }
    }

    public RecipeEngine getEngine() { return engine; }

    private UUID res(Player p) {
        try { var api = Bukkit.getServicesManager().load(com.peropixel.sbprofiles.api.ProfilesAPI.class); if (api != null) { UUID v = api.getActiveVirtualUuid(p.getUniqueId()); if (v != null) return v; } } catch (Exception ignored) {}
        return p.getUniqueId();
    }
    private CraftingStation nearbyStation(Player p, CraftingRecipe r) {
        if (!r.requiresStation()) return null;
        Location loc = p.getLocation();
        for (int dx=-5;dx<=5;dx++) for (int dy=-2;dy<=2;dy++) for (int dz=-5;dz<=5;dz++) {
            Optional<CraftingStation> s = getStationAt(loc.clone().add(dx,dy,dz));
            if (s.isPresent() && s.get().getType().name().equalsIgnoreCase(r.getStationRequired())) return s.get();
        }
        return null;
    }

    @Override
    public void registerRecipe(com.peropixel.sbcrafting.model.CraftingRecipe recipe) {
        plugin.getRecipeRegistry().register(recipe);
    }
}