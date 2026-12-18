package com.peropixel.sbadmins.api;

import java.util.UUID;

public interface StaffRankAPI {
    String getRank(UUID uuid);
    boolean setRank(UUID uuid, String rankId);
    boolean removeRank(UUID uuid);
    boolean promote(UUID uuid);
    boolean demote(UUID uuid);
    int getWeight(UUID uuid);
    String getPrefix(UUID uuid);
    String getSuffix(UUID uuid);
    String getNameColor(UUID uuid);
    String getChatColor(UUID uuid);
    String getTabPrefix(UUID uuid);
    String getTabSuffix(UUID uuid);
}
