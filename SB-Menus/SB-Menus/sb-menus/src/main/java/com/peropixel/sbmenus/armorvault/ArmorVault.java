package com.peropixel.sbmenus.armorvault;

import java.util.UUID;

public final class ArmorVault {
    private final UUID playerId;
    private final ArmorSet[] slots;

    public ArmorVault(UUID playerId, int maxSlots) {
        this.playerId = playerId;
        this.slots = new ArmorSet[Math.max(1, maxSlots)];
        for (int i = 0; i < slots.length; i++) slots[i] = new ArmorSet();
    }

    public UUID getPlayerId() { return playerId; }
    public int size() { return slots.length; }

    public ArmorSet getSlot(int index) {
        if (index < 0 || index >= slots.length) return null;
        return slots[index];
    }

    public void setSlot(int index, ArmorSet set) {
        if (index < 0 || index >= slots.length) return;
        slots[index] = set == null ? new ArmorSet() : set;
    }

    public void clearSlot(int index) {
        if (index < 0 || index >= slots.length) return;
        slots[index] = new ArmorSet();
    }
}
