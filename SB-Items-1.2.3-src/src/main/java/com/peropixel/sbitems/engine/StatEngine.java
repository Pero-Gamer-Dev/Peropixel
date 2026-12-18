package com.peropixel.sbitems.engine;

import com.peropixel.sbitems.SBItems;
import com.peropixel.sbitems.model.*;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.*;

/**
 * Computes and applies a player's total effective stats from all equipped
 * SBItems (weapon, armor, artifact slots) plus active armor set bonuses.
 *
 * Called on equip/unequip events and on join.
 * Stat application: HP → max health attribute, Speed → movement speed,
 * everything else stored in player's metadata for use by combat/tool engines.
 */
public class StatEngine {

    private static final double BASE_HP    = 20.0;
    private static final double BASE_SPEED = 0.1;

    private final SBItems plugin;

    public StatEngine(SBItems plugin) { this.plugin = plugin; }

    /**
     * Recompute and apply all stats for this player based on their equipped items.
     */
    public void recalculate(Player player) {
        ItemStats total = collectStats(player);
        applyToPlayer(player, total);
    }

    /**
     * Collect effective stats from all equipped SBItems including set bonuses.
     */
    public ItemStats collectStats(Player player) {
        ItemStats total = ItemStats.empty();
        Set<String> equippedSets = new HashSet<>();

        // Main hand (weapon/tool)
        ItemStack mainHand = player.getInventory().getItemInMainHand();
        total = addItemStats(total, mainHand, equippedSets);

        // Armor slots
        ItemStack[] armor = player.getInventory().getArmorContents();
        for (ItemStack piece : armor) total = addItemStats(total, piece, equippedSets);

        // Off hand (artifact)
        ItemStack offHand = player.getInventory().getItemInOffHand();
        total = addItemStats(total, offHand, equippedSets);

        // Hotbar artifacts (slots 0–8 for artifact-type items)
        for (int i = 0; i < 9; i++) {
            ItemStack hotbar = player.getInventory().getItem(i);
            Optional<SBItem> def = plugin.getItemRegistry().fromItemStack(hotbar);
            if (def.isPresent() && def.get().isArtifact()) {
                int up = plugin.getItemRegistry().getUpgradeLevel(hotbar);
                total = total.plus(def.get().getEffectiveStats(up));
            }
        }

        // Set bonuses: count pieces per set; full set (4 armor pieces) = bonus
        Map<String, Integer> setPieceCount = new HashMap<>();
        for (ItemStack piece : armor) {
            Optional<SBItem> def = plugin.getItemRegistry().fromItemStack(piece);
            def.filter(d -> d.getSetId() != null).ifPresent(d -> setPieceCount.merge(d.getSetId(), 1, Integer::sum));
        }
        java.util.List<ItemStats> setBonuses = new java.util.ArrayList<>();
        for (Map.Entry<String, Integer> e : setPieceCount.entrySet()) {
            if (e.getValue() >= 4) {
                plugin.getItemRegistry().getSetBonus(e.getKey())
                      .ifPresent(bonus -> setBonuses.add(bonus.getBonusStats()));
            }
        }
        for (ItemStats b : setBonuses) total = total.plus(b);

        // Skill scaling: COMBAT level boosts weapon stats by 0.5% per level
        int combatLevel = getSkillLevel(player, "COMBAT");
        int miningLevel = getSkillLevel(player, "MINING");
        int farmLevel   = getSkillLevel(player, "FARMING");

        double combatScale = 1.0 + combatLevel * 0.005;
        double mineScale   = 1.0 + miningLevel * 0.005;
        double farmScale   = 1.0 + farmLevel   * 0.005;

        // Apply skill scaling selectively
        final ItemStats finalTotal = total;
        ItemStats.Builder scaled = ItemStats.builder();
        finalTotal.asMap().forEach((stat, val) -> {
            double mult = switch (stat) {
                case DAMAGE, STRENGTH, CRIT_CHANCE, CRIT_DAMAGE, ATTACK_SPEED -> combatScale;
                case MINING_POWER -> mineScale;
                case FARMING_FORTUNE -> farmScale;
                default -> 1.0;
            };
            scaled.set(stat, val * mult);
        });

        return scaled.build();
    }

    private ItemStats addItemStats(ItemStats total, ItemStack stack, Set<String> sets) {
        if (stack == null) return total;
        Optional<SBItem> def = plugin.getItemRegistry().fromItemStack(stack);
        if (def.isEmpty()) return total;
        int up = plugin.getItemRegistry().getUpgradeLevel(stack);
        if (def.get().getSetId() != null) sets.add(def.get().getSetId());
        return total.plus(def.get().getEffectiveStats(up));
    }

    /**
     * Apply computed stats to the Bukkit player object.
     * HP and Speed are native attributes; everything else goes to metadata.
     */
    private void applyToPlayer(Player player, ItemStats stats) {
        // Health
        double maxHp = BASE_HP + stats.get(ItemStat.HEALTH);
        var maxHpAttr = player.getAttribute(Attribute.MAX_HEALTH);
        if (maxHpAttr != null) {
            maxHpAttr.setBaseValue(Math.max(1.0, maxHp));
            if (player.getHealth() > maxHpAttr.getValue()) player.setHealth(maxHpAttr.getValue());
        }

        // Speed
        double speed = BASE_SPEED + stats.get(ItemStat.SPEED) * 0.01;
        var speedAttr = player.getAttribute(Attribute.MOVEMENT_SPEED);
        if (speedAttr != null) speedAttr.setBaseValue(Math.max(0.01, Math.min(0.5, speed)));

        // Store all stats in metadata for combat/tool engine access
        player.setMetadata("sb_stats", new org.bukkit.metadata.FixedMetadataValue(plugin, stats));
    }

    /** Retrieve cached stats for this player (computed by recalculate). */
    public ItemStats getCachedStats(Player player) {
        var meta = player.getMetadata("sb_stats");
        if (meta.isEmpty()) { recalculate(player); meta = player.getMetadata("sb_stats"); }
        if (meta.isEmpty()) return ItemStats.empty();
        Object val = meta.get(0).value();
        return val instanceof ItemStats is ? is : ItemStats.empty();
    }

    private int getSkillLevel(Player player, String skill) {
        try {
            var sp = (com.peropixel.sbskills.SBSkills) org.bukkit.Bukkit.getPluginManager().getPlugin("SB-Skills");
            if (sp == null) return 0;
            return sp.getSkillManager().getProfile(player)
                     .getLevel(com.peropixel.sbskills.model.SkillCategory.valueOf(skill));
        } catch (Exception e) { return 0; }
    }
}
