package com.peropixel.sbvips;

import com.peropixel.sbvips.menus.RankShopMenu;
import com.peropixel.sbvips.menus.CosmeticShopMenu;

import com.peropixel.sbvips.api.BoostAPI;
import com.peropixel.sbvips.api.GemsAPI;
import com.peropixel.sbvips.api.VIPsAPI;
import com.peropixel.sbvips.boosts.BoostManager;
import com.peropixel.sbvips.commands.VipsCommand;
import com.peropixel.sbvips.firesale.FireSaleManager;
import com.peropixel.sbvips.gems.GemManager;
import com.peropixel.sbvips.lootbox.LootboxManager;
import com.peropixel.sbvips.lootbox.LootboxCommand;
import com.peropixel.sbvips.commands.GiftCommand;
import com.peropixel.sbvips.integrations.Integrations;
import com.peropixel.sbvips.listeners.VipListener;
import com.peropixel.sbvips.menus.FireSaleMenu;
import com.peropixel.sbvips.menus.PaidShopMenu;
import com.peropixel.sbvips.shop.PaidShopManager;
import com.peropixel.sbvips.store.WebStoreService;
import com.peropixel.sbvips.vip.EntitlementManager;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.UUID;

/**
 * SB-VIPs — premium gems, paid shop, fire sales, boosts.
 * Does not own coins, custom items, or island regions.
 */
public final class SBVIPs extends JavaPlugin {

    private GemManager gems;
    private LootboxManager lootboxManager;
    private BoostManager boosts;
    private PaidShopManager shop;
    private FireSaleManager fireSale;
    private EntitlementManager entitlements;
    private WebStoreService store;
    private Integrations integrations;

    private RankShopMenu rankShop;
    private CosmeticShopMenu cosmeticShop;
    private com.peropixel.sbvips.cosmetics.CosmeticManager cosmetics;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        saveResource("shop-catalog.yml", false);

        integrations = new Integrations(this);
        gems = new GemManager(this);
        lootboxManager = new LootboxManager(this);
        boosts = new BoostManager(this);
        entitlements = new EntitlementManager(this);
        store = new WebStoreService(this);
        shop = new PaidShopManager(this);
        fireSale = new FireSaleManager(this);

        Bukkit.getPluginManager().registerEvents(new VipListener(this), this);
        cosmetics = new com.peropixel.sbvips.cosmetics.CosmeticManager(this);
        cosmetics.start();
        rankShop = new RankShopMenu(this);
        cosmeticShop = new CosmeticShopMenu(this);
        Bukkit.getPluginManager().registerEvents(rankShop, this);
        Bukkit.getPluginManager().registerEvents(cosmeticShop, this);

        VipsCommand cmd = new VipsCommand(this);
        bind("paidshop", cmd);
        bind("firesale", cmd);
        bind("vips", cmd);
        bind("rankshop", cmd);
        bind("cosmaticshop", cmd);
        getCommand("lootbox").setExecutor(new LootboxCommand(this));
        getCommand("gift").setExecutor(new GiftCommand(this));
        getServer().getPluginManager().registerEvents(new org.bukkit.event.Listener() {
            @org.bukkit.event.EventHandler
            public void onJoin(org.bukkit.event.player.PlayerJoinEvent e) { cosmetics.onJoin(e.getPlayer()); }
        }, this);

        VIPsAPI api = new VIPsAPI() {
            @Override public GemsAPI gems() { return gems; }
            @Override public BoostAPI boosts() { return boosts; }
            @Override public void openPaidShop(Player player) { PaidShopMenu.open(SBVIPs.this, player); }
            @Override public void openFireSale(Player player) { FireSaleMenu.open(SBVIPs.this, player); }
            @Override public boolean hasEntitlement(Player player, String id) { return entitlements.has(player.getUniqueId(), id); }
            @Override public boolean grantStorePurchase(String purchaseId, UUID player, String productId, long gemsAmt, String signature) {
                return store.grant(purchaseId, player, productId, gemsAmt, signature);
            }
        };
        Bukkit.getServicesManager().register(VIPsAPI.class, api, this, ServicePriority.Normal);
        Bukkit.getServicesManager().register(GemsAPI.class, gems, this, ServicePriority.Normal);
        Bukkit.getServicesManager().register(BoostAPI.class, boosts, this, ServicePriority.Normal);

        getLogger().info("SB-VIPs enabled — 10 Gems = $1 USD reference.");
        getLogger().info("SB-Economy: " + on("SB-Economy"));
        getLogger().info("SB-Items: " + on("SB-Items"));
        getLogger().info("SB-Islands: " + on("SB-Islands"));
    }

    @Override
    public void onDisable() {
        if (gems != null) gems.save();
        if (entitlements != null) entitlements.save();
        if (cosmetics != null) cosmetics.stop();
        Bukkit.getServicesManager().unregisterAll(this);
        getLogger().info("SB-VIPs disabled. Gem balances saved.");
    }

    private void bind(String name, VipsCommand cmd) {
        var c = getCommand(name);
        if (c == null) { getLogger().severe("Missing command: " + name); return; }
        c.setExecutor(cmd);
        c.setTabCompleter(cmd);
    }

    private String on(String n) {
        return Bukkit.getPluginManager().getPlugin(n) != null ? "ACTIVE" : "not installed";
    }

    public GemManager gems() { return gems; }
    public LootboxManager getLootboxManager() { return lootboxManager; }
    public BoostManager boosts() { return boosts; }
    public PaidShopManager shop() { return shop; }
    public FireSaleManager fireSale() { return fireSale; }
    public EntitlementManager entitlements() { return entitlements; }
    public WebStoreService store() { return store; }
    public Integrations integrations() { return integrations; }
    public RankShopMenu rankShop() { return rankShop; }
    public CosmeticShopMenu cosmeticShop() { return cosmeticShop; }
    /** Equipped-cosmetic lookups for SB-Admins / SB-Minions (called by reflection). */
    public com.peropixel.sbvips.cosmetics.CosmeticManager cosmetics() { return cosmetics; }
}
