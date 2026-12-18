package com.peropixel.sbcrafting.database;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.peropixel.sbcore.database.MySQLManager;
import com.peropixel.sbcrafting.SBCrafting;
import com.peropixel.sbcrafting.model.*;
import org.bukkit.Material;

import javax.sql.DataSource;
import java.lang.reflect.Field;
import java.sql.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Owns sb_crafting_recipes, sb_player_recipes, sb_crafting_queue, sb_crafting_stations.
 * Borrows SB-Core HikariCP pool via reflection.
 */
public class CraftingRepository {

    private static final Gson GSON = new Gson();
    private final SBCrafting plugin;
    private final DataSource ds;
    private final ExecutorService exec;

    public CraftingRepository(SBCrafting plugin, DataSource ds) {
        this.plugin = plugin; this.ds = ds;
        AtomicInteger c = new AtomicInteger(1);
        exec = Executors.newFixedThreadPool(3, r -> {
            Thread t = new Thread(r, "SBCrafting-DB-" + c.getAndIncrement()); t.setDaemon(true); return t; });
    }

    public void createTables() throws SQLException {
        try (Connection c = ds.getConnection(); Statement s = c.createStatement()) {
            s.execute("CREATE TABLE IF NOT EXISTS sb_crafting_recipes (recipe_id VARCHAR(64) NOT NULL PRIMARY KEY, display_name VARCHAR(128) NOT NULL, type VARCHAR(30) NOT NULL, ingredients LONGTEXT NOT NULL DEFAULT '{}', result_material VARCHAR(64) NOT NULL, result_amount INT NOT NULL DEFAULT 1, craft_time_sec INT NOT NULL DEFAULT 5, energy_cost INT NOT NULL DEFAULT 0, skill_required VARCHAR(32) NULL, skill_level_req INT NOT NULL DEFAULT 0, station_required VARCHAR(40) NULL, pipeline_steps LONGTEXT NOT NULL DEFAULT '[]', is_blueprint TINYINT(1) NOT NULL DEFAULT 0, category VARCHAR(64) NOT NULL DEFAULT 'General', base_coin_value DOUBLE NOT NULL DEFAULT 0, created_at BIGINT NOT NULL) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");
            s.execute("CREATE TABLE IF NOT EXISTS sb_player_recipes (profile_id VARCHAR(36) NOT NULL PRIMARY KEY, unlocked_recipes LONGTEXT NOT NULL DEFAULT '[]', craft_counts LONGTEXT NOT NULL DEFAULT '{}', mastery_levels LONGTEXT NOT NULL DEFAULT '{}', auto_craft TINYINT(1) NOT NULL DEFAULT 0, updated_at BIGINT NOT NULL) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");
            s.execute("CREATE TABLE IF NOT EXISTS sb_crafting_queue (queue_id VARCHAR(36) NOT NULL PRIMARY KEY, profile_id VARCHAR(36) NOT NULL, recipe_id VARCHAR(64) NOT NULL, amount_requested INT NOT NULL DEFAULT 1, amount_completed INT NOT NULL DEFAULT 0, craft_started_at BIGINT NOT NULL DEFAULT 0, craft_time_ms INT NOT NULL, status VARCHAR(20) NOT NULL DEFAULT 'PENDING', pipeline_step INT NOT NULL DEFAULT 0, created_at BIGINT NOT NULL, INDEX idx_profile(profile_id)) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");
            s.execute("CREATE TABLE IF NOT EXISTS sb_crafting_stations (station_id VARCHAR(36) NOT NULL PRIMARY KEY, owner_uuid VARCHAR(36) NOT NULL, type VARCHAR(30) NOT NULL, level INT NOT NULL DEFAULT 1, world_name VARCHAR(64) NOT NULL, block_x INT NOT NULL, block_y INT NOT NULL, block_z INT NOT NULL, placed_at BIGINT NOT NULL, INDEX idx_owner(owner_uuid)) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");
            plugin.getLogger().info("Crafting tables verified.");
        }
    }

    public void shutdown() { exec.shutdown(); }

    // --- Recipes ---
    public CompletableFuture<List<CraftingRecipe>> loadAllRecipes() {
        return CompletableFuture.supplyAsync(() -> {
            List<CraftingRecipe> r = new ArrayList<>();
            try (Connection c = ds.getConnection(); Statement s = c.createStatement(); ResultSet rs = s.executeQuery("SELECT * FROM sb_crafting_recipes")) {
                while (rs.next()) { CraftingRecipe rec = mapRecipe(rs); if (rec != null) r.add(rec); }
            } catch (Exception e) { plugin.getLogger().severe("loadAllRecipes: " + e.getMessage()); }
            return r;
        }, exec);
    }

    public CompletableFuture<Void> saveRecipe(CraftingRecipe r) {
        return CompletableFuture.runAsync(() -> {
            String sql = "INSERT INTO sb_crafting_recipes (recipe_id,display_name,type,ingredients,result_material,result_amount,craft_time_sec,energy_cost,skill_required,skill_level_req,station_required,pipeline_steps,is_blueprint,category,base_coin_value,created_at) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?) ON DUPLICATE KEY UPDATE display_name=?,type=?,ingredients=?,result_material=?,result_amount=?,craft_time_sec=?,energy_cost=?,skill_required=?,skill_level_req=?,station_required=?,pipeline_steps=?,is_blueprint=?,category=?,base_coin_value=?";
            try (Connection c = ds.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
                String ing = ingJson(r.getIngredients()); String pip = GSON.toJson(r.getPipelineSteps()); long now = System.currentTimeMillis();
                ps.setString(1,r.getRecipeId()); ps.setString(2,r.getDisplayName()); ps.setString(3,r.getType().name()); ps.setString(4,ing); ps.setString(5,r.getResultMaterial().name()); ps.setInt(6,r.getResultAmount()); ps.setInt(7,r.getCraftTimeSeconds()); ps.setInt(8,r.getEnergyCost()); ps.setString(9,r.getSkillRequired()); ps.setInt(10,r.getSkillLevelRequired()); ps.setString(11,r.getStationRequired()); ps.setString(12,pip); ps.setInt(13,r.isBlueprint()?1:0); ps.setString(14,r.getCategory()); ps.setDouble(15,r.getBaseCoinValue()); ps.setLong(16,now);
                ps.setString(17,r.getDisplayName()); ps.setString(18,r.getType().name()); ps.setString(19,ing); ps.setString(20,r.getResultMaterial().name()); ps.setInt(21,r.getResultAmount()); ps.setInt(22,r.getCraftTimeSeconds()); ps.setInt(23,r.getEnergyCost()); ps.setString(24,r.getSkillRequired()); ps.setInt(25,r.getSkillLevelRequired()); ps.setString(26,r.getStationRequired()); ps.setString(27,pip); ps.setInt(28,r.isBlueprint()?1:0); ps.setString(29,r.getCategory()); ps.setDouble(30,r.getBaseCoinValue());
                ps.executeUpdate();
            } catch (Exception e) { plugin.getLogger().severe("saveRecipe: " + e.getMessage()); }
        }, exec);
    }

    public CompletableFuture<Void> deleteRecipe(String id) {
        return CompletableFuture.runAsync(() -> { try (Connection c=ds.getConnection(); PreparedStatement ps=c.prepareStatement("DELETE FROM sb_crafting_recipes WHERE recipe_id=?")) { ps.setString(1,id); ps.executeUpdate(); } catch (Exception e) { plugin.getLogger().severe("deleteRecipe: "+e.getMessage()); } }, exec);
    }

    // --- Player profiles ---
    public CompletableFuture<PlayerCraftingProfile> loadProfile(UUID pid) {
        return CompletableFuture.supplyAsync(() -> {
            PlayerCraftingProfile p = new PlayerCraftingProfile(pid);
            try (Connection c=ds.getConnection(); PreparedStatement ps=c.prepareStatement("SELECT * FROM sb_player_recipes WHERE profile_id=?")) {
                ps.setString(1,pid.toString());
                try (ResultSet rs=ps.executeQuery()) { if(rs.next()){p.deserializeUnlocked(rs.getString("unlocked_recipes"));p.deserializeCraftCounts(rs.getString("craft_counts"));p.deserializeMastery(rs.getString("mastery_levels"));p.setAutoCraftEnabled(rs.getInt("auto_craft")==1);} }
            } catch (Exception e) { plugin.getLogger().severe("loadProfile: "+e.getMessage()); }
            return p;
        }, exec);
    }

    public CompletableFuture<Void> saveProfile(PlayerCraftingProfile p) {
        return CompletableFuture.runAsync(() -> {
            String sql="INSERT INTO sb_player_recipes (profile_id,unlocked_recipes,craft_counts,mastery_levels,auto_craft,updated_at) VALUES (?,?,?,?,?,?) ON DUPLICATE KEY UPDATE unlocked_recipes=?,craft_counts=?,mastery_levels=?,auto_craft=?,updated_at=?";
            try (Connection c=ds.getConnection(); PreparedStatement ps=c.prepareStatement(sql)) {
                long now=System.currentTimeMillis(); String u=p.serializeUnlocked(),cc=p.serializeCraftCounts(),m=p.serializeMastery(); int ac=p.isAutoCraftEnabled()?1:0;
                ps.setString(1,p.getProfileId().toString());ps.setString(2,u);ps.setString(3,cc);ps.setString(4,m);ps.setInt(5,ac);ps.setLong(6,now);
                ps.setString(7,u);ps.setString(8,cc);ps.setString(9,m);ps.setInt(10,ac);ps.setLong(11,now);
                ps.executeUpdate();
            } catch (Exception e) { plugin.getLogger().severe("saveProfile: "+e.getMessage()); }
        }, exec);
    }

    // --- Queue ---
    public CompletableFuture<List<QueueEntry>> loadQueue(UUID pid) {
        return CompletableFuture.supplyAsync(() -> {
            List<QueueEntry> r=new ArrayList<>();
            try (Connection c=ds.getConnection(); PreparedStatement ps=c.prepareStatement("SELECT * FROM sb_crafting_queue WHERE profile_id=? AND status NOT IN ('DONE','FAILED')")) {
                ps.setString(1,pid.toString());
                try (ResultSet rs=ps.executeQuery()) { while(rs.next()){ QueueEntry e=new QueueEntry(rs.getString("queue_id"),pid,rs.getString("recipe_id"),rs.getInt("amount_requested"),rs.getInt("craft_time_ms")); e.setAmountCompleted(rs.getInt("amount_completed")); e.setCraftStartedAt(rs.getLong("craft_started_at")); try{e.setStatus(QueueEntry.Status.valueOf(rs.getString("status")));}catch(Exception ignored){} for(int i=0;i<rs.getInt("pipeline_step");i++) e.advancePipelineStep(); r.add(e); } }
            } catch (Exception e) { plugin.getLogger().severe("loadQueue: "+e.getMessage()); }
            return r;
        }, exec);
    }

    public CompletableFuture<Void> saveQueueEntry(QueueEntry e) {
        return CompletableFuture.runAsync(() -> {
            String sql="INSERT INTO sb_crafting_queue (queue_id,profile_id,recipe_id,amount_requested,amount_completed,craft_started_at,craft_time_ms,status,pipeline_step,created_at) VALUES (?,?,?,?,?,?,?,?,?,?) ON DUPLICATE KEY UPDATE amount_completed=?,craft_started_at=?,status=?,pipeline_step=?";
            try (Connection c=ds.getConnection(); PreparedStatement ps=c.prepareStatement(sql)) {
                ps.setString(1,e.getQueueId());ps.setString(2,e.getProfileId().toString());ps.setString(3,e.getRecipeId());ps.setInt(4,e.getAmountRequested());ps.setInt(5,e.getAmountCompleted());ps.setLong(6,e.getCraftStartedAt());ps.setInt(7,e.getCraftTimeMs());ps.setString(8,e.getStatus().name());ps.setInt(9,e.getCurrentPipelineStep());ps.setLong(10,System.currentTimeMillis());
                ps.setInt(11,e.getAmountCompleted());ps.setLong(12,e.getCraftStartedAt());ps.setString(13,e.getStatus().name());ps.setInt(14,e.getCurrentPipelineStep());
                ps.executeUpdate();
            } catch (Exception ex) { plugin.getLogger().severe("saveQueueEntry: "+ex.getMessage()); }
        }, exec);
    }

    public CompletableFuture<Void> deleteQueueEntry(String id) {
        return CompletableFuture.runAsync(() -> { try(Connection c=ds.getConnection();PreparedStatement ps=c.prepareStatement("DELETE FROM sb_crafting_queue WHERE queue_id=?")){ps.setString(1,id);ps.executeUpdate();}catch(Exception e){plugin.getLogger().severe("deleteQueueEntry: "+e.getMessage());} }, exec);
    }

    // --- Stations ---
    public CompletableFuture<List<CraftingStation>> loadAllStations() {
        return CompletableFuture.supplyAsync(() -> {
            List<CraftingStation> r=new ArrayList<>();
            try (Connection c=ds.getConnection(); Statement s=c.createStatement(); ResultSet rs=s.executeQuery("SELECT * FROM sb_crafting_stations")) {
                while(rs.next()){ try{r.add(new CraftingStation(rs.getString("station_id"),UUID.fromString(rs.getString("owner_uuid")),StationType.valueOf(rs.getString("type")),rs.getInt("level"),rs.getString("world_name"),rs.getInt("block_x"),rs.getInt("block_y"),rs.getInt("block_z"),rs.getLong("placed_at")));}catch(Exception ignored){} }
            } catch (Exception e) { plugin.getLogger().severe("loadAllStations: "+e.getMessage()); }
            return r;
        }, exec);
    }

    public CompletableFuture<Void> saveStation(CraftingStation st) {
        return CompletableFuture.runAsync(() -> {
            String sql="INSERT INTO sb_crafting_stations (station_id,owner_uuid,type,level,world_name,block_x,block_y,block_z,placed_at) VALUES (?,?,?,?,?,?,?,?,?) ON DUPLICATE KEY UPDATE level=?";
            try(Connection c=ds.getConnection();PreparedStatement ps=c.prepareStatement(sql)){ps.setString(1,st.getStationId());ps.setString(2,st.getOwnerUuid().toString());ps.setString(3,st.getType().name());ps.setInt(4,st.getLevel());ps.setString(5,st.getWorldName());ps.setInt(6,st.getBlockX());ps.setInt(7,st.getBlockY());ps.setInt(8,st.getBlockZ());ps.setLong(9,st.getPlacedAt());ps.setInt(10,st.getLevel());ps.executeUpdate();}catch(Exception e){plugin.getLogger().severe("saveStation: "+e.getMessage());}
        }, exec);
    }

    public CompletableFuture<Void> deleteStation(String id) {
        return CompletableFuture.runAsync(() -> { try(Connection c=ds.getConnection();PreparedStatement ps=c.prepareStatement("DELETE FROM sb_crafting_stations WHERE station_id=?")){ps.setString(1,id);ps.executeUpdate();}catch(Exception e){plugin.getLogger().severe("deleteStation: "+e.getMessage());} }, exec);
    }

    // --- Pool borrowing ---
    public static DataSource borrowDataSource(SBCrafting plugin) {
        try {
            Object api=org.bukkit.Bukkit.getServicesManager().load(com.peropixel.sbcore.api.DatabaseAPI.class);
            if(api==null) return null;
            Class<?> cl=api.getClass();
            while(cl!=null){try{Field f=cl.getDeclaredField("mySQLManager");f.setAccessible(true);Object v=f.get(api);if(v instanceof MySQLManager mg){plugin.getLogger().info("Borrowed MySQL pool from SB-DatabaseCore.");return new SBCoreDataSourceProxy(mg);}}catch(NoSuchFieldException ignored){cl=cl.getSuperclass();}}
        } catch(Exception e){plugin.getLogger().severe("Pool borrow: "+e.getMessage());}
        return null;
    }

    // --- Helpers ---
    private CraftingRecipe mapRecipe(ResultSet rs) {
        try {
            Map<Material,Integer> ing=ingFromJson(rs.getString("ingredients"));
            List<String> pip=GSON.fromJson(rs.getString("pipeline_steps"),new TypeToken<List<String>>(){}.getType());
            return new CraftingRecipe(rs.getString("recipe_id"),rs.getString("display_name"),RecipeType.valueOf(rs.getString("type")),ing,Material.valueOf(rs.getString("result_material")),rs.getInt("result_amount"),rs.getInt("craft_time_sec"),rs.getInt("energy_cost"),rs.getString("skill_required"),rs.getInt("skill_level_req"),rs.getString("station_required"),Collections.emptyList(),pip!=null?pip:Collections.emptyList(),rs.getInt("is_blueprint")==1,rs.getString("category"),rs.getDouble("base_coin_value"));
        } catch(Exception e){plugin.getLogger().warning("Recipe mapping: "+e.getMessage());return null;}
    }

    private String ingJson(Map<Material,Integer> m) {
        Map<String,Integer> s=new LinkedHashMap<>(); m.forEach((k,v)->s.put(k.name(),v)); return GSON.toJson(s);
    }
    private Map<Material,Integer> ingFromJson(String j) {
        Map<Material,Integer> r=new LinkedHashMap<>(); if(j==null||j.isBlank()) return r;
        try{Map<String,Integer> raw=GSON.fromJson(j,new TypeToken<Map<String,Integer>>(){}.getType());if(raw!=null)raw.forEach((k,v)->{try{r.put(Material.valueOf(k),v);}catch(Exception ignored){}});}catch(Exception ignored){} return r;
    }
}
