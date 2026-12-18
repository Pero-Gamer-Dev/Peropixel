package com.peropixel.sbadmins.storage;

import com.peropixel.sbadmins.SBAdmins;
import com.peropixel.sbadmins.moderation.Punishment;
import com.peropixel.sbadmins.moderation.Report;
import com.peropixel.sbadmins.perm.PlayerPermission;
import com.peropixel.sbadmins.staff.StaffProfile;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

public final class YamlStore {
    private final SBAdmins plugin;
    private final File staffFile;
    private final File permFile;
    private final File punishFile;
    private final File reportFile;
    private final File stateFile;

    public YamlStore(SBAdmins plugin) {
        this.plugin = plugin;
        File dir = plugin.getDataFolder();
        dir.mkdirs();
        this.staffFile = new File(dir, "staff.yml");
        this.permFile = new File(dir, "player-permissions.yml");
        this.punishFile = new File(dir, "punishments.yml");
        this.reportFile = new File(dir, "reports.yml");
        this.stateFile = new File(dir, "state.yml");
    }

    public void loadAll() {
        plugin.staff().load(loadStaff());
        plugin.perms().loadExtras(loadPermissions());
        plugin.moderation().load(loadPunishments());
        plugin.reports().load(loadReports());
        loadState();
    }

    public Map<UUID, StaffProfile> loadStaff() {
        Map<UUID, StaffProfile> out = new HashMap<>();
        if (!staffFile.exists()) return out;
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(staffFile);
        ConfigurationSection root = yaml.getConfigurationSection("members");
        if (root == null) return out;
        for (String key : root.getKeys(false)) {
            try {
                UUID id = UUID.fromString(key);
                ConfigurationSection s = root.getConfigurationSection(key);
                if (s == null) continue;
                StaffProfile p = new StaffProfile(id, s.getString("name", "unknown"));
                p.setRankId(s.getString("rank"));
                try { p.setStatus(StaffProfile.Status.valueOf(s.getString("status", "ACTIVE"))); }
                catch (Exception ignored) {}
                p.setJoinedAt(s.getLong("joined", System.currentTimeMillis()));
                p.setLastPromotion(s.getLong("promoted", 0));
                p.setLastDemotion(s.getLong("demoted", 0));
                p.setVanish(s.getBoolean("vanish", false));
                p.setStaffMode(s.getBoolean("staff-mode", false));
                p.setNick(s.getString("nick"));
                p.setNotes(s.getString("notes", ""));
                out.put(id, p);
            } catch (Exception ignored) {}
        }
        return out;
    }

    public void saveStaff() {
        YamlConfiguration yaml = new YamlConfiguration();
        plugin.staff().snapshot().forEach((id, p) -> {
            String k = "members." + id + ".";
            yaml.set(k + "name", p.username());
            yaml.set(k + "rank", p.rankId());
            yaml.set(k + "status", p.status().name());
            yaml.set(k + "joined", p.joinedAt());
            yaml.set(k + "promoted", p.lastPromotion());
            yaml.set(k + "demoted", p.lastDemotion());
            yaml.set(k + "vanish", p.vanish());
            yaml.set(k + "staff-mode", p.staffMode());
            yaml.set(k + "nick", p.nick());
            yaml.set(k + "notes", p.notes());
        });
        save(yaml, staffFile);
    }

    public Map<UUID, List<PlayerPermission>> loadPermissions() {
        Map<UUID, List<PlayerPermission>> out = new HashMap<>();
        if (!permFile.exists()) return out;
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(permFile);
        ConfigurationSection root = yaml.getConfigurationSection("players");
        if (root == null) return out;
        for (String key : root.getKeys(false)) {
            try {
                UUID id = UUID.fromString(key);
                List<PlayerPermission> list = new ArrayList<>();
                List<Map<?, ?>> raw = yaml.getMapList("players." + key);
                for (Map<?, ?> m : raw) {
                    String node = String.valueOf(m.get("node"));
                    boolean allowed = m.get("allowed") instanceof Boolean b ? b : true;
                    long exp = m.get("expires") instanceof Number n ? n.longValue() : 0L;
                    String by = m.get("by") == null ? "" : String.valueOf(m.get("by"));
                    PlayerPermission pp = new PlayerPermission(id, node, allowed, exp, by);
                    if (!pp.expired()) list.add(pp);
                }
                out.put(id, list);
            } catch (Exception ignored) {}
        }
        return out;
    }

    public void savePermissions() {
        YamlConfiguration yaml = new YamlConfiguration();
        plugin.perms().snapshot().forEach((id, list) -> {
            List<Map<String, Object>> rows = new ArrayList<>();
            for (PlayerPermission p : list) {
                if (p.expired()) continue;
                Map<String, Object> row = new HashMap<>();
                row.put("node", p.node());
                row.put("allowed", p.allowed());
                row.put("expires", p.expiresAt());
                row.put("by", p.grantedBy());
                rows.add(row);
            }
            yaml.set("players." + id, rows);
        });
        save(yaml, permFile);
    }

    public List<Punishment> loadPunishments() {
        List<Punishment> out = new ArrayList<>();
        if (!punishFile.exists()) return out;
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(punishFile);
        for (String key : yaml.getKeys(false)) {
            try {
                ConfigurationSection s = yaml.getConfigurationSection(key);
                if (s == null) continue;
                out.add(new Punishment(
                    UUID.fromString(s.getString("id", key)),
                    UUID.fromString(s.getString("target")),
                    s.getString("target-name", "unknown"),
                    Punishment.Type.valueOf(s.getString("type", "WARN").toUpperCase(Locale.ROOT)),
                    s.getString("reason", ""),
                    s.getString("staff", "CONSOLE"),
                    s.getLong("created", System.currentTimeMillis()),
                    s.getLong("expires", 0),
                    s.getBoolean("active", true)
                ));
            } catch (Exception ignored) {}
        }
        return out;
    }

    public void savePunishments() {
        YamlConfiguration yaml = new YamlConfiguration();
        for (Punishment p : plugin.moderation().all()) {
            String k = p.id().toString();
            yaml.set(k + ".id", p.id().toString());
            yaml.set(k + ".target", p.target().toString());
            yaml.set(k + ".target-name", p.targetName());
            yaml.set(k + ".type", p.type().name());
            yaml.set(k + ".reason", p.reason());
            yaml.set(k + ".staff", p.staff());
            yaml.set(k + ".created", p.createdAt());
            yaml.set(k + ".expires", p.expiresAt());
            yaml.set(k + ".active", p.active());
        }
        save(yaml, punishFile);
    }

    public List<Report> loadReports() {
        List<Report> out = new ArrayList<>();
        if (!reportFile.exists()) return out;
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(reportFile);
        for (String key : yaml.getKeys(false)) {
            try {
                ConfigurationSection s = yaml.getConfigurationSection(key);
                if (s == null) continue;
                out.add(new Report(
                    s.getInt("id"),
                    UUID.fromString(s.getString("reporter")),
                    s.getString("reporter-name", "?"),
                    UUID.fromString(s.getString("target")),
                    s.getString("target-name", "?"),
                    s.getString("reason", ""),
                    s.getLong("created", System.currentTimeMillis()),
                    s.getBoolean("open", true)
                ));
            } catch (Exception ignored) {}
        }
        return out;
    }

    public void saveReports() {
        YamlConfiguration yaml = new YamlConfiguration();
        for (Report r : plugin.reports().all()) {
            String k = "r" + r.id();
            yaml.set(k + ".id", r.id());
            yaml.set(k + ".reporter", r.reporter().toString());
            yaml.set(k + ".reporter-name", r.reporterName());
            yaml.set(k + ".target", r.target().toString());
            yaml.set(k + ".target-name", r.targetName());
            yaml.set(k + ".reason", r.reason());
            yaml.set(k + ".created", r.createdAt());
            yaml.set(k + ".open", r.open());
        }
        save(yaml, reportFile);
    }

    public void loadState() {
        if (!stateFile.exists()) return;
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(stateFile);
        plugin.reports().setNextId(yaml.getInt("report-seq", 1));
        ConfigurationSection freeze = yaml.getConfigurationSection("freeze");
        if (freeze != null) {
            for (String key : freeze.getKeys(false)) {
                try { if (freeze.getBoolean(key)) plugin.freeze().mark(UUID.fromString(key)); }
                catch (Exception ignored) {}
            }
        }
        ConfigurationSection nicks = yaml.getConfigurationSection("nicks");
        if (nicks != null) {
            for (String key : nicks.getKeys(false)) {
                try { plugin.nicks().load(UUID.fromString(key), nicks.getString(key)); }
                catch (Exception ignored) {}
            }
        }
    }

    public void saveState() {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("report-seq", plugin.reports().nextId());
        plugin.freeze().frozen().forEach(id -> yaml.set("freeze." + id, true));
        plugin.nicks().snapshot().forEach((id, nick) -> yaml.set("nicks." + id, nick));
        save(yaml, stateFile);
    }

    private void save(YamlConfiguration yaml, File file) {
        try { yaml.save(file); } catch (IOException e) {
            plugin.getLogger().severe("Failed to save " + file.getName() + ": " + e.getMessage());
        }
    }
}
