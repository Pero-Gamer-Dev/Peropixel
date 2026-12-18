package com.peropixel.sbenchanting.listener;

import com.peropixel.sbenchanting.SBEnchanting;
import com.peropixel.sbenchanting.model.*;
import com.peropixel.sbitems.model.*;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.*;
import org.bukkit.event.inventory.PrepareAnvilEvent;
import org.bukkit.inventory.AnvilInventory;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.NamespacedKey;

import java.util.*;

/**
 * Handles:
 * - Right-click on Enchanting Table → open custom GUI
 * - EntityDamage → apply active enchant effects (fire, lightning, lifesteal, AoE, etc.)
 * - PlayerDamage (take damage) → retribution, dodge enchants on armor
 */
public class EnchantListener implements Listener {

    private final SBEnchanting plugin;
    private final Random random = new Random();

    public EnchantListener(SBEnchanting plugin) { this.plugin = plugin; }

    // ------------------------------------------------------------------
    // Anvil support for Bazaar NBT enchant books
    // ------------------------------------------------------------------

    @EventHandler(priority = EventPriority.HIGH)
    public void onPrepareAnvil(PrepareAnvilEvent event) {
        AnvilInventory inv = event.getInventory();
        ItemStack left = inv.getItem(0);
        ItemStack right = inv.getItem(1);
        if (left == null || right == null || right.getType() != Material.ENCHANTED_BOOK) return;

        var meta = right.getItemMeta();
        if (meta == null) return;
        String enchantId = meta.getPersistentDataContainer().get(
                new NamespacedKey("sb-hub", "sb_enchant_id"), PersistentDataType.STRING);
        if (enchantId == null) return;

        ItemEnchantData data = ItemEnchantData.fromItemStack(left, plugin);
        int cur = data.getLevel(enchantId);
        data.apply(enchantId, cur + 1, false);
        ItemStack result = left.clone();
        ItemEnchantData.saveToItemStack(result, data, plugin);
        event.setResult(result);
        inv.setRepairCost(5);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = false)
    public void onInteract(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        if (event.getClickedBlock() == null) return;
        if (event.getClickedBlock().getType() != Material.ENCHANTING_TABLE) return;
        event.setCancelled(true);
        Player player = event.getPlayer();
        ItemStack hand = player.getInventory().getItemInMainHand();
        // Open with held item or empty
        plugin.getEnchantingTableGUI().open(player, hand.getType() == Material.AIR ? null : hand.clone());
    }

    // ------------------------------------------------------------------
    // Apply enchant abilities on attack
    // ------------------------------------------------------------------

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onAttack(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Player attacker)) return;
        if (!(event.getEntity() instanceof LivingEntity target)) return;

        ItemStack hand = attacker.getInventory().getItemInMainHand();
        ItemEnchantData enchants = ItemEnchantData.fromItemStack(hand, plugin);
        if (enchants.size() == 0) return;

        double bonusDmg = 0;
        double luckStat = getLuck(attacker);

        // Process each enchant on the weapon
        for (var entry : enchants.getEnchants().entrySet()) {
            String id  = entry.getKey();
            int level  = entry.getValue().getLevel();

            bonusDmg += switch (id) {
                // STAT enchants — damage bonus
                case "sharpness"  -> level * 3.0;
                case "smite"      -> isUndead(target) ? level * 5.0 : 0;
                case "bane_of_arthropods" -> isArthropod(target) ? level * 5.0 : 0;
                case "berserker"  -> level * 6.0 * Math.pow(1.5, level - 1) * 0.1;
                case "death_blow" -> 0; // handled via crit mult — no flat bonus
                // ABILITY enchants
                case "fiery_touch" -> { applyFire(target, level * 20); yield 0; }
                case "thunderous"  -> { if (random.nextDouble() < 0.05 * level) target.getWorld().strikeLightning(target.getLocation()); yield 0; }
                case "vampiric"    -> { heal(attacker, event.getDamage() * level * 0.015); yield 0; }
                case "tremor"      -> { if (random.nextInt(3) == 0) aoeSlam(attacker, target, level); yield 0; }
                case "frost_bite_enchant" -> { applyPotion(target, org.bukkit.potion.PotionEffectType.SLOWNESS, level * 30, Math.min(level / 3, 3)); yield 0; }
                case "void_strike" -> isDark(target) ? level * 4.0 * Math.pow(1.5, level - 1) * 0.05 : 0;
                case "solar_charge"-> isDay(target)  ? level * 4.0 : 0;
                case "lunar_crit"  -> 0; // handled in crit calc below
                case "swift_strike"-> 0; // passive speed handled by StatEngine
                case "chain_lightning_enchant" -> { if (random.nextDouble() < 0.1) chainLightning(attacker, target, level); yield 0; }
                case "fire_lightning" -> { applyFire(target, level * 15); if (random.nextDouble() < 0.3) target.getWorld().strikeLightning(target.getLocation()); yield level * 2.0; }
                case "chaos_touch" -> { randomChaos(attacker, target, level); yield 0; }
                case "gravity_pull"-> { pullNearby(attacker, target, level); yield 0; }
                case "reality_tear"-> random.nextDouble() < 0.03 * level ? 10 + random.nextInt(level * 15) : 0;
                default -> 0;
            };
        }

        // Critical hit enchant bonus (lunar_crit)
        int lunarLevel = enchants.getLevel("lunar_crit");
        if (lunarLevel > 0 && isNight(target)) {
            double critBonus = lunarLevel * Math.pow(2.0, lunarLevel - 1) * 0.05;
            if (random.nextDouble() < critBonus) bonusDmg += event.getDamage() * 0.5;
        }

        if (bonusDmg > 0) event.setDamage(event.getDamage() + bonusDmg);

        // Item XP for enchanted items
        plugin.getRepository().savePlayerEnchants(resolveProfileId(attacker), getItemId(hand), enchants);
    }

    // ------------------------------------------------------------------
    // Armor enchants on taking damage
    // ------------------------------------------------------------------

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onTakeDamage(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        if (!(event.getDamager() instanceof LivingEntity attacker)) return;

        ItemStack[] armor = player.getInventory().getArmorContents();
        for (ItemStack piece : armor) {
            if (piece == null) continue;
            ItemEnchantData ench = ItemEnchantData.fromItemStack(piece, plugin);
            ench.getEnchants().forEach((id, inst) -> {
                int level = inst.getLevel();
                switch (id) {
                    case "retribution" -> {
                        double reflect = event.getDamage() * level * 0.05;
                        attacker.damage(reflect, player);
                    }
                    case "dodge" -> {
                        if (random.nextDouble() < level * 0.04) {
                            event.setCancelled(true);
                            player.sendMessage("§7✦ Dodged!");
                            player.getWorld().spawnParticle(Particle.SMOKE, player.getLocation().add(0,1,0), 8, 0.3,0.5,0.3, 0.02);
                        }
                    }
                    case "abyss_drain" -> {
                        // passive tick handled by scheduler in main class
                    }
                }
            });
        }
    }

    // ------------------------------------------------------------------
    // Ability helpers
    // ------------------------------------------------------------------

    private void applyFire(LivingEntity e, int ticks) { e.setFireTicks(Math.max(e.getFireTicks(), ticks)); }
    private void applyPotion(LivingEntity e, org.bukkit.potion.PotionEffectType t, int dur, int amp) {
        e.addPotionEffect(new org.bukkit.potion.PotionEffect(t, dur, amp));
    }
    private void heal(Player p, double amount) {
        var attr = p.getAttribute(org.bukkit.attribute.Attribute.MAX_HEALTH);
        if (attr == null) {
            try { attr = p.getAttribute(org.bukkit.attribute.Attribute.valueOf("MAX_HEALTH")); } catch (Exception ignored) {}
        }
        if (attr != null) p.setHealth(Math.min(attr.getValue(), p.getHealth() + amount));
    }
    private void aoeSlam(Player attacker, LivingEntity target, int level) {
        double radius = 2.0 + level * 0.3;
        for (Entity e : target.getNearbyEntities(radius, radius, radius)) {
            if (e instanceof LivingEntity le && e != attacker) le.damage(2.0 + level, attacker);
        }
        target.getWorld().spawnParticle(Particle.EXPLOSION, target.getLocation(), 2, 0.3, 0.3, 0.3, 0);
    }
    private void chainLightning(Player attacker, LivingEntity start, int level) {
        int jumps = 2 + level;
        LivingEntity cur = start;
        List<LivingEntity> hit = new ArrayList<>();
        for (int i = 0; i < jumps; i++) {
            if (cur == null) break;
            cur.getWorld().strikeLightningEffect(cur.getLocation());
            cur.damage(3 + level, attacker); hit.add(cur);
            LivingEntity next = null;
            for (Entity e : cur.getNearbyEntities(6, 6, 6)) {
                if (e instanceof LivingEntity le && !hit.contains(le) && le != attacker) { next = le; break; }
            }
            cur = next;
        }
    }
    private void randomChaos(Player attacker, LivingEntity target, int level) {
        switch (random.nextInt(6)) {
            case 0 -> applyFire(target, 60 + level * 10);
            case 1 -> target.getWorld().strikeLightning(target.getLocation());
            case 2 -> applyPotion(target, org.bukkit.potion.PotionEffectType.SLOWNESS, 80, 1);
            case 3 -> applyPotion(target, org.bukkit.potion.PotionEffectType.POISON, 60 + level * 10, 0);
            case 4 -> heal(attacker, 5 + level);
            case 5 -> target.setVelocity(target.getVelocity().setY(0.8 + level * 0.1));
        }
    }
    private void pullNearby(Player attacker, LivingEntity center, int level) {
        double radius = 3.0 + level;
        for (Entity e : center.getNearbyEntities(radius, radius, radius)) {
            if (e instanceof LivingEntity le && le != attacker) {
                var dir = center.getLocation().toVector().subtract(le.getLocation().toVector()).normalize().multiply(0.8);
                le.setVelocity(dir);
            }
        }
    }

    private boolean isUndead(Entity e)     { return e instanceof Zombie || e instanceof Skeleton || e instanceof WitherSkeleton || e instanceof Wither || e instanceof Phantom; }
    private boolean isArthropod(Entity e)  { return e instanceof Spider || e instanceof Silverfish || e instanceof Endermite || e instanceof Bee; }
    private boolean isDark(Entity e)       { return e.getLocation().getBlock().getLightLevel() <= 7; }
    private boolean isDay(Entity e)        { long t = e.getWorld().getTime(); return t < 12300 || t > 23850; }
    private boolean isNight(Entity e)      { return !isDay(e); }
    private double getLuck(Player p) {
        try { var sp = (com.peropixel.sbitems.SBItems) Bukkit.getPluginManager().getPlugin("SB-Items"); return sp != null ? sp.getStatEngine().getCachedStats(p).get(ItemStat.LUCK) : 0; } catch (Exception ex) { return 0; }
    }
    private String getItemId(ItemStack s) {
        try { var sp = (com.peropixel.sbitems.SBItems) Bukkit.getPluginManager().getPlugin("SB-Items"); return sp != null ? sp.getItemRegistry().fromItemStack(s).map(d -> d.getItemId()).orElse("unknown") : "unknown"; } catch (Exception e) { return "unknown"; }
    }
    private UUID resolveProfileId(Player p) {
        try { var api = Bukkit.getServicesManager().load(com.peropixel.sbprofiles.api.ProfilesAPI.class); if (api != null) { UUID v = api.getActiveVirtualUuid(p.getUniqueId()); if (v != null) return v; } } catch (Exception e) {}
        return p.getUniqueId();
    }
}
