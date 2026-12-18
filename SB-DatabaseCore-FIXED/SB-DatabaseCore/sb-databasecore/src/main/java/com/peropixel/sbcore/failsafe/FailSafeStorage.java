package com.peropixel.sbcore.failsafe;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.peropixel.sbcore.SBDatabaseCore;
import com.peropixel.sbcore.api.IslandData;
import com.peropixel.sbcore.api.PlayerData;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

/**
 * Local disk fallback used when MySQL is completely unreachable (connection
 * pool exhausted, server down, network partition, etc.) and
 * {@link com.peropixel.sbcore.database.QueryExecutor} has exhausted all
 * retry attempts.
 *
 * <h2>On save failure</h2>
 * The record is serialized to a JSON file under
 * {@code plugins/SB-DatabaseCore/failsafe/players/<uuid>.json} (or
 * {@code .../islands/<id>.json}). The in-memory record is <b>not</b> marked
 * clean, so the next auto-save cycle will retry the database write
 * automatically. {@link FailSafeRecoveryTask} also periodically retries
 * these files directly, which matters for players who have already
 * disconnected (and so are no longer covered by auto-save).
 *
 * <h2>On load failure</h2>
 * If a fail-safe file exists for the requested player, it is used as a
 * best-effort substitute so the player isn't reset to defaults. The
 * returned record is marked dirty so it gets written back to the database
 * as soon as it's reachable again.
 *
 * <h2>File lifecycle</h2>
 * Once a record saves successfully to MySQL, its fail-safe file is deleted.
 */
public class FailSafeStorage {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String EXTENSION = ".json";

    private final SBDatabaseCore plugin;
    private final Path playersDir;
    private final Path islandsDir;

    public FailSafeStorage(SBDatabaseCore plugin) {
        this.plugin = plugin;
        Path base = plugin.getDataFolder().toPath().resolve("failsafe");
        this.playersDir = base.resolve("players");
        this.islandsDir = base.resolve("islands");

        try {
            Files.createDirectories(playersDir);
            Files.createDirectories(islandsDir);
        } catch (IOException ex) {
            plugin.getLogger().severe("Could not create fail-safe storage directories: " + ex.getMessage());
        }
    }

    // ------------------------------------------------------------------
    // Players
    // ------------------------------------------------------------------

    public synchronized void savePlayer(PlayerData data) {
        PlayerRecord record = new PlayerRecord();
        record.uuid = data.getUuid().toString();
        record.coins = data.getCoins();
        record.islandId = data.getIslandId();
        record.skillsData = data.getSkillsData();
        record.inventoryData = data.getInventoryData();
        record.savedAt = System.currentTimeMillis();

        write(playersDir.resolve(data.getUuid() + EXTENSION), record);
    }

    public synchronized PlayerData loadPlayer(UUID uuid) {
        PlayerRecord record = read(playersDir.resolve(uuid + EXTENSION), PlayerRecord.class);
        if (record == null) {
            return null;
        }
        return new PlayerData(uuid, record.coins, record.islandId, record.skillsData, record.inventoryData);
    }

    public synchronized void deletePlayer(UUID uuid) {
        delete(playersDir.resolve(uuid + EXTENSION));
    }

    /**
     * @return UUIDs of all players with a pending fail-safe file.
     */
    public List<UUID> listPendingPlayers() {
        List<UUID> result = new ArrayList<>();
        for (String name : listFileNames(playersDir)) {
            try {
                result.add(UUID.fromString(name));
            } catch (IllegalArgumentException ignored) {
                plugin.getLogger().warning("Ignoring fail-safe file with invalid player UUID name: " + name);
            }
        }
        return result;
    }

    // ------------------------------------------------------------------
    // Islands
    // ------------------------------------------------------------------

    public synchronized void saveIsland(IslandData island) {
        IslandRecord record = new IslandRecord();
        record.id = island.getId();
        record.ownerUuid = island.getOwnerUuid().toString();
        record.members = new ArrayList<>();
        for (UUID member : island.getMembers()) {
            record.members.add(member.toString());
        }
        record.level = island.getLevel();
        record.size = island.getSize();
        record.extraData = island.getExtraData();
        record.savedAt = System.currentTimeMillis();

        write(islandsDir.resolve(island.getId() + EXTENSION), record);
    }

    public synchronized IslandData loadIsland(int id) {
        IslandRecord record = read(islandsDir.resolve(id + EXTENSION), IslandRecord.class);
        if (record == null) {
            return null;
        }

        List<UUID> members = new ArrayList<>();
        for (String member : record.members) {
            try {
                members.add(UUID.fromString(member));
            } catch (IllegalArgumentException ignored) {
                plugin.getLogger().warning("Ignoring invalid member UUID '" + member + "' in fail-safe island file " + id);
            }
        }

        return new IslandData(record.id, UUID.fromString(record.ownerUuid), members, record.level, record.size, record.extraData);
    }

    public synchronized void deleteIsland(int id) {
        delete(islandsDir.resolve(id + EXTENSION));
    }

    /**
     * @return island IDs with a pending fail-safe file.
     */
    public List<Integer> listPendingIslands() {
        List<Integer> result = new ArrayList<>();
        for (String name : listFileNames(islandsDir)) {
            try {
                result.add(Integer.parseInt(name));
            } catch (NumberFormatException ignored) {
                plugin.getLogger().warning("Ignoring fail-safe file with invalid island id name: " + name);
            }
        }
        return result;
    }

    // ------------------------------------------------------------------
    // Shared helpers
    // ------------------------------------------------------------------

    private void write(Path file, Object record) {
        try {
            Files.writeString(file, GSON.toJson(record), StandardCharsets.UTF_8);
        } catch (IOException ex) {
            plugin.getLogger().severe("Failed to write fail-safe file " + file + ": " + ex.getMessage());
        }
    }

    private <T> T read(Path file, Class<T> type) {
        if (!Files.exists(file)) {
            return null;
        }
        try {
            String json = Files.readString(file, StandardCharsets.UTF_8);
            return GSON.fromJson(json, type);
        } catch (Exception ex) {
            plugin.getLogger().severe("Failed to read fail-safe file " + file + ": " + ex.getMessage());
            return null;
        }
    }

    private void delete(Path file) {
        try {
            Files.deleteIfExists(file);
        } catch (IOException ex) {
            plugin.getLogger().warning("Failed to delete fail-safe file " + file + ": " + ex.getMessage());
        }
    }

    private List<String> listFileNames(Path dir) {
        List<String> names = new ArrayList<>();
        if (!Files.isDirectory(dir)) {
            return names;
        }
        try (Stream<Path> stream = Files.list(dir)) {
            stream.filter(p -> p.toString().endsWith(EXTENSION))
                    .forEach(p -> {
                        String fileName = p.getFileName().toString();
                        names.add(fileName.substring(0, fileName.length() - EXTENSION.length()));
                    });
        } catch (IOException ex) {
            plugin.getLogger().severe("Failed to list fail-safe directory " + dir + ": " + ex.getMessage());
        }
        return names;
    }

    // ------------------------------------------------------------------
    // DTOs (plain fields for trivial Gson (de)serialization)
    // ------------------------------------------------------------------

    private static class PlayerRecord {
        String uuid;
        double coins;
        Integer islandId;
        String skillsData;
        String inventoryData;
        long savedAt;
    }

    private static class IslandRecord {
        int id;
        String ownerUuid;
        List<String> members;
        int level;
        int size;
        String extraData;
        long savedAt;
    }
}
