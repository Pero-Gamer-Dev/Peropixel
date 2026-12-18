package com.peropixel.sbsentinel.evidence;

import com.peropixel.sbsentinel.SBSentinel;
import com.peropixel.sbsentinel.detection.CheckResult;
import com.peropixel.sbsentinel.player.PlayerState;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

public final class EvidenceManager {
    private final SBSentinel plugin;
    private final Map<UUID, List<EvidenceRecord>> byPlayer = new ConcurrentHashMap<>();
    private final AtomicInteger seq = new AtomicInteger(1);
    private final File file;

    public EvidenceManager(SBSentinel plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "evidence.yml");
        load();
    }

    public EvidenceRecord record(Player player, PlayerState state, CheckResult result) {
        if (!plugin.getConfig().getBoolean("evidence.enabled", true)) return null;
        EvidenceRecord rec = new EvidenceRecord(
            "EV-" + seq.getAndIncrement(),
            player.getUniqueId(),
            player.getName(),
            result.checkId(),
            result.category(),
            result.confidence(),
            result.severity(),
            System.currentTimeMillis(),
            player.getWorld().getName(),
            state.zone(),
            result.evidence(),
            "1"
        );
        List<EvidenceRecord> list = byPlayer.computeIfAbsent(player.getUniqueId(), k -> new ArrayList<>());
        list.add(rec);
        int retain = plugin.getConfig().getInt("evidence.retain-recent", 200);
        while (list.size() > retain) list.remove(0);
        return rec;
    }

    public List<EvidenceRecord> of(UUID uuid) {
        return new ArrayList<>(byPlayer.getOrDefault(uuid, List.of()));
    }

    public void load() {
        if (!file.exists()) return;
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        seq.set(yaml.getInt("seq", 1));
    }

    public void save() {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("seq", seq.get());
        int i = 0;
        for (List<EvidenceRecord> list : byPlayer.values()) {
            for (EvidenceRecord r : list) {
                String p = "records." + i++ + ".";
                yaml.set(p + "id", r.id());
                yaml.set(p + "uuid", r.uuid().toString());
                yaml.set(p + "name", r.name());
                yaml.set(p + "check", r.checkId());
                yaml.set(p + "category", r.category().name());
                yaml.set(p + "confidence", r.confidence().name());
                yaml.set(p + "summary", r.summary());
                yaml.set(p + "time", r.timestamp());
            }
        }
        try { yaml.save(file); } catch (IOException ignored) {}
    }
}
