package com.peropixel.sbminions.manager;

import com.peropixel.sbminions.SBMinions;
import com.peropixel.sbminions.model.MinionType;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tracks which minion types each player has unlocked ("discovered").
 *
 * <p>A type becomes unlocked when the player places one, picks up a minion item of that type, or an
 * admin gives them one. The types in {@code minions.starter-unlocked} are unlocked for everyone.
 * Stored in {@code plugins/SB-Minions/unlocked.yml}.</p>
 */
public final class UnlockManager {

    private static final List<String> DEFAULT_STARTERS =
            List.of("COBBLESTONE", "WHEAT", "OAK", "ZOMBIE", "FISHING");

    private final SBMinions plugin;
    private final File file;
    private final Map<UUID, Set<MinionType>> unlocked = new ConcurrentHashMap<>();
    private volatile boolean dirty;

    public UnlockManager(SBMinions plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "unlocked.yml");
        load();
    }

    private void load() {
        if (!file.isFile()) return;
        YamlConfiguration yml = YamlConfiguration.loadConfiguration(file);
        var section = yml.getConfigurationSection("players");
        if (section == null) return;
        for (String key : section.getKeys(false)) {
            try {
                UUID uuid = UUID.fromString(key);
                Set<MinionType> set = EnumSet.noneOf(MinionType.class);
                for (String name : section.getStringList(key)) {
                    try { set.add(MinionType.valueOf(name)); } catch (IllegalArgumentException ignored) { }
                }
                unlocked.put(uuid, set);
            } catch (IllegalArgumentException ignored) { }
        }
    }

    public Set<MinionType> starters() {
        Set<MinionType> out = EnumSet.noneOf(MinionType.class);
        List<String> names = plugin.getConfig().contains("minions.starter-unlocked")
                ? plugin.getConfig().getStringList("minions.starter-unlocked") : DEFAULT_STARTERS;
        for (String n : names) {
            try { out.add(MinionType.valueOf(n.toUpperCase())); } catch (IllegalArgumentException ignored) { }
        }
        return out;
    }

    public boolean isUnlocked(UUID uuid, MinionType type) {
        if (starters().contains(type)) return true;
        Set<MinionType> set = unlocked.get(uuid);
        return set != null && set.contains(type);
    }

    /** @return true if this newly unlocked the type */
    public boolean unlock(UUID uuid, MinionType type) {
        if (type == null || isUnlocked(uuid, type)) return false;
        synchronized (this) {
            unlocked.computeIfAbsent(uuid, k -> EnumSet.noneOf(MinionType.class)).add(type);
        }
        dirty = true;
        return true;
    }

    public int countUnlocked(UUID uuid) {
        int n = 0;
        for (MinionType t : MinionType.values()) if (isUnlocked(uuid, t)) n++;
        return n;
    }

    public synchronized void save() {
        if (!dirty) return;
        YamlConfiguration yml = new YamlConfiguration();
        for (Map.Entry<UUID, Set<MinionType>> e : unlocked.entrySet()) {
            List<String> names = new ArrayList<>();
            for (MinionType t : e.getValue()) names.add(t.name());
            yml.set("players." + e.getKey(), names);
        }
        try {
            plugin.getDataFolder().mkdirs();
            yml.save(file);
            dirty = false;
        } catch (IOException ex) {
            plugin.getLogger().warning("Could not save unlocked.yml: " + ex.getMessage());
        }
    }
}
