package com.peropixel.sbvips.shop;

import com.peropixel.sbvips.SBVIPs;
import com.peropixel.sbvips.boosts.BoostType;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public final class PaidShopManager {

    public record Rotation(String id, long startedAt, long endsAt, List<ShopEntry> entries) {}

    private final SBVIPs plugin;
    private final List<ShopEntry> catalog = new ArrayList<>();
    private Rotation current;
    private final Map<String, Integer> playerBuys = new ConcurrentHashMap<>(); // uuid:entry -> count
    private final Set<UUID> purchaseLocks = ConcurrentHashMap.newKeySet();
    private final Random rng = new Random();

    public PaidShopManager(SBVIPs plugin) {
        this.plugin = plugin;
        loadCatalog();
        rotate(true);
        long ticks = 20L * 60L; // check every minute
        Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            if (current == null || System.currentTimeMillis() >= current.endsAt()) rotate(false);
        }, ticks, ticks);
    }

    public void loadCatalog() {
        catalog.clear();
        File f = new File(plugin.getDataFolder(), "shop-catalog.yml");
        if (!f.exists()) plugin.saveResource("shop-catalog.yml", false);
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(f);
        ConfigurationSection sec = yaml.getConfigurationSection("entries");
        if (sec == null) return;
        for (String id : sec.getKeys(false)) {
            ConfigurationSection e = sec.getConfigurationSection(id);
            if (e == null) continue;
            Material mat = Material.matchMaterial(e.getString("material", "CHEST"));
            catalog.add(new ShopEntry(
                id,
                e.getString("name", id),
                e.getString("description", ""),
                ShopEntry.Rarity.valueOf(e.getString("rarity", "RARE").toUpperCase()),
                ShopEntry.RewardType.valueOf(e.getString("reward_type", "ITEM").toUpperCase()),
                e.getString("reward_id", id),
                e.getLong("price", 50),
                ShopEntry.StockType.valueOf(e.getString("stock_type", "ROTATION").toUpperCase()),
                e.getInt("stock", 20),
                e.getInt("purchase_limit", 1),
                e.getInt("weight", 10),
                mat == null ? Material.CHEST : mat,
                e.getBoolean("enabled", true)
            ));
        }
        plugin.getLogger().info("Paid shop catalog: " + catalog.size() + " entries.");
    }

    public synchronized boolean rotate(boolean force) {
        int needL = plugin.getConfig().getInt("shop.minimum_legendary", 4);
        int nL = plugin.getConfig().getInt("shop.entries.legendary", 4);
        int nE = plugin.getConfig().getInt("shop.entries.epic", 3);
        int nR = plugin.getConfig().getInt("shop.entries.rare", 2);
        List<ShopEntry> next = null;
        for (int attempt = 0; attempt < 12; attempt++) {
            List<ShopEntry> pick = new ArrayList<>();
            pick.addAll(weighted(ShopEntry.Rarity.LEGENDARY, nL));
            pick.addAll(weighted(ShopEntry.Rarity.EPIC, nE));
            pick.addAll(weighted(ShopEntry.Rarity.RARE, nR));
            long legends = pick.stream().filter(e -> e.rarity == ShopEntry.Rarity.LEGENDARY).count();
            if (legends >= needL && pick.size() >= needL) {
                next = pick;
                break;
            }
        }
        if (next == null) {
            plugin.getLogger().severe("Shop rotation failed legendary requirement. Keeping previous.");
            if (current == null) {
                // last-resort: take first 4 legendaries from catalog
                next = new ArrayList<>();
                catalog.stream().filter(e -> e.rarity == ShopEntry.Rarity.LEGENDARY && e.enabled).limit(needL).map(ShopEntry::copy).forEach(next::add);
                if (next.size() < needL) {
                    plugin.getLogger().severe("Catalog does not contain 4 legendaries — rotation not published.");
                    return false;
                }
            } else return false;
        }
        long hours = plugin.getConfig().getLong("shop.rotation_hours", 24);
        long now = System.currentTimeMillis();
        current = new Rotation(UUID.randomUUID().toString(), now, now + hours * 3_600_000L, next);
        playerBuys.clear();
        plugin.getLogger().info("Published paid shop rotation " + current.id() + " with " + next.size() + " items.");
        return true;
    }

    private List<ShopEntry> weighted(ShopEntry.Rarity rarity, int count) {
        List<ShopEntry> pool = catalog.stream().filter(e -> e.enabled && e.rarity == rarity).toList();
        List<ShopEntry> out = new ArrayList<>();
        if (pool.isEmpty() || count <= 0) return out;
        List<ShopEntry> bag = new ArrayList<>(pool);
        Collections.shuffle(bag, rng);
        for (int i = 0; i < Math.min(count, bag.size()); i++) out.add(bag.get(i).copy());
        return out;
    }

    public Rotation current() { return current; }

    public ShopEntry entry(String id) {
        if (current == null) return null;
        return current.entries().stream().filter(e -> e.id.equals(id)).findFirst().orElse(null);
    }

    public long remainingMs() {
        return current == null ? 0 : Math.max(0, current.endsAt() - System.currentTimeMillis());
    }

    public boolean purchase(Player player, String entryId) {
        if (!purchaseLocks.add(player.getUniqueId())) {
            player.sendMessage("§cPurchase already in progress.");
            return false;
        }
        try {
            ShopEntry e = entry(entryId);
            if (e == null || !e.enabled) { player.sendMessage("§cThat offer is no longer available."); return false; }
            if (e.price <= 0) { player.sendMessage("§cInvalid price."); return false; }
            String key = player.getUniqueId() + ":" + current.id() + ":" + e.id;
            int bought = playerBuys.getOrDefault(key, 0);
            if (e.purchaseLimit > 0 && bought >= e.purchaseLimit) {
                player.sendMessage("§cYou already bought the maximum for this rotation.");
                return false;
            }
            if (e.stockType != ShopEntry.StockType.UNLIMITED && e.stock <= 0) {
                player.sendMessage("§cOut of stock.");
                return false;
            }
            if (!plugin.gems().canAfford(player.getUniqueId(), e.price)) {
                player.sendMessage("§cNot enough Gems. Need " + plugin.gems().format(e.price) + "§c.");
                return false;
            }

            // reserve stock
            if (e.stockType != ShopEntry.StockType.UNLIMITED) e.stock--;

            if (!grant(player, e)) {
                if (e.stockType != ShopEntry.StockType.UNLIMITED) e.stock++;
                player.sendMessage("§cCould not grant the reward. Gems were not taken.");
                return false;
            }
            if (!plugin.gems().removeGems(player.getUniqueId(), e.price, "SHOP_PURCHASE", "paidshop", null, e.id)) {
                player.sendMessage("§cGem deduction failed.");
                return false;
            }
            playerBuys.put(key, bought + 1);
            player.sendMessage("§aPurchased §f" + e.name + " §afor " + plugin.gems().format(e.price) + "§a.");
            return true;
        } finally {
            purchaseLocks.remove(player.getUniqueId());
        }
    }

    private boolean grant(Player player, ShopEntry e) {
        try {
            switch (e.rewardType) {
                case ITEM -> {
                    var item = plugin.integrations().createItem(e.rewardId, e.material, e.name);
                    Map<Integer, org.bukkit.inventory.ItemStack> overflow = player.getInventory().addItem(item);
                    overflow.values().forEach(i -> player.getWorld().dropItemNaturally(player.getLocation(), i));
                    return true;
                }
                case COINS -> {
                    double coins = 0;
                    try { coins = Double.parseDouble(e.rewardId); } catch (Exception ignored) {}
                    if (coins <= 0) coins = 10000;
                    boolean ok = plugin.integrations().depositCoins(player, coins, "Paid shop: " + e.id);
                    if (!ok) {
                        player.sendMessage("§cEconomy plugin is unavailable.");
                        return false;
                    }
                    return true;
                }
                case BOOST -> {
                    BoostType type = BoostType.valueOf(e.rewardId.toUpperCase());
                    return plugin.boosts().activateBoost(player.getUniqueId(), type,
                        plugin.boosts().defaultDurationMs(), plugin.boosts().defaultMultiplier());
                }
                case ISLAND_EXPAND -> {
                    if (!plugin.integrations().expandIsland(player)) {
                        player.sendMessage("§cIsland expansion was rejected.");
                        return false;
                    }
                    return true;
                }
                case ENTITLEMENT -> {
                    plugin.entitlements().grant(player.getUniqueId(), e.rewardId, "SHOP", 0);
                    return true;
                }
            }
        } catch (Exception ex) {
            plugin.getLogger().warning("Grant failed: " + ex.getMessage());
            return false;
        }
        return false;
    }
}
