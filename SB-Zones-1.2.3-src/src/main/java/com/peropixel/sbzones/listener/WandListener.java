package com.peropixel.sbzones.listener;

import com.peropixel.sbzones.SBZones;
import com.peropixel.sbzones.command.ZoneCommand;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.EquipmentSlot;

public class WandListener implements Listener {

    private final SBZones plugin;
    private final ZoneCommand zoneCmd;

    public WandListener(SBZones plugin, ZoneCommand zoneCmd) {
        this.plugin = plugin; this.zoneCmd = zoneCmd;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onWandClick(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) return;
        Player player = event.getPlayer();
        if (!player.hasPermission("sbzones.admin")) return;

        ItemStack held = player.getInventory().getItemInMainHand();
        if (held.getType() != Material.GOLDEN_AXE) return;
        if (!held.hasItemMeta() || held.getItemMeta().getDisplayName() == null) return;
        if (!held.getItemMeta().getDisplayName().contains("Zone Selection Wand")) return;

        Block block = event.getClickedBlock();
        if (block == null) return;
        event.setCancelled(true);

        if (event.getAction() == Action.LEFT_CLICK_BLOCK) {
            zoneCmd.setSelection(player.getUniqueId(), 0, block.getLocation());
            player.sendMessage("§a[Zones] §ePosition 1 §aset: §f"
                + block.getX() + ", " + block.getY() + ", " + block.getZ()
                + " §8(" + block.getWorld().getName() + ")");
            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 1f, 1.5f);
            showSelectionParticles(player, block.getLocation(), Particle.HAPPY_VILLAGER);
        } else if (event.getAction() == Action.RIGHT_CLICK_BLOCK) {
            zoneCmd.setSelection(player.getUniqueId(), 1, block.getLocation());
            player.sendMessage("§a[Zones] §ePosition 2 §aset: §f"
                + block.getX() + ", " + block.getY() + ", " + block.getZ()
                + " §8(" + block.getWorld().getName() + ")");
            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 1f, 2.0f);
            showSelectionParticles(player, block.getLocation(), Particle.FLAME);

            // If both positions set, show selection size
            Location[] sel = zoneCmd.getSelection(player.getUniqueId());
            if (sel != null && sel[0] != null && sel[1] != null) {
                try {
                    com.peropixel.sbzones.model.zone.ZoneRegion preview =
                        com.peropixel.sbzones.model.zone.ZoneRegion.fromLocations(sel[0], sel[1]);
                    player.sendMessage("§7Selection: §e"
                        + preview.getSizeX() + "×" + preview.getSizeY() + "×" + preview.getSizeZ()
                        + " §7(" + preview.volume() + " blocks). Use §e/zone create <id> <type>§7 to confirm.");
                } catch (Exception ignored) {
                    player.sendMessage("§cBoth positions must be in the same world!");
                }
            }
        }
    }

    private void showSelectionParticles(Player player, Location loc, Particle particle) {
        Location center = loc.clone().add(0.5, 0.5, 0.5);
        player.spawnParticle(particle, center, 10, 0.3, 0.3, 0.3, 0.05);
    }
}
