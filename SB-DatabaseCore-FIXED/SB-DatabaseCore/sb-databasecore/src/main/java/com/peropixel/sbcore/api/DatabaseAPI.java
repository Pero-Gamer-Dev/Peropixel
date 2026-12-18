package com.peropixel.sbcore.api;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Central API exposed by SB-DatabaseCore to every other Peropixel SkyBlock
 * plugin (SB-Islands, SB-Items, SB-Economy, SB-Skills, SB-Dungeons,
 * SB-Generators, ...).
 *
 * <h2>Obtaining the API</h2>
 * <pre>{@code
 * DatabaseAPI db = Bukkit.getServicesManager().load(DatabaseAPI.class);
 * if (db == null) {
 *     // SB-DatabaseCore is not installed / failed to enable
 * }
 * }</pre>
 *
 * Alternatively, if SB-DatabaseCore is a hard dependency, you can use the
 * static helper {@code SBDatabaseCore.getAPI()}.
 *
 * <h2>Threading</h2>
 * <ul>
 *   <li>Methods returning {@link CompletableFuture} perform their database
 *       work off the main server thread on SB-DatabaseCore's internal
 *       worker pool. Their completion callbacks (e.g. {@code thenAccept})
 *       also run on that pool unless you use the {@code *Async} variants
 *       with your own executor - re-schedule onto the main thread before
 *       touching other Bukkit API.</li>
 *   <li>The cached convenience accessors (coins, island id, skills/inventory
 *       JSON) operate purely on in-memory data and are fast, but they fire
 *       Bukkit events synchronously, so they must be called from the main
 *       server thread.</li>
 *   <li>{@link #getPlayerData(UUID)} itself is a plain map lookup and is
 *       safe to call from any thread, but mutating the returned
 *       {@link PlayerData} object directly does <b>not</b> fire
 *       {@link com.peropixel.sbcore.api.events.PlayerDataUpdateEvent}.</li>
 * </ul>
 */
public interface DatabaseAPI {

    // ------------------------------------------------------------------
    // Player data lifecycle
    // ------------------------------------------------------------------

    /**
     * Returns the cached data for the given player, or {@code null} if it
     * is not currently loaded (e.g. the player is offline and has not been
     * explicitly loaded via {@link #loadPlayerData(UUID)}).
     */
    PlayerData getPlayerData(UUID uuid);

    /**
     * @return {@code true} if this player's data is currently in the cache.
     */
    boolean isLoaded(UUID uuid);

    /**
     * Loads a player's data from the database into the cache and returns
     * it. If a record already exists for this player, it is returned as-is.
     * If no record exists, a fresh default record is created, inserted and
     * returned.
     *
     * <p>If the data is already cached, the returned future completes
     * immediately with the cached instance - this method is safe to call
     * repeatedly.</p>
     */
    CompletableFuture<PlayerData> loadPlayerData(UUID uuid);

    /**
     * Persists the given player's cached data to the database. Does
     * nothing (and completes immediately) if the player's data is not
     * cached.
     */
    CompletableFuture<Void> savePlayerData(UUID uuid);

    /**
     * Persists the given player's cached data to the database, optionally
     * removing it from the cache afterwards (e.g. on logout).
     */
    CompletableFuture<Void> savePlayerData(UUID uuid, boolean unloadAfter);

    /**
     * Removes a player's data from the cache <b>without</b> saving it.
     * Any unsaved changes are lost. Use with care - prefer
     * {@link #savePlayerData(UUID, boolean)} with {@code unloadAfter = true}.
     */
    void unloadPlayerData(UUID uuid);

    /**
     * Saves every cached player record that has unsaved changes.
     * Used by the auto-save task and on plugin shutdown.
     *
     * @return a future completing with the number of records saved
     */
    CompletableFuture<Integer> saveAllPlayers();

    // ------------------------------------------------------------------
    // Player data convenience accessors
    // (operate on cached data, fire PlayerDataUpdateEvent, main thread only)
    // ------------------------------------------------------------------

    /**
     * @return the player's cached coin balance, or {@code 0.0} if their
     * data is not loaded.
     */
    double getCoins(UUID uuid);

    /**
     * Sets the player's coin balance.
     *
     * @throws IllegalStateException if the player's data is not loaded
     */
    void setCoins(UUID uuid, double amount);

    /**
     * Adds (or subtracts, if negative) coins and returns the new balance.
     *
     * @throws IllegalStateException if the player's data is not loaded
     */
    double addCoins(UUID uuid, double amount);

    /**
     * Attempts to remove coins from the player's balance.
     *
     * @return {@code true} if the player had enough coins and the balance
     * was reduced; {@code false} if they had insufficient funds (no change
     * is made in that case)
     * @throws IllegalStateException if the player's data is not loaded
     */
    boolean removeCoins(UUID uuid, double amount);

    /**
     * @return the island ID the player is associated with, or {@code null}
     * if they don't have one (or their data is not loaded).
     */
    Integer getIslandId(UUID uuid);

    /**
     * @throws IllegalStateException if the player's data is not loaded
     */
    void setIslandId(UUID uuid, Integer islandId);

    /**
     * @return the player's raw {@code skills_data} JSON, or {@code "{}"}
     * if their data is not loaded.
     */
    String getSkillsData(UUID uuid);

    /**
     * @throws IllegalStateException if the player's data is not loaded
     */
    void setSkillsData(UUID uuid, String json);

    /**
     * @return the player's raw {@code inventory_data} JSON, or {@code "{}"}
     * if their data is not loaded.
     */
    String getInventoryData(UUID uuid);

    /**
     * @throws IllegalStateException if the player's data is not loaded
     */
    void setInventoryData(UUID uuid, String json);

    // ------------------------------------------------------------------
    // Island data
    // ------------------------------------------------------------------

    /**
     * Returns cached island data, or {@code null} if it is not currently
     * cached.
     */
    IslandData getIslandData(int islandId);

    /**
     * Loads an island from the database into the cache.
     *
     * @return a future completing with the island, or
     * {@link Optional#empty()} if no island with that ID exists
     */
    CompletableFuture<Optional<IslandData>> loadIslandData(int islandId);

    /**
     * Looks up the island owned by the given player, checking the cache
     * first and falling back to the database.
     *
     * @return a future completing with the island, or
     * {@link Optional#empty()} if the player doesn't own one
     */
    CompletableFuture<Optional<IslandData>> getIslandByOwner(UUID ownerUuid);

    /**
     * Creates and persists a brand-new island owned by the given player,
     * starting at level 1.
     *
     * @param ownerUuid   the new island's owner
     * @param defaultSize the initial island size (in blocks)
     * @return a future completing with the newly created island
     */
    CompletableFuture<IslandData> createIsland(UUID ownerUuid, int defaultSize);

    /**
     * Persists changes made to an {@link IslandData} object (members,
     * level, size) to the database.
     */
    CompletableFuture<Void> saveIslandData(IslandData island);

    /**
     * Permanently deletes an island and removes it from the cache.
     *
     * @return a future completing with {@code true} if a row was deleted
     */
    CompletableFuture<Boolean> deleteIsland(int islandId);

    /**
     * Loads the top islands ordered by level (descending), then size
     * (descending) as a tie-breaker. Results are also placed in the island
     * cache.
     *
     * @param limit maximum number of islands to return (capped at 100)
     * @return a future completing with the results, most-progressed first
     */
    CompletableFuture<List<IslandData>> getTopIslands(int limit);

    // ------------------------------------------------------------------
    // Misc
    // ------------------------------------------------------------------

    /**
     * @return {@code true} if the underlying MySQL connection pool is open
     * and healthy.
     */
    boolean isDatabaseConnected();
}
