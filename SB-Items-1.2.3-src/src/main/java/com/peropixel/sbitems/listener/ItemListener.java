package com.peropixel.sbitems.listener;

import com.peropixel.sbitems.SBItems;
import com.peropixel.sbitems.model.*;
import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.*;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.player.*;
import org.bukkit.inventory.ItemStack;

import java.util.Optional;

/**
 * Routes all item events to the correct engine/ability handler.
 *
 * Covers:
 * - Join/Quit   → stat recalculation + data cache flush
 * - ItemHeld    → stat recalculation
 * - Equip/Unequip → stat recalculation
 * - EntityDamageByEntity → CombatEngine
 * - PlayerInteract (RIGHT/LEFT CLICK) → AbilityEngine
 * - BlockBreak  → ToolEngine
 * - EntityDamage (player takes damage) → armor set TAKE_DAMAGE abilities
 * - PlayerItemConsume → consumable abilities
 * - EntityDeath → skill XP (handled in CombatEngine)
 */
public class ItemListener implements Listener {

    private final SBItems plugin;

    public ItemListener(SBItems plugin) { this.plugin = plugin; }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        plugin.getStatEngine().recalculate(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        plugin.getItemManager().onPlayerQuit(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onHeld(PlayerItemHeldEvent event) {
        Bukkit.getScheduler().runTaskLater(plugin, () -> plugin.getStatEngine().recalculate(event.getPlayer()), 1L);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onArmorEquip(PlayerSwapHandItemsEvent event) {
        Bukkit.getScheduler().runTaskLater(plugin, () -> plugin.getStatEngine().recalculate(event.getPlayer()), 1L);
    }

    // ------------------------------------------------------------------
    // Combat
    // ------------------------------------------------------------------

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onAttack(EntityDamageByEntityEvent event) {
        Player attacker = null;
        if (event.getDamager() instanceof Player p) {
            attacker = p;
            plugin.getCombatEngine().handleAttack(event);
        } else if (event.getDamager() instanceof Projectile proj && proj.getShooter() instanceof Player p) {
            attacker = p;
            plugin.getCombatEngine().handleProjectileHit(event, p, proj);
        }
        if (attacker != null) {
            plugin.getItemManager().trackPlaystyle(attacker, attacker.getInventory().getItemInMainHand(), "COMBAT");
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onTakeDamage(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        ItemStack[] armor = player.getInventory().getArmorContents();
        if (event.getDamager() instanceof LivingEntity attacker) {
            for (ItemStack piece : armor) {
                Optional<SBItem> def = plugin.getItemRegistry().fromItemStack(piece);
                if (def.isEmpty() || def.get().getSetId() == null) continue;
                plugin.getItemRegistry().getSetBonus(def.get().getSetId()).ifPresent(bonus -> {
                    for (ItemAbility ab : bonus.getBonusAbilities()) {
                        if (ab.getTrigger() == AbilityTrigger.TAKE_DAMAGE) {
                            plugin.getAbilityEngine().trigger(player, attacker, ab, piece);
                        }
                    }
                });
            }
        }
    }

    // ------------------------------------------------------------------
    // Interactions → active abilities
    // ------------------------------------------------------------------

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = false)
    public void onInteract(PlayerInteractEvent event) {
        if (event.getHand() != org.bukkit.inventory.EquipmentSlot.HAND) return;
        Player player = event.getPlayer();
        ItemStack hand = player.getInventory().getItemInMainHand();
        Optional<SBItem> def = plugin.getItemRegistry().fromItemStack(hand);
        if (def.isEmpty()) return;

        boolean rightClick = event.getAction() == Action.RIGHT_CLICK_AIR
                          || event.getAction() == Action.RIGHT_CLICK_BLOCK;
        boolean leftClick  = event.getAction() == Action.LEFT_CLICK_AIR
                          || event.getAction() == Action.LEFT_CLICK_BLOCK;
        if (!rightClick && !leftClick) return;

        boolean sneak = player.isSneaking();
        AbilityTrigger trigger = rightClick
                ? (sneak ? AbilityTrigger.SNEAK_RIGHT_CLICK : AbilityTrigger.RIGHT_CLICK)
                : AbilityTrigger.LEFT_CLICK;

        for (ItemAbility ab : def.get().getAbilities()) {
            if (ab.getTrigger() == trigger) {
                event.setCancelled(true);
                plugin.getAbilityEngine().trigger(player, ab, hand);
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        ItemStack stack = event.getItemInHand();
        if (plugin.getToolEngine().isBackpackItem(stack)) {
            event.setCancelled(true);
            event.getPlayer().sendMessage("§6[§eSBItems§6] §cBackpacks cannot be placed. Right-click to open them.");
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onInventoryClose(InventoryCloseEvent event) {
        if (!(event.getPlayer() instanceof Player player)) return;
        plugin.getToolEngine().saveOpenBackpack(player, event.getInventory());
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder() instanceof com.peropixel.sbitems.engine.ToolEngine.BackpackHolder)) return;
        ItemStack moving = event.getCurrentItem();
        ItemStack cursor = event.getCursor();
        if (plugin.getToolEngine().isBackpackItem(moving) || plugin.getToolEngine().isBackpackItem(cursor)) {
            event.setCancelled(true);
            if (event.getWhoClicked() instanceof Player p) {
                p.sendMessage("§6[§eSBItems§6] §cYou cannot store a backpack inside a backpack.");
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onShootBow(EntityShootBowEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        ItemStack bow = event.getBow();
        if (bow == null) return;
        plugin.getCombatEngine().onBowShoot(player, bow, event.getProjectile());
    }

    // ------------------------------------------------------------------
    // Block break → tool engine
    // ------------------------------------------------------------------

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        Player player = event.getPlayer();
        ItemStack tool = player.getInventory().getItemInMainHand();
        plugin.getToolEngine().handleBlockBreak(player, event.getBlock(), tool);
        // Smart tracking
        Optional<SBItem> def = plugin.getItemRegistry().fromItemStack(tool);
        if (def.isPresent()) {
            String cat = switch (def.get().getType()) {
                case TOOL -> isFarmBlock(event.getBlock().getType()) ? "FARMING" : "MINING";
                default   -> "MINING";
            };
            plugin.getItemManager().trackPlaystyle(player, tool, cat);
        }
    }

    // ------------------------------------------------------------------
    // Consumables
    // ------------------------------------------------------------------

    @EventHandler(priority = EventPriority.HIGH)
    public void onConsume(PlayerItemConsumeEvent event) {
        Player player = event.getPlayer();
        ItemStack item = event.getItem();
        Optional<SBItem> def = plugin.getItemRegistry().fromItemStack(item);
        if (def.isEmpty()) return;
        for (ItemAbility ab : def.get().getAbilities()) {
            if (ab.getTrigger() == AbilityTrigger.CONSUME) {
                plugin.getAbilityEngine().trigger(player, ab, item);
            }
        }
    }

    // ------------------------------------------------------------------
    // Respawn — reapply stats
    // ------------------------------------------------------------------

    @EventHandler(priority = EventPriority.MONITOR)
    public void onRespawn(PlayerRespawnEvent event) {
        Bukkit.getScheduler().runTaskLater(plugin, () -> plugin.getStatEngine().recalculate(event.getPlayer()), 5L);
    }

    private boolean isFarmBlock(org.bukkit.Material m) {
        return m.name().contains("WHEAT") || m.name().contains("CARROT") || m.name().contains("POTATO")
            || m.name().contains("BEETROOT") || m.name().contains("PUMPKIN") || m.name().contains("MELON")
            || m.name().contains("SUGAR_CANE") || m.name().contains("NETHER_WART");
    }
}
