package com.peropixel.sbvips.firesale;

import com.peropixel.sbvips.SBVIPs;
import com.peropixel.sbvips.shop.ShopEntry;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class FireSaleManager {

    public static final class Offer {
        public final String id;
        public final String name;
        public final String itemId;
        public final Material material;
        public final ShopEntry.Rarity rarity;
        public final long originalPrice;
        public final long salePrice;
        public final int discountPct;
        public int stock;
        public final int maxPerPlayer;
        public final long start;
        public final long end;
        public boolean enabled;

        public Offer(String id, String name, String itemId, Material material, ShopEntry.Rarity rarity,
                     long original, long sale, int stock, int maxPerPlayer, long start, long end) {
            this.id = id; this.name = name; this.itemId = itemId; this.material = material; this.rarity = rarity;
            this.originalPrice = original; this.salePrice = sale;
            this.discountPct = original <= 0 ? 0 : (int) Math.round((1.0 - (double) sale / original) * 100);
            this.stock = stock; this.maxPerPlayer = maxPerPlayer; this.start = start; this.end = end;
            this.enabled = true;
        }

        public boolean active() {
            long now = System.currentTimeMillis();
            return enabled && now >= start && now < end && stock > 0;
        }
    }

    private final SBVIPs plugin;
    private final List<Offer> offers = new ArrayList<>();
    private final Map<String, Integer> buys = new ConcurrentHashMap<>();
    private final SetLock locks = new SetLock();

    public FireSaleManager(SBVIPs plugin) { this.plugin = plugin; }

    public List<Offer> activeOffers() {
        return offers.stream().filter(Offer::active).toList();
    }

    public Offer get(String id) {
        return offers.stream().filter(o -> o.id.equals(id)).findFirst().orElse(null);
    }

    public Offer create(String id, String name, String itemId, Material mat, long original, int discountPct,
                        int stock, int limit, long durationMs) {
        long sale = Math.max(1, Math.round(original * (100 - discountPct) / 100.0));
        long now = System.currentTimeMillis();
        Offer o = new Offer(id, name, itemId, mat, ShopEntry.Rarity.LEGENDARY, original, sale, stock, limit, now, now + durationMs);
        offers.removeIf(x -> x.id.equals(id));
        offers.add(o);
        return o;
    }

    public boolean stop(String id) {
        Offer o = get(id);
        if (o == null) return false;
        o.enabled = false;
        return true;
    }

    public boolean buy(Player player, String offerId) {
        if (!locks.tryLock(player.getUniqueId())) {
            player.sendMessage("§cPurchase already in progress.");
            return false;
        }
        try {
            Offer o = get(offerId);
            if (o == null || !o.active()) {
                player.sendMessage("§cThat Fire Sale offer is not active.");
                return false;
            }
            String key = player.getUniqueId() + ":" + o.id;
            int count = buys.getOrDefault(key, 0);
            if (o.maxPerPlayer > 0 && count >= o.maxPerPlayer) {
                player.sendMessage("§cYou already bought this Fire Sale offer.");
                return false;
            }
            if (!plugin.gems().canAfford(player.getUniqueId(), o.salePrice)) {
                player.sendMessage("§cNot enough Gems. Need " + plugin.gems().format(o.salePrice) + "§c.");
                return false;
            }
            o.stock--;
            var item = plugin.integrations().createItem(o.itemId, o.material, o.name);
            Map<Integer, org.bukkit.inventory.ItemStack> overflow = player.getInventory().addItem(item);
            overflow.values().forEach(i -> player.getWorld().dropItemNaturally(player.getLocation(), i));
            if (!plugin.gems().removeGems(player.getUniqueId(), o.salePrice, "FIRE_SALE_PURCHASE", "firesale", null, o.id)) {
                o.stock++;
                player.sendMessage("§cGem deduction failed.");
                return false;
            }
            buys.put(key, count + 1);
            player.sendMessage("§6🔥 Purchased §f" + o.name + " §6for " + plugin.gems().format(o.salePrice) + "§6.");
            return true;
        } finally {
            locks.unlock(player.getUniqueId());
        }
    }

    private static final class SetLock {
        private final java.util.Set<UUID> set = ConcurrentHashMap.newKeySet();
        boolean tryLock(UUID id) { return set.add(id); }
        void unlock(UUID id) { set.remove(id); }
    }
}
