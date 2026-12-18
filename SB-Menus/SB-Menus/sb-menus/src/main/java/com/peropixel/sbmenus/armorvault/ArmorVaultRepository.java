package com.peropixel.sbmenus.armorvault;

import com.peropixel.sbmenus.SBMenus;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.UUID;

public final class ArmorVaultRepository {

    private final SBMenus plugin;
    private final File file;
    private YamlConfiguration yaml;

    public ArmorVaultRepository(SBMenus plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "armor-vaults.yml");
        reload();
    }

    public void reload() {
        if (!file.exists()) {
            plugin.getDataFolder().mkdirs();
            try { file.createNewFile(); } catch (IOException ignored) {}
        }
        yaml = YamlConfiguration.loadConfiguration(file);
    }

    public ArmorVault load(UUID playerId, int maxSlots) {
        ArmorVault vault = new ArmorVault(playerId, maxSlots);
        String path = playerId.toString();
        if (!yaml.isConfigurationSection(path)) return vault;
        for (int i = 0; i < maxSlots; i++) {
            String raw = yaml.getString(path + "." + (i + 1), "");
            vault.setSlot(i, ArmorSet.deserialize(raw));
        }
        return vault;
    }

    public synchronized void save(ArmorVault vault) {
        String path = vault.getPlayerId().toString();
        for (int i = 0; i < vault.size(); i++) {
            ArmorSet set = vault.getSlot(i);
            yaml.set(path + "." + (i + 1), set == null ? "" : set.serialize());
        }
        try {
            yaml.save(file);
        } catch (IOException e) {
            plugin.getLogger().severe("Failed to save armor vault: " + e.getMessage());
        }
    }
}
