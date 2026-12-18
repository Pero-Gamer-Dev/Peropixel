package com.peropixel.sbskills.manager;

import com.peropixel.sbskills.SBSkills;
import com.peropixel.sbskills.model.SkillAbility;
import com.peropixel.sbskills.model.SkillCategory;
import com.peropixel.sbskills.model.SkillProfile;
import com.peropixel.sbskills.util.Lang;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.block.data.Ageable;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.ArrayList;
import java.util.List;

/**
 * Triggers and resolves the five active, cooldown-based skill abilities.
 *
 * <p>Each ability requires the skill to be at least
 * {@link SkillAbility#UNLOCK_LEVEL}. Cooldown scales with skill level (see
 * {@link SkillAbility#getCooldownSeconds(int)}), tracked per-profile via
 * {@link SkillProfile#recordAbilityUse}.</p>
 */
public class SkillAbilityManager {

    private final SBSkills plugin;

    public SkillAbilityManager(SBSkills plugin) {
        this.plugin = plugin;
    }

    /**
     * Attempts to trigger the active ability for the given skill.
     * Sends feedback to the player on failure (locked / cooldown).
     */
    public void triggerAbility(Player player, SkillCategory skill) {
        SkillManager skillManager = plugin.getSkillManager();
        SkillProfile profile      = skillManager.getProfile(player);
        SkillAbility ability      = SkillAbility.forSkill(skill);

        int level = profile.getLevel(skill);
        if (level < SkillAbility.UNLOCK_LEVEL) {
            player.sendMessage(Lang.ABILITY_NOT_UNLOCKED
                    .replace("{level}", String.valueOf(SkillAbility.UNLOCK_LEVEL)));
            return;
        }

        int cooldownSeconds = ability.getCooldownSeconds(level);
        long remaining = profile.getAbilityCooldownRemaining(skill, cooldownSeconds);
        if (remaining > 0) {
            player.sendMessage(Lang.ABILITY_ON_COOLDOWN
                    .replace("{ability}", ability.getDisplayName())
                    .replace("{seconds}", String.valueOf(remaining)));
            return;
        }

        // Execute the ability's effect
        boolean executed = switch (skill) {
            case MINING   -> executeEarthBreak(player, profile);
            case FARMING  -> executeGrowthBurst(player, profile);
            case COMBAT   -> executeRageMode(player, profile);
            case FORAGING -> executeTimber(player, profile);
            case FISHING  -> executeTsunamiCast(player, profile);
        };

        if (!executed) return; // ability-specific failure already messaged

        profile.recordAbilityUse(skill);
        skillManager.saveProfile(player, profile);

        player.sendMessage(Lang.ABILITY_USED.replace("{ability}", ability.getDisplayName()));
        player.getWorld().playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1.0f, 1.4f);
    }

    // ------------------------------------------------------------------
    // MINING — Earth Break: AOE mine same-type blocks in a 3x3x3 area
    // ------------------------------------------------------------------

    private boolean executeEarthBreak(Player player, SkillProfile profile) {
        Block target = player.getTargetBlockExact(6);
        if (target == null || target.getType() == Material.AIR) {
            player.sendMessage(Lang.PREFIX + "§cLook at a block to use Earth Break.");
            return false;
        }

        Material type = target.getType();
        int cleared = 0;

        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    Block b = target.getRelative(dx, dy, dz);
                    if (b.getType() == type) {
                        for (var drop : b.getDrops(player.getInventory().getItemInMainHand())) {
                            b.getWorld().dropItemNaturally(b.getLocation(), drop);
                        }
                        b.setType(Material.AIR);
                        cleared++;
                    }
                }
            }
        }

        if (cleared > 0) {
            plugin.getSkillManager().grantXp(player, SkillCategory.MINING, cleared * 5);
        }
        return true;
    }

    // ------------------------------------------------------------------
    // FARMING — Growth Burst: instantly mature crops in a 5-block radius
    // ------------------------------------------------------------------

    private boolean executeGrowthBurst(Player player, SkillProfile profile) {
        int radius = 5;
        int grown  = 0;

        for (int dx = -radius; dx <= radius; dx++) {
            for (int dy = -2; dy <= 2; dy++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    Block b = player.getLocation().getBlock().getRelative(dx, dy, dz);
                    if (b.getBlockData() instanceof Ageable ageable) {
                        if (ageable.getAge() < ageable.getMaximumAge()) {
                            ageable.setAge(ageable.getMaximumAge());
                            b.setBlockData(ageable);
                            grown++;
                        }
                    }
                }
            }
        }

        if (grown > 0) {
            plugin.getSkillManager().grantXp(player, SkillCategory.FARMING, grown * 3);
        } else {
            player.sendMessage(Lang.PREFIX + "§7No growable crops found nearby.");
        }
        return true;
    }

    // ------------------------------------------------------------------
    // COMBAT — Rage Mode: temporary damage + speed buff, vulnerability cost
    // ------------------------------------------------------------------

    private boolean executeRageMode(Player player, SkillProfile profile) {
        int durationTicks = 8 * 20;
        player.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, durationTicks, 1, false, true));
        player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, durationTicks, 1, false, true));
        // Vulnerability represented by a brief "glowing" marker — actual +15% incoming
        // damage is applied by IslandListener-style damage hooks checking this state.
        plugin.getAbilityStateTracker().markRageMode(player.getUniqueId(), durationTicks);
        return true;
    }

    // ------------------------------------------------------------------
    // FORAGING — Timber!: fell an entire tree instantly
    // ------------------------------------------------------------------

    private boolean executeTimber(Player player, SkillProfile profile) {
        Block target = player.getTargetBlockExact(6);
        if (target == null || !isLog(target.getType())) {
            player.sendMessage(Lang.PREFIX + "§cLook at a tree log to use Timber!");
            return false;
        }

        List<Block> toBreak = new ArrayList<>();
        floodFillLogs(target, toBreak, 64);

        for (Block log : toBreak) {
            log.getWorld().dropItemNaturally(log.getLocation(), new org.bukkit.inventory.ItemStack(log.getType()));
            log.setType(Material.AIR);
        }

        // Bonus sapling
        Material saplingType = saplingFor(target.getType());
        if (saplingType != null) {
            target.getWorld().dropItemNaturally(target.getLocation(), new org.bukkit.inventory.ItemStack(saplingType));
        }

        if (!toBreak.isEmpty()) {
            plugin.getSkillManager().grantXp(player, SkillCategory.FORAGING, toBreak.size() * 4);
        }
        return true;
    }

    private void floodFillLogs(Block start, List<Block> found, int maxBlocks) {
        java.util.Deque<Block> queue = new java.util.ArrayDeque<>();
        java.util.Set<Block> visited = new java.util.HashSet<>();
        queue.add(start);
        visited.add(start);

        while (!queue.isEmpty() && found.size() < maxBlocks) {
            Block current = queue.poll();
            if (!isLog(current.getType())) continue;
            found.add(current);

            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = -1; dy <= 2; dy++) { // bias upward for tree shape
                    for (int dz = -1; dz <= 1; dz++) {
                        if (dx == 0 && dy == 0 && dz == 0) continue;
                        Block next = current.getRelative(dx, dy, dz);
                        if (!visited.contains(next) && isLog(next.getType())) {
                            visited.add(next);
                            queue.add(next);
                        }
                    }
                }
            }
        }
    }

    private boolean isLog(Material mat) {
        return mat.name().endsWith("_LOG") || mat.name().endsWith("_STEM");
    }

    private Material saplingFor(Material log) {
        String name = log.name();
        if (name.startsWith("OAK"))      return Material.OAK_SAPLING;
        if (name.startsWith("SPRUCE"))   return Material.SPRUCE_SAPLING;
        if (name.startsWith("BIRCH"))    return Material.BIRCH_SAPLING;
        if (name.startsWith("JUNGLE"))   return Material.JUNGLE_SAPLING;
        if (name.startsWith("ACACIA"))   return Material.ACACIA_SAPLING;
        if (name.startsWith("DARK_OAK")) return Material.DARK_OAK_SAPLING;
        if (name.startsWith("CHERRY"))   return Material.CHERRY_SAPLING;
        return null;
    }

    // ------------------------------------------------------------------
    // FISHING — Tsunami Cast: guarantee next catch is treasure/sea-monster
    // ------------------------------------------------------------------

    private boolean executeTsunamiCast(Player player, SkillProfile profile) {
        plugin.getAbilityStateTracker().markGuaranteedTreasure(player.getUniqueId());
        player.sendMessage(Lang.PREFIX + "§b🌊 Your next catch is guaranteed to be special!");
        return true;
    }
}
