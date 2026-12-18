package com.peropixel.sbcombat.loot;

import com.peropixel.sbcombat.SBCombat;
import com.peropixel.sbcombat.mobs.*;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

import java.util.*;

/**
 * Distributes loot on mob death.
 *
 * Loot tiers:
 *   COMMON     → vanilla materials, low coin drops
 *   UNCOMMON   → better materials, small coin bonus
 *   RARE       → chance for custom SB-Items items
 *   ELITE      → guaranteed 1 custom item, coins
 *   MINI_BOSS  → multiple custom items, high coins
 *   BOSS       → rare custom items, gem/token drops
 *   WORLD_BOSS → legendary items, massive coins, special drops
 *
 * Distribution: top-3 damage contributors each receive a loot roll.
 * The #1 contributor gets the highest quality roll.
 * Everyone who dealt damage gets a coin reward proportional to contribution.
 */
public class LootEngine {

    /** Boss / mini-boss chance to drop a random Inferno minion voucher (12.5%). */
    public static final double INFERNO_DROP_CHANCE = 0.125;


    private final SBCombat plugin;
    private final Random rng = new Random();

    public LootEngine(SBCombat plugin) { this.plugin = plugin; }

    public void distributeLoot(CustomMob mob) {
        Location dropLoc = mob.getEntity().getLocation();
        Map<UUID, Double> contributions = mob.getDamageContribution();
        if (contributions.isEmpty()) return;

        double totalDmg = mob.getTotalDamageDealt();

        // Sort contributors by damage dealt
        List<Map.Entry<UUID, Double>> sorted = contributions.entrySet().stream()
            .sorted(Map.Entry.<UUID, Double>comparingByValue().reversed())
            .toList();

        // Coins for all contributors
        double baseCoins = getBaseCoins(mob);
        for (Map.Entry<UUID, Double> entry : sorted) {
            Player p = Bukkit.getPlayer(entry.getKey()); if (p == null) continue;
            double share = entry.getValue() / totalDmg;
            double coins = baseCoins * share;
            plugin.getIntegrations().grantCoins(p, coins, "Mob kill: " + mob.getMobId());
            if (coins >= 1) p.sendMessage("§6✦ §e+" + String.format("%.0f", coins) + " coins §7from §f" + mob.getDisplayName());
        }

        // Item drops for top 3 contributors
        int rank = 0;
        for (Map.Entry<UUID, Double> entry : sorted) {
            if (rank >= 3) break;
            Player p = Bukkit.getPlayer(entry.getKey());
            if (p == null) { rank++; continue; }

            List<ItemStack> drops = rollDrops(mob, rank);
            for (ItemStack item : drops) {
                if (item == null || item.getType() == Material.AIR) continue;
                giveItem(p, item, dropLoc);
            }
            rank++;
        }

        // Vanilla mob XP orbs at death location
        int xpOrbs = mob.getLevel() * mob.getTier().getLootQuality() / 5;
        if (xpOrbs > 0) dropLoc.getWorld().spawn(dropLoc, org.bukkit.entity.ExperienceOrb.class,
            orb -> orb.setExperience(xpOrbs));
    }

    private List<ItemStack> rollDrops(CustomMob mob, int rank) {
        List<ItemStack> drops = new ArrayList<>();
        MobTier tier = mob.getTier();
        int level = mob.getLevel();
        int quality = tier.getLootQuality() + (rank == 0 ? 20 : rank == 1 ? 10 : 0);

        switch (tier) {
            case COMMON -> {
                // Basic materials
                drops.add(roll(quality, 80,  Material.BONE, 1, 3));
                drops.add(roll(quality, 60,  Material.ROTTEN_FLESH, 1, 4));
                drops.add(roll(quality, 30,  Material.IRON_INGOT, 1, 2));
                drops.add(roll(quality, 10,  Material.GOLD_INGOT, 1, 1));
            }
            case UNCOMMON -> {
                drops.add(roll(quality, 80,  Material.IRON_INGOT, 1, 4));
                drops.add(roll(quality, 50,  Material.GOLD_INGOT, 1, 3));
                drops.add(roll(quality, 25,  Material.DIAMOND, 1, 1));
                drops.add(roll(quality, 15,  Material.ENDER_PEARL, 1, 2));
            }
            case RARE -> {
                drops.add(roll(quality, 90,  Material.GOLD_INGOT, 2, 6));
                drops.add(roll(quality, 60,  Material.DIAMOND, 1, 2));
                drops.add(roll(quality, 30,  Material.EMERALD, 1, 2));
                drops.add(roll(quality, 15,  Material.NETHERITE_SCRAP, 1, 1));
                // Custom item chance
                if (rng.nextInt(100) < quality / 3) tryGiveCustomItem(drops, mob, "rare");
            }
            case ELITE -> {
                drops.add(roll(quality, 100, Material.DIAMOND, 2, 5));
                drops.add(roll(quality, 70,  Material.EMERALD, 2, 4));
                drops.add(roll(quality, 40,  Material.NETHERITE_SCRAP, 1, 2));
                tryGiveCustomItem(drops, mob, "elite");
            }
            case MINI_BOSS -> {
                drops.add(roll(quality, 100, Material.DIAMOND, 5, 12));
                drops.add(roll(quality, 100, Material.EMERALD, 3, 8));
                drops.add(roll(quality, 60,  Material.NETHERITE_INGOT, 1, 2));
                tryGiveCustomItem(drops, mob, "mini_boss");
                if (rng.nextInt(100) < 30) tryGiveCustomItem(drops, mob, "mini_boss");
            }
            case BOSS -> {
                drops.add(roll(quality, 100, Material.NETHERITE_INGOT, 2, 5));
                drops.add(roll(quality, 100, Material.DIAMOND, 10, 20));
                tryGiveCustomItem(drops, mob, "boss");
                tryGiveCustomItem(drops, mob, "boss");
                if (rng.nextInt(100) < 50) tryGiveCustomItem(drops, mob, "boss");
            }
            case WORLD_BOSS -> {
                drops.add(roll(quality, 100, Material.NETHERITE_INGOT, 5, 15));
                drops.add(roll(quality, 100, Material.DIAMOND, 20, 40));
                drops.add(roll(quality, 100, Material.NETHER_STAR, 1, 3));
                for (int i = 0; i < 3; i++) tryGiveCustomItem(drops, mob, "world_boss");
            }
        }
        return drops;
    }

    private ItemStack roll(int quality, int baseChance, Material mat, int minAmt, int maxAmt) {
        int chance = Math.min(100, baseChance + quality / 10);
        if (rng.nextInt(100) >= chance) return null;
        int amt = minAmt + rng.nextInt(Math.max(1, maxAmt - minAmt + 1));
        return new ItemStack(mat, amt);
    }

    private void tryGiveCustomItem(List<ItemStack> drops, CustomMob mob, String tierKey) {
        try {
            String itemId = pickCustomItemForTier(mob, tierKey);
            if (itemId == null) return;
            ItemStack custom = plugin.getIntegrations().createCustomItem(itemId);
            if (custom != null) drops.add(custom);
        } catch (Exception ignored) {}
    }

    private String pickCustomItemForTier(CustomMob mob, String tierKey) {
        // Map mob IDs to their signature drops
        Map<String, String[]> mobDrops = Map.of(
            "shadow_knight",    new String[]{"shadow_blade", "dark_chestplate"},
            "flame_mage",       new String[]{"flame_staff", "ember_wand"},
            "gravekeeper",      new String[]{"grave_scythe", "soul_lantern"},
            "ashen_titan",      new String[]{"titan_hammer", "ashen_core"},
            "void_monarch",     new String[]{"void_blade", "monarch_crown"},
            "celestial_devourer", new String[]{"celestial_sword", "dragon_scale"},
            "forgotten_king",   new String[]{"forgotten_crown", "chaos_core", "infinity_dust"}
        );
        String[] pool = mobDrops.get(mob.getMobId());
        if (pool != null && pool.length > 0) return pool[rng.nextInt(pool.length)];
        // Fallback generic drops by tier
        return switch (tierKey) {
            case "rare"       -> rng.nextBoolean() ? "energy_orb" : "void_crystal";
            case "elite"      -> rng.nextBoolean() ? "solar_fragment" : "lunar_fragment";
            case "mini_boss"  -> "dimensional_alloy";
            case "boss"       -> "ancient_essence";
            case "world_boss" -> rng.nextBoolean() ? "infinity_dust" : "reality_shard";
            default -> null;
        };
    }

    private double getBaseCoins(CustomMob mob) {
        return mob.getStats().getMaxHealth() * 0.02 * mob.getTier().getLootQuality() / 10.0;
    }

    private void giveItem(Player p, ItemStack item, Location dropLoc) {
        HashMap<Integer, ItemStack> overflow = p.getInventory().addItem(item);
        if (!overflow.isEmpty()) {
            overflow.values().forEach(i -> dropLoc.getWorld().dropItemNaturally(dropLoc, i));
            p.sendMessage("§e[Combat] §7Inventory full — item dropped nearby.");
        }
    }

    private void tryDropInfernoMinion(Player player, CustomMob mob) {
        if (player == null || mob == null) return;
        MobTier tier = mob.getTier();
        if (tier != MobTier.MINI_BOSS && tier != MobTier.BOSS
                && tier != MobTier.WORLD_BOSS && tier != MobTier.ELITE) {
            return;
        }
        if (Math.random() > INFERNO_DROP_CHANCE) return;
        String[] types = {"FIRESTORM", "FORESTRY", "DRILLBLASTER", "FISHERCLOD"};
        String pick = types[(int) (Math.random() * types.length)];
        ItemStack voucher = new ItemStack(Material.NETHER_STAR);
        var meta = voucher.getItemMeta();
        if (meta != null) {
            meta.setDisplayName("§6§lInferno Minion: §e" + pick);
            meta.setLore(java.util.List.of(
                "§7Boss drop — unlock this Inferno minion.",
                "§8Type: " + pick,
                "§eKeep in inventory / use with minion system."
            ));
            meta.getPersistentDataContainer().set(
                new NamespacedKey(plugin, "inferno_minion"),
                PersistentDataType.STRING, pick);
            voucher.setItemMeta(meta);
        }
        java.util.HashMap<Integer, ItemStack> left = player.getInventory().addItem(voucher);
        left.values().forEach(i -> player.getWorld().dropItemNaturally(player.getLocation(), i));
        player.sendMessage("§6✦ Rare drop! §eInferno Minion voucher: §f" + pick + " §7(12.5% boss chance)");
        plugin.getLogger().info("Inferno minion drop " + pick + " → " + player.getName());
    }
}
