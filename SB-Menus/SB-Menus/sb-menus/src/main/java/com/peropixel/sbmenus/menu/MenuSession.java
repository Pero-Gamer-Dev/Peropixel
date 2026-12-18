package com.peropixel.sbmenus.menu;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.UUID;

public final class MenuSession {
    private final UUID playerId;
    private String currentMenu;
    private final Deque<String> history = new ArrayDeque<>();
    private final long openedAt = System.currentTimeMillis();

    public MenuSession(UUID playerId) { this.playerId = playerId; }

    public UUID getPlayerId() { return playerId; }
    public String getCurrentMenu() { return currentMenu; }
    public long getOpenedAt() { return openedAt; }

    public void push(String menuId) {
        if (currentMenu != null && !currentMenu.equals(menuId)) history.push(currentMenu);
        currentMenu = menuId;
    }

    public String pop() {
        currentMenu = history.isEmpty() ? null : history.pop();
        return currentMenu;
    }

    public void clear() {
        history.clear();
        currentMenu = null;
    }
}
