package com.peropixel.sbvips.vip;

import com.peropixel.sbvips.SBVIPs;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.IOException;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public final class EntitlementManager {

    private final SBVIPs plugin;
    private final File file;
    private YamlConfiguration yaml;

    public EntitlementManager(SBVIPs plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "entitlements.yml");
        reload();
    }

    public void reload() {
        plugin.getDataFolder().mkdirs();
        if (!file.exists()) {
            try { file.createNewFile(); } catch (IOException ignored) {}
        }
        yaml = YamlConfiguration.loadConfiguration(file);
    }

    public void save() {
        try { yaml.save(file); } catch (IOException e) {
            plugin.getLogger().severe("entitlements save: " + e.getMessage());
        }
    }

    public void grant(UUID uuid, String id, String source, long expiresAt) {
        yaml.set(uuid + "." + id + ".source", source);
        yaml.set(uuid + "." + id + ".granted", System.currentTimeMillis());
        yaml.set(uuid + "." + id + ".expires", expiresAt);
        yaml.set(uuid + "." + id + ".status", "ACTIVE");
        save();
    }

    public boolean has(UUID uuid, String id) {
        if (!yaml.isConfigurationSection(uuid + "." + id)) return false;
        String status = yaml.getString(uuid + "." + id + ".status", "ACTIVE");
        if (!"ACTIVE".equals(status)) return false;
        long exp = yaml.getLong(uuid + "." + id + ".expires", 0);
        return exp == 0 || exp > System.currentTimeMillis();
    }

    public void revoke(UUID uuid, String id) {
        yaml.set(uuid + "." + id + ".status", "REVOKED");
        save();
    }

    public boolean claimDaily(Player player) {
        if (!plugin.getConfig().getBoolean("daily_bonus.enabled", true)) {
            player.sendMessage("§cDaily bonus is disabled.");
            return false;
        }
        boolean require = plugin.getConfig().getBoolean("daily_bonus.require_entitlement", false);
        String ent = plugin.getConfig().getString("daily_bonus.entitlement", "DAILY_COIN_BONUS");
        if (require && !has(player.getUniqueId(), ent) && !player.hasPermission("sbvips.admin")) {
            player.sendMessage("§cYou need the daily coin bonus entitlement.");
            return false;
        }
        long cooldown = plugin.getConfig().getLong("daily_bonus.cooldown_hours", 24) * 3_600_000L;
        long last = yaml.getLong("claims." + player.getUniqueId() + ".daily", 0);
        long now = System.currentTimeMillis();
        if (now - last < cooldown) {
            long left = cooldown - (now - last);
            player.sendMessage("§cDaily bonus available in " + format(left) + ".");
            return false;
        }
        double amount = plugin.getConfig().getDouble("daily_bonus.amount", 50000);
        if (!plugin.integrations().depositCoins(player, amount, "VIP daily bonus")) {
            player.sendMessage("§cEconomy is unavailable. Bonus not claimed.");
            return false;
        }
        yaml.set("claims." + player.getUniqueId() + ".daily", now);
        save();
        player.sendMessage("§aClaimed daily bonus: §6" + (long) amount + " coins§a.");
        return true;
    }

    public Set<String> all(UUID uuid) {
        Set<String> out = new HashSet<>();
        if (!yaml.isConfigurationSection(uuid.toString())) return out;
        out.addAll(yaml.getConfigurationSection(uuid.toString()).getKeys(false));
        return out;
    }

    public static String format(long ms) {
        long s = Math.max(0, ms / 1000);
        long h = s / 3600; long m = (s % 3600) / 60;
        if (h > 0) return h + "h " + m + "m";
        return m + "m " + (s % 60) + "s";
    }
}
