package com.peropixel.sbminions.npc;

import com.peropixel.sbminions.SBMinions;
import com.peropixel.sbminions.model.MinionInstance;
import com.peropixel.sbminions.model.MinionType;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.EntityType;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.LeatherArmorMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.EulerAngle;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Mini-NPC visual system for minions.
 * Small character-style ArmorStand (Hypixel-inspired, original) with type-based
 * armor theme and matching tool. Clickable to open the minion GUI.
 */
public final class MiniNPCManager {

    public static final String PDC_KEY = "minion_id";

    private final SBMinions plugin;
    private final Map<String, ArmorStand> activeNPCs = new ConcurrentHashMap<>();
    private final NamespacedKey minionKey;

    public MiniNPCManager(SBMinions plugin) {
        this.plugin = plugin;
        this.minionKey = new NamespacedKey(plugin, PDC_KEY);
    }

    /** Spawn or refresh the visual NPC for a minion. */
    public void spawnOrUpdate(MinionInstance minion) {
        if (minion == null || minion.getMinionId() == null) return;
        ArmorStand existing = activeNPCs.get(minion.getMinionId());
        if (existing != null && !existing.isDead()) return;

        despawn(minion.getMinionId());
        Location loc = minion.getLocation(org.bukkit.Bukkit.getWorld(minion.getWorldName()));
        if (loc == null || loc.getWorld() == null) return;

        ArmorStand body = (ArmorStand) loc.getWorld().spawnEntity(
                loc.clone().add(0.5, 0.0, 0.5), EntityType.ARMOR_STAND);
        configureStand(body);
        body.setCustomName("§e" + formatType(minion.getType()) + " §7T" + minion.getTier());
        body.setCustomNameVisible(true);
        body.getPersistentDataContainer().set(minionKey, PersistentDataType.STRING, minion.getMinionId());

        applyAppearance(body, minion);
        activeNPCs.put(minion.getMinionId(), body);
    }

    private void configureStand(ArmorStand stand) {
        stand.setVisible(true);
        stand.setSmall(true);
        stand.setMarker(false);          // clickable
        stand.setGravity(false);
        stand.setArms(true);
        stand.setBasePlate(false);
        stand.setInvulnerable(true);
        stand.setCollidable(false);
        // Cheerful idle pose
        stand.setRightArmPose(new EulerAngle(Math.toRadians(-35), 0, Math.toRadians(12)));
        stand.setLeftArmPose(new EulerAngle(Math.toRadians(-15), 0, Math.toRadians(-12)));
        stand.setHeadPose(new EulerAngle(Math.toRadians(-8), 0, 0));
    }

    private void applyAppearance(ArmorStand stand, MinionInstance minion) {
        String skin = minion.getSkin();
        MinionType type = minion.getType();
        Color theme = resolveThemeColor(skin, type);
        Material tool = resolveTool(type);

        var eq = stand.getEquipment();
        if (eq == null) return;

        eq.setHelmet(leather(Material.LEATHER_HELMET, theme));
        eq.setChestplate(leather(Material.LEATHER_CHESTPLATE, theme));
        eq.setLeggings(leather(Material.LEATHER_LEGGINGS, theme));
        eq.setBoots(leather(Material.LEATHER_BOOTS, theme));
        eq.setItemInMainHand(new ItemStack(tool));
    }

    private ItemStack leather(Material mat, Color color) {
        ItemStack stack = new ItemStack(mat);
        if (stack.getItemMeta() instanceof LeatherArmorMeta meta) {
            meta.setColor(color);
            stack.setItemMeta(meta);
        }
        return stack;
    }

    private Color resolveThemeColor(String skin, MinionType type) {
        if (skin != null && !skin.equalsIgnoreCase("default")) {
            try {
                Material m = Material.valueOf(skin.toUpperCase());
                return colorForMaterial(m);
            } catch (IllegalArgumentException ignored) {}
        }
        return switch (type) {
            case COBBLESTONE, END_STONE -> Color.fromRGB(120, 120, 120);
            case COAL -> Color.fromRGB(40, 40, 40);
            case IRON -> Color.fromRGB(200, 200, 210);
            case GOLD -> Color.fromRGB(255, 196, 0);
            case DIAMOND -> Color.fromRGB(80, 220, 255);
            case EMERALD -> Color.fromRGB(40, 200, 80);
            case REDSTONE -> Color.fromRGB(200, 30, 30);
            case LAPIS -> Color.fromRGB(40, 80, 220);
            case QUARTZ -> Color.fromRGB(230, 230, 240);
            case OBSIDIAN -> Color.fromRGB(30, 0, 50);
            case GLOWSTONE -> Color.fromRGB(255, 220, 80);
            case SAND -> Color.fromRGB(220, 200, 140);
            case SNOW -> Color.fromRGB(240, 250, 255);
            case MELON -> Color.fromRGB(80, 180, 40);
            case PUMPKIN -> Color.fromRGB(230, 140, 20);
            case CACTUS -> Color.fromRGB(40, 140, 40);
            case SUGAR_CANE -> Color.fromRGB(180, 220, 100);
            case COCOA_BEANS -> Color.fromRGB(120, 70, 30);
            case WHEAT -> Color.fromRGB(230, 200, 60);
            case POTATO -> Color.fromRGB(200, 160, 80);
            case CARROT -> Color.fromRGB(255, 120, 20);
            case NETHER_WART -> Color.fromRGB(160, 30, 40);
            case MUSHROOM -> Color.fromRGB(200, 40, 40);
            case CHICKEN, COW, PIG, SHEEP, RABBIT, FEATHER -> Color.fromRGB(220, 200, 180);
            default -> Color.fromRGB(160, 160, 170);
        };
    }

    private Color colorForMaterial(Material m) {
        return switch (m) {
            case DIAMOND_BLOCK, DIAMOND -> Color.fromRGB(80, 220, 255);
            case EMERALD_BLOCK, EMERALD -> Color.fromRGB(40, 200, 80);
            case GOLD_BLOCK, GOLD_INGOT -> Color.fromRGB(255, 196, 0);
            case IRON_BLOCK, IRON_INGOT -> Color.fromRGB(200, 200, 210);
            case LAPIS_BLOCK, LAPIS_LAZULI -> Color.fromRGB(40, 80, 220);
            case REDSTONE_BLOCK, REDSTONE -> Color.fromRGB(200, 30, 30);
            case OBSIDIAN -> Color.fromRGB(30, 0, 50);
            case MAGMA_BLOCK -> Color.fromRGB(220, 80, 20);
            case PACKED_ICE -> Color.fromRGB(180, 230, 255);
            default -> Color.fromRGB(160, 160, 170);
        };
    }

    private Material resolveTool(MinionType type) {
        return switch (type) {
            case COBBLESTONE, END_STONE, COAL, IRON, GOLD, DIAMOND, EMERALD,
                 REDSTONE, LAPIS, QUARTZ, OBSIDIAN, GLOWSTONE -> Material.IRON_PICKAXE;
            case SAND, SNOW -> Material.IRON_SHOVEL;
            case MELON, PUMPKIN, CACTUS, SUGAR_CANE, COCOA_BEANS, WHEAT,
                 POTATO, CARROT, NETHER_WART, MUSHROOM -> Material.IRON_HOE;
            case CHICKEN, COW, PIG, SHEEP, RABBIT, FEATHER -> Material.IRON_SWORD;
            default -> Material.IRON_PICKAXE;
        };
    }

    private String formatType(MinionType type) {
        String name = type.name().toLowerCase().replace('_', ' ');
        return name.substring(0, 1).toUpperCase() + name.substring(1);
    }

    public String getMinionId(ArmorStand stand) {
        if (stand == null) return null;
        return stand.getPersistentDataContainer().get(minionKey, PersistentDataType.STRING);
    }

    public void despawn(String minionId) {
        ArmorStand stand = activeNPCs.remove(minionId);
        if (stand != null && stand.isValid()) stand.remove();
    }

    public void despawnAll() {
        activeNPCs.values().forEach(s -> { if (s != null && s.isValid()) s.remove(); });
        activeNPCs.clear();
    }

    public boolean isNPC(ArmorStand stand) {
        return getMinionId(stand) != null;
    }
}
