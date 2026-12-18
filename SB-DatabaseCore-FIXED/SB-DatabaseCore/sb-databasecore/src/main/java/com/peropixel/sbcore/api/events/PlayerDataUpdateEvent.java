package com.peropixel.sbcore.api.events;

import com.peropixel.sbcore.api.PlayerData;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

/**
 * Called whenever a piece of a player's cached data is changed through one
 * of the {@code DatabaseAPI} convenience setters (e.g.
 * {@code setCoins}, {@code addCoins}, {@code setIslandId},
 * {@code setSkillsData}, {@code setInventoryData}).
 *
 * <p>This allows other plugins to react to changes made by plugins they
 * don't directly depend on - for example, SB-Economy can listen for
 * {@link Field#COINS} updates to refresh a scoreboard, regardless of which
 * plugin actually changed the balance.</p>
 *
 * <p>This event does <b>not</b> fire for direct mutation of the
 * {@link PlayerData} object returned by {@code getPlayerData} - only for
 * changes made through the convenience API.</p>
 *
 * <p>Fired synchronously on whichever thread called the convenience setter
 * (which, per the API contract, must be the main server thread).</p>
 */
public class PlayerDataUpdateEvent extends Event {

    /**
     * Identifies which field of {@link PlayerData} was changed.
     */
    public enum Field {
        COINS,
        ISLAND_ID,
        SKILLS_DATA,
        INVENTORY_DATA
    }

    private static final HandlerList HANDLERS = new HandlerList();

    private final UUID uuid;
    private final PlayerData playerData;
    private final Field field;
    private final Object oldValue;
    private final Object newValue;

    public PlayerDataUpdateEvent(UUID uuid, PlayerData playerData, Field field, Object oldValue, Object newValue) {
        this.uuid = uuid;
        this.playerData = playerData;
        this.field = field;
        this.oldValue = oldValue;
        this.newValue = newValue;
    }

    public UUID getUuid() {
        return uuid;
    }

    public PlayerData getPlayerData() {
        return playerData;
    }

    public Field getField() {
        return field;
    }

    public Object getOldValue() {
        return oldValue;
    }

    public Object getNewValue() {
        return newValue;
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
