package com.peropixel.sbvips.cosmetics;

import com.peropixel.sbvips.SBVIPs;
import com.peropixel.sbvips.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;

import java.io.File;
import java.io.IOException;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Cosmetic catalogue + per-player ownership/equipment (saved in {@code cosmetics.yml}) and the effects
 * themselves. Other plugins read equipped cosmetics through the public getters (SB-Admins for name /
 * chat colour and badge, SB-Minions for minion skins) by reflection.
 */
public final class CosmeticManager {

    /** The sub-GUIs of /cosmeticshop. */
    public enum Category {
        GLOW("Glow Effects", Material.GLOWSTONE_DUST, "&eMake your player glow with sparkles"),
        RANKCOLOR("Rank Colours", Material.LIGHT_BLUE_DYE, "&bRecolour your name in chat and tab"),
        CHAT("Chat Colours", Material.GREEN_DYE, "&aColour your chat messages"),
        JOIN("Join Messages", Material.OAK_SIGN, "&6Custom colored join messages"),
        PREFIX("Prefix Colours", Material.NAME_TAG, "&eCustomize your rank prefix colour"),
        MINION("Minion Skins", Material.IRON_BLOCK, "&7Change how your minions look"),
        INFERNO("Inferno Minions", Material.MAGMA_BLOCK, "&cFiery skins and badges");

        public final String title; public final Material icon; public final String blurb;
        Category(String title, Material icon, String blurb) { this.title = title; this.icon = icon; this.blurb = blurb; }
    }

    /** One thing can be equipped per slot at a time. */
    public enum Slot { GLOW, NAME, CHAT, SKIN, BADGE, JOIN_MSG, PREFIX_COLOR }

    /**
     * @param value  GLOW: "r,g,b"; NAME/CHAT: colour code like "&b"; SKIN: block Material name; BADGE: text like "&6🔥"
     */
    public record Item(String id, String display, Category category, Slot slot, Material icon,
                       long gems, String lore, String value) {}

    // $1 = 10 gems.
    private static final List<Item> ITEMS = List.of(
        new Item("glow_white", "White Glow", Category.GLOW, Slot.GLOW, Material.GLOWSTONE_DUST, 120, "&fWhite glowing outline + sparkles", "255,255,255"),
        new Item("glow_gold", "Gold Glow", Category.GLOW, Slot.GLOW, Material.GOLD_NUGGET, 200, "&6Golden glowing outline + sparkles", "255,196,0"),
        new Item("glow_aqua", "Aqua Glow", Category.GLOW, Slot.GLOW, Material.PRISMARINE_CRYSTALS, 160, "&bAqua glowing outline + sparkles", "0,225,255"),
        new Item("glow_pink", "Pink Glow", Category.GLOW, Slot.GLOW, Material.PINK_DYE, 160, "&dPink glowing outline + sparkles", "255,105,180"),

        new Item("rankcolor_aqua", "Aqua Rank Colour", Category.RANKCOLOR, Slot.NAME, Material.LIGHT_BLUE_DYE, 250, "&bOverrides your name colour", "&b"),
        new Item("rankcolor_pink", "Pink Rank Colour", Category.RANKCOLOR, Slot.NAME, Material.PINK_DYE, 250, "&dOverrides your name colour", "&d"),
        new Item("rankcolor_gold", "Gold Rank Colour", Category.RANKCOLOR, Slot.NAME, Material.ORANGE_DYE, 250, "&6Overrides your name colour", "&6"),
        new Item("rankcolor_green", "Green Rank Colour", Category.RANKCOLOR, Slot.NAME, Material.LIME_DYE, 250, "&aOverrides your name colour", "&a"),
        new Item("rankcolor_red", "Red Rank Colour", Category.RANKCOLOR, Slot.NAME, Material.RED_DYE, 250, "&cOverrides your name colour", "&c"),

        new Item("chat_green", "Green Chat", Category.CHAT, Slot.CHAT, Material.GREEN_DYE, 180, "&aGreen chat messages", "&a"),
        new Item("chat_purple", "Purple Chat", Category.CHAT, Slot.CHAT, Material.PURPLE_DYE, 180, "&5Purple chat messages", "&5"),
        new Item("chat_aqua", "Aqua Chat", Category.CHAT, Slot.CHAT, Material.CYAN_DYE, 180, "&bAqua chat messages", "&b"),
        new Item("chat_yellow", "Yellow Chat", Category.CHAT, Slot.CHAT, Material.YELLOW_DYE, 180, "&eYellow chat messages", "&e"),

        new Item("minion_skin_robot", "Robot Minion Skin", Category.MINION, Slot.SKIN, Material.IRON_BLOCK, 500, "&7Iron robot-style minions", "IRON_BLOCK"),
        new Item("minion_skin_ice", "Frost Minion Skin", Category.MINION, Slot.SKIN, Material.PACKED_ICE, 500, "&bIcy minions", "PACKED_ICE"),
        new Item("minion_skin_gold", "Golden Minion Skin", Category.MINION, Slot.SKIN, Material.GOLD_BLOCK, 600, "&6Shiny golden minions", "GOLD_BLOCK"),
        new Item("minion_skin_emerald", "Emerald Minion Skin", Category.MINION, Slot.SKIN, Material.EMERALD_BLOCK, 650, "&aEmerald minions", "EMERALD_BLOCK"),

        new Item("minion_skin_infernal", "Infernal Minion Skin", Category.INFERNO, Slot.SKIN, Material.MAGMA_BLOCK, 750, "&cInferno-themed minion skin", "MAGMA_BLOCK"),
        new Item("minion_skin_ember", "Ember Minion Skin", Category.INFERNO, Slot.SKIN, Material.SHROOMLIGHT, 750, "&6Glowing ember minions", "SHROOMLIGHT"),

        // Additional cosmetics
        new Item("glow_rainbow", "Rainbow Glow", Category.GLOW, Slot.GLOW, Material.SPECTRAL_ARROW, 400, "&dCycling rainbow outline", "255,0,255"),
        new Item("glow_void", "Void Glow", Category.GLOW, Slot.GLOW, Material.ENDER_PEARL, 350, "&5Dark void particles", "75,0,130"),
        new Item("chat_rainbow", "Rainbow Chat", Category.CHAT, Slot.CHAT, Material.FIREWORK_ROCKET, 300, "&dRainbow chat messages", "&d"),
        new Item("badge_crown", "Crown Badge", Category.RANKCOLOR, Slot.BADGE, Material.GOLDEN_HELMET, 200, "&6A small crown badge", "&6👑"),
        new Item("badge_star", "Star Badge", Category.RANKCOLOR, Slot.BADGE, Material.NETHER_STAR, 180, "&eStar badge", "&e⭐"),
        new Item("minion_skin_netherite", "Netherite Minion Skin", Category.MINION, Slot.SKIN, Material.NETHERITE_BLOCK, 900, "&8Premium netherite minions", "NETHERITE_BLOCK"),
        new Item("minion_skin_diamond", "Diamond Minion Skin", Category.MINION, Slot.SKIN, Material.DIAMOND_BLOCK, 800, "&bShiny diamond minions", "DIAMOND_BLOCK"),

        // Custom Join Messages
        new Item("join_welcome", "Welcome Join", Category.JOIN, Slot.JOIN_MSG, Material.OAK_SIGN, 300, "&6Custom join: &eWelcome back!", "&6&l✦ &e{player} &7has joined the network!"),
        new Item("join_royal", "Royal Join", Category.JOIN, Slot.JOIN_MSG, Material.GOLDEN_HELMET, 500, "&6Royal style join message", "&6&l✦ &6{player} &ehas arrived!"),
        new Item("join_shadow", "Shadow Join", Category.JOIN, Slot.JOIN_MSG, Material.ENDER_PEARL, 450, "&5Dark themed join", "&5&l✦ &5{player} &7slips into the shadows..."),
        new Item("join_star", "Star Join", Category.JOIN, Slot.JOIN_MSG, Material.NETHER_STAR, 600, "&eStarry join message", "&e&l✦ &e{player} &7shines brightly!"),

        // Prefix Colour Shop
        new Item("prefix_gold", "Gold Prefix", Category.PREFIX, Slot.PREFIX_COLOR, Material.GOLD_INGOT, 200, "&6Gold coloured rank prefix", "&6"),
        new Item("prefix_aqua", "Aqua Prefix", Category.PREFIX, Slot.PREFIX_COLOR, Material.LIGHT_BLUE_DYE, 200, "&bAqua coloured rank prefix", "&b"),
        new Item("prefix_pink", "Pink Prefix", Category.PREFIX, Slot.PREFIX_COLOR, Material.PINK_DYE, 200, "&dPink coloured rank prefix", "&d"),
        new Item("prefix_green", "Green Prefix", Category.PREFIX, Slot.PREFIX_COLOR, Material.LIME_DYE, 200, "&aGreen coloured rank prefix", "&a"),
        new Item("prefix_red", "Red Prefix", Category.PREFIX, Slot.PREFIX_COLOR, Material.RED_DYE, 200, "&cRed coloured rank prefix", "&c"),
        new Item("prefix_purple", "Purple Prefix", Category.PREFIX, Slot.PREFIX_COLOR, Material.PURPLE_DYE, 220, "&5Purple coloured rank prefix", "&5")
    );

    private final SBVIPs plugin;
    private final File file;
    private final Map<UUID, Set<String>> owned = new ConcurrentHashMap<>();
    private final Map<UUID, Map<Slot, String>> equipped = new ConcurrentHashMap<>();
    private BukkitTask effectTask;

    public CosmeticManager(SBVIPs plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "cosmetics.yml");
        load();
    }

    // ------------------------------------------------------------------
    // Catalogue
    // ------------------------------------------------------------------

    public static List<Item> all() { return ITEMS; }

    public static List<Item> inCategory(Category c) {
        List<Item> out = new ArrayList<>();
        for (Item i : ITEMS) if (i.category() == c) out.add(i);
        return out;
    }

    public static Item byId(String id) {
        for (Item i : ITEMS) if (i.id().equals(id)) return i;
        return null;
    }

    // ------------------------------------------------------------------
    // Ownership / equipment
    // ------------------------------------------------------------------

    public boolean owns(UUID uuid, String id) {
        Set<String> s = owned.get(uuid);
        return s != null && s.contains(id);
    }

    public boolean isEquipped(UUID uuid, Item item) {
        Map<Slot, String> m = equipped.get(uuid);
        return m != null && item.id().equals(m.get(item.slot()));
    }

    public int ownedCount(UUID uuid, Category c) {
        int n = 0;
        for (Item i : inCategory(c)) if (owns(uuid, i.id())) n++;
        return n;
    }

    /** Name of what is equipped in a category (for the main menu), or null. */
    public String equippedNameIn(UUID uuid, Category c) {
        for (Item i : inCategory(c)) if (isEquipped(uuid, i)) return i.display();
        return null;
    }

    public void grant(UUID uuid, String id) {
        owned.computeIfAbsent(uuid, k -> ConcurrentHashMap.newKeySet()).add(id);
        save();
    }

    /** Equips the item (replacing whatever was in its slot). */
    public void equip(Player player, Item item) {
        equipped.computeIfAbsent(player.getUniqueId(), k -> new ConcurrentHashMap<>()).put(item.slot(), item.id());
        save();
        applyEffects(player, item.slot());
    }

    public void unequip(Player player, Item item) {
        Map<Slot, String> m = equipped.get(player.getUniqueId());
        if (m != null) m.remove(item.slot());
        save();
        applyEffects(player, item.slot());
    }

    private Item equippedItem(UUID uuid, Slot slot) {
        Map<Slot, String> m = equipped.get(uuid);
        if (m == null) return null;
        String id = m.get(slot);
        return id == null ? null : byId(id);
    }

    // ------------------------------------------------------------------
    // Read API used by other plugins (reflection): never null, "" = nothing equipped
    // ------------------------------------------------------------------

    public String nameColor(UUID uuid) { Item i = equippedItem(uuid, Slot.NAME); return i == null ? "" : i.value(); }
    public String chatColor(UUID uuid) { Item i = equippedItem(uuid, Slot.CHAT); return i == null ? "" : i.value(); }
    public String badge(UUID uuid)     { Item i = equippedItem(uuid, Slot.BADGE); return i == null ? "" : i.value(); }
    public String prefixColor(UUID uuid) { Item i = equippedItem(uuid, Slot.PREFIX_COLOR); return i == null ? "" : i.value(); }

    /** Block material of the equipped minion skin, or null. */
    public Material minionSkin(UUID uuid) {
        Item i = equippedItem(uuid, Slot.SKIN);
        if (i == null) return null;
        try { return Material.valueOf(i.value()); } catch (IllegalArgumentException e) { return null; }
    }

    // ------------------------------------------------------------------
    // Effects
    // ------------------------------------------------------------------

    /** Applies whatever changed in a slot right now (glow flag, minion blocks). */
    public void applyEffects(Player player, Slot slot) {
        if (slot == Slot.GLOW) {
            player.setGlowing(equippedItem(player.getUniqueId(), Slot.GLOW) != null);
        } else if (slot == Slot.SKIN) {
            refreshMinionSkins(player.getUniqueId());
        }
    }

    /** Called on join: restore the glow flag, redraw minion blocks, and broadcast custom join message. */
    public void onJoin(Player player) {
        if (equippedItem(player.getUniqueId(), Slot.GLOW) != null) player.setGlowing(true);
        if (equippedItem(player.getUniqueId(), Slot.SKIN) != null) {
            Bukkit.getScheduler().runTaskLater(plugin, () -> refreshMinionSkins(player.getUniqueId()), 140L);
        }
        // Custom join message
        Item joinMsg = equippedItem(player.getUniqueId(), Slot.JOIN_MSG);
        if (joinMsg != null) {
            String msg = joinMsg.value().replace("{player}", player.getName());
            Bukkit.broadcastMessage(Text.color(msg));
        }
    }

    private void refreshMinionSkins(UUID uuid) {
        try {
            Plugin minions = Bukkit.getPluginManager().getPlugin("SB-Minions");
            if (minions != null && minions.isEnabled()) {
                minions.getClass().getMethod("refreshSkins", UUID.class).invoke(minions, uuid);
            }
        } catch (Throwable ignored) { }
    }

    public void start() {
        effectTask = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            for (Player p : Bukkit.getOnlinePlayers()) {
                Item glow = equippedItem(p.getUniqueId(), Slot.GLOW);
                if (glow == null || p.getGameMode() == org.bukkit.GameMode.SPECTATOR || isVanished(p)) continue;
                if (!p.isGlowing()) p.setGlowing(true);
                String[] rgb = glow.value().split(",");
                Color c = Color.fromRGB(Integer.parseInt(rgb[0]), Integer.parseInt(rgb[1]), Integer.parseInt(rgb[2]));
                p.getWorld().spawnParticle(Particle.DUST, p.getLocation().add(0, 1.0, 0), 5,
                        0.35, 0.55, 0.35, 0, new Particle.DustOptions(c, 1.1f));
            }
        }, 20L, 10L);
    }

    public void stop() {
        if (effectTask != null) effectTask.cancel();
        save();
    }

    private boolean isVanished(Player p) {
        try {
            Plugin admins = Bukkit.getPluginManager().getPlugin("SB-Admins");
            if (admins == null || !admins.isEnabled()) return false;
            Object vanish = admins.getClass().getMethod("vanish").invoke(admins);
            Object r = vanish.getClass().getMethod("isVanished", UUID.class).invoke(vanish, p.getUniqueId());
            return r instanceof Boolean b && b;
        } catch (Throwable t) {
            return false;
        }
    }

    // ------------------------------------------------------------------
    // Persistence
    // ------------------------------------------------------------------

    private void load() {
        if (!file.isFile()) return;
        YamlConfiguration yml = YamlConfiguration.loadConfiguration(file);
        var players = yml.getConfigurationSection("players");
        if (players == null) return;
        for (String key : players.getKeys(false)) {
            try {
                UUID uuid = UUID.fromString(key);
                Set<String> set = ConcurrentHashMap.newKeySet();
                set.addAll(players.getStringList(key + ".owned"));
                owned.put(uuid, set);
                var eq = players.getConfigurationSection(key + ".equipped");
                if (eq != null) {
                    Map<Slot, String> m = new ConcurrentHashMap<>();
                    for (String s : eq.getKeys(false)) {
                        try { m.put(Slot.valueOf(s), eq.getString(s)); } catch (IllegalArgumentException ignored) { }
                    }
                    equipped.put(uuid, m);
                }
            } catch (IllegalArgumentException ignored) { }
        }
    }

    public synchronized void save() {
        YamlConfiguration yml = new YamlConfiguration();
        for (Map.Entry<UUID, Set<String>> e : owned.entrySet()) {
            yml.set("players." + e.getKey() + ".owned", new ArrayList<>(e.getValue()));
        }
        for (Map.Entry<UUID, Map<Slot, String>> e : equipped.entrySet()) {
            for (Map.Entry<Slot, String> s : e.getValue().entrySet()) {
                yml.set("players." + e.getKey() + ".equipped." + s.getKey().name(), s.getValue());
            }
        }
        try {
            plugin.getDataFolder().mkdirs();
            yml.save(file);
        } catch (IOException ex) {
            plugin.getLogger().warning("Could not save cosmetics.yml: " + ex.getMessage());
        }
    }
}
