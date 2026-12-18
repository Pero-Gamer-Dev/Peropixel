package com.peropixel.sbadmins.staff;

import com.peropixel.sbadmins.SBAdmins;
import com.peropixel.sbadmins.rank.StaffRank;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class StaffManager {
    private final SBAdmins plugin;
    private final Map<UUID, StaffProfile> members = new ConcurrentHashMap<>();

    public StaffManager(SBAdmins plugin) {
        this.plugin = plugin;
    }

    public void load(Map<UUID, StaffProfile> data) {
        members.clear();
        members.putAll(data);
        // Staff saved under an old rank id (developer, jr_admin, jr_mod, trial_mod, mvp_plusplus) are moved
        // to the id that replaced it, so a ranks.yml upgrade never silently demotes anyone to Member.
        boolean changed = false;
        for (StaffProfile p : members.values()) {
            String id = p.rankId();
            if (id == null || id.isBlank()) continue;
            StaffRank r = plugin.ranks().get(id);
            if (r != null && !r.id().equalsIgnoreCase(id)) {
                plugin.getLogger().info("Migrated " + p.username() + " from rank '" + id + "' to '" + r.id() + "'.");
                p.setRankId(r.id());
                changed = true;
            }
        }
        if (changed) plugin.store().saveStaff();
    }

    public Map<UUID, StaffProfile> snapshot() { return new ConcurrentHashMap<>(members); }

    public StaffProfile get(UUID uuid) { return members.get(uuid); }

    public StaffProfile getOrCreate(OfflinePlayer player) {
        return members.computeIfAbsent(player.getUniqueId(), id ->
            new StaffProfile(id, player.getName() == null ? "unknown" : player.getName()));
    }

    public boolean isStaff(UUID uuid) {
        StaffProfile p = members.get(uuid);
        if (p == null || !p.active()) return false;
        StaffRank rank = plugin.ranks().get(p.rankId());
        return rank != null && rank.staffAccess();
    }

    public StaffRank rankOf(UUID uuid) {
        StaffProfile p = members.get(uuid);
        if (p == null || p.rankId() == null || p.rankId().isBlank()) return null;
        if (p.status() == StaffProfile.Status.REMOVED) return plugin.ranks().defaultRank();
        return plugin.ranks().get(p.rankId());
    }

    public StaffProfile ensureDefault(org.bukkit.entity.Player player) {
        if (player == null) return null;
        StaffProfile profile = getOrCreate(player);
        profile.setUsername(player.getName());
        StaffRank current = plugin.ranks().get(profile.rankId());
        boolean needsDefault = profile.rankId() == null
            || profile.rankId().isBlank()
            || current == null
            || profile.status() == StaffProfile.Status.REMOVED;
        if (needsDefault && plugin.getConfig().getBoolean("ranks.auto-assign", true)) {
            StaffRank def = plugin.ranks().defaultRank();
            if (def != null) {
                profile.setRankId(def.id());
                profile.setStatus(StaffProfile.Status.ACTIVE);
                profile.setJoinedAt(System.currentTimeMillis());
                plugin.store().saveStaff();
                plugin.audit().log(plugin.getServer().getConsoleSender(), "AUTO_RANK",
                    player.getName(), def.id(), "join-default");
                if (plugin.getConfig().getBoolean("ranks.announce-default", false)) {
                    player.sendMessage(plugin.prefix() + com.peropixel.sbadmins.util.Text.color(
                        "&7Assigned default rank &f" + def.displayName() + "&7."));
                }
            }
        }
        return profile;
    }

    public Result setup(org.bukkit.command.CommandSender executor, org.bukkit.OfflinePlayer target, String rankToken) {
        StaffRank rank = plugin.ranks().resolve(rankToken);
        if (rank == null) {
            return Result.fail("Unknown rank '" + rankToken + "'. Use /admins rank list. IDs: owner, m_admin, dev, head_exe, sr_admin, admin, mod_exe, gm, sr_mod, mod, helper, builder, designer, sss_plus3, ss_plus2, s_plus, s, yt, mvp_plus2, mvp_plus, mvp, vip_plus, vip, member");
        }
        return assign(executor, target, rank);
    }

    public int weightOf(UUID uuid) {
        if (uuid == null) return 0;
        StaffRank r = rankOf(uuid);
        return r == null ? 0 : r.weight();
    }

    public int weightOf(CommandSender sender) {
        if (sender == null) return 0;
        if (!(sender instanceof Player player)) return Integer.MAX_VALUE;
        if (player.isOp() && plugin.perms().has(player, "sbadmins.*")) {
            StaffRank own = rankOf(player.getUniqueId());
            return own == null ? 1000 : Math.max(own.weight(), 1000);
        }
        return weightOf(player.getUniqueId());
    }

    public boolean canManage(CommandSender executor, OfflinePlayer target) {
        if (executor == null) return false;
        if (!(executor instanceof Player)) return true;
        Player exec = (Player) executor;
        if (target != null && exec.getUniqueId().equals(target.getUniqueId())) {
            return plugin.getConfig().getBoolean("hierarchy.allow-self", false);
        }
        int ew = weightOf(exec);
        int tw = target == null ? 0 : weightOf(target.getUniqueId());
        boolean equal = plugin.getConfig().getBoolean("hierarchy.allow-equal", false);
        return equal ? ew >= tw : ew > tw;
    }

    public boolean canManageRank(CommandSender executor, StaffRank rank) {
        if (!(executor instanceof Player)) return true;
        if (rank == null) return true;
        int ew = weightOf((Player) executor);
        boolean equal = plugin.getConfig().getBoolean("hierarchy.allow-equal", false);
        return equal ? ew >= rank.weight() : ew > rank.weight();
    }

    public Result assign(CommandSender executor, OfflinePlayer target, StaffRank rank) {
        if (rank == null) return Result.fail("Unknown rank. Use /admins rank list for IDs.");
        if (target == null || (target.getName() == null && target.getUniqueId() == null)) {
            return Result.fail("Player not found. They must have joined at least once.");
        }
        // Only the console and server operators skip the hierarchy. Holding sbadmins.rank.manage or
        // sbadmins.* used to skip it too, which let e.g. Head.exe hand out the Owner rank.
        boolean bypass = !(executor instanceof Player)
            || (executor instanceof Player p && p.isOp());
        if (!bypass) {
            if (!canManage(executor, target)) return Result.fail("You cannot manage that player (hierarchy).");
            if (!canManageRank(executor, rank)) return Result.fail("You cannot assign rank '" + rank.id() + "' (weight " + rank.weight() + ").");
        }
        StaffProfile profile = getOrCreate(target);
        String previous = profile.rankId();
        StaffRank prevRank = previous == null ? null : plugin.ranks().get(previous);
        profile.setUsername(target.getName() == null ? profile.username() : target.getName());
        profile.setRankId(rank.id());
        profile.setStatus(StaffProfile.Status.ACTIVE);
        if (prevRank == null) {
            profile.setJoinedAt(System.currentTimeMillis());
        } else if (rank.weight() > prevRank.weight()) {
            profile.setLastPromotion(System.currentTimeMillis());
        } else if (rank.weight() < prevRank.weight()) {
            profile.setLastDemotion(System.currentTimeMillis());
        }
        plugin.store().saveStaff();
        plugin.audit().log(executor, "RANK_SET", target.getName(), rank.id(),
            "previous=" + (previous == null ? "none" : previous));
        Player online = target.getPlayer();
        if (online != null) {
            plugin.perms().applyAttachment(online.getUniqueId());
            plugin.chat().applyTab(online);
        }
        return Result.ok("Assigned " + rank.displayName() + " to " + target.getName() + ".");
    }

    public Result remove(CommandSender executor, OfflinePlayer target) {
        if (!canManage(executor, target)) return Result.fail("You cannot manage that player.");
        StaffProfile profile = members.get(target.getUniqueId());
        if (profile == null || !isStaff(target.getUniqueId())) return Result.fail("That player is not staff.");
        StaffRank def = plugin.ranks().defaultRank();
        profile.setStatus(StaffProfile.Status.ACTIVE);
        profile.setRankId(def == null ? "member" : def.id());
        plugin.store().saveStaff();
        plugin.audit().log(executor, "STAFF_REMOVE", target.getName(), profile.rankId(), "reverted-to-default");
        Player online = target.getPlayer();
        if (online != null) {
            plugin.perms().applyAttachment(online.getUniqueId());
            plugin.chat().applyTab(online);
        }
        return Result.ok("Removed " + target.getName() + " from staff and restored " + profile.rankId() + ".");
    }

    public Result promote(CommandSender executor, OfflinePlayer target) {
        StaffRank current = rankOf(target.getUniqueId());
        StaffRank next = plugin.ranks().nextAbove(current);
        if (next == null) return Result.fail("Already at the highest rank.");
        return assign(executor, target, next);
    }

    public Result demote(CommandSender executor, OfflinePlayer target) {
        StaffRank current = rankOf(target.getUniqueId());
        if (current == null || !current.staffAccess()) return Result.fail("That player is not staff.");
        StaffRank next = plugin.ranks().nextStaffBelow(current);
        if (next == null) return remove(executor, target);
        return assign(executor, target, next);
    }

    public Collection<StaffProfile> active() {
        List<StaffProfile> out = new ArrayList<>();
        for (StaffProfile p : members.values()) if (isStaff(p.uuid())) out.add(p);
        return out;
    }

    public List<StaffProfile> onlineStaff() {
        List<StaffProfile> out = new ArrayList<>();
        for (Player p : Bukkit.getOnlinePlayers()) {
            StaffProfile s = members.get(p.getUniqueId());
            if (s != null && s.active()) {
                s.setUsername(p.getName());
                out.add(s);
            }
        }
        return out;
    }

    public record Result(boolean ok, String message) {
        public static Result ok(String m) { return new Result(true, m); }
        public static Result fail(String m) { return new Result(false, m); }
    }
}
