package com.peropixel.sbquests.database;

import com.peropixel.sbcore.database.MySQLManager;
import com.peropixel.sbquests.SBQuests;
import com.peropixel.sbquests.model.*;

import javax.sql.DataSource;
import java.io.PrintWriter;
import java.lang.reflect.Field;
import java.sql.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.logging.Logger;

/**
 * Owns sb_quest_definitions (admin-created) and sb_player_quest_progress tables.
 * Borrows HikariCP from SB-DatabaseCore — same pattern as all plugins.
 */
public class QuestRepository {

    private final SBQuests plugin;
    private final DataSource ds;
    private final ExecutorService exec;

    public QuestRepository(SBQuests plugin, DataSource ds) {
        this.plugin = plugin; this.ds = ds;
        AtomicInteger c = new AtomicInteger(1);
        exec = Executors.newFixedThreadPool(3, r -> {
            Thread t = new Thread(r, "SBQuests-DB-" + c.getAndIncrement());
            t.setDaemon(true); return t;
        });
    }

    public void createTables() throws SQLException {
        try (Connection c = ds.getConnection(); Statement s = c.createStatement()) {
            // Admin-created quest definitions (code quests don't need DB storage)
            s.execute("""
                CREATE TABLE IF NOT EXISTS sb_quest_definitions (
                  quest_id         VARCHAR(64)  NOT NULL PRIMARY KEY,
                  name             VARCHAR(128) NOT NULL,
                  description      TEXT,
                  type             VARCHAR(20)  NOT NULL,
                  objectives_json  LONGTEXT     NOT NULL DEFAULT '[]',
                  rewards_json     LONGTEXT     NOT NULL DEFAULT '[]',
                  requirements_json LONGTEXT    NOT NULL DEFAULT '[]',
                  repeatable       TINYINT(1)   NOT NULL DEFAULT 0,
                  cooldown_ms      BIGINT       NOT NULL DEFAULT 0,
                  hidden           TINYINT(1)   NOT NULL DEFAULT 0,
                  chain_next       VARCHAR(64)  NULL,
                  difficulty       INT          NOT NULL DEFAULT 1,
                  source           VARCHAR(10)  NOT NULL DEFAULT 'ADMIN',
                  updated_at       BIGINT       NOT NULL
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4""");

            // Player progress
            s.execute("""
                CREATE TABLE IF NOT EXISTS sb_player_quest_progress (
                  profile_id       VARCHAR(36)  NOT NULL,
                  quest_id         VARCHAR(64)  NOT NULL,
                  status           VARCHAR(20)  NOT NULL DEFAULT 'AVAILABLE',
                  progress_json    LONGTEXT     NOT NULL DEFAULT '{}',
                  chosen_reward    VARCHAR(64)  NULL,
                  started_at       BIGINT       NOT NULL DEFAULT 0,
                  completed_at     BIGINT       NOT NULL DEFAULT 0,
                  claimed_at       BIGINT       NOT NULL DEFAULT 0,
                  completion_count INT          NOT NULL DEFAULT 0,
                  updated_at       BIGINT       NOT NULL,
                  PRIMARY KEY (profile_id, quest_id),
                  INDEX idx_profile (profile_id),
                  INDEX idx_status  (status)
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4""");

            // Reputation
            s.execute("""
                CREATE TABLE IF NOT EXISTS sb_quest_reputation (
                  profile_id       VARCHAR(36)  NOT NULL,
                  rep_group        VARCHAR(32)  NOT NULL DEFAULT 'GUILD',
                  reputation       BIGINT       NOT NULL DEFAULT 0,
                  level            INT          NOT NULL DEFAULT 1,
                  updated_at       BIGINT       NOT NULL,
                  PRIMARY KEY (profile_id, rep_group)
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4""");

            plugin.getLogger().info("SB-Quests tables verified.");
        }
    }

    // ── Player progress ───────────────────────────────────────────────

    public CompletableFuture<Map<String, PlayerQuestProgress>> loadPlayerProgress(UUID profileId) {
        return CompletableFuture.supplyAsync(() -> {
            Map<String, PlayerQuestProgress> out = new LinkedHashMap<>();
            try (Connection c = ds.getConnection();
                 PreparedStatement ps = c.prepareStatement(
                         "SELECT * FROM sb_player_quest_progress WHERE profile_id=?")) {
                ps.setString(1, profileId.toString());
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        String qid = rs.getString("quest_id");
                        PlayerQuestProgress p = new PlayerQuestProgress(profileId, qid);
                        p.setStatus(PlayerQuestProgress.Status.valueOf(rs.getString("status")));
                        p.deserializeProgress(rs.getString("progress_json"));
                        p.setChosenRewardId(rs.getString("chosen_reward"));
                        p.setStartedAt(rs.getLong("started_at"));
                        p.setCompletedAt(rs.getLong("completed_at"));
                        p.setClaimedAt(rs.getLong("claimed_at"));
                        out.put(qid, p);
                    }
                }
            } catch (Exception e) { plugin.getLogger().severe("loadPlayerProgress: " + e.getMessage()); }
            return out;
        }, exec);
    }

    public CompletableFuture<Void> saveProgress(PlayerQuestProgress p) {
        return CompletableFuture.runAsync(() -> {
            String sql = """
                INSERT INTO sb_player_quest_progress
                  (profile_id,quest_id,status,progress_json,chosen_reward,started_at,completed_at,claimed_at,completion_count,updated_at)
                VALUES(?,?,?,?,?,?,?,?,?,?)
                ON DUPLICATE KEY UPDATE
                  status=?,progress_json=?,chosen_reward=?,started_at=?,completed_at=?,claimed_at=?,completion_count=?,updated_at=?
                """;
            try (Connection c = ds.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
                long now = System.currentTimeMillis();
                String prog = p.serializeProgress();
                ps.setString(1, p.getProfileId().toString()); ps.setString(2, p.getQuestId());
                ps.setString(3, p.getStatus().name()); ps.setString(4, prog);
                ps.setString(5, p.getChosenRewardId()); ps.setLong(6, p.getStartedAt());
                ps.setLong(7, p.getCompletedAt()); ps.setLong(8, p.getClaimedAt());
                ps.setInt(9, p.getCompletionCount()); ps.setLong(10, now);
                ps.setString(11, p.getStatus().name()); ps.setString(12, prog);
                ps.setString(13, p.getChosenRewardId()); ps.setLong(14, p.getStartedAt());
                ps.setLong(15, p.getCompletedAt()); ps.setLong(16, p.getClaimedAt());
                ps.setInt(17, p.getCompletionCount()); ps.setLong(18, now);
                ps.executeUpdate();
            } catch (Exception e) { plugin.getLogger().severe("saveProgress: " + e.getMessage()); }
        }, exec);
    }

    // ── Reputation ────────────────────────────────────────────────────

    public CompletableFuture<long[]> loadReputation(UUID profileId, String group) {
        return CompletableFuture.supplyAsync(() -> {
            try (Connection c = ds.getConnection();
                 PreparedStatement ps = c.prepareStatement(
                         "SELECT reputation,level FROM sb_quest_reputation WHERE profile_id=? AND rep_group=?")) {
                ps.setString(1, profileId.toString()); ps.setString(2, group);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) return new long[]{rs.getLong("reputation"), rs.getLong("level")};
                }
            } catch (Exception e) { plugin.getLogger().severe("loadRep: " + e.getMessage()); }
            return new long[]{0L, 1L};
        }, exec);
    }

    public CompletableFuture<Void> saveReputation(UUID profileId, String group, long rep, int level) {
        return CompletableFuture.runAsync(() -> {
            String sql = """
                INSERT INTO sb_quest_reputation (profile_id,rep_group,reputation,level,updated_at)
                VALUES(?,?,?,?,?)
                ON DUPLICATE KEY UPDATE reputation=?,level=?,updated_at=?""";
            try (Connection c = ds.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
                long now = System.currentTimeMillis();
                ps.setString(1, profileId.toString()); ps.setString(2, group);
                ps.setLong(3, rep); ps.setInt(4, level); ps.setLong(5, now);
                ps.setLong(6, rep); ps.setInt(7, level); ps.setLong(8, now);
                ps.executeUpdate();
            } catch (Exception e) { plugin.getLogger().severe("saveRep: " + e.getMessage()); }
        }, exec);
    }

    // ── Admin quest persistence ───────────────────────────────────────

    public CompletableFuture<List<Quest>> loadAdminQuests() {
        return CompletableFuture.supplyAsync(() -> {
            List<Quest> out = new ArrayList<>();
            try (Connection c = ds.getConnection();
                 Statement s = c.createStatement();
                 ResultSet rs = s.executeQuery("SELECT * FROM sb_quest_definitions WHERE source='ADMIN'")) {
                while (rs.next()) {
                    try { out.add(parseAdminQuest(rs)); } catch (Exception ignored) {}
                }
            } catch (Exception e) { plugin.getLogger().severe("loadAdminQuests: " + e.getMessage()); }
            return out;
        }, exec);
    }

    public CompletableFuture<Void> saveAdminQuest(Quest q) {
        return CompletableFuture.runAsync(() -> {
            String sql = """
                INSERT INTO sb_quest_definitions
                  (quest_id,name,description,type,objectives_json,rewards_json,requirements_json,repeatable,cooldown_ms,hidden,chain_next,difficulty,source,updated_at)
                VALUES(?,?,?,?,?,?,?,?,?,?,?,?,'ADMIN',?)
                ON DUPLICATE KEY UPDATE
                  name=?,description=?,type=?,objectives_json=?,rewards_json=?,requirements_json=?,repeatable=?,cooldown_ms=?,hidden=?,chain_next=?,difficulty=?,updated_at=?""";
            try (Connection c = ds.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
                long now = System.currentTimeMillis();
                String objs = serializeList(q.getObjectives().stream().map(QuestObjective::serialize).toList());
                String rwds = serializeList(q.getRewards().stream().map(QuestReward::serialize).toList());
                String reqs = serializeList(q.getRequirements().stream().map(QuestRequirement::serialize).toList());
                ps.setString(1,q.getQuestId()); ps.setString(2,q.getName()); ps.setString(3,q.getDescription());
                ps.setString(4,q.getType().name()); ps.setString(5,objs); ps.setString(6,rwds);
                ps.setString(7,reqs); ps.setInt(8,q.isRepeatable()?1:0); ps.setLong(9,q.getCooldownMs());
                ps.setInt(10,q.isHidden()?1:0); ps.setString(11,q.getChainNextQuestId()); ps.setInt(12,q.getDifficultyScale()); ps.setLong(13,now);
                ps.setString(14,q.getName()); ps.setString(15,q.getDescription()); ps.setString(16,q.getType().name());
                ps.setString(17,objs); ps.setString(18,rwds); ps.setString(19,reqs);
                ps.setInt(20,q.isRepeatable()?1:0); ps.setLong(21,q.getCooldownMs());
                ps.setInt(22,q.isHidden()?1:0); ps.setString(23,q.getChainNextQuestId()); ps.setInt(24,q.getDifficultyScale()); ps.setLong(25,now);
                ps.executeUpdate();
            } catch (Exception e) { plugin.getLogger().severe("saveAdminQuest: " + e.getMessage()); }
        }, exec);
    }

    public void shutdown() { exec.shutdown(); }

    // ── Pool borrow ───────────────────────────────────────────────────

    public static DataSource borrowDataSource(SBQuests plugin) {
        try {
            Object api = org.bukkit.Bukkit.getServicesManager().load(com.peropixel.sbcore.api.DatabaseAPI.class);
            if (api == null) return null;
            Class<?> cl = api.getClass();
            while (cl != null) {
                try { Field f = cl.getDeclaredField("mySQLManager"); f.setAccessible(true); Object v = f.get(api);
                    if (v instanceof MySQLManager mg) { plugin.getLogger().info("Borrowed MySQL pool."); return new PDS(mg); }
                } catch (NoSuchFieldException e) { cl = cl.getSuperclass(); }
            }
        } catch (Exception e) { plugin.getLogger().severe("Pool borrow: " + e.getMessage()); }
        return null;
    }

    // ── Helpers ───────────────────────────────────────────────────────

    private Quest parseAdminQuest(ResultSet rs) throws Exception {
        Quest.Builder b = Quest.builder(rs.getString("quest_id"))
            .name(rs.getString("name")).desc(rs.getString("description"))
            .type(QuestType.valueOf(rs.getString("type"))).difficulty(rs.getInt("difficulty"));
        if (rs.getInt("repeatable") == 1) b.repeatable();
        b.cooldown(rs.getLong("cooldown_ms"));
        if (rs.getInt("hidden") == 1) b.hidden();
        String chain = rs.getString("chain_next"); if (chain != null) b.chain(chain);
        // Parse objectives/rewards/requirements from JSON arrays
        parseObjJson(rs.getString("objectives_json")).forEach(b::obj);
        parseRwdJson(rs.getString("rewards_json")).forEach(b::reward);
        parseReqJson(rs.getString("requirements_json")).forEach(b::req);
        return b.build();
    }

    private List<QuestObjective>   parseObjJson(String j) { return parseJsonList(j, QuestObjective::deserialize); }
    private List<QuestReward>      parseRwdJson(String j) { return parseJsonList(j, QuestReward::deserialize); }
    private List<QuestRequirement> parseReqJson(String j) { return parseJsonList(j, QuestRequirement::deserialize); }

    private <T> List<T> parseJsonList(String json, java.util.function.Function<String,T> fn) {
        List<T> out = new ArrayList<>();
        if (json == null || json.isBlank()) return out;
        try {
            com.google.gson.JsonArray arr = com.google.gson.JsonParser.parseString(json).getAsJsonArray();
            arr.forEach(e -> { T v = fn.apply(e.toString()); if (v != null) out.add(v); });
        } catch (Exception ignored) {}
        return out;
    }

    private String serializeList(List<String> list) {
        return "[" + String.join(",", list) + "]";
    }

    private record PDS(MySQLManager m) implements DataSource {
        public Connection getConnection() throws SQLException { return m.getConnection(); }
        public Connection getConnection(String u,String p) throws SQLException { return m.getConnection(); }
        public PrintWriter getLogWriter(){return null;} public void setLogWriter(PrintWriter o){}
        public void setLoginTimeout(int s){} public int getLoginTimeout(){return 0;}
        public Logger getParentLogger() throws java.sql.SQLFeatureNotSupportedException{throw new java.sql.SQLFeatureNotSupportedException();}
        public <T> T unwrap(Class<T> i) throws SQLException{throw new SQLException();}
        public boolean isWrapperFor(Class<?> i){return false;}
    }
}
