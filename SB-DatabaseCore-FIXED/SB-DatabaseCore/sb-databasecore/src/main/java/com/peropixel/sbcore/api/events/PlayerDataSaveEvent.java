package com.peropixel.sbcore.api.events;

import com.peropixel.sbcore.api.PlayerData;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

/**
 * Called after a player's cached data has been successfully written to the
 * database - either via {@code DatabaseAPI#savePlayerData}, the auto-save
 * task, or on shutdown.
 *
 * <p>This event is always fired on the main server thread, even though the
 * actual save happens asynchronously.</p>
 */
public class PlayerDataSaveEvent extends Event {

    private static final HandlerList HANDLERS = new HandlerList();

    private final UUID uuid;
    private final PlayerData playerData;

    public PlayerDataSaveEvent(UUID uuid, PlayerData playerData) {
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
