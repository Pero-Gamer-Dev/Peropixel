package com.peropixel.sbsentinel.player;

import org.bukkit.entity.Player;

import java.util.Collection;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class PlayerTracker {
    private final Map<UUID, PlayerState> states = new ConcurrentHashMap<>();

    public PlayerState of(Player player) {
        return states.computeIfAbsent(player.getUniqueId(), id -> new PlayerState(player));
    }

    public PlayerState get(UUID uuid) { return states.get(uuid); }

    public void remove(UUID uuid) { states.remove(uuid); }

    public Collection<PlayerState> all() { return states.values(); }
}
