package com.peropixel.sbskills.listener;

import com.peropixel.sbskills.SBSkills;
import com.peropixel.sbskills.model.SkillCategory;
import com.peropixel.sbskills.model.SkillMissionType;
import com.peropixel.sbskills.model.SkillPath;
import com.peropixel.sbskills.model.SkillProfile;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.data.Ageable;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Monster;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.inventory.ItemStack;

import java.util.Random;

/**
 * Applies gameplay effects from a player's <b>chosen path</b> — drop
 * bonuses, AOE chance, mutation chance, crit/defense modifiers, etc.
 *
 * <p>Separated from {@link SkillGainListener} so XP-granting logic and
 * path-perk logic don't tangle together. Every perk value is resolved via
 * {@code SkillManager#getPerkBonus}, which already factors in path-upgrade
 * levels.</p>
 */
public class SkillPerkListener implements Listener {

    private final SBSkills plugin;
    private final Random random = new Random();

    public SkillPerkListener(SBSkills plugin) {
        this.plugin = plugin;
    }

    // ------------------------------------------------------------------
    // MINING perks — Ore Extractor / Crusher / Alchemist Miner
    // ------------------------------------------------------------------

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBlockBreakPerks(BlockBreakEvent event) {
        Player player = event.getPlayer();
        Block block = event.getBlock();
        SkillProfile profile = plugin.getSkillManager().getProfile(player);
        SkillPath path = profile.getChosenPath(SkillCategory.MINING);
        if (path == null || !isOre(block.getType())) return;

        switch (path) {
            case ORE_EXTRACTOR -> {
                double dropBonus = plugin.getSkillManager().getPerkBonus(player, SkillCategory.MINING, "drop_multiplier");
                if (random.nextDouble() < dropBonus) {
                    for (ItemStack drop : block.getDrops(player.getInventory().getItemInMainHand())) {
                        block.getWorld().dropItemNaturally(block.getLocation(), drop);
                    }
                }
                double rareGem = plugin.getSkillManager().getPerkBonus(player, SkillCategory.MINING, "rare_gem_chance");
                if (random.nextDouble() < rareGem) {
                    block.getWorld().dropItemNaturally(block.getLocation(), new ItemStack(Material.EMERALD));
                }
            }
            case CRUSHER -> {
                double aoeChance = plugin.getSkillManager().getPerkBonus(player, SkillCategory.MINING, "aoe_chance");
                if (random.nextDouble() < aoeChance) {
                    breakAdjacentSameType(player, block);
                }
            }
            case ALCHEMIST_MINER -> {
                double conversionChance = plugin.getSkillManager()
                        .getPerkBonus(player, SkillCategory.MINING, "conversion_chance");
                if (random.nextDouble() < conversionChance) {
                    block.getWorld().dropItemNaturally(block.getLocation(), new ItemStack(Material.AMETHYST_SHARD));
                }
            }
            default -> {}
        }
    }

    private void breakAdjacentSameType(Player player, Block origin) {
        Material type = origin.getType();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (dx == 0 && dy == 0 && dz == 0) continue;
                    Block adj = origin.getRelative(dx, dy, dz);
                    if (adj.getType() == type) {
                        for (ItemStack drop : adj.getDrops(player.getInventory().getItemInMainHand())) {
                            adj.getWorld().dropItemNaturally(adj.getLocation(), drop);
                        }
                        adj.setType(Material.AIR);
                    }
                }
            }
        }
    }

    // ------------------------------------------------------------------
    // FARMING perks — Growth Master / Rancher / Mutator
    // ------------------------------------------------------------------

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onCropBreakPerks(BlockBreakEvent event) {
        Player player = event.getPlayer();
        Block block = event.getBlock();
        if (!(block.getBlockData() instanceof Ageable ageable)) return;
        if (ageable.getAge() < ageable.getMaximumAge()) return; // not mature

        SkillProfile profile = plugin.getSkillManager().getProfile(player);
        SkillPath path = profile.getChosenPath(SkillCategory.FARMING);
        if (path != SkillPath.MUTATOR) return;

        double mutationChance = plugin.getSkillManager()
                .getPerkBonus(player, SkillCategory.FARMING, "mutation_chance");
        if (random.nextDouble() < mutationChance) {
            // Mutated crop: bonus drops + special material
            for (ItemStack drop : block.getDrops()) {
                block.getWorld().dropItemNaturally(block.getLocation(), drop);
            }
            block.getWorld().dropItemNaturally(block.getLocation(), new ItemStack(Material.GLISTERING_MELON_SLICE));
            plugin.getMissionManager().incrementProgress(player, SkillMissionType.HARVEST_MUTATED_CROPS, 1);
        }
    }

    // ------------------------------------------------------------------
    // COMBAT perks — Berserker / Guardian / Shadow
    // ------------------------------------------------------------------

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPlayerDealDamage(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Player attacker)) return;

        SkillProfile profile = plugin.getSkillManager().getProfile(attacker);
        SkillPath path = profile.getChosenPath(SkillCategory.COMBAT);
        if (path == null) return;

        switch (path) {
            case BERSERKER -> {
                double dmgBonus = plugin.getSkillManager().getPerkBonus(attacker, SkillCategory.COMBAT, "damage_bonus");
                event.setDamage(event.getDamage() * (1.0 + dmgBonus));

                double lifesteal = plugin.getSkillManager().getPerkBonus(attacker, SkillCategory.COMBAT, "lifesteal_chance");
                if (random.nextDouble() < lifesteal && attacker.getHealth() < attacker.getAttribute(
                        org.bukkit.attribute.Attribute.MAX_HEALTH).getValue()) {
                    attacker.setHealth(Math.min(attacker.getHealth() + 2,
                            attacker.getAttribute(org.bukkit.attribute.Attribute.MAX_HEALTH).getValue()));
                }
            }
            case SHADOW -> {
                double critChance = plugin.getSkillManager().getPerkBonus(attacker, SkillCategory.COMBAT, "crit_chance");
                if (random.nextDouble() < critChance) {
                    double critMult = plugin.getSkillManager().getPerkBonus(attacker, SkillCategory.COMBAT, "crit_multiplier");
                    event.setDamage(event.getDamage() * (1.0 + critMult));
                    attacker.getWorld().spawnParticle(org.bukkit.Particle.CRIT, attacker.getLocation(), 10);
                }
            }
            default -> {}
        }

        // Apply Rage Mode (combat ability) vulnerability cost via separate damage taken hook
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPlayerTakeDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player victim)) return;

        SkillProfile profile = plugin.getSkillManager().getProfile(victim);
        SkillPath path = profile.getChosenPath(SkillCategory.COMBAT);

        if (path == SkillPath.GUARDIAN) {
            double reduction = plugin.getSkillManager().getPerkBonus(victim, SkillCategory.COMBAT, "damage_reduction");
            event.setDamage(event.getDamage() * (1.0 - reduction));
        }

        // Rage Mode ability: +15% incoming damage while active
        if (plugin.getAbilityStateTracker().isRageModeActive(victim.getUniqueId())) {
            event.setDamage(event.getDamage() * 1.15);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onShadowKill(EntityDeathEvent event) {
        Player killer = event.getEntity().getKiller();
        if (killer == null) return;

        SkillProfile profile = plugin.getSkillManager().getProfile(killer);
        if (profile.getChosenPath(SkillCategory.COMBAT) != SkillPath.SHADOW) return;

        double invisChance = plugin.getSkillManager().getPerkBonus(killer, SkillCategory.COMBAT, "invis_on_kill_chance");
        if (random.nextDouble() < invisChance) {
            killer.addPotionEffect(new org.bukkit.potion.PotionEffect(
                    org.bukkit.potion.PotionEffectType.INVISIBILITY, 60, 0, false, true));
        }
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private boolean isOre(Material mat) {
        return switch (mat) {
            case COAL_ORE, DEEPSLATE_COAL_ORE, IRON_ORE, DEEPSLATE_IRON_ORE,
                    GOLD_ORE, DEEPSLATE_GOLD_ORE, DIAMOND_ORE, DEEPSLATE_DIAMOND_ORE,
                    EMERALD_ORE, DEEPSLATE_EMERALD_ORE, LAPIS_ORE, DEEPSLATE_LAPIS_ORE,
                    REDSTONE_ORE, DEEPSLATE_REDSTONE_ORE, COPPER_ORE, DEEPSLATE_COPPER_ORE,
                    NETHER_GOLD_ORE, NETHER_QUARTZ_ORE, ANCIENT_DEBRIS -> true;
            default -> false;
        };
    }
}
