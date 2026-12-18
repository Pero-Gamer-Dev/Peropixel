package com.peropixel.sbadmins.perm;

import com.peropixel.sbadmins.SBAdmins;
import com.peropixel.sbadmins.rank.StaffRank;
import com.peropixel.sbadmins.staff.StaffProfile;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.permissions.PermissionAttachment;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Native node + wildcard + negative + inheritance permission engine.
 * Also mirrors positive nodes onto a Bukkit PermissionAttachment.
 */
public final class PermissionEngine {
    private final SBAdmins plugin;
    private final Map<UUID, List<PlayerPermission>> extras = new ConcurrentHashMap<>();
    private final Map<UUID, PermissionAttachment> attachments = new ConcurrentHashMap<>();

    public PermissionEngine(SBAdmins plugin) {
        this.plugin = plugin;
    }

    public void loadExtras(Map<UUID, List<PlayerPermission>> data) {
        extras.clear();
        extras.putAll(data);
    }

    public Map<UUID, List<PlayerPermission>> snapshot() {
        Map<UUID, List<PlayerPermission>> out = new HashMap<>();
        extras.forEach((k, v) -> out.put(k, new ArrayList<>(v)));
        return out;
    }

    public boolean has(UUID uuid, String node) {
        if (uuid == null || node == null || node.isBlank()) return false;
        Player player = Bukkit.getPlayer(uuid);
        if (player != null && player.isOp() && plugin.getConfig().getBoolean("hierarchy.ops-bypass", true)) {
            // still honor explicit deny on the player
            Boolean exact = exactPlayer(uuid, node);
            if (exact != null && !exact) return false;
            return true;
        }
        Map<String, Boolean> effective = effective(uuid);
        return resolve(effective, normalize(node));
    }

    public boolean has(Player player, String node) {
        return player != null && has(player.getUniqueId(), node);
    }

    public Map<String, Boolean> effective(UUID uuid) {
        Map<String, Boolean> map = new LinkedHashMap<>();
        StaffRank rank = plugin.staff().rankOf(uuid);
        if (rank != null) {
            collectRank(rank, map, new HashSet<>());
        } else {
            StaffProfile profile = plugin.staff().get(uuid);
            if (profile != null && profile.active()) {
                collectRank(plugin.ranks().get(profile.rankId()), map, new HashSet<>());
            }
        }
        // NOTE: never mutate here. The fallback used to be the immutable List.of(), and calling
        // removeIf on it threw UnsupportedOperationException for every player without extra
        // permissions, which made every permission check (and so every command) fail.
        List<PlayerPermission> list = extras.get(uuid);
        if (list != null) {
            for (PlayerPermission p : new ArrayList<>(list)) {
                if (p.expired()) continue;
                map.put(normalize(p.node()), p.allowed());
            }
        }
        return map;
    }

    public List<String> describe(UUID uuid) {
        List<String> out = new ArrayList<>();
        effective(uuid).forEach((k, v) -> out.add((v ? "+" : "-") + k));
        Collections.sort(out);
        return out;
    }

    public void grant(UUID uuid, String node, boolean allowed, long expiresAt, String by) {
        String n = normalize(node);
        List<PlayerPermission> list = extras.computeIfAbsent(uuid, k -> new ArrayList<>());
        list.removeIf(p -> p.node().equals(n) || p.expired());
        list.add(new PlayerPermission(uuid, n, allowed, expiresAt, by));
        plugin.store().savePermissions();
        applyAttachment(uuid);
    }

    public boolean revoke(UUID uuid, String node) {
        String n = normalize(node);
        List<PlayerPermission> list = extras.get(uuid);
        if (list == null) return false;
        boolean removed = list.removeIf(p -> p.node().equals(n));
        if (removed) {
            plugin.store().savePermissions();
            applyAttachment(uuid);
        }
        return removed;
    }

    public void applyAttachment(UUID uuid) {
        Player player = Bukkit.getPlayer(uuid);
        if (player == null) return;
        try {
            PermissionAttachment old = attachments.remove(uuid);
            if (old != null) {
                try { player.removeAttachment(old); } catch (Exception ignored) {}
            }
            PermissionAttachment att = player.addAttachment(plugin);
            attachments.put(uuid, att);
            Map<String, Boolean> eff = effective(uuid);
            for (Map.Entry<String, Boolean> e : eff.entrySet()) {
                String node = e.getKey();
                if (node == null || node.isBlank()) continue;
                // Bukkit rejects some wildcard forms; apply safely
                try {
                    if ("*".equals(node)) {
                        // true wildcard — grant a broad admin node instead of illegal "*"
                        att.setPermission("sbadmins.*", e.getValue());
                        if (e.getValue()) {
                            player.setOp(true); // owner/m_admin pack owner
                        }
                        continue;
                    }
                    att.setPermission(node, e.getValue());
                    if (node.endsWith(".*")) {
                        String base = node.substring(0, node.length() - 2);
                        if (!base.isBlank()) att.setPermission(base, e.getValue());
                    }
                } catch (Exception ex) {
                    plugin.getLogger().fine("Skip perm node '" + node + "': " + ex.getMessage());
                }
            }
            try { player.recalculatePermissions(); } catch (Exception ignored) {}
            try { player.updateCommands(); } catch (Exception ignored) {}
            try { plugin.chat().applyTab(player); } catch (Exception ignored) {}
        } catch (Exception ex) {
            plugin.getLogger().warning("applyAttachment failed for " + uuid + ": " + ex.getMessage());
        }
    }

    public void clearAttachment(UUID uuid) {
        PermissionAttachment old = attachments.remove(uuid);
        Player player = Bukkit.getPlayer(uuid);
        if (old != null && player != null) {
            try { player.removeAttachment(old); } catch (Exception ignored) {}
        }
    }

    public void tickExpiry() {
        boolean dirty = false;
        for (List<PlayerPermission> list : extras.values()) {
            dirty |= list.removeIf(PlayerPermission::expired);
        }
        if (dirty) {
            plugin.store().savePermissions();
            for (Player p : Bukkit.getOnlinePlayers()) applyAttachment(p.getUniqueId());
        }
    }

    private void collectRank(StaffRank rank, Map<String, Boolean> map, Set<String> seen) {
        if (rank == null || !rank.enabled()) return;
        if (!seen.add(rank.id())) return;
        // Every staff-access rank can open the staff tools; packs/permissions can still negate it.
        if (rank.staffAccess()) map.put("sbadmins.use", true);
        for (String parent : rank.inherits()) {
            collectRank(plugin.ranks().get(parent), map, seen);
        }
        for (String raw : plugin.ranks().packNodes(rank)) {
            applyNode(map, raw);
        }
        for (String raw : rank.permissions()) {
            applyNode(map, raw);
        }
    }

    private static void applyNode(Map<String, Boolean> map, String raw) {
        if (raw == null || raw.isBlank()) return;
        boolean allow = !raw.startsWith("-");
        String node = normalize(allow ? raw : raw.substring(1));
        map.put(node, allow);
    }

    private Boolean exactPlayer(UUID uuid, String node) {
        String n = normalize(node);
        List<PlayerPermission> list = extras.get(uuid);
        if (list == null) return null;
        for (PlayerPermission p : list) {
            if (!p.expired() && p.node().equals(n)) return p.allowed();
        }
        return null;
    }

    static boolean resolve(Map<String, Boolean> map, String node) {
        if (map.containsKey("*") && Boolean.FALSE.equals(map.get("*"))) return false;
        if (map.containsKey(node)) return Boolean.TRUE.equals(map.get(node));
        String walk = node;
        while (true) {
            int dot = walk.lastIndexOf('.');
            if (dot < 0) break;
            walk = walk.substring(0, dot);
            String wild = walk + ".*";
            if (map.containsKey(wild)) return Boolean.TRUE.equals(map.get(wild));
        }
        if (map.containsKey("*")) return Boolean.TRUE.equals(map.get("*"));
        if (map.containsKey("sbadmins.*") && node.startsWith("sbadmins.")) {
            return Boolean.TRUE.equals(map.get("sbadmins.*"));
        }
        return false;
    }

    static String normalize(String node) {
        String n = node.trim().toLowerCase(Locale.ROOT);
        if (n.startsWith("-")) n = n.substring(1);
        return n;
    }
}
