package com.peropixel.sbzones.command;

import com.peropixel.sbzones.SBZones;
import com.peropixel.sbzones.model.flag.ZoneFlag;
import com.peropixel.sbzones.model.zone.*;
import net.md_5.bungee.api.ChatColor;
import org.bukkit.*;
import org.bukkit.command.*;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.*;
import java.util.stream.Collectors;

/**
 * /zone — master command for all zone management.
 *
 * Player commands:
 *   /zone                    → show zone info at current position
 *   /zone list               → list all zones
 *   /zone info <id>          → detailed zone info
 *   /zone where              → which zone am I in?
 *
 * Admin commands (sbzones.admin):
 *   /zone create <id> <type> [name]     → create zone (wand selection required)
 *   /zone wand                          → give selection wand
 *   /zone pos1 / pos2                   → set corners manually
 *   /zone delete <id>                   → delete zone
 *   /zone rename <id> <name>            → rename zone
 *   /zone settype <id> <type>           → change zone type + reapply defaults
 *   /zone expand <id> <dir> <amount>    → expand region in a direction
 *   /zone tp <id>                       → teleport to zone center
 *   /zone gui                           → open zone manager GUI
 *
 *   /zone flag <id> <flag> <value>      → set a flag
 *   /zone flag <id> <flag>              → get flag value
 *   /zone flag <id> reset               → reset all flags to type defaults
 *   /zone flags <id>                    → list all flags
 *
 *   /zone addblock <id> break|place <MATERIAL>    → add to allowed list
 *   /zone removeblock <id> break|place <MATERIAL> → remove from allowed list
 *   /zone clearblocks <id> break|place             → clear allowed list (= all allowed)
 *   /zone listblocks <id>              → list allowed break/place materials
 *
 *   /zone setreq <id> skill <SKILL> <level>
 *   /zone setreq <id> collection <CAT> <tier>
 *   /zone clearreq <id>
 *
 *   /zone enable <id> / disable <id>   → toggle zone
 *   /zone reload                        → reload all zones from DB
 *   /zone regen info <id>              → regen queue status
 *   /zone regen clear <id>             → clear regen queue for zone
 */
public class ZoneCommand implements CommandExecutor, TabCompleter {

    private static final List<String> ZONE_TYPES = Arrays.stream(ZoneType.values()).map(Enum::name).toList();
    private static final List<String> FLAG_KEYS   = Arrays.stream(ZoneFlag.values()).map(ZoneFlag::getKey).toList();
    private static final List<String> DIRECTIONS  = List.of("up","down","north","south","east","west");
    private static final List<String> SKILLS       = List.of("MINING","FARMING","COMBAT","FORAGING","FISHING");
    private static final List<String> COLLECTIONS  = List.of("MINING","FARMING","COMBAT","FORAGING","FISHING","ARMOR","ARTIFACT","UTILITY","MAGIC","SPECIAL");

    // Wand selection: playerUUID → [pos1, pos2]
    private final Map<UUID, Location[]> selections = new HashMap<>();

    private final SBZones plugin;

    public ZoneCommand(SBZones plugin) { this.plugin = plugin; }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {

        // ── /zone (no args) ───────────────────────────────────────
        if (args.length == 0) {
            if (sender instanceof Player p) {
                plugin.getZoneRegistry().getPrimaryZone(p.getLocation())
                    .ifPresentOrElse(z -> printShortInfo(p, z),
                        () -> p.sendMessage("§7You are not inside any zone."));
            } else showHelp(sender);
            return true;
        }

        switch (args[0].toLowerCase()) {

            // ── where ─────────────────────────────────────────────
            case "where" -> {
                if (!(sender instanceof Player p)) { sender.sendMessage("§cPlayers only."); return true; }
                List<Zone> zones = plugin.getZoneRegistry().getZonesAt(p.getLocation());
                if (zones.isEmpty()) { p.sendMessage("§7You are not inside any zone."); return true; }
                p.sendMessage("§6─── §eZones at your position §6───");
                zones.forEach(z -> p.sendMessage("  " + z.getType().getColor() + z.getType().getIcon()
                    + " §f" + z.getDisplayName() + " §8(" + z.getZoneId() + ")"
                    + " §7priority=" + z.getPriority()));
            }

            // ── list ──────────────────────────────────────────────
            case "list" -> {
                Collection<Zone> all = plugin.getZoneRegistry().getAll();
                sender.sendMessage("§6─── §eZones §7(" + all.size() + ") §6───");
                all.stream().sorted(Comparator.comparing(Zone::getZoneId)).forEach(z -> {
                    ZoneRegion r = z.getRegion();
                    sender.sendMessage("  " + (z.isEnabled() ? "§a■" : "§c■")
                        + " §e" + z.getZoneId()
                        + (z.isDistrict() ? " §8↳ " + z.getParentZoneId() : "")
                        + " §8(" + z.getType().getColor() + z.getType().name() + "§8)"
                        + " §7" + r.getWorldName()
                        + " §8[" + r.getSizeX() + "×" + r.getSizeY() + "×" + r.getSizeZ() + "]"
                        + " §7p=" + z.getPriority());
                });
            }

            // ── info ──────────────────────────────────────────────
            case "info" -> {
                Zone zone = requireZone(sender, args, 1); if (zone == null) return true;
                if (!(sender instanceof Player p)) { printZoneInfoChat(sender, zone); return true; }
                printZoneInfoChat(sender, zone);
            }

            // ── wand ──────────────────────────────────────────────
            case "wand" -> {
                if (!(sender instanceof Player p)) { sender.sendMessage("§cPlayers only."); return true; }
                if (!p.hasPermission("sbzones.admin")) { sender.sendMessage("§cNo permission."); return true; }
                ItemStack wand = new ItemStack(Material.GOLDEN_AXE);
                var meta = wand.getItemMeta();
                meta.setDisplayName("§6✦ Zone Selection Wand");
                meta.setLore(List.of("§7Left-click §f= Set Position 1","§7Right-click §f= Set Position 2","§7Use §e/zone create §7when done"));
                wand.setItemMeta(meta);
                p.getInventory().addItem(wand);
                p.sendMessage("§a[Zones] Selection wand given. §7Left-click = Pos1, Right-click = Pos2");
            }

            // ── pos1 / pos2 ───────────────────────────────────────
            
            // ── district <parentId> <id> <type> [name] ─────────────
            case "district" -> {
                if (!(sender instanceof Player p)) { sender.sendMessage("§cPlayers only."); return true; }
                if (!p.hasPermission("sbzones.admin")) { sender.sendMessage("§cNo permission."); return true; }
                if (args.length < 4) {
                    p.sendMessage("§cUsage: /zone district <parentZoneId> <districtId> <type> [name]");
                    p.sendMessage("§7Types: FARMING, MINING, FISHING, COMBAT, FORAGING, CUSTOM");
                    p.sendMessage("§7Select pos1/pos2 inside the parent zone first (wand or /zone pos1, /zone pos2).");
                    return true;
                }
                String parentId = args[1];
                String distId = args[2];
                ZoneType type;
                try { type = ZoneType.valueOf(args[3].toUpperCase()); }
                catch (Exception e) { p.sendMessage("§cUnknown type: " + args[3]); return true; }
                if (type == ZoneType.SPAWN) { p.sendMessage("§cA district cannot be a SPAWN zone."); return true; }
                if (plugin.getZoneRegistry().exists(distId)) { p.sendMessage("§cZone §e" + distId + "§c already exists."); return true; }
                String name = args.length >= 5 ? String.join(" ", Arrays.copyOfRange(args, 4, args.length)) : distId;
                Location[] sel = selections.get(p.getUniqueId());
                if (sel == null || sel[0] == null || sel[1] == null) {
                    p.sendMessage("§cSelect two positions first with /zone pos1 and /zone pos2"); return true;
                }
                if (sel[0].getWorld() == null || !sel[0].getWorld().equals(sel[1].getWorld())) {
                    p.sendMessage("§cBoth positions must be in the same world."); return true;
                }
                Zone parent = plugin.getZoneRegistry().get(parentId).orElse(null);
                if (parent == null) { p.sendMessage("§cParent zone not found: " + parentId); return true; }
                if (parent.isDistrict()) { p.sendMessage("§cDistricts cannot be nested. Use the top-level parent zone."); return true; }
                ZoneRegion region = ZoneRegion.fromLocations(sel[0], sel[1]);
                ZoneRegion pr = parent.getRegion();
                boolean inside = pr.getWorldName().equals(region.getWorldName())
                    && region.getMinX() >= pr.getMinX() && region.getMaxX() <= pr.getMaxX()
                    && region.getMinY() >= pr.getMinY() && region.getMaxY() <= pr.getMaxY()
                    && region.getMinZ() >= pr.getMinZ() && region.getMaxZ() <= pr.getMaxZ();
                if (!inside) {
                    p.sendMessage("§cThe selection must be fully inside §f" + parentId + " §7(" + pr.toCompactString() + ")");
                    return true;
                }
                Zone district = new Zone(distId, name, type, region, p.getUniqueId().toString());
                ZoneDefaults.apply(district);                       // full type defaults: whitelist, regen, messages...
                district.setParentZoneId(parentId);
                // A district must beat its parent where they overlap, otherwise the parent's flags win.
                district.setFlag(ZoneFlag.PRIORITY, Math.max(district.getPriority(), parent.getPriority()) + 10);
                plugin.getZoneRegistry().register(district);
                plugin.getRepository().save(district);
                selections.remove(p.getUniqueId());
                p.sendMessage("§a[Zones] District §e" + distId + " §a(" + type.name() + ") created inside §f" + parentId
                    + " §7(priority " + district.getPriority() + ")");
            }

case "pos1" -> {
                if (!(sender instanceof Player p)) { sender.sendMessage("§cPlayers only."); return true; }
                if (!p.hasPermission("sbzones.admin")) { sender.sendMessage("§cNo permission."); return true; }
                selections.computeIfAbsent(p.getUniqueId(), k -> new Location[2])[0] = p.getLocation();
                p.sendMessage("§a[Zones] Position 1 set: §e" + locStr(p.getLocation()));
            }
            case "pos2" -> {
                if (!(sender instanceof Player p)) { sender.sendMessage("§cPlayers only."); return true; }
                if (!p.hasPermission("sbzones.admin")) { sender.sendMessage("§cNo permission."); return true; }
                selections.computeIfAbsent(p.getUniqueId(), k -> new Location[2])[1] = p.getLocation();
                p.sendMessage("§a[Zones] Position 2 set: §e" + locStr(p.getLocation()));
            }

            // ── create ────────────────────────────────────────────
            case "create" -> {
                if (!(sender instanceof Player p)) { sender.sendMessage("§cPlayers only."); return true; }
                if (!p.hasPermission("sbzones.admin")) { sender.sendMessage("§cNo permission."); return true; }
                if (args.length < 3) { p.sendMessage("§cUsage: /zone create <id> <type> [name]"); return true; }

                String id = args[1];
                if (plugin.getZoneRegistry().exists(id)) { p.sendMessage("§cZone §e" + id + "§c already exists."); return true; }

                ZoneType type;
                try { type = ZoneType.valueOf(args[2].toUpperCase()); }
                catch (Exception e) { p.sendMessage("§cInvalid type. Options: §f" + String.join(", ", ZONE_TYPES)); return true; }

                // Get selection
                Location[] sel = selections.get(p.getUniqueId());
                if (sel == null || sel[0] == null || sel[1] == null) {
                    p.sendMessage("§cSelect two positions first!"); p.sendMessage("§7Use §e/zone wand §7or §e/zone pos1 §7/ §e/zone pos2"); return true;
                }
                if (!sel[0].getWorld().equals(sel[1].getWorld())) { p.sendMessage("§cBoth positions must be in the same world."); return true; }

                String name = args.length >= 4 ? String.join(" ", Arrays.copyOfRange(args, 3, args.length)) : type.getDisplayName() + " Zone";
                ZoneRegion region = ZoneRegion.fromLocations(sel[0], sel[1]);
                Zone zone = new Zone(id, name, type, region, p.getUniqueId().toString());
                ZoneDefaults.apply(zone);
                plugin.getZoneRegistry().register(zone);
                plugin.getRepository().save(zone);
                selections.remove(p.getUniqueId());

                p.sendMessage("§a✦ Zone created!");
                p.sendMessage("  §7ID: §e" + id + " §7Type: " + type.getColor() + type.getDisplayName());
                p.sendMessage("  §7Region: §f" + region.toCompactString());
                p.sendMessage("  §7Volume: §f" + region.volume() + " blocks");
                p.sendMessage("§7Use §e/zone gui §7to configure flags.");
            }

            // ── delete ────────────────────────────────────────────
            case "worldcreate" -> {
                if (!(sender instanceof Player p)) { sender.sendMessage("§cPlayers only."); return true; }
                if (!p.hasPermission("sbzones.admin")) { sender.sendMessage("§cNo permission."); return true; }
                if (args.length < 4) { p.sendMessage("§cUsage: /zone worldcreate <id> <type> <world> [name]"); return true; }

                try {
                    String id = args[1];
                    if (plugin.getZoneRegistry().exists(id)) { p.sendMessage("§cZone §e" + id + "§c already exists."); return true; }

                    ZoneType type;
                    try { type = ZoneType.valueOf(args[2].toUpperCase()); }
                    catch (Exception e) { p.sendMessage("§cInvalid type. Options: §f" + String.join(", ", ZONE_TYPES)); return true; }

                    String worldName = args[3];
                    org.bukkit.World w = org.bukkit.Bukkit.getWorld(worldName);
                    if (w == null) { p.sendMessage("§cWorld §e" + worldName + " §cnot loaded."); return true; }

                    String name = args.length >= 5 ? String.join(" ", Arrays.copyOfRange(args, 4, args.length)) : type.getDisplayName() + " World";
                    // Large but safe bounds that cover the world without exploding chunk index
                    ZoneRegion region = new ZoneRegion(worldName, -500000, w.getMinHeight(), -500000, 500000, w.getMaxHeight(), 500000);
                    Zone zone = new Zone(id, name, type, region, p.getUniqueId().toString());
                    ZoneDefaults.apply(zone);
                    plugin.getZoneRegistry().register(zone);
                    plugin.getRepository().save(zone);

                    p.sendMessage("§a✦ World zone created!");
                    p.sendMessage("  §7ID: §e" + id + " §7Type: " + type.getColor() + type.getDisplayName());
                    p.sendMessage("  §7World: §f" + worldName);
                    p.sendMessage("§7Districts can be created inside this zone with §e/zone district§7.");
                } catch (Exception ex) {
                    p.sendMessage("§cFailed to create world zone: " + ex.getMessage());
                    plugin.getLogger().warning("worldcreate failed: " + ex.getMessage());
                    ex.printStackTrace();
                }
            }

            case "delete" -> {
                if (!sender.hasPermission("sbzones.admin")) { sender.sendMessage("§cNo permission."); return true; }
                Zone zone = requireZone(sender, args, 1); if (zone == null) return true;
                int removedDistricts = 0;
                for (Zone child : new ArrayList<>(plugin.getZoneRegistry().getAll())) {
                    if (zone.getZoneId().equals(child.getParentZoneId())) {
                        plugin.getRegenEngine().clearZone(child.getZoneId());
                        plugin.getZoneRegistry().unregister(child.getZoneId());
                        plugin.getRepository().delete(child.getZoneId());
                        removedDistricts++;
                    }
                }
                plugin.getRegenEngine().clearZone(zone.getZoneId());
                plugin.getZoneRegistry().unregister(zone.getZoneId());
                plugin.getRepository().delete(zone.getZoneId());
                sender.sendMessage("§a[Zones] Zone §e" + zone.getZoneId() + " §adeleted"
                    + (removedDistricts > 0 ? " §7(+" + removedDistricts + " districts)" : "") + "§a.");
            }

            // ── rename ────────────────────────────────────────────
            case "rename" -> {
                if (!sender.hasPermission("sbzones.admin")) { sender.sendMessage("§cNo permission."); return true; }
                if (args.length < 3) { sender.sendMessage("§cUsage: /zone rename <id> <name>"); return true; }
                Zone zone = requireZone(sender, args, 1); if (zone == null) return true;
                String name = String.join(" ", Arrays.copyOfRange(args, 2, args.length));
                zone.setDisplayName(name);
                plugin.getRepository().save(zone);
                sender.sendMessage("§a[Zones] Zone §e" + zone.getZoneId() + " §arenamed to §f" + name);
            }

            // ── settype ───────────────────────────────────────────
            case "settype" -> {
                if (!sender.hasPermission("sbzones.admin")) { sender.sendMessage("§cNo permission."); return true; }
                if (args.length < 3) { sender.sendMessage("§cUsage: /zone settype <id> <type>"); return true; }
                Zone zone = requireZone(sender, args, 1); if (zone == null) return true;
                try {
                    ZoneType type = ZoneType.valueOf(args[2].toUpperCase());
                    zone.setType(type);
                    ZoneDefaults.apply(zone);
                    plugin.getRepository().save(zone);
                    sender.sendMessage("§a[Zones] Type set to §e" + type + "§a and defaults reapplied.");
                } catch (Exception e) { sender.sendMessage("§cInvalid type: §f" + args[2]); }
            }

            // ── expand ────────────────────────────────────────────
            case "expand" -> {
                if (!sender.hasPermission("sbzones.admin")) { sender.sendMessage("§cNo permission."); return true; }
                if (args.length < 4) { sender.sendMessage("§cUsage: /zone expand <id> <dir> <amount>"); return true; }
                Zone zone = requireZone(sender, args, 1); if (zone == null) return true;
                try {
                    String dir = args[2].toLowerCase(); int amount = Integer.parseInt(args[3]);
                    ZoneRegion r = zone.getRegion();
                    ZoneRegion expanded = switch (dir) {
                        case "up"    -> new ZoneRegion(r.getWorldName(),r.getMinX(),r.getMinY(),r.getMinZ(),r.getMaxX(),r.getMaxY()+amount,r.getMaxZ());
                        case "down"  -> new ZoneRegion(r.getWorldName(),r.getMinX(),r.getMinY()-amount,r.getMinZ(),r.getMaxX(),r.getMaxY(),r.getMaxZ());
                        case "north" -> new ZoneRegion(r.getWorldName(),r.getMinX(),r.getMinY(),r.getMinZ()-amount,r.getMaxX(),r.getMaxY(),r.getMaxZ());
                        case "south" -> new ZoneRegion(r.getWorldName(),r.getMinX(),r.getMinY(),r.getMinZ(),r.getMaxX(),r.getMaxY(),r.getMaxZ()+amount);
                        case "east"  -> new ZoneRegion(r.getWorldName(),r.getMinX(),r.getMinY(),r.getMinZ(),r.getMaxX()+amount,r.getMaxY(),r.getMaxZ());
                        case "west"  -> new ZoneRegion(r.getWorldName(),r.getMinX()-amount,r.getMinY(),r.getMinZ(),r.getMaxX(),r.getMaxY(),r.getMaxZ());
                        default -> throw new IllegalArgumentException("Invalid direction");
                    };
                    zone.setRegion(expanded);
                    plugin.getZoneRegistry().reindex(zone);
                    plugin.getRepository().save(zone);
                    sender.sendMessage("§a[Zones] Zone §e" + zone.getZoneId() + " §aexpanded §e" + dir + " §aby §e" + amount + " §ablocks.");
                } catch (NumberFormatException e) { sender.sendMessage("§cInvalid amount."); }
                catch (Exception e) { sender.sendMessage("§c" + e.getMessage()); }
            }

            // ── tp ────────────────────────────────────────────────
            case "tp" -> {
                if (!(sender instanceof Player p)) { sender.sendMessage("§cPlayers only."); return true; }
                Zone zone = requireZone(sender, args, 1); if (zone == null) return true;
                World w = Bukkit.getWorld(zone.getRegion().getWorldName());
                if (w == null) { p.sendMessage("§cWorld not loaded: §f" + zone.getRegion().getWorldName()); return true; }
                p.teleport(zone.getRegion().getCenter(w));
                p.sendMessage("§a[Zones] Teleported to §e" + zone.getDisplayName());
            }

            // ── gui ───────────────────────────────────────────────
            case "gui" -> {
                if (!(sender instanceof Player p)) { sender.sendMessage("§cPlayers only."); return true; }
                if (!p.hasPermission("sbzones.admin")) { sender.sendMessage("§cNo permission."); return true; }
                plugin.getZoneGUI().openMain(p);
            }

            // ── flag ──────────────────────────────────────────────
            case "flag" -> {
                if (!sender.hasPermission("sbzones.admin")) { sender.sendMessage("§cNo permission."); return true; }
                if (args.length < 3) { sender.sendMessage("§cUsage: /zone flag <id> <flag> [value]"); return true; }
                Zone zone = requireZone(sender, args, 1); if (zone == null) return true;

                if (args[2].equalsIgnoreCase("reset")) {
                    ZoneDefaults.apply(zone);
                    plugin.getRepository().save(zone);
                    sender.sendMessage("§a[Zones] Flags reset to §e" + zone.getType() + "§a defaults for §e" + zone.getZoneId());
                    return true;
                }

                ZoneFlag flag = ZoneFlag.fromKey(args[2]);
                if (flag == null) { sender.sendMessage("§cUnknown flag: §f" + args[2] + "§c. Use /zone flags <id> to list."); return true; }

                if (args.length == 3) {
                    sender.sendMessage("§6[§eZone§6] §e" + flag.getKey() + " §7= §f" + zone.getFlag(flag) + " §8(default: " + flag.getDefaultValue() + ")");
                    return true;
                }

                String value = String.join(" ", Arrays.copyOfRange(args, 3, args.length));
                zone.setFlag(flag, value);
                plugin.getRepository().save(zone);
                sender.sendMessage("§a[Zones] §e" + flag.getKey() + " §a= §f" + value);
            }

            // ── flags ─────────────────────────────────────────────
            case "flags" -> {
                Zone zone = requireZone(sender, args, 1); if (zone == null) return true;
                sender.sendMessage("§6─── §eFlags: §f" + zone.getZoneId() + " §6───");
                zone.getAllFlags().entrySet().stream()
                    .sorted(Map.Entry.comparingByKey())
                    .forEach(e -> sender.sendMessage("  §e" + e.getKey() + " §7= §f" + e.getValue()));
            }

            // ── addblock / removeblock ────────────────────────────
            case "addblock" -> {
                if (!sender.hasPermission("sbzones.admin")) { sender.sendMessage("§cNo permission."); return true; }
                if (args.length < 4) { sender.sendMessage("§cUsage: /zone addblock <id> break|place <MATERIAL>"); return true; }
                Zone zone = requireZone(sender, args, 1); if (zone == null) return true;
                try {
                    Material mat = Material.valueOf(args[3].toUpperCase());
                    if (args[2].equalsIgnoreCase("break")) { zone.addAllowedBreak(mat); sender.sendMessage("§a[Zones] Added §e" + mat + "§a to allowed break list."); }
                    else { zone.addAllowedPlace(mat); sender.sendMessage("§a[Zones] Added §e" + mat + "§a to allowed place list."); }
                    plugin.getRepository().save(zone);
                } catch (Exception e) { sender.sendMessage("§cInvalid material: §f" + args[3]); }
            }
            case "removeblock" -> {
                if (!sender.hasPermission("sbzones.admin")) { sender.sendMessage("§cNo permission."); return true; }
                if (args.length < 4) { sender.sendMessage("§cUsage: /zone removeblock <id> break|place <MATERIAL>"); return true; }
                Zone zone = requireZone(sender, args, 1); if (zone == null) return true;
                try {
                    Material mat = Material.valueOf(args[3].toUpperCase());
                    if (args[2].equalsIgnoreCase("break")) { zone.removeAllowedBreak(mat); sender.sendMessage("§a[Zones] Removed §e" + mat + "§a from allowed break list."); }
                    else { zone.removeAllowedPlace(mat); sender.sendMessage("§a[Zones] Removed §e" + mat + "§a from allowed place list."); }
                    plugin.getRepository().save(zone);
                } catch (Exception e) { sender.sendMessage("§cInvalid material: §f" + args[3]); }
            }
            case "clearblocks" -> {
                if (!sender.hasPermission("sbzones.admin")) { sender.sendMessage("§cNo permission."); return true; }
                if (args.length < 3) { sender.sendMessage("§cUsage: /zone clearblocks <id> break|place"); return true; }
                Zone zone = requireZone(sender, args, 1); if (zone == null) return true;
                if (args[2].equalsIgnoreCase("break")) { zone.clearAllowedBreak(); sender.sendMessage("§a[Zones] Break list cleared (all breakable)."); }
                else { zone.clearAllowedPlace(); sender.sendMessage("§a[Zones] Place list cleared (all placeable)."); }
                plugin.getRepository().save(zone);
            }
            case "listblocks" -> {
                Zone zone = requireZone(sender, args, 1); if (zone == null) return true;
                sender.sendMessage("§6─── §eBlock Rules: §f" + zone.getZoneId() + " §6───");
                sender.sendMessage("§7Allowed Break (" + zone.getAllowedBreak().size() + "): §f"
                    + (zone.getAllowedBreak().isEmpty() ? "ALL" : zone.getAllowedBreak().stream().map(Material::name).collect(Collectors.joining(", "))));
                sender.sendMessage("§7Allowed Place (" + zone.getAllowedPlace().size() + "): §f"
                    + (zone.getAllowedPlace().isEmpty() ? "ALL" : zone.getAllowedPlace().stream().map(Material::name).collect(Collectors.joining(", "))));
            }

            // ── setreq / clearreq ─────────────────────────────────
            case "setreq" -> {
                if (!sender.hasPermission("sbzones.admin")) { sender.sendMessage("§cNo permission."); return true; }
                if (args.length < 4) { sender.sendMessage("§cUsage: /zone setreq <id> skill|collection <name> <level/tier>"); return true; }
                Zone zone = requireZone(sender, args, 1); if (zone == null) return true;
                switch (args[2].toLowerCase()) {
                    case "skill"      -> { zone.setFlag(ZoneFlag.MIN_SKILL_LEVEL, args[3].toUpperCase() + ":" + (args.length>=5?args[4]:"1")); sender.sendMessage("§a[Zones] Skill requirement set: §e" + zone.getFlag(ZoneFlag.MIN_SKILL_LEVEL)); }
                    case "collection" -> { zone.setFlag(ZoneFlag.MIN_COLLECTION_TIER, args[3].toUpperCase() + ":" + (args.length>=5?args[4]:"1")); sender.sendMessage("§a[Zones] Collection requirement set: §e" + zone.getFlag(ZoneFlag.MIN_COLLECTION_TIER)); }
                    default -> sender.sendMessage("§cUse §eskill§c or §ecollection§c.");
                }
                plugin.getRepository().save(zone);
            }
            case "clearreq" -> {
                if (!sender.hasPermission("sbzones.admin")) { sender.sendMessage("§cNo permission."); return true; }
                Zone zone = requireZone(sender, args, 1); if (zone == null) return true;
                zone.setFlag(ZoneFlag.MIN_SKILL_LEVEL, ""); zone.setFlag(ZoneFlag.MIN_COLLECTION_TIER, "");
                plugin.getRepository().save(zone);
                sender.sendMessage("§a[Zones] Requirements cleared for §e" + zone.getZoneId());
            }

            // ── enable / disable ──────────────────────────────────
            case "enable"  -> {
                if (!sender.hasPermission("sbzones.admin")) { sender.sendMessage("§cNo permission."); return true; }
                Zone zone = requireZone(sender, args, 1); if (zone == null) return true;
                zone.setFlag(ZoneFlag.ENABLED, true); plugin.getRepository().save(zone);
                sender.sendMessage("§a[Zones] Zone §e" + zone.getZoneId() + " §aenabled.");
            }
            case "disable" -> {
                if (!sender.hasPermission("sbzones.admin")) { sender.sendMessage("§cNo permission."); return true; }
                Zone zone = requireZone(sender, args, 1); if (zone == null) return true;
                zone.setFlag(ZoneFlag.ENABLED, false); plugin.getRepository().save(zone);
                sender.sendMessage("§c[Zones] Zone §e" + zone.getZoneId() + " §cdisabled.");
            }

            // ── reload ────────────────────────────────────────────
            case "reload" -> {
                if (!sender.hasPermission("sbzones.admin")) { sender.sendMessage("§cNo permission."); return true; }
                plugin.getZoneRegistry().load();
                sender.sendMessage("§a[Zones] Reloaded §e" + plugin.getZoneRegistry().size() + " §azones from database.");
            }

            // ── regen ─────────────────────────────────────────────
            case "regen" -> {
                if (!sender.hasPermission("sbzones.admin")) { sender.sendMessage("§cNo permission."); return true; }
                if (args.length < 2) { sender.sendMessage("§cUsage: /zone regen info|clear <id>"); return true; }
                if (args[1].equalsIgnoreCase("info")) {
                    Zone zone = requireZone(sender, args, 2); if (zone == null) return true;
                    sender.sendMessage("§6[§eZones§6] Regen queue for §e" + zone.getZoneId()
                        + "§6: §f" + plugin.getRegenEngine().getPendingCount(zone.getZoneId()) + " blocks pending");
                    sender.sendMessage("§7Total across all zones: §f" + plugin.getRegenEngine().getTotalPending());
                } else if (args[1].equalsIgnoreCase("clear")) {
                    Zone zone = requireZone(sender, args, 2); if (zone == null) return true;
                    int n = plugin.getRegenEngine().clearZone(zone.getZoneId());
                    sender.sendMessage("§a[Zones] Restored and cleared §e" + n + " §apending regen entries for §e" + zone.getZoneId());
                } else {
                    sender.sendMessage("§cUsage: /zone regen info|clear <id>");
                }
            }

            default -> showHelp(sender);
        }
        return true;
    }

    // ------------------------------------------------------------------
    // Tab completion
    // ------------------------------------------------------------------

    @Override
    public List<String> onTabComplete(CommandSender sender, Command cmd, String alias, String[] args) {
        if (args.length == 1)
            return List.of("create","delete","rename","settype","expand","tp","gui","flag","flags",
                "addblock","removeblock","clearblocks","listblocks","setreq","clearreq",
                "enable","disable","reload","regen","wand","pos1","pos2","district","list","info","where","worldcreate")
                .stream().filter(s->s.startsWith(args[0].toLowerCase())).toList();

        List<String> zoneIds = plugin.getZoneRegistry().getAll().stream().map(Zone::getZoneId).toList();

        if (args.length == 2 && List.of("delete","rename","settype","expand","tp","flag","flags",
            "addblock","removeblock","clearblocks","listblocks","setreq","clearreq","enable","disable","info","district").contains(args[0].toLowerCase()))
            return zoneIds.stream().filter(id->id.startsWith(args[1].toLowerCase())).toList();

        if (args.length == 3) {
            return switch (args[0].toLowerCase()) {
                case "settype" -> ZONE_TYPES.stream().filter(t->t.startsWith(args[2].toUpperCase())).toList();
                case "expand"  -> DIRECTIONS.stream().filter(d->d.startsWith(args[2].toLowerCase())).toList();
                case "flag"    -> { List<String> opts = new ArrayList<>(FLAG_KEYS); opts.add("reset"); yield opts.stream().filter(f->f.startsWith(args[2].toLowerCase())).toList(); }
                case "addblock","removeblock","clearblocks" -> List.of("break","place");
                case "setreq"  -> List.of("skill","collection");
                case "regen"   -> zoneIds.stream().filter(id->id.startsWith(args[2].toLowerCase())).toList();
                case "district"-> List.of();
                default        -> List.of();
            };
        }

        if (args.length == 4 && args[0].equalsIgnoreCase("district"))
            return List.of("FARMING","MINING","FORAGING","FISHING","COMBAT","CUSTOM").stream().filter(t->t.startsWith(args[3].toUpperCase())).toList();
        if (args.length == 2 && args[0].equalsIgnoreCase("regen"))
            return List.of("info","clear").stream().filter(x->x.startsWith(args[1].toLowerCase())).toList();

        if (args.length == 4) {
            return switch (args[0].toLowerCase()) {
                case "addblock","removeblock" -> Arrays.stream(Material.values()).map(Material::name).filter(m->m.startsWith(args[3].toUpperCase())).limit(20).toList();
                case "flag" -> {
                    ZoneFlag f = ZoneFlag.fromKey(args[2]);
                    if (f == null) yield List.of();
                    yield switch (f) {
                        case BLOCK_BREAK, BLOCK_PLACE, PVP, PVE, MOB_SPAWN, MOB_DAMAGE,
                             EXPLOSION, FIRE_SPREAD, FLUID_FLOW, PISTON, CONTAINER_ACCESS,
                             FISHING, ITEM_DROP, ITEM_PICKUP, REGEN_ENABLED, REGEN_RANDOM,
                             TREE_REGEN, CROP_ONLY_MATURE, ACTION_BAR, SHOW_ENTRY_TITLE,
                             ENABLED, LOCKED -> List.of("true","false");
                        case TIER -> List.of("COMMON","UNCOMMON","RARE","EPIC","LEGENDARY","MYTHIC");
                        default -> List.of();
                    };
                }
                case "setreq" -> args[2].equalsIgnoreCase("skill") ? SKILLS : COLLECTIONS;
                default -> List.of();
            };
        }

        return List.of();
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private Zone requireZone(CommandSender sender, String[] args, int idx) {
        if (args.length <= idx) { sender.sendMessage("§cPlease specify a zone ID."); return null; }
        Zone z = plugin.getZoneRegistry().get(args[idx]).orElse(null);
        if (z == null) sender.sendMessage("§cZone not found: §e" + args[idx]);
        return z;
    }

    private void printShortInfo(Player p, Zone zone) {
        p.sendMessage("§6─── §e" + zone.getType().getIcon() + " " + zone.getDisplayName() + " §6───");
        p.sendMessage("  §7ID: §e" + zone.getZoneId() + " §7| Type: " + zone.getType().getColor() + zone.getType().getDisplayName());
        p.sendMessage("  §7Break: " + bool(zone.getFlagBool(ZoneFlag.BLOCK_BREAK))
            + " §7| Place: " + bool(zone.getFlagBool(ZoneFlag.BLOCK_PLACE))
            + " §7| PvP: " + bool(zone.isPvpAllowed()));
        p.sendMessage("  §7Regen: " + bool(zone.isRegenEnabled()) + " §7| Priority: §f" + zone.getPriority());
    }

    private void printZoneInfoChat(CommandSender s, Zone zone) {
        ZoneRegion r = zone.getRegion();
        s.sendMessage("§6─── §eZone: §f" + zone.getZoneId() + " §6───");
        s.sendMessage("  §7Name: §f" + zone.getDisplayName());
        if (zone.isDistrict()) s.sendMessage("  §7District of: §f" + zone.getParentZoneId());
        else {
            var kids = plugin.getZoneRegistry().getAll().stream().filter(c -> zone.getZoneId().equals(c.getParentZoneId())).map(Zone::getZoneId).sorted().toList();
            if (!kids.isEmpty()) s.sendMessage("  §7Districts: §f" + String.join(", ", kids));
        }
        s.sendMessage("  §7Type: " + zone.getType().getColor() + zone.getType().getDisplayName());
        s.sendMessage("  §7World: §f" + r.getWorldName() + " §7Region: §f" + r.toCompactString());
        s.sendMessage("  §7Volume: §f" + r.volume() + " blocks | Priority: §f" + zone.getPriority());
        s.sendMessage("  §7PvP: " + bool(zone.isPvpAllowed()) + " §7PvE: " + bool(zone.isPveAllowed()) + " §7MobSpawn: " + bool(zone.getFlagBool(ZoneFlag.MOB_SPAWN)));
        s.sendMessage("  §7Break: " + bool(zone.getFlagBool(ZoneFlag.BLOCK_BREAK)) + " §7Place: " + bool(zone.getFlagBool(ZoneFlag.BLOCK_PLACE)));
        s.sendMessage("  §7Regen: " + bool(zone.isRegenEnabled()) + " §7Delay: §f" + zone.getRegenDelayTicks() + "t §7Speed: §f" + zone.getRegenSpeedTicks() + "t");
        if (zone.getFlag(ZoneFlag.MIN_SKILL_LEVEL) != null && !zone.getFlag(ZoneFlag.MIN_SKILL_LEVEL).isBlank())
            s.sendMessage("  §7Skill req: §e" + zone.getFlag(ZoneFlag.MIN_SKILL_LEVEL));
        if (zone.getFlag(ZoneFlag.MIN_COLLECTION_TIER) != null && !zone.getFlag(ZoneFlag.MIN_COLLECTION_TIER).isBlank())
            s.sendMessage("  §7Collection req: §e" + zone.getFlag(ZoneFlag.MIN_COLLECTION_TIER));
    }

    private String bool(boolean v) { return v ? "§aYes" : "§cNo"; }
    private String locStr(Location l) { return String.format("%.0f,%.0f,%.0f", l.getX(),l.getY(),l.getZ()); }

    private void showHelp(CommandSender s) {
        s.sendMessage("§6─── §eSB-Zones Commands §6───");
        s.sendMessage("§e/zone §7— zone info at your position");
        s.sendMessage("§e/zone where | list | info <id>");
        if (s.hasPermission("sbzones.admin")) {
            s.sendMessage("§e/zone wand | pos1 | pos2 | create <id> <type> [name]");
            s.sendMessage("§e/zone worldcreate <id> <type> <world> [name] §7— whole-world zone");
            s.sendMessage("§e/zone district <parentId> <districtId> <type> [name] §7— sub-area inside a zone");
            s.sendMessage("§e/zone delete|rename|settype|expand|tp|enable|disable <id> [args]");
            s.sendMessage("§e/zone flag <id> <flag> [value] | flags <id>");
            s.sendMessage("§e/zone addblock|removeblock|clearblocks|listblocks <id> [break|place] [mat]");
            s.sendMessage("§e/zone setreq|clearreq <id> [skill|collection] [name] [level]");
            s.sendMessage("§e/zone regen info|clear <id> | reload | gui");
        }
    }

    /** Called by ZoneListener wand clicks */
    public void setSelection(UUID uid, int pos, Location loc) {
        selections.computeIfAbsent(uid, k -> new Location[2])[pos] = loc;
    }
    public Location[] getSelection(UUID uid) { return selections.get(uid); }
}
