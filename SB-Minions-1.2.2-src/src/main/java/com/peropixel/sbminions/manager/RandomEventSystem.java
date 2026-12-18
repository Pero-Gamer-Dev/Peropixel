package com.peropixel.sbminions.manager;

import com.peropixel.sbminions.SBMinions;
import com.peropixel.sbminions.model.MinionInstance;
import org.bukkit.Bukkit;
import org.bukkit.scheduler.BukkitTask;

import java.util.Collection;
import java.util.Random;

/**
 * Periodically rolls random events on active minions:
 * rare loot discovery, temporary malfunctions, and speed boosts.
 */
public class RandomEventSystem {

    private final SBMinions plugin;
    private final MinionManager minionManager;
    private final Random random = new Random();
    private BukkitTask task;

    public RandomEventSystem(SBMinions plugin, MinionManager minionManager) {
        this.plugin        = plugin;
        this.minionManager = minionManager;
    }

    public void start() {
        if (!plugin.getConfig().getBoolean("events.enabled", true)) return;
        long ticks = plugin.getConfig().getLong("events.check-interval-seconds", 120) * 20L;
        task = Bukkit.getScheduler().runTaskTimer(plugin, this::roll, ticks, ticks);
    }

    public void stop() { if (task != null) task.cancel(); }

    private void roll() {
        double rareLoot    = plugin.getConfig().getDouble("events.rare-loot-chance", 0.02);
        double malfunction = plugin.getConfig().getDouble("events.malfunction-chance", 0.005);
        double boost       = plugin.getConfig().getDouble("events.boost-chance", 0.01);

        for (MinionInstance minion : minionManager.getCache().values()) {
            double roll = random.nextDouble();

            if (roll < rareLoot) {
                // Rare loot: add a bonus emerald or diamond to storage
                org.bukkit.Material bonus = random.nextBoolean()
                        ? org.bukkit.Material.EMERALD : org.bukkit.Material.DIAMOND;
                minion.getStorage().add(bonus, 1);
                minion.markDirty();
                notifyOwner(minion, "§6⭐ Rare loot discovered by your §e"
                        + minion.getType().getDisplayName() + "§6!");

            } else if (roll < rareLoot + malfunction) {
                // Malfunction: drain 20% energy
                int drain = (int)(plugin.getConfig().getInt("minions.energy.max", 1000) * 0.20);
                minion.consumeEnergy(drain);
                minion.markDirty();
                notifyOwner(minion, "§c⚠ Your §e" + minion.getType().getDisplayName()
                        + " §cmalfunctioned! Lost " + drain + " energy.");

            } else if (roll < rareLoot + malfunction + boost) {
                // Boost: overcharge energy temporarily
                minion.addEnergy(200);
                minion.markDirty();
                notifyOwner(minion, "§b✦ Your §e" + minion.getType().getDisplayName()
                        + " §bis overcharged! +200 energy boost!");
            }
        }
    }

    private void notifyOwner(MinionInstance minion, String msg) {
        org.bukkit.entity.Player p = Bukkit.getPlayer(minion.getOwnerUuid());
        if (p != null) p.sendMessage(com.peropixel.sbminions.util.Lang.PREFIX + msg);
    }
}
