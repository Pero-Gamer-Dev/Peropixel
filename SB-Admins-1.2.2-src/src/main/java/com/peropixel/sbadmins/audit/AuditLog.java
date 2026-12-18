package com.peropixel.sbadmins.audit;

import com.peropixel.sbadmins.SBAdmins;
import com.peropixel.sbadmins.util.TimeUtil;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

public final class AuditLog {
    public record Entry(long time, String actor, String action, String target, String detail, String extra) {}

    private final SBAdmins plugin;
    private final File file;
    private final List<Entry> entries = Collections.synchronizedList(new ArrayList<>());
    private volatile boolean dirty;

    public AuditLog(SBAdmins plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "audit.yml");
        load();
    }

    public void log(CommandSender actor, String action, String target, String detail, String extra) {
        String name = actor instanceof Player p ? p.getName() : "CONSOLE";
        entries.add(new Entry(System.currentTimeMillis(), name, action, target == null ? "-" : target,
            detail == null ? "" : detail, extra == null ? "" : extra));
        if (entries.size() > 2000) entries.remove(0);
        dirty = true;
    }

    public void log(UUID actor, String action, String target, String detail) {
        entries.add(new Entry(System.currentTimeMillis(), actor == null ? "SYSTEM" : actor.toString(),
            action, target, detail, ""));
        dirty = true;
    }

    /** Called periodically; writes audit.yml only when something changed. */
    public void flush() {
        if (dirty) save();
    }

    public List<Entry> recent(int limit) {
        List<Entry> copy;
        synchronized (entries) { copy = new ArrayList<>(entries); }
        if (copy.size() <= limit) {
            Collections.reverse(copy);
            return copy;
        }
        List<Entry> tail = copy.subList(Math.max(0, copy.size() - limit), copy.size());
        List<Entry> out = new ArrayList<>(tail);
        Collections.reverse(out);
        return out;
    }

    public List<String> formatRecent(int limit) {
        List<String> out = new ArrayList<>();
        for (Entry e : recent(limit)) {
            out.add("§8" + TimeUtil.formatInstant(e.time()) + " §7" + e.actor()
                + " §f" + e.action() + " §e" + e.target()
                + (e.detail().isBlank() ? "" : " §8" + e.detail()));
        }
        return out;
    }

    public void load() {
        entries.clear();
        if (!file.exists()) return;
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        for (String key : yaml.getKeys(false)) {
            try {
                entries.add(new Entry(
                    yaml.getLong(key + ".time"),
                    yaml.getString(key + ".actor", "?"),
                    yaml.getString(key + ".action", "?"),
                    yaml.getString(key + ".target", "-"),
                    yaml.getString(key + ".detail", ""),
                    yaml.getString(key + ".extra", "")
                ));
            } catch (Exception ignored) {}
        }
    }

    public void save() {
        dirty = false;
        YamlConfiguration yaml = new YamlConfiguration();
        int i = 0;
        List<Entry> copy;
        synchronized (entries) { copy = new ArrayList<>(entries); }
        for (Entry e : copy) {
            String k = "e" + (i++);
            yaml.set(k + ".time", e.time());
            yaml.set(k + ".actor", e.actor());
            yaml.set(k + ".action", e.action());
            yaml.set(k + ".target", e.target());
            yaml.set(k + ".detail", e.detail());
            yaml.set(k + ".extra", e.extra());
        }
        try { yaml.save(file); } catch (IOException ex) {
            plugin.getLogger().warning("Audit save failed: " + ex.getMessage());
        }
    }
}
