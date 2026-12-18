package com.peropixel.sbsentinel.player;

import com.peropixel.sbsentinel.core.Confidence;
import com.peropixel.sbsentinel.detection.Category;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.EnumMap;
import java.util.Map;
import java.util.UUID;

public final class PlayerState {
    private final UUID uuid;
    private String name;
    private long sessionStart = System.currentTimeMillis();
    private Location lastLoc;
    private Location safeLoc;
    private long lastMoveMs;
    private long lastAttackMs;
    private long lastFishMs;
    private long lastTeleportMs;
    private int violationLevel;
    private Confidence confidence = Confidence.NORMAL;
    private String zone = "";
    private GameMode gameMode = GameMode.SURVIVAL;
    private int ping;
    private double tps = 20.0;
    private final Map<Category, Integer> categoryVl = new EnumMap<>(Category.class);
    private final Deque<String> recentActions = new ArrayDeque<>();
    private final Deque<String> recentDetections = new ArrayDeque<>();
    private int clicks;
    private long clickWindowStart;
    private int breaks;
    private long breakWindowStart;
    private String lastAction = "";
    private int actionRepeat;

    public PlayerState(Player player) {
        this.uuid = player.getUniqueId();
        this.name = player.getName();
        this.lastLoc = player.getLocation().clone();
        this.safeLoc = player.getLocation().clone();
        this.gameMode = player.getGameMode();
    }

    public UUID uuid() { return uuid; }
    public String name() { return name; }
    public void setName(String name) { this.name = name; }
    public long sessionStart() { return sessionStart; }
    public Location lastLoc() { return lastLoc; }
    public void setLastLoc(Location lastLoc) { this.lastLoc = lastLoc; }
    public Location safeLoc() { return safeLoc; }
    public void setSafeLoc(Location safeLoc) { this.safeLoc = safeLoc; }
    public long lastMoveMs() { return lastMoveMs; }
    public void setLastMoveMs(long lastMoveMs) { this.lastMoveMs = lastMoveMs; }
    public long lastAttackMs() { return lastAttackMs; }
    public void setLastAttackMs(long lastAttackMs) { this.lastAttackMs = lastAttackMs; }
    public long lastFishMs() { return lastFishMs; }
    public void setLastFishMs(long lastFishMs) { this.lastFishMs = lastFishMs; }
    public long lastTeleportMs() { return lastTeleportMs; }
    public void setLastTeleportMs(long lastTeleportMs) { this.lastTeleportMs = lastTeleportMs; }
    public int violationLevel() { return violationLevel; }
    public void setViolationLevel(int violationLevel) { this.violationLevel = Math.max(0, violationLevel); }
    public Confidence confidence() { return confidence; }
    public void setConfidence(Confidence confidence) { this.confidence = confidence; }
    public String zone() { return zone; }
    public void setZone(String zone) { this.zone = zone == null ? "" : zone; }
    public GameMode gameMode() { return gameMode; }
    public void setGameMode(GameMode gameMode) { this.gameMode = gameMode; }
    public int ping() { return ping; }
    public void setPing(int ping) { this.ping = ping; }
    public double tps() { return tps; }
    public void setTps(double tps) { this.tps = tps; }

    public void addAction(String action) {
        if (action == null) return;
        if (action.equals(lastAction)) actionRepeat++;
        else { lastAction = action; actionRepeat = 1; }
        recentActions.addLast(action);
        while (recentActions.size() > 32) recentActions.removeFirst();
    }

    public int actionRepeat() { return actionRepeat; }
    public String lastAction() { return lastAction; }

    public void addDetection(String id) {
        recentDetections.addLast(id);
        while (recentDetections.size() > 16) recentDetections.removeFirst();
    }

    public Deque<String> recentDetections() { return recentDetections; }
    public Deque<String> recentActions() { return recentActions; }

    public int bumpCategory(Category cat, int amount) {
        int next = categoryVl.getOrDefault(cat, 0) + amount;
        categoryVl.put(cat, next);
        return next;
    }

    public int categoryVl(Category cat) { return categoryVl.getOrDefault(cat, 0); }

    public void decay(int amount) {
        setViolationLevel(violationLevel - amount);
        categoryVl.replaceAll((k, v) -> Math.max(0, v - amount));
        confidence = Confidence.of(violationLevel);
    }

    public int clickTick() {
        long now = System.currentTimeMillis();
        if (now - clickWindowStart > 1000) { clicks = 0; clickWindowStart = now; }
        return ++clicks;
    }

    public int breakTick() {
        long now = System.currentTimeMillis();
        if (now - breakWindowStart > 1000) { breaks = 0; breakWindowStart = now; }
        return ++breaks;
    }
}
