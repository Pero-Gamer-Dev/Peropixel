package com.peropixel.sbeconomy.auction.database;

import com.peropixel.sbeconomy.SBEconomy;
import com.peropixel.sbeconomy.auction.model.AuctionListing;
import com.peropixel.sbeconomy.auction.model.AuctionListing.ListingType;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.io.BukkitObjectInputStream;
import org.bukkit.util.io.BukkitObjectOutputStream;

import javax.sql.DataSource;
import java.io.*;
import java.sql.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

public class AuctionRepository {

    private final SBEconomy plugin;
    private final DataSource ds;
    private final ExecutorService exec;

    public AuctionRepository(SBEconomy plugin, DataSource ds) {
        this.plugin = plugin; this.ds = ds;
        AtomicInteger c = new AtomicInteger(1);
        exec = Executors.newFixedThreadPool(2, r -> { Thread t = new Thread(r,"SBEconomy-AH-"+c.getAndIncrement()); t.setDaemon(true); return t; });
    }

    public void createTables() throws SQLException {
        try (Connection c = ds.getConnection(); Statement s = c.createStatement()) {
            s.execute("""
                CREATE TABLE IF NOT EXISTS sb_auction_listings (
                  listing_id       VARCHAR(36)  NOT NULL PRIMARY KEY,
                  seller_uuid      VARCHAR(36)  NOT NULL,
                  seller_name      VARCHAR(64)  NOT NULL,
                  item_data        LONGBLOB     NOT NULL,
                  listing_type     VARCHAR(10)  NOT NULL DEFAULT 'BIN',
                  start_price      DOUBLE       NOT NULL DEFAULT 0,
                  bin_price        DOUBLE       NOT NULL DEFAULT 0,
                  current_bid      DOUBLE       NOT NULL DEFAULT 0,
                  bidder_uuid      VARCHAR(36)  NULL,
                  bidder_name      VARCHAR(64)  NULL,
                  listed_at        BIGINT       NOT NULL,
                  expires_at       BIGINT       NOT NULL,
                  sold             TINYINT(1)   NOT NULL DEFAULT 0,
                  cancelled        TINYINT(1)   NOT NULL DEFAULT 0,
                  category         VARCHAR(32)  NOT NULL DEFAULT 'Misc',
                  INDEX idx_seller (seller_uuid),
                  INDEX idx_active (sold, cancelled, expires_at),
                  INDEX idx_cat    (category)
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4
                """);
        }
        plugin.getLogger().info("Auction tables verified.");
    }

    public CompletableFuture<Void> saveListing(AuctionListing listing) {
        return CompletableFuture.runAsync(() -> {
            String sql = """
                INSERT INTO sb_auction_listings
                  (listing_id,seller_uuid,seller_name,item_data,listing_type,start_price,bin_price,current_bid,bidder_uuid,bidder_name,listed_at,expires_at,sold,cancelled,category)
                VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)
                ON DUPLICATE KEY UPDATE
                  current_bid=?,bidder_uuid=?,bidder_name=?,sold=?,cancelled=?
                """;
            try (Connection c=ds.getConnection(); PreparedStatement ps=c.prepareStatement(sql)) {
                byte[] itemBytes = serialize(listing.getItem());
                ps.setString(1,listing.getListingId()); ps.setString(2,listing.getSellerUuid().toString());
                ps.setString(3,listing.getSellerName()); ps.setBytes(4,itemBytes);
                ps.setString(5,listing.getType().name()); ps.setDouble(6,listing.getStartPrice());
                ps.setDouble(7,listing.getBuyItNowPrice()); ps.setDouble(8,listing.getCurrentBid());
                ps.setString(9,listing.getHighestBidder()!=null?listing.getHighestBidder().toString():null);
                ps.setString(10,listing.getHighestBidderName());
                ps.setLong(11,listing.getListedAt()); ps.setLong(12,listing.getExpiresAt());
                ps.setInt(13,listing.isSold()?1:0); ps.setInt(14,listing.isCancelled()?1:0);
                ps.setString(15,listing.getCategory());
                ps.setDouble(16,listing.getCurrentBid());
                ps.setString(17,listing.getHighestBidder()!=null?listing.getHighestBidder().toString():null);
                ps.setString(18,listing.getHighestBidderName());
                ps.setInt(19,listing.isSold()?1:0); ps.setInt(20,listing.isCancelled()?1:0);
                ps.executeUpdate();
            } catch (Exception e) { plugin.getLogger().severe("saveListing: "+e.getMessage()); }
        }, exec);
    }

    public CompletableFuture<List<AuctionListing>> loadActiveListings() {
        return CompletableFuture.supplyAsync(() -> {
            List<AuctionListing> out = new ArrayList<>();
            String sql = "SELECT * FROM sb_auction_listings WHERE sold=0 AND cancelled=0 ORDER BY listed_at DESC";
            try (Connection c=ds.getConnection(); Statement s=c.createStatement(); ResultSet rs=s.executeQuery(sql)) {
                while (rs.next()) { AuctionListing l = map(rs); if (l!=null) out.add(l); }
            } catch (Exception e) { plugin.getLogger().severe("loadActiveListings: "+e.getMessage()); }
            return out;
        }, exec);
    }

    public CompletableFuture<List<AuctionListing>> loadByPlayer(UUID uuid) {
        return CompletableFuture.supplyAsync(() -> {
            List<AuctionListing> out = new ArrayList<>();
            String sql = "SELECT * FROM sb_auction_listings WHERE seller_uuid=? ORDER BY listed_at DESC LIMIT 50";
            try (Connection c=ds.getConnection(); PreparedStatement ps=c.prepareStatement(sql)) {
                ps.setString(1,uuid.toString());
                try (ResultSet rs=ps.executeQuery()) { while(rs.next()){AuctionListing l=map(rs);if(l!=null)out.add(l);} }
            } catch (Exception e) { plugin.getLogger().severe("loadByPlayer: "+e.getMessage()); }
            return out;
        }, exec);
    }

    private AuctionListing map(ResultSet rs) {
        try {
            byte[] bytes = rs.getBytes("item_data"); if (bytes==null) return null;
            ItemStack item = deserialize(bytes); if (item==null) return null;
            ListingType type = ListingType.valueOf(rs.getString("listing_type"));
            long listedAt = rs.getLong("listed_at"), expiresAt = rs.getLong("expires_at");
            long dur = Math.max(0, expiresAt - listedAt);
            AuctionListing l = new AuctionListing(rs.getString("listing_id"),
                UUID.fromString(rs.getString("seller_uuid")), rs.getString("seller_name"),
                item, type, rs.getDouble("start_price"), dur);
            l.setBuyItNowPrice(rs.getDouble("bin_price")); l.setCurrentBid(rs.getDouble("current_bid"));
            String bid=rs.getString("bidder_uuid"); if(bid!=null) l.setHighestBidder(UUID.fromString(bid),rs.getString("bidder_name"));
            l.setSold(rs.getInt("sold")==1); l.setCancelled(rs.getInt("cancelled")==1);
            return l;
        } catch (Exception e) { plugin.getLogger().warning("AH map: "+e.getMessage()); return null; }
    }

    private byte[] serialize(ItemStack item) throws IOException {
        try (ByteArrayOutputStream bos=new ByteArrayOutputStream(); BukkitObjectOutputStream oos=new BukkitObjectOutputStream(bos)) {
            oos.writeObject(item); return bos.toByteArray();
        }
    }
    private ItemStack deserialize(byte[] bytes) throws IOException, ClassNotFoundException {
        try (BukkitObjectInputStream ois=new BukkitObjectInputStream(new ByteArrayInputStream(bytes))) {
            return (ItemStack) ois.readObject();
        }
    }

    public void shutdown() { exec.shutdown(); }
}
