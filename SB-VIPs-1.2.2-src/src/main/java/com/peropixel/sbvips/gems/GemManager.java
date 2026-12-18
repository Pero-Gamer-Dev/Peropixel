package com.peropixel.sbvips.gems;

import com.peropixel.sbvips.SBVIPs;
import com.peropixel.sbvips.api.GemsAPI;
import com.peropixel.sbvips.util.Text;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

public final class GemManager implements GemsAPI {

    private final SBVIPs plugin;
    private final File file;
    private YamlConfiguration yaml;
    private final Map<UUID, Long> cache = new ConcurrentHashMap<>();
    private final Map<UUID, List<String>> history = new ConcurrentHashMap<>();
    private final AtomicLong seq = new AtomicLong(1);
    private final Object lock = new Object();

    public GemManager(SBVIPs plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "gems.yml");
        reload();
    }

    public void reload() {
        plugin.getDataFolder().mkdirs();
        if (!file.exists()) {
            try { file.createNewFile(); } catch (IOException ignored) {}
        }
        yaml = YamlConfiguration.loadConfiguration(file);
        cache.clear();
        history.clear();
        seq.set(yaml.getLong("seq", 1));
        if (yaml.isConfigurationSection("balances")) {
            for (String key : yaml.getConfigurationSection("balances").getKeys(false)) {
                try {
                    cache.put(UUID.fromString(key), yaml.getLong("balances." + key, 0));
                } catch (Exception ignored) {}
            }
        }
    }

    public void save() {
        yaml.set("seq", seq.get());
        for (Map.Entry<UUID, Long> e : cache.entrySet()) {
            yaml.set("balances." + e.getKey(), e.getValue());
        }
        try { yaml.save(file); } catch (IOException ex) {
            plugin.getLogger().severe("Failed to save gems: " + ex.getMessage());
        }
    }

    public double gemsPerUsd() {
        return plugin.getConfig().getDouble("currency.conversion.gems_per_usd", 10);
    }

    public double toUsd(long gems) {
        double g = gemsPerUsd();
        return g <= 0 ? 0 : gems / g;
    }

    public String format(long gems) {
        String symbol = plugin.getConfig().getString("currency.symbol", "♦");
        String body = Text.formatInt(gems) + " " + symbol;
        if (plugin.getConfig().getBoolean("currency.display.show_usd_reference", true)) {
            body += " §8(" + Text.formatUsd(toUsd(gems)) + ")";
        }
        return body;
    }

    @Override
    public long getGems(UUID uuid) {
        return cache.getOrDefault(uuid, 0L);
    }

    @Override
    public boolean hasGems(UUID uuid, long amount) {
        return amount >= 0 && getGems(uuid) >= amount;
    }

    @Override
    public boolean canAfford(UUID uuid, long amount) {
        return hasGems(uuid, amount);
    }

    @Override
    public boolean addGems(UUID uuid, long amount, String type, String source, UUID staff, String reference) {
        if (amount <= 0) return false;
        return mutate(uuid, amount, type, source, staff, reference);
    }

    @Override
    public boolean removeGems(UUID uuid, long amount, String type, String source, UUID staff, String reference) {
        if (amount <= 0) return false;
        return mutate(uuid, -amount, type, source, staff, reference);
    }

    @Override
    public boolean setGems(UUID uuid, long amount, UUID staff, String reason) {
        if (amount < 0) return false;
        synchronized (lock) {
            long prev = getGems(uuid);
            cache.put(uuid, amount);
            log(uuid, amount - prev, "CORRECTION", "admin", staff, reason, prev, amount);
            save();
            return true;
        }
    }

    @Override
    public List<String> getTransactions(UUID uuid, int limit) {
        List<String> list = history.getOrDefault(uuid, List.of());
        if (list.size() <= limit) return List.copyOf(list);
        return List.copyOf(list.subList(0, limit));
    }

    private boolean mutate(UUID uuid, long delta, String type, String source, UUID staff, String reference) {
        synchronized (lock) {
            long prev = getGems(uuid);
            long next = prev + delta;
            if (next < 0) return false;
            cache.put(uuid, next);
            log(uuid, delta, type, source, staff, reference, prev, next);
            save();
            return true;
        }
    }

    private void log(UUID uuid, long amount, String type, String source, UUID staff, String reference, long prev, long next) {
        String id = "GEM-" + Instant.now().toString().substring(0, 4) + "-" + String.format("%010d", seq.getAndIncrement());
        String line = id + " " + type + " " + amount + " src=" + source
            + " ref=" + (reference == null ? "-" : reference)
            + " prev=" + prev + " new=" + next
            + (staff == null ? "" : " staff=" + staff);
        history.computeIfAbsent(uuid, k -> new ArrayList<>()).add(0, line);
        List<String> stored = yaml.getStringList("history." + uuid);
        stored.add(0, line);
        if (stored.size() > 200) stored = stored.subList(0, 200);
        yaml.set("history." + uuid, stored);
        plugin.getLogger().info("[GEM] " + uuid + " " + line);
    }
}
