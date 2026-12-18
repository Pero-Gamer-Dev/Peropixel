package com.peropixel.sbadmins.chat;

import com.peropixel.sbadmins.SBAdmins;
import com.peropixel.sbadmins.rank.StaffRank;
import com.peropixel.sbadmins.util.Text;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;

public final class ChatFormatter {
    private static final String MESSAGE_TOKEN = "{message}";

    private final SBAdmins plugin;

    public ChatFormatter(SBAdmins plugin) { this.plugin = plugin; }

    public String prefix(Player player) {
        StaffRank rank = plugin.staff().rankOf(player.getUniqueId());
        return rank == null ? "" : Text.color(rank.prefix());
    }

    public String suffix(Player player) {
        StaffRank rank = plugin.staff().rankOf(player.getUniqueId());
        return rank == null ? "" : Text.color(rank.suffix());
    }

    public String display(Player player) {
        StaffRank rank = plugin.staff().rankOf(player.getUniqueId());
        String name = plugin.nicks().displayName(player);
        if (rank == null) return name;
        return Text.color(rank.nameColor()) + name;
    }

    public Component formatChat(Player player, String message) {
        if (!plugin.getConfig().getBoolean("chat.enabled", true)) {
            return Component.text(message == null ? "" : message);
        }
        StaffRank rank = plugin.staff().rankOf(player.getUniqueId());
        String fmt = plugin.getConfig().getString("chat.format", "{prefix}{name}{suffix}&7: &f{message}");
        String name = plugin.nicks().displayName(player);
        String rendered = fmt
            .replace("{prefix}", rank == null ? "" : Text.color(rank.prefix()))
            .replace("{suffix}", rank == null ? "" : Text.color(rank.suffix()))
            .replace("{name}", styledName(player, rank, name))
            .replace("{display_name}", name)
            .replace("{rank}", rank == null ? "" : rank.id())
            .replace("{rank_display}", rank == null ? "" : rank.displayName())
            .replace("{world}", player.getWorld().getName());
        String cosmeticChat = CosmeticsBridge.chatColor(player.getUniqueId());
        String messageColor = !cosmeticChat.isEmpty() ? cosmeticChat : (rank == null ? "" : rank.chatColor());
        return withMessage(rendered, messageColor, message);
    }

    /** Badge + name colour (cosmetic override beats the rank colour) + name. */
    private String styledName(Player player, StaffRank rank, String name) {
        String badge = CosmeticsBridge.badge(player.getUniqueId());
        String colour = CosmeticsBridge.nameColor(player.getUniqueId());
        if (colour.isEmpty()) colour = rank == null ? "" : rank.nameColor();
        return (badge.isEmpty() ? "" : Text.color(badge) + " ") + Text.color(colour) + name;
    }

    public Component formatStaffChat(Player player, String message) {
        StaffRank rank = plugin.staff().rankOf(player.getUniqueId());
        String fmt = plugin.getConfig().getString("chat.staff-chat-format",
            "&8[&cSC&8] {prefix}{name}&7: &f{message}");
        String name = plugin.nicks().displayName(player);
        String rendered = fmt
            .replace("{prefix}", rank == null ? "" : Text.color(rank.prefix()))
            .replace("{name}", name);
        return withMessage(rendered, "&f", message);
    }

    /**
     * Builds the final component. The format (trusted config text) is rendered with colour / MiniMessage
     * support, but the player's message is always appended as plain text so it cannot inject
     * click, hover or formatting tags.
     */
    private Component withMessage(String formatted, String messageColor, String message) {
        int idx = formatted.indexOf(MESSAGE_TOKEN);
        String head = idx < 0 ? formatted : formatted.substring(0, idx);
        String tail = idx < 0 ? "" : formatted.substring(idx + MESSAGE_TOKEN.length());
        var out = Component.text();
        if (!head.isEmpty()) out.append(Text.component(head));
        out.append(Text.userMessage(messageColor, message));
        if (!tail.isEmpty()) out.append(Text.component(tail));
        return out.build();
    }

    /** The tablist name for a player: rank tab-prefix + name colour + (nick or name) + tab-suffix. */
    public Component tabName(Player player) {
        if (plugin.vanish().isVanished(player.getUniqueId())
            && plugin.getConfig().getBoolean("vanish.hide-from-tab", true)) {
            return Component.empty();
        }
        StaffRank rank = plugin.staff().rankOf(player.getUniqueId());
        String name = plugin.nicks().displayName(player);
        String badge = CosmeticsBridge.badge(player.getUniqueId());
        String colour = CosmeticsBridge.nameColor(player.getUniqueId());
        String badgePart = badge.isEmpty() ? "" : Text.color(badge) + " ";
        if (rank == null) return Text.component(badgePart + Text.color(colour) + name);
        if (colour.isEmpty()) colour = rank.nameColor();
        String list = Text.color(rank.tabPrefix()) + badgePart + Text.color(colour) + name + Text.color(rank.tabSuffix());
        return Text.component(list);
    }

    public void applyTab(Player player) {
        if (!plugin.getConfig().getBoolean("tab.enabled", true)) return;
        player.playerListName(tabName(player));
        plugin.nicks().apply(player);
    }

    public void resetTab(Player player) {
        player.playerListName(Text.component(player.getName()));
        player.displayName(Text.component(player.getName()));
    }
}
