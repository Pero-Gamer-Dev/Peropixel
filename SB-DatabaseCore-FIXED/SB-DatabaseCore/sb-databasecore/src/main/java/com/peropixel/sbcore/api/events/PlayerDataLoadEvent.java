package com.peropixel.sbcore.api.events;

import com.peropixel.sbcore.api.PlayerData;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

/**
 * Called once a player's data has been loaded from the database (or
 * created fresh, for first-time players) and placed into the cache.
 *
 * <p>Other plugins should wait for this event before calling any of the
 * cached accessors on {@code DatabaseAPI} (e.g. {@code getCoins}), since
 * those throw {@link IllegalStateException} if the data isn't loaded yet.</p>
 *
 * <p>This event is always fired on the main server thread.</p>
 */
public class PlayerDataLoadEvent extends Event {

    private static final HandlerList HANDLERS = new HandlerList();

    private final UUID uuid;
    private final PlayerData playerData;

    public PlayerDataLoadEvent(UUID uuid, PlayerData playerData) {
        this.uuid = uuid;
        this.playerData = playerData;
    }

    public UUID getUuid() {
        return uuid;
    }

    public PlayerData getPlayerData() {
        return playerData;
    }

    @Override
    @NotNull
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
