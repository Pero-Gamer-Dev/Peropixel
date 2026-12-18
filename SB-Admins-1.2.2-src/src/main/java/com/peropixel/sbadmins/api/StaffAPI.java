package com.peropixel.sbadmins.api;

import org.bukkit.command.CommandSender;

import java.util.UUID;

public interface StaffAPI {
    boolean isStaff(UUID uuid);
    String getStaffRank(UUID uuid);
    int getStaffLevel(UUID uuid);
    boolean canModerate(UUID executor, UUID target);
    boolean canExecute(UUID uuid, String permission);
    boolean grantRank(UUID uuid, String rankId);
    boolean removeRank(UUID uuid);
    boolean promote(UUID uuid);
    boolean demote(UUID uuid);
    boolean canManage(CommandSender executor, UUID target);
}
