package com.peropixel.sbhub.database;

import com.peropixel.sbcore.database.MySQLManager;
import com.peropixel.sbhub.SBHub;
import com.peropixel.sbhub.model.bazaar.*;
import com.peropixel.sbhub.model.npc.*;

import javax.sql.DataSource;
import java.io.PrintWriter;
import java.lang.reflect.Field;
import java.sql.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.logging.Logger;

/**
 * Owns tables:
 *   sb_hub_npcs              — NPC definitions (placement + config)
 *   sb_hub_bazaar_prices     — latest price snapshot per product
 *   sb_hub_bazaar_orders     — open buy/sell orders
 *   sb_hub_bazaar_log        — transaction history
 *   sb_hub_pending_payouts   — coins owed to offline players
 *   sb_hub_pending_items     — items owed to offline players
 *
 * Architecture rule: SB-Hub never writes to economy/items/quests tables.
 * It only writes to its own tables and delegates via APIs.
 */
public class HubRepository {

    private final SBHub plugin;
    private final DataSource ds;
    private final ExecutorService exec;

    public HubRepository(SBHub plugin, DataSource ds) {
        this.plugin = plugin; this.ds = ds;
        AtomicInteger c = new AtomicInteger(1);
        exec = Executors.newFixedThreadPool(3, r -> {
            Thread t = new Thread(r, "SBHub-DB-" + c.getAndIncrement());
            t.setDaemon(true); return t;
        });
    }

    // ------------------------------------------------------------------
    // Table creation
    // ------------------------------------------------------------------

    public void createTables() throws SQLException {
        try (Connection c = ds.getConnection(); Statement s = c.createStatement()) {

            s.execute("""
                CREATE TABLE IF NOT EXISTS sb_hub_npcs (
                  npc_id          VARCHAR(64)   NOT NULL PRIMARY KEY,
                  display_name    VARCHAR(128)  NOT NULL,
                  type            VARCHAR(30)   NOT NULL,
                  world_name      VARCHAR(64)   NOT NULL,
                  x               DOUBLE        NOT NULL,
                  y               DOUBLE        NOT NULL,
                  z               DOUBLE        NOT NULL,
                  yaw             FLOAT         NOT NULL DEFAULT 0,
                  pitch           FLOAT         NOT NULL DEFAULT 0,
                  skin_name       VARCHAR(64)   NOT NULL DEFAULT 'default',
                  hologram_text   VARCHAR(256)  NOT NULL DEFAULT '',
                  linked_dialogue VARCHAR(64)   NULL,
                  linked_shop     VARCHAR(64)   NULL,
                  permission      VARCHAR(128)  NULL,
                  enabled         TINYINT(1)    NOT NULL DEFAULT 1,
                  extra_config    LONGTEXT      NOT NULL DEFAULT '{}',
                  updated_at      BIGINT        NOT NULL
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4""");

            s.execute("""
                CREATE TABLE IF NOT EXISTS sb_hub_bazaar_prices (
                  product_id      VARCHAR(64)   NOT NULL PRIMARY KEY,
                  buy_price       DOUBLE        NOT NULL DEFAULT 0,
                  sell_price      DOUBLE        NOT NULL DEFAULT 0,
                  price_history   LONGTEXT      NOT NULL DEFAULT '[]',
                  updated_at      BIGINT        NOT NULL
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4""");

            s.execute("""
                CREATE TABLE IF NOT EXISTS sb_hub_bazaar_orders (
                  order_id        VARCHAR(36)   NOT NULL PRIMARY KEY,
                  player_uuid     VARCHAR(36)   NOT NULL,
                  product_id      VARCHAR(64)   NOT NULL,
                  order_type      VARCHAR(10)   NOT NULL,
                  price_per_unit  DOUBLE        NOT NULL,
                  quantity        BIGINT        NOT NULL,
                  original_qty    BIGINT        NOT NULL,
                  created_at      BIGINT        NOT NULL,
                  filled          TINYINT(1)    NOT NULL DEFAULT 0,
                  INDEX idx_product (product_id),
                  INDEX idx_player  (player_uuid)
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4""");

            s.execute("""
                CREATE TABLE IF NOT EXISTS sb_hub_bazaar_log (
                  log_id          VARCHAR(36)   NOT NULL PRIMARY KEY,
                  player_uuid     VARCHAR(36)   NOT NULL,
                  product_id      VARCHAR(64)   NOT NULL,
                  quantity        INT           NOT NULL,
                  total_price     DOUBLE        NOT NULL,
                  is_buy          TINYINT(1)    NOT NULL,
                  logged_at       BIGINT        NOT NULL,
                  INDEX idx_player (player_uuid),
                  INDEX idx_product(product_id)
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4""");

            s.execute("""
                CREATE TABLE IF NOT EXISTS sb_hub_pending_payouts (
                  payout_id       VARCHAR(36)   NOT NULL PRIMARY KEY,
                  player_uuid     VARCHAR(36)   NOT NULL,
                  amount          DOUBLE        NOT NULL,
                  reason          VARCHAR(128)  NOT NULL,
                  created_at      BIGINT        NOT NULL,
                  INDEX idx_player (player_uuid)
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4""");

            s.execute("""
                CREATE TABLE IF NOT EXISTS sb_hub_pending_items (
                  item_id         VARCHAR(36)   NOT NULL PRIMARY KEY,
                  player_uuid     VARCHAR(36)   NOT NULL,
                  product_id      VARCHAR(64)   NOT NULL,
                  quantity        INT           NOT NULL,
                  created_at      BIGINT        NOT NULL,
                  INDEX idx_player (player_uuid)
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4""");

            plugin.getLogger().info("SB-Hub tables verified.");
        }
    }

    // ------------------------------------------------------------------
    // NPC persistence
    // ------------------------------------------------------------------

    public List<NpcDefinition> loadNpcs() {
        List<NpcDefinition> list = new ArrayList<>();
        try (Connection c = ds.getConnection();
             Statement s = c.createStatement();
             ResultSet rs = s.executeQuery("SELECT * FROM sb_hub_npcs")) {
            while (rs.next()) {
                try {
                    NpcType type = NpcType.valueOf(rs.getString("type"));
                    org.bukkit.Location loc = new org.bukkit.Location(null,
                        rs.getDouble("x"), rs.getDouble("y"), rs.getDouble("z"),
                        rs.getFloat("yaw"), rs.getFloat("pitch"));
                    NpcDefinition def = new NpcDefinition(rs.getString("npc_id"), type, loc, rs.getString("display_name"));
                    def.setSkinName(rs.getString("skin_name"));
                    def.setHologramText(rs.getString("hologram_text"));
                    def.setLinkedDialogueId(rs.getString("linked_dialogue"));
                    def.setLinkedShopId(rs.getString("linked_shop"));
                    def.setPermission(rs.getString("permission"));
                    def.setEnabled(rs.getInt("enabled") == 1);
                    def.deserializeExtra(rs.getString("extra_config"));
                    def.setWorldName(rs.getString("world_name"));
                    list.add(def);
                } catch (Exception ignored) {}
            }
        } catch (Exception e) { plugin.getLogger().severe("loadNpcs: " + e.getMessage()); }
        return list;
    }

    public void saveNpc(NpcDefinition def) {
        exec.submit(() -> {
            String sql = """
                INSERT INTO sb_hub_npcs
                  (npc_id,display_name,type,world_name,x,y,z,yaw,pitch,skin_name,hologram_text,
                   linked_dialogue,linked_shop,permission,enabled,extra_config,updated_at)
                VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)
                ON DUPLICATE KEY UPDATE
                  display_name=?,type=?,world_name=?,x=?,y=?,z=?,yaw=?,pitch=?,skin_name=?,
                  hologram_text=?,linked_dialogue=?,linked_shop=?,permission=?,enabled=?,extra_config=?,updated_at=?""";
            try (Connection c = ds.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
                long now = System.currentTimeMillis();
                ps.setString(1,def.getNpcId()); ps.setString(2,def.getDisplayName()); ps.setString(3,def.getType().name());
                ps.setString(4,def.getWorldName()); ps.setDouble(5,def.getX()); ps.setDouble(6,def.getY()); ps.setDouble(7,def.getZ());
                ps.setFloat(8,def.getYaw()); ps.setFloat(9,def.getPitch()); ps.setString(10,def.getSkinName());
                ps.setString(11,def.getHologramText()); ps.setString(12,def.getLinkedDialogueId());
                ps.setString(13,def.getLinkedShopId()); ps.setString(14,def.getPermission());
                ps.setInt(15,def.isEnabled()?1:0); ps.setString(16,def.serializeExtra()); ps.setLong(17,now);
                // ON DUPLICATE
                ps.setString(18,def.getDisplayName()); ps.setString(19,def.getType().name());
                ps.setString(20,def.getWorldName()); ps.setDouble(21,def.getX()); ps.setDouble(22,def.getY()); ps.setDouble(23,def.getZ());
                ps.setFloat(24,def.getYaw()); ps.setFloat(25,def.getPitch()); ps.setString(26,def.getSkinName());
                ps.setString(27,def.getHologramText()); ps.setString(28,def.getLinkedDialogueId());
                ps.setString(29,def.getLinkedShopId()); ps.setString(30,def.getPermission());
                ps.setInt(31,def.isEnabled()?1:0); ps.setString(32,def.serializeExtra()); ps.setLong(33,now);
                ps.executeUpdate();
            } catch (Exception e) { plugin.getLogger().severe("saveNpc: " + e.getMessage()); }
        });
    }

    public void deleteNpc(String id) {
        exec.submit(() -> {
            try (Connection c = ds.getConnection();
                 PreparedStatement ps = c.prepareStatement("DELETE FROM sb_hub_npcs WHERE npc_id=?")) {
                ps.setString(1, id); ps.executeUpdate();
            } catch (Exception e) { plugin.getLogger().severe("deleteNpc: " + e.getMessage()); }
        });
    }

    // ------------------------------------------------------------------
    // Bazaar persistence
    // ------------------------------------------------------------------

    /** Synchronous save used on shutdown so we don't race the pool close. */
    public void saveBazaarPricesSync(java.util.Collection<BazaarProduct> products) {
        String sql = """
            INSERT INTO sb_hub_bazaar_prices (product_id,buy_price,sell_price,price_history,updated_at)
            VALUES(?,?,?,?,?)
            ON DUPLICATE KEY UPDATE buy_price=?,sell_price=?,price_history=?,updated_at=?""";
        try (Connection c = ds.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            long now = System.currentTimeMillis();
            for (BazaarProduct p : products) {
                String hist = p.serializeHistory();
                ps.setString(1,p.getProductId()); ps.setDouble(2,p.getCurrentBuyPrice());
                ps.setDouble(3,p.getCurrentSellPrice()); ps.setString(4,hist); ps.setLong(5,now);
                ps.setDouble(6,p.getCurrentBuyPrice()); ps.setDouble(7,p.getCurrentSellPrice());
                ps.setString(8,hist); ps.setLong(9,now);
                ps.addBatch();
            }
            ps.executeBatch();
        } catch (Exception e) {
            if (!isClosed(e)) plugin.getLogger().warning("saveBazaarPrices (sync): " + e.getMessage());
        }
    }

    private static boolean isClosed(Throwable t) {
        while (t != null) {
            String m = t.getMessage();
            if (m != null && (m.contains("connection closed") || m.contains("Communications link failure") || m.contains("No operations allowed"))) return true;
            t = t.getCause();
        }
        return false;
    }

    public void saveBazaarPrices(java.util.Collection<BazaarProduct> products) {
        exec.submit(() -> saveBazaarPricesSync(products));
    }

    public void loadBazaarPrices() {
        try (Connection c = ds.getConnection();
             Statement s = c.createStatement();
             ResultSet rs = s.executeQuery("SELECT * FROM sb_hub_bazaar_prices")) {
            while (rs.next()) {
                plugin.getHubRegistry().getBazaarProduct(rs.getString("product_id")).ifPresent(p -> {
                    try {
                        p.applyPriceUpdate(rs.getDouble("buy_price"), rs.getDouble("sell_price"));
                        p.deserializeHistory(rs.getString("price_history"));
                    } catch (Exception ignored) {}
                });
            }
        } catch (Exception e) { plugin.getLogger().warning("loadBazaarPrices: " + e.getMessage()); }
    }

    public void saveOrder(BazaarOrder order) {
        exec.submit(() -> {
            String sql = """
                INSERT INTO sb_hub_bazaar_orders
                  (order_id,player_uuid,product_id,order_type,price_per_unit,quantity,original_qty,created_at,filled)
                VALUES(?,?,?,?,?,?,?,?,?)
                ON DUPLICATE KEY UPDATE quantity=?,filled=?""";
            try (Connection c = ds.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
                ps.setString(1,order.getOrderId()); ps.setString(2,order.getPlayerUuid().toString());
                ps.setString(3,order.getProductId()); ps.setString(4,order.getOrderType().name());
                ps.setDouble(5,order.getPricePerUnit()); ps.setLong(6,order.getQuantity());
                ps.setLong(7,order.getOriginalQty()); ps.setLong(8,order.getCreatedAt());
                ps.setInt(9,order.isFilled()?1:0);
                ps.setLong(10,order.getQuantity()); ps.setInt(11,order.isFilled()?1:0);
                ps.executeUpdate();
            } catch (Exception e) { plugin.getLogger().severe("saveOrder: " + e.getMessage()); }
        });
    }

    public void logBazaarTransaction(UUID player, String product, int qty, double total, boolean isBuy) {
        exec.submit(() -> {
            try (Connection c = ds.getConnection();
                 PreparedStatement ps = c.prepareStatement(
                     "INSERT INTO sb_hub_bazaar_log (log_id,player_uuid,product_id,quantity,total_price,is_buy,logged_at) VALUES(?,?,?,?,?,?,?)")) {
                ps.setString(1, UUID.randomUUID().toString()); ps.setString(2, player.toString());
                ps.setString(3, product); ps.setInt(4, qty); ps.setDouble(5, total);
                ps.setInt(6, isBuy?1:0); ps.setLong(7, System.currentTimeMillis());
                ps.executeUpdate();
            } catch (Exception e) { plugin.getLogger().warning("logBazaarTx: " + e.getMessage()); }
        });
    }

    public void savePendingPayout(UUID player, double amount, String reason) {
        exec.submit(() -> {
            try (Connection c = ds.getConnection();
                 PreparedStatement ps = c.prepareStatement(
                     "INSERT INTO sb_hub_pending_payouts (payout_id,player_uuid,amount,reason,created_at) VALUES(?,?,?,?,?)")) {
                ps.setString(1, UUID.randomUUID().toString()); ps.setString(2, player.toString());
                ps.setDouble(3, amount); ps.setString(4, reason); ps.setLong(5, System.currentTimeMillis());
                ps.executeUpdate();
            } catch (Exception e) { plugin.getLogger().warning("savePendingPayout: " + e.getMessage()); }
        });
    }

    public void savePendingItem(UUID player, String productId, int qty) {
        exec.submit(() -> {
            try (Connection c = ds.getConnection();
                 PreparedStatement ps = c.prepareStatement(
                     "INSERT INTO sb_hub_pending_items (item_id,player_uuid,product_id,quantity,created_at) VALUES(?,?,?,?,?)")) {
                ps.setString(1, UUID.randomUUID().toString()); ps.setString(2, player.toString());
                ps.setString(3, productId); ps.setInt(4, qty); ps.setLong(5, System.currentTimeMillis());
                ps.executeUpdate();
            } catch (Exception e) { plugin.getLogger().warning("savePendingItem: " + e.getMessage()); }
        });
    }

    public void deliverPendingRewards(UUID playerUuid, org.bukkit.entity.Player player) {
        exec.submit(() -> {
            // Deliver coins
            try (Connection c = ds.getConnection();
                 PreparedStatement ps = c.prepareStatement("SELECT * FROM sb_hub_pending_payouts WHERE player_uuid=?")) {
                ps.setString(1, playerUuid.toString());
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        double amount = rs.getDouble("amount");
                        String reason = rs.getString("reason");
                        boolean paid = com.peropixel.sbhub.util.Integrations.deposit(playerUuid, amount, reason);
                        if (paid) {
                            org.bukkit.Bukkit.getScheduler().runTask(plugin, () ->
                                player.sendMessage("§6[§eBazaar§6] §aReceived pending payment: §6+" + String.format("%.2f",amount) + " coins"));
                        }
                    }
                }
                try (PreparedStatement del = c.prepareStatement("DELETE FROM sb_hub_pending_payouts WHERE player_uuid=?")) {
                    del.setString(1, playerUuid.toString()); del.executeUpdate();
                }
            } catch (Exception e) { plugin.getLogger().warning("deliverCoins: " + e.getMessage()); }

            // Deliver items
            try (Connection c = ds.getConnection();
                 PreparedStatement ps = c.prepareStatement("SELECT * FROM sb_hub_pending_items WHERE player_uuid=?")) {
                ps.setString(1, playerUuid.toString());
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        String productId = rs.getString("product_id");
                        int qty = rs.getInt("quantity");
                        plugin.getHubRegistry().getBazaarProduct(productId).ifPresent(prod -> {
                            org.bukkit.inventory.ItemStack item = new org.bukkit.inventory.ItemStack(prod.getDisplayMaterial(), Math.max(1, qty));
                            org.bukkit.Bukkit.getScheduler().runTask(plugin, () -> {
                                if (player.getInventory().firstEmpty() == -1)
                                    player.getWorld().dropItemNaturally(player.getLocation(), item);
                                else player.getInventory().addItem(item);
                                player.sendMessage("§6[§eBazaar§6] §aReceived pending items: §e" + item.getAmount() + "x " + prod.getDisplayName());
                            });
                        });
                    }
                }
                try (PreparedStatement del = c.prepareStatement("DELETE FROM sb_hub_pending_items WHERE player_uuid=?")) {
                    del.setString(1, playerUuid.toString()); del.executeUpdate();
                }
            } catch (Exception e) { plugin.getLogger().warning("deliverItems: " + e.getMessage()); }
        });
    }

    public void shutdown() { exec.shutdown(); }

    // ------------------------------------------------------------------
    // Pool borrow
    // ------------------------------------------------------------------

    public static DataSource borrowDataSource(SBHub plugin) {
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

    private record PDS(MySQLManager m) implements DataSource {
        public Connection getConnection() throws SQLException { return m.getConnection(); }
        public Connection getConnection(String u, String p) throws SQLException { return m.getConnection(); }
        public PrintWriter getLogWriter(){return null;} public void setLogWriter(PrintWriter o){}
        public void setLoginTimeout(int s){} public int getLoginTimeout(){return 0;}
        public Logger getParentLogger() throws java.sql.SQLFeatureNotSupportedException{throw new java.sql.SQLFeatureNotSupportedException();}
        public <T> T unwrap(Class<T> i) throws SQLException{throw new SQLException();}
        public boolean isWrapperFor(Class<?> i){return false;}
    }
}
