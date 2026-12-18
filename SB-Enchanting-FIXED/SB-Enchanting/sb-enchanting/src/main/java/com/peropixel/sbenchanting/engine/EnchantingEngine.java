package com.peropixel.sbenchanting.engine;

import com.peropixel.sbenchanting.SBEnchanting;
import com.peropixel.sbenchanting.model.*;
import com.peropixel.sbenchanting.session.EnchantingSession;
import com.peropixel.sbitems.model.*;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.*;

/**
 * Core enchanting processor.
 *
 * Success formula:
 *   baseRate
 *   × (1 + enchantingSkillLevel × 0.01)     [+1% per Enchanting skill level]
 *   × (1 + luckStat × 0.002)                [+0.2% per luck point]
 *   × materialQualityBonus                   [from materials used]
 *   × rarityPenalty                          [harder to enchant higher rarity]
 *   × (0.60 if overEnchant)                 [60% of normal chance]
 *
 * Outcomes:
 *   roll < successChance × 0.98  → SUCCESS (full level apply)
 *   roll < successChance          → PARTIAL SUCCESS (apply, but stat reduced 50%)
 *   roll < successChance × 1.20   → FAIL (no change)
 *   else                          → CRITICAL FAIL (downgrade / destroy)
 */
public class EnchantingEngine {

    private final SBEnchanting plugin;
    private final Random random = new Random();

    public EnchantingEngine(SBEnchanting plugin) { this.plugin = plugin; }

    // ------------------------------------------------------------------
    // Success calculation
    // ------------------------------------------------------------------

    public double calculateSuccess(Player player, EnchantDefinition def, ItemStack item, boolean overEnchant) {
        ItemEnchantData data = ItemEnchantData.fromItemStack(item, plugin);
        int curLevel = data.getLevel(def.getEnchantId());
        int nextLevel = curLevel + 1;

        double base      = def.getSuccessRateAtLevel(nextLevel);
        double skillMult = 1.0 + getEnchantingSkill(player) * 0.01;
        double luckMult  = 1.0 + getLuck(player) * 0.002;
        double rarityMod = getRarityPenalty(item);
        double overMod   = overEnchant ? 0.60 : 1.0;

        double chance = base * skillMult * luckMult * rarityMod * overMod;
        return Math.min(0.97, Math.max(0.02, chance));
    }

    // ------------------------------------------------------------------
    // Apply enchant
    // ------------------------------------------------------------------

    public EnchantOutcome applyEnchant(EnchantingSession session) {
        Player player   = session.getPlayer();
        ItemStack item  = session.getTargetItem();
        EnchantDefinition def = session.getSelectedEnchant();
        boolean over    = session.isOverEnchantMode();

        if (def == null) return EnchantOutcome.FAIL;

        // Validate
        if (!hasMaterials(player, def)) {
            player.sendMessage("§c✦ Missing materials!"); return EnchantOutcome.FAIL;
        }
        if (!isCompatible(item, def)) {
            player.sendMessage("§c✦ This enchant is incompatible with current enchants."); return EnchantOutcome.FAIL;
        }
        ItemEnchantData data = ItemEnchantData.fromItemStack(item, plugin);
        int curLevel = data.getLevel(def.getEnchantId());
        int cap = over ? def.getOverEnchantMaxLevel() : def.getMaxLevel();
        if (curLevel >= cap) {
            player.sendMessage("§c✦ Enchant already at max level" + (over ? " (over-enchant max)!" : "!")); return EnchantOutcome.FAIL;
        }

        // Consume materials
        consumeMaterials(player, def);

        // Roll
        double successChance = calculateSuccess(player, def, item, over);
        double roll = random.nextDouble();

        EnchantOutcome outcome;
        if (roll < successChance * 0.98) {
            outcome = EnchantOutcome.SUCCESS;
            data.apply(def.getEnchantId(), curLevel + 1, over && curLevel >= def.getMaxLevel());
            checkSynergy(player, item, data, def);
        } else if (roll < successChance) {
            outcome = EnchantOutcome.PARTIAL_SUCCESS;
            // Apply but give only 50% stat effect (we store level normally but flag partial)
            data.apply(def.getEnchantId(), curLevel + 1, false);
        } else if (roll < successChance * 1.20) {
            outcome = EnchantOutcome.FAIL;
        } else {
            outcome = EnchantOutcome.CRITICAL_FAIL;
            if (def.getFailurePenalty() > 0 && random.nextDouble() < def.getFailurePenalty()) {
                data.downgrade(def.getEnchantId());
            }
        }

        // Save enchants to item PDC
        ItemEnchantData.saveToItemStack(item, data, plugin);

        // Rebuild lore
        if (outcome != EnchantOutcome.FAIL) {
            rebuildItemLore(item, data);
            // Grant enchanting skill XP
            grantSkillXp(player, 10 + curLevel * 5);
        }

        // Visuals
        playOutcomeEffect(player, outcome);
        player.sendMessage("§6[§eEnchanting§6] §r" + outcome.getDisplay() + " §8— " + outcome.getDesc());

        session.refreshEnchants(plugin);
        return outcome;
    }

    // ------------------------------------------------------------------
    // Synergy check
    // ------------------------------------------------------------------

    private void checkSynergy(Player player, ItemStack item, ItemEnchantData data, EnchantDefinition justApplied) {
        for (String synId : justApplied.getSynergyWith()) {
            if (data.has(synId) && justApplied.getSynergyAbilityId() != null) {
                // Unlock the synergy enchant for free
                String synergyEnchantId = justApplied.getSynergyAbilityId();
                if (!data.has(synergyEnchantId)) {
                    data.apply(synergyEnchantId, 1, false);
                    player.sendMessage("§5✦ §dSYNERGY UNLOCKED: §f" + synergyEnchantId.replace("_"," ").toUpperCase() + "§d!");
                    player.getWorld().spawnParticle(Particle.DRAGON_BREATH,
                        player.getLocation().add(0,1,0), 40, 0.5, 1, 0.5, 0.1);
                }
            }
        }
    }

    // ------------------------------------------------------------------
    // Lore rebuild — append enchant lines to item lore
    // ------------------------------------------------------------------

    private void rebuildItemLore(ItemStack item, ItemEnchantData data) {
        if (!item.hasItemMeta()) return;
        var meta = item.getItemMeta();
        List<String> lore = meta.getLore() != null ? new ArrayList<>(meta.getLore()) : new ArrayList<>();

        // Remove old enchant lines (lines starting with "§8[E]")
        lore.removeIf(line -> line.startsWith("§8[E]"));

        // Add separator + enchant lines
        if (!data.getEnchants().isEmpty()) {
            lore.add("§8───────────────");
            data.getEnchants().forEach((id, inst) -> {
                plugin.getEnchantRegistry().get(id).ifPresent(def -> {
                    String overTag = inst.isOverEnchanted() ? " §4✦" : "";
                    lore.add("§8[E] " + def.getDisplayName() + " §7" + toRoman(inst.getLevel()) + overTag);
                });
            });
        }
        meta.setLore(lore);
        item.setItemMeta(meta);
    }

    // ------------------------------------------------------------------
    // Validation helpers
    // ------------------------------------------------------------------

    private boolean hasMaterials(Player p, EnchantDefinition def) {
        for (var e : def.getRequiredMaterials().entrySet())
            if (!p.getInventory().containsAtLeast(new ItemStack(e.getKey()), e.getValue())) return false;
        return true;
    }

    private void consumeMaterials(Player p, EnchantDefinition def) {
        def.getRequiredMaterials().forEach((mat, qty) -> p.getInventory().removeItem(new ItemStack(mat, qty)));
        p.updateInventory();
    }

    private boolean isCompatible(ItemStack item, EnchantDefinition def) {
        ItemEnchantData data = ItemEnchantData.fromItemStack(item, plugin);
        for (String incomp : def.getIncompatibleWith())
            if (data.has(incomp)) return false;
        return true;
    }

    // ------------------------------------------------------------------
    // Stat / skill helpers
    // ------------------------------------------------------------------

    private int getEnchantingSkill(Player player) {
        try {
            // SB-Enchanting uses INTELLIGENCE stat as enchanting skill proxy until dedicated skill added
            var itemsPlugin = (com.peropixel.sbitems.SBItems) Bukkit.getPluginManager().getPlugin("SB-Items");
            if (itemsPlugin != null) {
                ItemStats stats = itemsPlugin.getStatEngine().getCachedStats(player);
                return (int) (stats.get(ItemStat.INTELLIGENCE) / 5.0);
            }
        } catch (Exception ignored) {}
        return 0;
    }

    private double getLuck(Player player) {
        try {
            var itemsPlugin = (com.peropixel.sbitems.SBItems) Bukkit.getPluginManager().getPlugin("SB-Items");
            if (itemsPlugin != null) return itemsPlugin.getStatEngine().getCachedStats(player).get(ItemStat.LUCK);
        } catch (Exception ignored) {}
        return 0;
    }

    private double getRarityPenalty(ItemStack item) {
        try {
            var itemsPlugin = (com.peropixel.sbitems.SBItems) Bukkit.getPluginManager().getPlugin("SB-Items");
            if (itemsPlugin == null) return 1.0;
            return itemsPlugin.getItemRegistry().fromItemStack(item)
                .map(def -> switch (def.getRarity()) {
                    case COMMON    -> 1.0;
                    case UNCOMMON  -> 0.95;
                    case RARE      -> 0.88;
                    case EPIC      -> 0.80;
                    case LEGENDARY -> 0.70;
                    case MYTHIC    -> 0.55;
                }).orElse(1.0);
        } catch (Exception e) { return 1.0; }
    }

    private void grantSkillXp(Player p, int xp) {
        try {
            var sp = (com.peropixel.sbskills.SBSkills) Bukkit.getPluginManager().getPlugin("SB-Skills");
            // Grant as COMBAT skill XP for now (Enchanting skill = future plugin)
            if (sp != null) sp.getSkillManager().grantXp(p,
                com.peropixel.sbskills.model.SkillCategory.COMBAT, xp);
        } catch (Exception ignored) {}
    }

    private void playOutcomeEffect(Player p, EnchantOutcome outcome) {
        switch (outcome) {
            case SUCCESS         -> { p.getWorld().spawnParticle(Particle.ENCHANT, p.getLocation().add(0,1,0), 30, 0.5,0.5,0.5,0.1);
                                      p.playSound(p.getLocation(), Sound.BLOCK_ENCHANTMENT_TABLE_USE, 1.0f, 1.2f); }
            case PARTIAL_SUCCESS -> { p.getWorld().spawnParticle(Particle.HAPPY_VILLAGER, p.getLocation().add(0,1,0), 15, 0.3,0.3,0.3,0.05);
                                      p.playSound(p.getLocation(), Sound.BLOCK_ENCHANTMENT_TABLE_USE, 0.7f, 0.9f); }
            case FAIL            -> p.playSound(p.getLocation(), Sound.BLOCK_ANVIL_LAND, 0.5f, 0.8f);
            case CRITICAL_FAIL   -> { p.getWorld().spawnParticle(Particle.SMOKE, p.getLocation().add(0,1,0), 20, 0.3,0.5,0.3,0.05);
                                      p.playSound(p.getLocation(), Sound.ENTITY_WITHER_DEATH, 0.5f, 1.5f); }
        }
    }

    private String toRoman(int n) {
        if (n <= 0) return "0";
        String[] r = {"","I","II","III","IV","V","VI","VII","VIII","IX","X",
                       "XI","XII","XIII","XIV","XV","XVI","XVII","XVIII","XIX","XX"};
        return n < r.length ? r[n] : String.valueOf(n);
    }
}
