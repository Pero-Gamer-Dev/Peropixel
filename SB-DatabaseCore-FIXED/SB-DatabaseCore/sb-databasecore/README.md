# SB-DatabaseCore

The central data manager for the Peropixel SkyBlock plugin network (Paper
1.21.x). Every other plugin (SB-Islands, SB-Items, SB-Economy, SB-Skills,
SB-Dungeons, SB-Generators, ...) depends on this plugin for player/island
persistence.

## Features

- **MySQL connection pooling** via HikariCP (shaded, no extra server setup
  needed)
- **Fully async database access** - nothing touches the main thread
- **Automatic retries + local disk fail-safe** - transient MySQL errors are
  retried automatically; if the database is completely unreachable, data is
  written to disk and resynced once it's back (see
  [Fail-safe & retry system](#fail-safe--retry-system))
- **Thread-safe, validated data model** - `PlayerData`/`IslandData` use
  internal locking for compound updates (e.g. `addCoins`) and reject
  invalid values (see [Thread-safety & validation](#thread-safety--validation))
- **In-memory cache** of online players' data, plus a cache for recently
  accessed islands, with automatic pruning to prevent leaks
- **Auto-save**: every N minutes (configurable), on player quit, and on
  server shutdown
- **Public API** registered with Bukkit's `ServicesManager`, with a
  one-class `SBCoreProvider` for dependent plugins
- **Event system**: `PlayerDataLoadEvent`, `PlayerDataSaveEvent`,
  `PlayerDataUpdateEvent`

## Project layout

```
com.peropixel.sbcore
 ├── SBDatabaseCore.java          - main plugin class
 ├── api/
 │    ├── DatabaseAPI.java        - public interface for other plugins
 │    ├── SBCoreProvider.java     - one-class API lookup for dependent plugins
 │    ├── PlayerData.java         - cached player record (thread-safe, validated)
 │    ├── IslandData.java         - cached island record (thread-safe, validated)
 │    ├── JsonUtil.java           - Gson helper for skills_data/inventory_data
 │    └── events/
 │         ├── PlayerDataLoadEvent.java
 │         ├── PlayerDataSaveEvent.java
 │         └── PlayerDataUpdateEvent.java
 ├── database/
 │    ├── MySQLManager.java       - HikariCP pool + schema creation
 │    ├── QueryExecutor.java      - all async SQL, with retry + fail-safe
 │    ├── DatabaseUnavailableException.java
 │    └── DatabaseAPIImpl.java    - DatabaseAPI implementation
 ├── cache/
 │    ├── PlayerCache.java
 │    └── IslandCache.java
 ├── failsafe/
 │    ├── FailSafeStorage.java    - local disk fallback when MySQL is down
 │    └── FailSafeRecoveryTask.java - periodically resyncs fail-safe files
 ├── util/
 │    └── DataValidator.java      - sanitizes values loaded from the database
 ├── listener/
 │    └── PlayerConnectionListener.java  - load on pre-login, save on quit
 └── task/
      └── AutoSaveTask.java       - periodic save + offline cache pruning
```

## Building

Requires JDK 21 and an internet connection (Maven needs to download Paper
API, HikariCP, MySQL Connector/J and Gson):

```bash
mvn clean package
```

The shaded jar is produced at
`target/SB-DatabaseCore-1.0.0.jar`. Drop it into your server's `plugins/`
folder. On first run it will generate `plugins/SB-DatabaseCore/config.yml`.

> If you need a different Paper version, change the `paper-api` version in
> `pom.xml` (e.g. `1.21.4-R0.1-SNAPSHOT` -> `1.21.1-R0.1-SNAPSHOT`).

## Configuration

`config.yml`:

```yaml
mysql:
  host: "127.0.0.1"
  port: 3306
  database: "sbcore"
  username: "root"
  password: "password"
  useSSL: false
  parameters: "useUnicode=true&characterEncoding=utf8&autoReconnect=true&serverTimezone=UTC"
  pool:
    maximum-pool-size: 10
    minimum-idle: 2
    connection-timeout-ms: 30000
    idle-timeout-ms: 600000
    max-lifetime-ms: 1800000
    pool-name: "SBCore-Pool"

async-pool-size: 4

retry:
  max-attempts: 3
  delay-ms: 1000

failsafe:
  enabled: true
  recovery-interval-minutes: 2

auto-save:
  interval-minutes: 5

cache:
  unload-delay-seconds: 0

debug: false
```

## Fail-safe & retry system

Every database operation (load, save, create, delete) goes through a retry
wrapper:

1. The operation is attempted up to `retry.max-attempts` times, pausing
   `retry.delay-ms` between attempts. This absorbs brief MySQL restarts or
   network blips with no visible impact.
2. If every attempt fails:
   - **Saving a player/island**: the record is written as JSON to
     `plugins/SB-DatabaseCore/failsafe/players/<uuid>.json` (or
     `failsafe/islands/<id>.json`) and is **not** marked clean. While the
     player is online, the next auto-save cycle will simply retry the
     database write. `FailSafeRecoveryTask` additionally scans these files
     every `failsafe.recovery-interval-minutes` and retries them directly -
     this is what covers players who have already logged off. As soon as a
     write succeeds, its fail-safe file is deleted automatically.
   - **Loading a player**: if a fail-safe file exists for that player (from
     a previous failed save), it's used instead of empty defaults, and is
     marked dirty so it gets written back once MySQL is reachable again. If
     no fail-safe file exists, the player gets fresh defaults and a SEVERE
     log line is printed - **server owners should treat this as a signal to
     investigate the database before letting that player progress**.
   - **Creating/loading/deleting an island**: retried the same way, but
     island creation has no disk fallback (a new auto-increment ID can't be
     reserved offline) - it simply fails and returns `null`/empty.

Setting `failsafe.enabled: false` disables the disk fallback entirely:
operations still retry, but a save that fails after all retries is just
logged at SEVERE and the change is lost. `recovery-interval-minutes: 0`
disables the periodic recovery task (fail-safe files are then only retried
the next time that player's data is saved while online).

## Thread-safety & validation

`PlayerData` and `IslandData` are designed to be mutated concurrently by
multiple plugins/threads without lost updates or corrupted state:

- All reads/writes of `coins`, `islandId`, `skillsData` and `inventoryData`
  are synchronized on a private lock.
- `addCoins(amount)` and `removeCoins(amount)` are atomic compound
  operations (read-modify-write under the same lock) - safe to call
  concurrently from SB-Economy, SB-Dungeons, SB-Generators, etc. at once
  without losing updates.
- Setters validate their input and throw `IllegalArgumentException` for
  `NaN`/infinite values, negative balances, or non-positive IDs/levels/sizes
  - a bug in a dependent plugin fails loudly instead of silently writing bad
    data.

Data **loaded from MySQL** goes through `DataValidator` first, since
existing bad rows (manual edits, old bugs, partial writes) can't simply be
rejected - they're sanitized instead (negative/`NaN` coins -> `0`, invalid
`island_id` -> `null`, malformed `skills_data`/`inventory_data` -> `{}`,
island `level` < 1 -> `1`, island `size` <= 0 -> `100`), each logged with a
warning so it can be investigated.

## Database schema

Tables are created automatically on first start.

```sql
CREATE TABLE players (
  uuid           VARCHAR(36)  PRIMARY KEY,
  coins          DOUBLE       NOT NULL DEFAULT 0,
  island_id      INT          NULL,
  skills_data    LONGTEXT     NOT NULL DEFAULT '{}',
  inventory_data LONGTEXT     NOT NULL DEFAULT '{}',
  updated_at     BIGINT       NOT NULL DEFAULT 0,
  INDEX idx_island_id (island_id)
);

CREATE TABLE islands (
  id         INT          PRIMARY KEY AUTO_INCREMENT,
  owner_uuid VARCHAR(36)  NOT NULL,
  members    LONGTEXT     NOT NULL DEFAULT '[]',
  level      INT          NOT NULL DEFAULT 1,
  size       INT          NOT NULL DEFAULT 100,
  island_data LONGTEXT    NOT NULL DEFAULT '{}',
  updated_at BIGINT       NOT NULL DEFAULT 0,
  INDEX idx_owner_uuid (owner_uuid)
);
```

Existing installations are migrated automatically on startup (`island_data`
is added via `ALTER TABLE` if missing).

`skills_data`, `inventory_data` and `island_data` are opaque JSON blobs -
SB-Core never reads or writes their contents. SB-Skills and SB-Items own the
player-side schema; gameplay plugins like SB-Islands own `island_data`
(island type, traits, skill trees, warps, reviews, build-limit counters,
etc.) via `IslandData#getExtraData()`/`setExtraData(String)`. Use
`JsonUtil` to convert to/from `Map<String, Object>`, or maintain your own
Gson DTO.

`DatabaseAPI#getTopIslands(int limit)` returns islands ordered by level
(then size) for leaderboard-style features.

## Data flow

```
Player connects
  -> AsyncPlayerPreLoginEvent: SB-Core loads (or creates) the player's row
     and puts it in the cache
  -> PlayerDataLoadEvent fires on the main thread
  -> Other plugins read/write PlayerData via the API
Player makes changes
  -> e.g. db.addCoins(uuid, 100) mutates the cached object and marks it dirty
  -> PlayerDataUpdateEvent fires
Auto-save / quit / shutdown
  -> SB-Core writes all dirty records back to MySQL asynchronously
```

## Using the API from another plugin

### 1. Depend on SB-DatabaseCore

In your plugin's `plugin.yml`:

```yaml
depend: [SB-DatabaseCore]
```

To compile against the API classes, either add this project as a module in
a multi-module Maven build, or run `mvn install` here so it's available in
your local repository, then add:

```xml
<dependency>
    <groupId>com.peropixel</groupId>
    <artifactId>sb-databasecore</artifactId>
    <version>1.0.0</version>
    <scope>provided</scope>
</dependency>
```

### 2. Grab the API

```java
DatabaseAPI db = SBCoreProvider.get(); // returns null if not available
```

`SBCoreProvider` lives in `com.peropixel.sbcore.api` alongside `DatabaseAPI`,
`PlayerData`, `IslandData`, the event classes and `JsonUtil` - that's the
entire compile-time surface dependent plugins need; none of SB-Core's
`database`/`cache`/`failsafe`/`task` internals are part of the contract.

`Bukkit.getServicesManager().load(DatabaseAPI.class)` (what `SBCoreProvider.get()`
does internally) and `SBDatabaseCore.getAPI()` (throws if unavailable) also
work if you prefer.

### 3. Example - SB-Economy giving coins

```java
@EventHandler
public void onSomeReward(PlayerEarnCoinsEvent event) {
    Player player = event.getPlayer();
    DatabaseAPI db = SBCoreProvider.get();

    if (db == null || !db.isLoaded(player.getUniqueId())) {
        return; // data not ready yet
    }

    double newBalance = db.addCoins(player.getUniqueId(), event.getAmount());
    player.sendMessage("§aYou received " + event.getAmount() + " coins! Balance: " + newBalance);
}
```

### 4. Example - SB-Skills reading/writing skill levels

```java
DatabaseAPI db = SBCoreProvider.get();

Map<String, Object> skills = JsonUtil.toMap(db.getSkillsData(uuid));
int miningLevel = ((Number) skills.getOrDefault("mining", 0)).intValue();

skills.put("mining", miningLevel + 1);
db.setSkillsData(uuid, JsonUtil.toJson(skills));
```

### 5. Example - SB-Islands creating an island

```java
db.createIsland(player.getUniqueId(), 100).thenAccept(island -> {
    if (island == null) return;
    Bukkit.getScheduler().runTask(plugin, () ->
            db.setIslandId(player.getUniqueId(), island.getId()));
});
```

### 6. Listening for changes from other plugins

```java
@EventHandler
public void onCoinsChange(PlayerDataUpdateEvent event) {
    if (event.getField() != PlayerDataUpdateEvent.Field.COINS) return;
    // refresh a scoreboard, GUI, etc.
}
```

## Notes / things to double-check before production use

- The convenience accessors (`getCoins`, `setCoins`, `addCoins`, ...) throw
  `IllegalStateException` if called before the player's data has finished
  loading. Always wait for `PlayerDataLoadEvent` (or check
  `db.isLoaded(uuid)`) before using them - this is essentially guaranteed by
  the time `PlayerJoinEvent` fires, since data is loaded during
  `AsyncPlayerPreLoginEvent`.
- They also throw `IllegalArgumentException` for invalid input (negative
  balances, `NaN`/infinite amounts, non-positive island/level/size values) -
  treat these as bugs in the calling plugin, not something to catch and
  ignore.
- All convenience accessors fire Bukkit events synchronously and must be
  called from the main server thread.
- Methods returning `CompletableFuture` run on SB-Core's internal worker
  pool (`async-pool-size`, default 4). Hop back onto the main thread with
  `Bukkit.getScheduler().runTask(...)` before touching other Bukkit API in
  your callbacks.
- `island_id` is a simple foreign-key style reference - SB-Islands owns the
  actual island gameplay logic; SB-Core only persists the row.
- On quit, a player's cache entry is saved and removed immediately (default
  `cache.unload-delay-seconds: 0`). `AutoSaveTask` also prunes any
  non-dirty, offline entries after each save pass as a defense-in-depth
  measure - the cache should never grow unbounded.
- If `failsafe.enabled` is left on (recommended), check
  `plugins/SB-DatabaseCore/failsafe/` occasionally in a healthy server - it
  should normally be empty. Files appearing there (and SEVERE log lines
  mentioning "fail-safe") indicate the database was unreachable at some
  point and is worth investigating even if everything recovered
  automatically.

