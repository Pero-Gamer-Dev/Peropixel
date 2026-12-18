package com.peropixel.sbhub.soul;

import com.peropixel.sbhub.SBHub;
import org.bukkit.*;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractAtEntityEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Magic Souls: collectible glowing orbs placed by admins.
 * /hub soul spawn <id>  — place a soul at your location
 * /hub soul remove <id> — remove a placed soul
 * /hub souls            — show your collection progress
 */
public final class MagicSoulManager implements Listener {

    private final SBHub plugin;
    private final Map<UUID, Set<String>> collected = new ConcurrentHashMap<>();
    private final Map<String, Location> souls = new ConcurrentHashMap<>();
    private final Map<String, UUID> entities = new ConcurrentHashMap<>();
    private int totalSouls = 15;

    private static final String[] SKILLS = {"combat", "foraging", "mining", "fishing"};

    public MagicSoulManager(SBHub plugin) {
        this.plugin = plugin;
        FileConfiguration cfg = plugin.getConfig();
        totalSouls = cfg.getInt("magic-souls.total", 15);
        loadSouls();
        Bukkit.getPluginManager().registerEvents(this, plugin);
        Bukkit.getScheduler().runTaskLater(plugin, this::respawnAll, 40L);
    }

    public int getTotal() { return totalSouls; }
    public int getFound(UUID uuid) { return collected.getOrDefault(uuid, Collections.emptySet()).size(); }
    public int getRemaining(UUID uuid) { return Math.max(0, totalSouls - getFound(uuid)); }

    public boolean spawn(String id, Location loc) {
        if (souls.containsKey(id)) return false;
        souls.put(id, loc.clone());
        spawnEntity(id, loc);
        saveSouls();
        return true;
    }

    public boolean remove(String id) {
        if (!souls.containsKey(id)) return false;
        despawnEntity(id);
        souls.remove(id);
        saveSouls();
        return true;
    }

    public Set<String> getSoulIds() { return Collections.unmodifiableSet(souls.keySet()); }

    private void spawnEntity(String id, Location loc) {
        if (loc.getWorld() == null) return;
        // Item stand: spawned low so the helmet sits near eye level
        ArmorStand item = (ArmorStand) loc.getWorld().spawnEntity(loc.clone().subtract(0, 1.6, 0), EntityType.ARMOR_STAND);
        item.setVisible(false);
        item.setGravity(false);
        item.setMarker(true);
        item.setSmall(true);
        item.setPersistent(true);
        item.setCustomNameVisible(false);
        ItemStack head = new ItemStack(Material.AMETHYST_SHARD);
        ItemMeta meta = head.getItemMeta();
        if (meta != null) { meta.setDisplayName("§5Soul"); head.setItemMeta(meta); }
        item.getEquipment().setHelmet(head);
        item.setMetadata("sb_soul_id", new org.bukkit.metadata.FixedMetadataValue(plugin, id));
        entities.put(id, item.getUniqueId());

        // Hologram stand above the item
        ArmorStand holo = (ArmorStand) loc.getWorld().spawnEntity(loc.clone().add(0, 0.6, 0), EntityType.ARMOR_STAND);
        holo.setVisible(false);
        holo.setGravity(false);
        holo.setMarker(true);
        holo.setSmall(true);
        holo.setPersistent(true);
        holo.setCustomName("§5✦ Magic Soul §7[" + id + "]");
        holo.setCustomNameVisible(true);
        holo.setMetadata("sb_soul_holo", new org.bukkit.metadata.FixedMetadataValue(plugin, id));
        entities.put(id + "_holo", holo.getUniqueId());
    }

    private void despawnEntity(String id) {
        for (String key : List.of(id, id + "_holo")) {
            UUID eid = entities.remove(key);
            if (eid == null) continue;
            org.bukkit.entity.Entity e = Bukkit.getEntity(eid);
            if (e != null) e.remove();
        }
    }

    private void respawnAll() {
        for (var e : souls.entrySet()) spawnEntity(e.getKey(), e.getValue());
    }

    @EventHandler
    public void onInteract(PlayerInteractAtEntityEvent event) {
        if (!(event.getRightClicked() instanceof ArmorStand as)) return;
        if (!as.hasMetadata("sb_soul_id")) return;
        event.setCancelled(true);
        String id = as.getMetadata("sb_soul_id").get(0).asString();
        collect(event.getPlayer(), id);
    }

    public boolean collect(Player player, String soulId) {
        if (!souls.containsKey(soulId)) return false;
        Set<String> set = collected.computeIfAbsent(player.getUniqueId(), k -> ConcurrentHashMap.newKeySet());
        if (!set.add(soulId)) {
            player.sendMessage("§7You already collected this soul.");
            return false;
        }
        applyReward(player);
        player.sendMessage("§5✦ Magic Soul collected! §7(" + getFound(player.getUniqueId()) + "/" + totalSouls + ")");
        saveCollected(player.getUniqueId());
        return true;
    }

    private void applyReward(Player player) {
        String skill = SKILLS[new Random().nextInt(SKILLS.length)];
        int xp = 50 + new Random().nextInt(150);
        if (Bukkit.getPluginManager().getPlugin("SB-Skills") != null) {
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(),
                "skills addxp " + player.getName() + " " + skill + " " + xp);
        }
        var attr = player.getAttribute(org.bukkit.attribute.Attribute.MAX_HEALTH);
        if (attr != null) attr.setBaseValue(attr.getBaseValue() + 1.0);
        player.sendMessage("§d+1 Max Health §7and §e" + xp + " " + skill + " XP§7!");
    }

    public void showStatus(Player player) {
        player.sendMessage("§5✦ Magic Souls: §e" + getFound(player.getUniqueId()) + "§7/§e" + totalSouls
            + " §7(§a" + getRemaining(player.getUniqueId()) + " remaining§7)");
    }

    private void loadSouls() {
        FileConfiguration cfg = plugin.getConfig();
        var sec = cfg.getConfigurationSection("magic-souls.locations");
        if (sec == null) return;
        for (String id : sec.getKeys(false)) {
            String w = sec.getString(id + ".world");
            double x = sec.getDouble(id + ".x"), y = sec.getDouble(id + ".y"), z = sec.getDouble(id + ".z");
            World world = Bukkit.getWorld(w);
            if (world != null) souls.put(id, new Location(world, x, y, z));
        }
    }

    private void saveSouls() {
        FileConfiguration cfg = plugin.getConfig();
        cfg.set("magic-souls.locations", null);
        for (var e : souls.entrySet()) {
            Location l = e.getValue();
            String base = "magic-souls.locations." + e.getKey();
            cfg.set(base + ".world", l.getWorld().getName());
            cfg.set(base + ".x", l.getX());
            cfg.set(base + ".y", l.getY());
            cfg.set(base + ".z", l.getZ());
        }
        plugin.saveConfig();
    }

    private void saveCollected(UUID uuid) {
        // Per-player collected is kept in memory for now; extend with DB if needed.
    }
}
