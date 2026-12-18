package com.peropixel.sbzones.gui;

import com.peropixel.sbzones.SBZones;
import com.peropixel.sbzones.model.flag.ZoneFlag;
import com.peropixel.sbzones.model.zone.*;
import net.md_5.bungee.api.ChatColor;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.inventory.*;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 54-slot Zone Admin GUI.
 *
 * Main view  — lists all zones with status, type, world, size.
 * Detail view — shows flags, block rules, regen status, edit buttons.
 */
public class ZoneGUI implements Listener {

    private static final String TITLE_MAIN   = ChatColor.DARK_PURPLE + "✦ Zone Manager";
    private static final String TITLE_DETAIL = ChatColor.DARK_PURPLE + "✦ Zone: ";

    private static final int[] ZONE_SLOTS = {
        9,10,11,12,13,14,15,16,17,
        18,19,20,21,22,23,24,25,26,
        27,28,29,30,31,32,33,34,35,
        36,37,38,39,40,41,42,43,44
    };

    private final SBZones plugin;
    private final Map<UUID, Integer> pages      = new ConcurrentHashMap<>();
    private final Map<UUID, String>  detailZone = new ConcurrentHashMap<>();

    public ZoneGUI(SBZones plugin) { this.plugin = plugin; }

    // ------------------------------------------------------------------
    // Main list view
    // ------------------------------------------------------------------

    public void openMain(Player player) {
        pages.putIfAbsent(player.getUniqueId(), 0);
        Inventory inv = Bukkit.createInventory(null, 54, TITLE_MAIN);
        renderMain(player, inv);
        player.openInventory(inv);
    }

    private void renderMain(Player player, Inventory inv) {
        border(inv);
        int pg = pages.getOrDefault(player.getUniqueId(), 0);
        List<Zone> zones = plugin.getZoneRegistry().getAll().stream()
            .sorted(Comparator.comparing(Zone::getZoneId)).toList();

        int start = pg * ZONE_SLOTS.length;
        for (int i = 0; i < ZONE_SLOTS.length; i++) {
            int idx = start + i;
            if (idx < zones.size()) inv.setItem(ZONE_SLOTS[i], zoneIcon(zones.get(idx)));
            else inv.setItem(ZONE_SLOTS[i], g());
        }

        // Header
        inv.setItem(4, named(Material.NETHER_STAR, "§6✦ Zone Manager",
            "§7Total zones: §e" + zones.size(),
            "§7Regen queue: §e" + plugin.getRegenEngine().getTotalPending() + " blocks",
            "", "§eClick a zone to view/edit."));

        // Nav
        inv.setItem(45, pg > 0 ? named(Material.ARROW,"§e← Prev") : g());
        inv.setItem(53, start + ZONE_SLOTS.length < zones.size() ? named(Material.ARROW,"§eNext →") : g());
        inv.setItem(49, named(Material.LIME_CONCRETE, "§a+ Create Zone", "§7Use §e/zone create §7to make a new zone."));
        inv.setItem(8,  named(Material.BARRIER, "§cClose"));
    }

    private ItemStack zoneIcon(Zone z) {
        ZoneRegion r = z.getRegion();
        String enabled = z.isEnabled() ? "§aEnabled" : "§cDisabled";
        String regenPending = z.isRegenEnabled() ? "§e" + plugin.getRegenEngine().getPendingCount(z.getZoneId()) + " blocks pending" : "§8Off";
        return named(z.getType().getGuiIcon(),
            z.getType().getColor() + z.getType().getIcon() + " §f" + z.getDisplayName(),
            "§7ID: §e" + z.getZoneId(),
            "§7World: §f" + r.getWorldName(),
            "§7Size: §f" + r.getSizeX() + "×" + r.getSizeY() + "×" + r.getSizeZ() + " §8(" + r.volume() + " blocks)",
            "§7Priority: §f" + z.getPriority(),
            "§7Status: " + enabled,
            "§7Regen: " + regenPending,
            "", "§eClick to manage");
    }

    // ------------------------------------------------------------------
    // Zone detail view
    // ------------------------------------------------------------------

    public void openDetail(Player player, Zone zone) {
        detailZone.put(player.getUniqueId(), zone.getZoneId());
        Inventory inv = Bukkit.createInventory(null, 54, TITLE_DETAIL + zone.getZoneId());
        renderDetail(player, inv, zone);
        player.openInventory(inv);
    }

    private void renderDetail(Player player, Inventory inv, Zone zone) {
        border(inv);

        // Zone summary (slot 4)
        ZoneRegion r = zone.getRegion();
        inv.setItem(4, named(zone.getType().getGuiIcon(),
            zone.getType().getColor() + zone.getType().getIcon() + " §f" + zone.getDisplayName(),
            "§7ID: §e" + zone.getZoneId(),
            "§7Type: " + zone.getType().getColor() + zone.getType().getDisplayName(),
            "§7World: §f" + r.getWorldName(),
            "§7Region: §f" + r.toCompactString(),
            "§7Volume: §f" + r.volume() + " blocks",
            "§7Priority: §f" + zone.getPriority(),
            "§7Created by: §f" + zone.getCreatedBy()));

        // Block flags row (slots 9-17)
        inv.setItem(9,  flagToggle(zone, ZoneFlag.BLOCK_BREAK,   Material.IRON_PICKAXE, "Block Break"));
        inv.setItem(10, flagToggle(zone, ZoneFlag.BLOCK_PLACE,   Material.BRICKS,       "Block Place"));
        inv.setItem(11, flagToggle(zone, ZoneFlag.CROP_ONLY_MATURE, Material.WHEAT,     "Crop Mature Only"));
        inv.setItem(12, flagToggle(zone, ZoneFlag.CONTAINER_ACCESS, Material.CHEST,     "Container Access"));
        inv.setItem(13, flagToggle(zone, ZoneFlag.FISHING,       Material.FISHING_ROD,  "Fishing"));
        inv.setItem(14, flagToggle(zone, ZoneFlag.ITEM_DROP,     Material.DIAMOND,      "Item Drop"));
        inv.setItem(15, flagToggle(zone, ZoneFlag.ITEM_PICKUP,   Material.HOPPER,       "Item Pickup"));

        // PvP/PvE/Mob row (slots 18-26)
        inv.setItem(18, flagToggle(zone, ZoneFlag.PVP,           Material.IRON_SWORD,   "PvP"));
        inv.setItem(19, flagToggle(zone, ZoneFlag.PVE,           Material.BOW,          "PvE"));
        inv.setItem(20, flagToggle(zone, ZoneFlag.MOB_SPAWN,     Material.ZOMBIE_SPAWN_EGG, "Mob Spawn"));
        inv.setItem(21, flagToggle(zone, ZoneFlag.MOB_DAMAGE,    Material.SHIELD,       "Mob Damage"));
        inv.setItem(22, flagToggle(zone, ZoneFlag.EXPLOSION,     Material.TNT,          "Explosions"));
        inv.setItem(23, flagToggle(zone, ZoneFlag.FIRE_SPREAD,   Material.FLINT_AND_STEEL, "Fire Spread"));
        inv.setItem(24, flagToggle(zone, ZoneFlag.FLUID_FLOW,    Material.WATER_BUCKET, "Fluid Flow"));
        inv.setItem(25, flagToggle(zone, ZoneFlag.PISTON,        Material.PISTON,       "Pistons"));

        // Regen row (slots 27-35)
        inv.setItem(27, flagToggle(zone, ZoneFlag.REGEN_ENABLED, Material.GRASS_BLOCK,  "Regen Enabled"));
        inv.setItem(28, flagToggle(zone, ZoneFlag.REGEN_RANDOM,  Material.ENDER_PEARL,  "Random Regen"));
        inv.setItem(29, flagToggle(zone, ZoneFlag.TREE_REGEN,    Material.OAK_SAPLING,  "Tree Regen"));
        inv.setItem(30, named(Material.CLOCK, "§eRegen Delay",
            "§7Current: §f" + zone.getRegenDelayTicks() + " ticks §8(" + zone.getRegenDelayTicks()/20 + "s)",
            "§7Pending: §e" + plugin.getRegenEngine().getPendingCount(zone.getZoneId()) + " blocks",
            "", "§7Use §e/zone flag " + zone.getZoneId() + " regen-delay-ticks <val>"));
        inv.setItem(31, named(Material.COMPARATOR, "§eRegen Speed",
            "§7Current: §f" + zone.getRegenSpeedTicks() + " ticks between restores",
            "§7Use §e/zone flag " + zone.getZoneId() + " regen-speed-ticks <val>"));

        // Action row (slots 37-43)
        inv.setItem(37, named(zone.isEnabled() ? Material.LIME_DYE : Material.RED_DYE,
            zone.isEnabled() ? "§a■ Zone Enabled" : "§c■ Zone Disabled",
            "§7Click to toggle"));
        inv.setItem(38, named(Material.ORANGE_DYE, "§6Edit Messages",
            "§7Entry: §f" + shorten(zone.getEntryMessage()),
            "§7Exit:  §f" + shorten(zone.getExitMessage()),
            "§7Deny:  §f" + shorten(zone.getDenyMessage()),
            "", "§7Use §e/zone flag §7to change messages"));
        inv.setItem(39, named(Material.BOOK, "§bBlock Rules",
            "§7Allowed break: §e" + zone.getAllowedBreak().size() + " materials",
            "§7Allowed place: §e" + zone.getAllowedPlace().size() + " materials",
            "", "§7Use §e/zone addblock §7/ §e/zone removeblock"));
        inv.setItem(40, named(Material.POTION, "§dAccess Requirements",
            "§7Skill req: §f" + zone.getFlag(ZoneFlag.MIN_SKILL_LEVEL),
            "§7Collection req: §f" + zone.getFlag(ZoneFlag.MIN_COLLECTION_TIER),
            "§7Bypass perm: §f" + zone.getBypassPermission(),
            "", "§7Use §e/zone flag §7to configure"));
        inv.setItem(41, named(Material.REDSTONE, "§cDelete Zone",
            "§cThis will permanently delete the zone!",
            "§7Use §e/zone delete " + zone.getZoneId() + " §7to confirm."));
        inv.setItem(42, named(Material.COMPASS, "§eTeleport to Center",
            "§7Click to teleport to zone center"));
        inv.setItem(43, named(Material.FILLED_MAP, "§7Zone Info (Text)",
            "§7Click to print full zone details in chat"));

        // Nav
        inv.setItem(0, named(Material.ARROW, "§eBack", "§7Return to zone list"));
        inv.setItem(8, named(Material.BARRIER, "§cClose"));
    }

    // ------------------------------------------------------------------
    // Click handler
    // ------------------------------------------------------------------

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        String title = event.getView().getTitle();
        boolean isMain   = TITLE_MAIN.equals(title);
        boolean isDetail = title.startsWith(TITLE_DETAIL);
        if (!isMain && !isDetail) return;
        event.setCancelled(true);
        if (event.getCurrentItem() == null || event.getCurrentItem().getType() == Material.AIR) return;

        int slot = event.getRawSlot();
        UUID uid = player.getUniqueId();

        // ── MAIN VIEW ─────────────────────────────────────────────
        if (isMain) {
            if (slot == 8)  { player.closeInventory(); return; }
            if (slot == 45) { pages.merge(uid,-1,(a,b)->Math.max(0,a+b)); refreshMain(player); return; }
            if (slot == 53) { pages.merge(uid, 1, Integer::sum); refreshMain(player); return; }

            int pg = pages.getOrDefault(uid, 0);
            List<Zone> zones = plugin.getZoneRegistry().getAll().stream().sorted(Comparator.comparing(Zone::getZoneId)).toList();
            int start = pg * ZONE_SLOTS.length;
            for (int i = 0; i < ZONE_SLOTS.length; i++) {
                if (slot == ZONE_SLOTS[i]) {
                    int idx = start + i;
                    if (idx < zones.size()) { player.closeInventory(); openDetail(player, zones.get(idx)); }
                    return;
                }
            }
        }

        // ── DETAIL VIEW ───────────────────────────────────────────
        if (isDetail) {
            String zid = detailZone.get(uid); if (zid == null) return;
            Zone zone = plugin.getZoneRegistry().get(zid).orElse(null); if (zone == null) return;

            if (slot == 0)  { player.closeInventory(); openMain(player); return; }
            if (slot == 8)  { player.closeInventory(); return; }

            // Toggle flags
            Map<Integer, ZoneFlag> toggleSlots = new java.util.HashMap<>();
            toggleSlots.put(9, ZoneFlag.BLOCK_BREAK); toggleSlots.put(10, ZoneFlag.BLOCK_PLACE); toggleSlots.put(11, ZoneFlag.CROP_ONLY_MATURE);
            toggleSlots.put(12, ZoneFlag.CONTAINER_ACCESS); toggleSlots.put(13, ZoneFlag.FISHING);
            toggleSlots.put(14, ZoneFlag.ITEM_DROP); toggleSlots.put(15, ZoneFlag.ITEM_PICKUP);
            toggleSlots.put(18, ZoneFlag.PVP); toggleSlots.put(19, ZoneFlag.PVE); toggleSlots.put(20, ZoneFlag.MOB_SPAWN);
            toggleSlots.put(21, ZoneFlag.MOB_DAMAGE); toggleSlots.put(22, ZoneFlag.EXPLOSION);
            toggleSlots.put(23, ZoneFlag.FIRE_SPREAD); toggleSlots.put(24, ZoneFlag.FLUID_FLOW); toggleSlots.put(25, ZoneFlag.PISTON);
            toggleSlots.put(27, ZoneFlag.REGEN_ENABLED); toggleSlots.put(28, ZoneFlag.REGEN_RANDOM); toggleSlots.put(29, ZoneFlag.TREE_REGEN);
            if (toggleSlots.containsKey(slot)) {
                ZoneFlag flag = toggleSlots.get(slot);
                zone.setFlag(flag, !zone.getFlagBool(flag));
                plugin.getRepository().save(zone);
                refreshDetail(player, zone);
                player.sendMessage("§a[Zones] §f" + flag.getDescription() + " §a→ §e" + zone.getFlagBool(flag));
                return;
            }

            if (slot == 37) { // Enable/disable
                zone.setFlag(ZoneFlag.ENABLED, !zone.isEnabled());
                plugin.getRepository().save(zone);
                refreshDetail(player, zone);
                player.sendMessage("§a[Zones] Zone " + (zone.isEnabled() ? "§aenabled" : "§cdisabled"));
                return;
            }
            if (slot == 42) { // Teleport to center
                World w = Bukkit.getWorld(zone.getRegion().getWorldName());
                if (w != null) {
                    player.closeInventory();
                    player.teleport(zone.getRegion().getCenter(w));
                    player.sendMessage("§a[Zones] Teleported to §e" + zone.getDisplayName());
                }
                return;
            }
            if (slot == 43) { // Print info
                player.closeInventory();
                printZoneInfo(player, zone);
                return;
            }
        }
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        if (!(event.getPlayer() instanceof Player p)) return;
        String title = event.getView().getTitle();
        if (TITLE_MAIN.equals(title))          pages.remove(p.getUniqueId());
        if (title.startsWith(TITLE_DETAIL))    detailZone.remove(p.getUniqueId());
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private ItemStack flagToggle(Zone zone, ZoneFlag flag, Material mat, String label) {
        boolean val = zone.getFlagBool(flag);
        return named(val ? mat : Material.GRAY_STAINED_GLASS_PANE,
            (val ? "§a■ " : "§c■ ") + label,
            "§7" + flag.getDescription(),
            "§7Value: " + (val ? "§atrue" : "§cfalse"),
            "", "§eClick to toggle");
    }

    private void refreshMain(Player p) {
        Inventory top = p.getOpenInventory().getTopInventory();
        if (top != null && TITLE_MAIN.equals(p.getOpenInventory().getTitle())) renderMain(p, top);
    }

    private void refreshDetail(Player p, Zone zone) {
        Inventory top = p.getOpenInventory().getTopInventory();
        if (top != null && p.getOpenInventory().getTitle().startsWith(TITLE_DETAIL)) renderDetail(p, top, zone);
    }

    private void printZoneInfo(Player p, Zone zone) {
        ZoneRegion r = zone.getRegion();
        p.sendMessage("§6─── §eZone: §f" + zone.getZoneId() + " §6───");
        p.sendMessage("  §7Name: §f" + zone.getDisplayName());
        p.sendMessage("  §7Type: " + zone.getType().getColor() + zone.getType().getDisplayName());
        p.sendMessage("  §7World: §f" + r.getWorldName());
        p.sendMessage("  §7Region: §f" + r.toCompactString());
        p.sendMessage("  §7Priority: §f" + zone.getPriority() + " | Enabled: " + (zone.isEnabled() ? "§aYes" : "§cNo"));
        p.sendMessage("  §7PvP: " + bool(zone.isPvpAllowed()) + " §7| PvE: " + bool(zone.isPveAllowed()));
        p.sendMessage("  §7Break: " + bool(zone.getFlagBool(ZoneFlag.BLOCK_BREAK)) + " §7| Place: " + bool(zone.getFlagBool(ZoneFlag.BLOCK_PLACE)));
        p.sendMessage("  §7Regen: " + bool(zone.isRegenEnabled()) + " §8(" + plugin.getRegenEngine().getPendingCount(zone.getZoneId()) + " pending)");
        p.sendMessage("  §7Allowed break: §e" + zone.getAllowedBreak().size() + " §7materials");
        if (!zone.getAllowedBreak().isEmpty()) {
            StringBuilder sb = new StringBuilder("    §8");
            zone.getAllowedBreak().forEach(m -> sb.append(m.name().toLowerCase()).append(", "));
            p.sendMessage(sb.substring(0, Math.min(sb.length()-2, 100)));
        }
    }

    private String bool(boolean v) { return v ? "§aYes" : "§cNo"; }
    private String shorten(String s) { return s == null || s.isBlank() ? "§8(none)" : s.length() > 30 ? s.substring(0,30)+"…" : s; }
    private void border(Inventory inv) { ItemStack g = g(); for (int i=0;i<inv.getSize();i++) inv.setItem(i,g); }
    private ItemStack g() { return named(Material.GRAY_STAINED_GLASS_PANE," "); }
    private ItemStack named(Material m, String name, String... lore) {
        ItemStack s = new ItemStack(m); ItemMeta meta = s.getItemMeta();
        meta.setDisplayName(name);
        if (lore.length>0){List<String> l=new ArrayList<>();for(String x:lore)if(x!=null)l.add(x);meta.setLore(l);}
        s.setItemMeta(meta); return s;
    }
}
