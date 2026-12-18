package com.peropixel.sbvips.menus;

import com.peropixel.sbvips.SBVIPs;
import com.peropixel.sbvips.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * /rankshop — buy base ranks (VIP, MVP, S) and upgrade along the + chain with gems.
 */
public final class RankShopMenu implements Listener {

    private static final String TITLE = Text.color("&6&l✦ Rank Shop");

    /** Base purchase offers. */
    public record Offer(String rankId, String display, Material icon, long gems, String nextUpgrade, long upgradeCost, String lore) {}

    // Prices: $1 = 10 gems. Base ranks: VIP $20, MVP $50, S $75.
    // Balanced P2W Rank Perks (applied via other plugins through API/permissions):
    // VIP: +5% coin boost, 1 extra minion slot, slight XP bonus
    // MVP: +10% coin boost, 2 extra minion slots, better drop rates, glow cosmetics discount
    // S: +15% coin boost, 3 extra minion slots, priority queue, exclusive badges
    // Plus upgrades increase the percentages by ~3-5% each. Keep economy sinks high so free players stay competitive.
    public static final List<Offer> BASE = List.of(
        new Offer("vip", "VIP", Material.LIME_DYE, 200, "vip_plus", 150, "&aBase VIP rank"),
        new Offer("mvp", "MVP", Material.LIGHT_BLUE_DYE, 500, "mvp_plus", 250, "&bBase MVP rank"),
        new Offer("s", "S", Material.RED_DYE, 750, "s_plus", 350, "&cBase S rank")
    );

    /** Upgrade chain: fromRank -> (toRank, cost). */
    private static final Map<String, Offer> UPGRADES = new LinkedHashMap<>();
    static {
        UPGRADES.put("vip", new Offer("vip_plus", "VIP+", Material.GREEN_DYE, 150, null, 0, "&aUpgrade VIP → VIP+"));
        UPGRADES.put("vip_plus", null);
        UPGRADES.put("mvp", new Offer("mvp_plus", "MVP+", Material.CYAN_DYE, 250, "mvp_plus2", 400, "&bUpgrade MVP → MVP+"));
        UPGRADES.put("mvp_plus", new Offer("mvp_plus2", "MVP++", Material.DIAMOND, 400, null, 0, "&bUpgrade MVP+ → MVP++"));
        UPGRADES.put("s", new Offer("s_plus", "S+", Material.REDSTONE, 350, "ss_plus2", 600, "&cUpgrade S → S+"));
        UPGRADES.put("s_plus", new Offer("ss_plus2", "SS++", Material.NETHERITE_INGOT, 600, "sss_plus3", 1000, "&cUpgrade S+ → SS++"));
        UPGRADES.put("ss_plus2", new Offer("sss_plus3", "SSS+++", Material.NETHER_STAR, 1000, null, 0, "&dUpgrade SS++ → SSS+++"));
    }

    private final SBVIPs plugin;
    private final Map<UUID, String> playerRankCache = new ConcurrentHashMap<>();

    public RankShopMenu(SBVIPs plugin) { this.plugin = plugin; }

    public void open(Player player) {
        Inventory inv = Bukkit.createInventory(new MenuHolder("rankshop"), 45, TITLE);
        // Base ranks row
        int[] baseSlots = {11, 13, 15};
        for (int i = 0; i < BASE.size() && i < baseSlots.length; i++) {
            Offer o = BASE.get(i);
            inv.setItem(baseSlots[i], icon(o, false));
        }
        // Upgrade panel
        inv.setItem(31, named(Material.EXPERIENCE_BOTTLE, "&e&lUpgrade Rank",
            "&7If you own VIP / MVP / S (or a + tier),",
            "&7click here to spend gems and upgrade.",
            "&7Example: MVP → MVP+ → MVP++"));
        inv.setItem(36, named(Material.BARRIER, "&cClose"));
        inv.setItem(40, named(Material.GOLD_INGOT, "&6Your gems: &b" + plugin.gems().getGems(player.getUniqueId())));
        player.openInventory(inv);
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        // Only our own menu. (A leftover "session" check used to hijack every other plugin's GUI.)
        if (!(event.getInventory().getHolder() instanceof MenuHolder mh) || !"rankshop".equals(mh.id)) return;
        event.setCancelled(true);
        if (event.getClickedInventory() != event.getView().getTopInventory()) return;
        if (event.getCurrentItem() == null) return;
        int slot = event.getRawSlot();
        if (slot == 36) { player.closeInventory(); return; }
        if (slot == 31) {
            doUpgrade(player);
            return;
        }
        int[] baseSlots = {11, 13, 15};
        for (int i = 0; i < BASE.size() && i < baseSlots.length; i++) {
            if (slot != baseSlots[i]) continue;
            purchaseBase(player, BASE.get(i));
            return;
        }
    }

    private void purchaseBase(Player player, Offer o) {
        long bal = plugin.gems().getGems(player.getUniqueId());
        if (bal < o.gems()) {
            player.sendMessage(Text.color("&cNot enough gems. Need &b" + o.gems() + "&c."));
            return;
        }
        if (!plugin.gems().removeGems(player.getUniqueId(), o.gems(), "purchase", "rankshop", null, o.rankId())) {
            player.sendMessage(Text.color("&cCould not charge gems."));
            return;
        }
        Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "admins give " + player.getName() + " " + o.rankId());
        playerRankCache.put(player.getUniqueId(), o.rankId());
        player.sendMessage(Text.color("&aPurchased &e" + o.display() + "&a! Use the Upgrade button for + tiers."));
        player.closeInventory();
    }

    private void doUpgrade(Player player) {
        // Prefer cached rank; otherwise try luckperms-style via last purchase cache only
        String current = currentRankId(player);
        if (current == null) {
            player.sendMessage(Text.color("&eBuy a base rank first (VIP / MVP / S), then upgrade."));
            return;
        }
        Offer next = UPGRADES.get(current);
        if (next == null) {
            player.sendMessage(Text.color("&aYou are already at the top of this rank chain."));
            return;
        }
        long cost = next.gems();
        if (plugin.gems().getGems(player.getUniqueId()) < cost) {
            player.sendMessage(Text.color("&cNeed &b" + cost + " &cgems to upgrade to &e" + next.display()));
            return;
        }
        if (!plugin.gems().removeGems(player.getUniqueId(), cost, "upgrade", "rankshop", null, next.rankId())) {
            player.sendMessage(Text.color("&cCould not charge gems."));
            return;
        }
        Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "admins give " + player.getName() + " " + next.rankId());
        playerRankCache.put(player.getUniqueId(), next.rankId());
        player.sendMessage(Text.color("&aUpgraded to &e" + next.display() + "&a!"));
        player.closeInventory();
    }

    /** Current rank from SB-Admins (so upgrades work after restarts); falls back to the last purchase. */
    private String currentRankId(Player player) {
        try {
            org.bukkit.plugin.Plugin admins = Bukkit.getPluginManager().getPlugin("SB-Admins");
            if (admins != null && admins.isEnabled()) {
                Object staff = admins.getClass().getMethod("staff").invoke(admins);
                Object rank = staff.getClass().getMethod("rankOf", UUID.class).invoke(staff, player.getUniqueId());
                if (rank != null) {
                    Object id = rank.getClass().getMethod("id").invoke(rank);
                    if (id instanceof String sId && UPGRADES.containsKey(sId)) return sId;
                }
            }
        } catch (Throwable ignored) { }
        return playerRankCache.get(player.getUniqueId());
    }

    private ItemStack icon(Offer o, boolean upgrade) {
        ItemStack it = new ItemStack(o.icon());
        ItemMeta meta = it.getItemMeta();
        meta.setDisplayName(Text.color("&e" + o.display()));
        List<String> lore = new ArrayList<>();
        lore.add(Text.color(o.lore()));
        lore.add(Text.color("&7Cost: &b" + o.gems() + " gems"));
        if (o.nextUpgrade() != null) lore.add(Text.color("&7Upgrade path available after purchase"));
        lore.add("");
        lore.add(Text.color(upgrade ? "&eClick to upgrade" : "&eClick to buy"));
        meta.setLore(lore);
        it.setItemMeta(meta);
        return it;
    }

    private static ItemStack named(Material m, String name, String... lore) {
        ItemStack it = new ItemStack(m);
        ItemMeta meta = it.getItemMeta();
        meta.setDisplayName(Text.color(name));
        if (lore.length > 0) {
            List<String> l = new ArrayList<>();
            for (String s : lore) l.add(Text.color(s));
            meta.setLore(l);
        }
        it.setItemMeta(meta);
        return it;
    }
}
