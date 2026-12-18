package com.peropixel.sbadmins.listeners;

import com.peropixel.sbadmins.SBAdmins;
import com.peropixel.sbadmins.moderation.Punishment;
import com.peropixel.sbadmins.util.Text;
import com.peropixel.sbadmins.util.TimeUtil;
import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent;

public final class AdminListener implements Listener {
    private final SBAdmins plugin;

    public AdminListener(SBAdmins plugin) { this.plugin = plugin; }

    @EventHandler(priority = EventPriority.HIGH)
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        Punishment ban = plugin.moderation().activeBan(player.getUniqueId());
        if (ban != null) {
            String extra = ban.permanent() ? "This ban is permanent."
                : "Expires in " + TimeUtil.formatRemaining(ban.expiresAt());
            event.joinMessage(null);
            player.kick(Text.component("&cBanned&7: &f" + ban.reason() + "\n&7" + extra));
            return;
        }
        plugin.getServer().getScheduler().runTask(plugin, () -> {
            plugin.staff().ensureDefault(player);
            plugin.perms().applyAttachment(player.getUniqueId());
            plugin.vanish().applyForJoiner(player);
            plugin.freeze().reapply(player);
            plugin.nicks().apply(player);
            plugin.chat().applyTab(player);
        });
        if (plugin.vanish().isVanished(player.getUniqueId())
            && plugin.getConfig().getBoolean("join.silent-vanish-join", true)) {
            event.joinMessage(null);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        if (plugin.vanish().isVanished(player.getUniqueId())
            && plugin.getConfig().getBoolean("join.silent-vanish-join", true)) {
            event.quitMessage(null);
        }
        plugin.freeze().quit(player);
        plugin.vanish().quit(player);
        plugin.staffChat().quit(player.getUniqueId());
        plugin.perms().clearAttachment(player.getUniqueId());
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onChat(AsyncChatEvent event) {
        Player player = event.getPlayer();
        Punishment mute = plugin.moderation().activeMute(player.getUniqueId());
        if (mute != null) {
            event.setCancelled(true);
            String extra = mute.permanent() ? "permanent" : TimeUtil.formatRemaining(mute.expiresAt());
            player.sendMessage(plugin.prefix() + Text.color("&cYou are muted &7(" + extra + "&7): &f" + mute.reason()));
            return;
        }
        if (plugin.staffChat().isToggled(player.getUniqueId())) {
            event.setCancelled(true);
            String plain = PlainTextComponentSerializer.plainText().serialize(event.message());
            plugin.getServer().getScheduler().runTask(plugin, () -> plugin.staffChat().send(player, plain));
            return;
        }
        if (plugin.getConfig().getBoolean("chat.enabled", true)) {
            String plain = PlainTextComponentSerializer.plainText().serialize(event.message());
            event.renderer((source, sourceDisplayName, message, viewer) -> plugin.chat().formatChat(source, plain));
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onMove(PlayerMoveEvent event) {
        if (!plugin.freeze().isFrozen(event.getPlayer().getUniqueId())) return;
        if (event.getFrom().getX() != event.getTo().getX()
            || event.getFrom().getY() != event.getTo().getY()
            || event.getFrom().getZ() != event.getTo().getZ()) {
            event.setTo(event.getFrom());
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onTeleport(PlayerTeleportEvent event) {
        if (plugin.freeze().isFrozen(event.getPlayer().getUniqueId())
            && event.getCause() != PlayerTeleportEvent.TeleportCause.PLUGIN
            && event.getCause() != PlayerTeleportEvent.TeleportCause.UNKNOWN) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onCommand(PlayerCommandPreprocessEvent event) {
        Player player = event.getPlayer();
        String root = event.getMessage().substring(1).split(" ")[0];
        if (!plugin.freeze().commandAllowed(player, root)) {
            event.setCancelled(true);
            player.sendMessage(plugin.prefix() + Text.color("&cYou cannot use commands while frozen."));
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPickup(EntityPickupItemEvent event) {
        if (event.getEntity() instanceof Player player
            && plugin.vanish().isVanished(player.getUniqueId())
            && plugin.getConfig().getBoolean("vanish.suppress-pickup", true)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDamage(EntityDamageByEntityEvent event) {
        if (!plugin.getConfig().getBoolean("vanish.suppress-damage", true)) return;
        if (event.getDamager() instanceof Player player && plugin.vanish().isVanished(player.getUniqueId())) {
            event.setCancelled(true);
        }
        if (event.getEntity() instanceof Player player && plugin.vanish().isVanished(player.getUniqueId())) {
            event.setCancelled(true);
        }
    }
}
