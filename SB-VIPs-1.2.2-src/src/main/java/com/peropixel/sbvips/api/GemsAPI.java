package com.peropixel.sbvips.api;

import java.util.List;
import java.util.UUID;

public interface GemsAPI {
    long getGems(UUID uuid);
    boolean hasGems(UUID uuid, long amount);
    boolean canAfford(UUID uuid, long amount);
    boolean addGems(UUID uuid, long amount, String type, String source, UUID staff, String reference);
    boolean removeGems(UUID uuid, long amount, String type, String source, UUID staff, String reference);
    boolean setGems(UUID uuid, long amount, UUID staff, String reason);
    List<String> getTransactions(UUID uuid, int limit);
}
