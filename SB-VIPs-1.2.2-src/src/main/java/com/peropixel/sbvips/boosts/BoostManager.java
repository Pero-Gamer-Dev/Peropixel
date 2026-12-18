package com.peropixel.sbvips.boosts;

import com.peropixel.sbvips.SBVIPs;
import com.peropixel.sbvips.api.BoostAPI;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.EnumMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class BoostManager implements BoostAPI {

    public record ActiveBoost(BoostType type, double multiplier, long remainingMs) {}

    private final SBVIPs plugin;
    private final Map<UUID, EnumMap<BoostType, ActiveBoost>> active = new ConcurrentHashMap<>();

    public BoostManager(SBVIPs plugin) {
        this.plugin = plugin;
        long interval = 20L;
        Bukkit.getScheduler().runTaskTimer(plugin, this::tick, interval, interval);
    }

    private void tick() {
        boolean offlineCounts = !plugin.getConfig().getBoolean("boosts.offline_time", false);
        // ONLINE_TIME default: only tick online players
        for (Player p : Bukkit.getOnlinePlayers()) {
            EnumMap<BoostType, ActiveBoost> map = active.get(p.getUniqueId());
            if (map == null || map.isEmpty()) continue;
            EnumMap<BoostType, ActiveBoost> next = new EnumMap<>(BoostType.class);
            for (ActiveBoost b : map.values()) {
                long rem = b.remainingMs() - 1000L;
                if (rem > 0) next.put(b.type(), new ActiveBoost(b.type(), b.multiplier(), rem));
                else p.sendMessage("§cYour 2x " + b.type().name() + " boost expired.");
            }
            if (next.isEmpty()) active.remove(p.getUniqueId());
            else active.put(p.getUniqueId(), next);
        }
        if (!offlineCounts) return;
    }

    @Override
    public boolean hasBoost(UUID uuid, BoostType type) {
        EnumMap<BoostType, ActiveBoost> map = active.get(uuid);
        return map != null && map.containsKey(type) && map.get(type).remainingMs() > 0;
    }

    @Override
    public double getMultiplier(UUID uuid, BoostType type) {
        return hasBoost(uuid, type) ? active.get(uuid).get(type).multiplier() : 1.0;
    }

    @Override
    public long getRemainingMillis(UUID uuid, BoostType type) {
        return hasBoost(uuid, type) ? active.get(uuid).get(type).remainingMs() : 0;
    }

    @Override
    public boolean activateBoost(UUID uuid, BoostType type, long durationMs, double multiplier) {
        if (type == null || durationMs <= 0) return false;
        if (hasBoost(uuid, type) && "EXTEND".equalsIgnoreCase(plugin.getConfig().getString("boosts.stacking", "EXTEND"))) {
            return extendBoost(uuid, type, durationMs);
        }
        active.computeIfAbsent(uuid, k -> new EnumMap<>(BoostType.class))
            .put(type, new ActiveBoost(type, multiplier <= 0 ? 2.0 : multiplier, durationMs));
        return true;
    }

    @Override
    public boolean extendBoost(UUID uuid, BoostType type, long extraMs) {
        if (!hasBoost(uuid, type) || extraMs <= 0) {
            return activateBoost(uuid, type, extraMs, plugin.getConfig().getDouble("boosts.default_multiplier", 2.0));
        }
        ActiveBoost cur = active.get(uuid).get(type);
        active.get(uuid).put(type, new ActiveBoost(type, cur.multiplier(), cur.remainingMs() + extraMs));
        return true;
    }

    @Override
    public void removeBoost(UUID uuid, BoostType type) {
        EnumMap<BoostType, ActiveBoost> map = active.get(uuid);
        if (map != null) {
            map.remove(type);
            if (map.isEmpty()) active.remove(uuid);
        }
    }

    public EnumMap<BoostType, ActiveBoost> all(UUID uuid) {
        return active.getOrDefault(uuid, new EnumMap<>(BoostType.class));
    }

    public long defaultDurationMs() {
        return plugin.getConfig().getLong("boosts.default_duration_minutes", 30) * 60_000L;
    }

    public double defaultMultiplier() {
        return plugin.getConfig().getDouble("boosts.default_multiplier", 2.0);
    }
}
