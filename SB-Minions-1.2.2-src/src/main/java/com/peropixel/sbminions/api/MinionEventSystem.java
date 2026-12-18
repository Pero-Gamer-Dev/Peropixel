package com.peropixel.sbminions.api;

import com.peropixel.sbminions.model.MinionInstance;
import com.peropixel.sbminions.model.TaskResult;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

/**
 * All Bukkit events fired by the Minion Engine, usable by any plugin that
 * listens to them without a hard compile dependency on SB-Minions internals.
 */
public final class MinionEventSystem {

    private MinionEventSystem() {}

    public static class MinionPlaceEvent extends Event implements Cancellable {
        private static final HandlerList HANDLERS = new HandlerList();
        private final MinionInstance minion; private boolean cancelled;
        public MinionPlaceEvent(MinionInstance m) { this.minion = m; }
        public MinionInstance getMinion()   { return minion; }
        @Override public boolean isCancelled()          { return cancelled; }
        @Override public void setCancelled(boolean c)   { this.cancelled = c; }
        @Override public @NotNull HandlerList getHandlers() { return HANDLERS; }
        public static HandlerList getHandlerList()      { return HANDLERS; }
    }

    public static class MinionBreakEvent extends Event implements Cancellable {
        private static final HandlerList HANDLERS = new HandlerList();
        private final MinionInstance minion; private boolean cancelled;
        public MinionBreakEvent(MinionInstance m) { this.minion = m; }
        public MinionInstance getMinion()   { return minion; }
        @Override public boolean isCancelled()          { return cancelled; }
        @Override public void setCancelled(boolean c)   { this.cancelled = c; }
        @Override public @NotNull HandlerList getHandlers() { return HANDLERS; }
        public static HandlerList getHandlerList()      { return HANDLERS; }
    }

    public static class MinionProduceEvent extends Event {
        private static final HandlerList HANDLERS = new HandlerList();
        private final MinionInstance minion; private final TaskResult result;
        public MinionProduceEvent(MinionInstance m, TaskResult r) { this.minion = m; this.result = r; }
        public MinionInstance getMinion()   { return minion; }
        public TaskResult getResult()       { return result; }
        @Override public @NotNull HandlerList getHandlers() { return HANDLERS; }
        public static HandlerList getHandlerList()      { return HANDLERS; }
    }

    public static class MinionLevelUpEvent extends Event {
        private static final HandlerList HANDLERS = new HandlerList();
        private final MinionInstance minion; private final int newLevel;
        public MinionLevelUpEvent(MinionInstance m, int l) { this.minion = m; this.newLevel = l; }
        public MinionInstance getMinion() { return minion; }
        public int getNewLevel()          { return newLevel; }
        @Override public @NotNull HandlerList getHandlers() { return HANDLERS; }
        public static HandlerList getHandlerList()      { return HANDLERS; }
    }

    public static class MinionEnergyEmptyEvent extends Event {
        private static final HandlerList HANDLERS = new HandlerList();
        private final MinionInstance minion;
        public MinionEnergyEmptyEvent(MinionInstance m) { this.minion = m; }
        public MinionInstance getMinion() { return minion; }
        @Override public @NotNull HandlerList getHandlers() { return HANDLERS; }
        public static HandlerList getHandlerList()      { return HANDLERS; }
    }

    public static class MinionStorageFullEvent extends Event {
        private static final HandlerList HANDLERS = new HandlerList();
        private final MinionInstance minion;
        public MinionStorageFullEvent(MinionInstance m) { this.minion = m; }
        public MinionInstance getMinion() { return minion; }
        @Override public @NotNull HandlerList getHandlers() { return HANDLERS; }
        public static HandlerList getHandlerList()      { return HANDLERS; }
    }
}
