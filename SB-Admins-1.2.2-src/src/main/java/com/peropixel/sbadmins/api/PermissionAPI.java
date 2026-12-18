package com.peropixel.sbadmins.api;

import java.util.List;
import java.util.UUID;

public interface PermissionAPI {
    boolean hasPermission(UUID uuid, String permission);
    void addPermission(UUID uuid, String permission);
    void removePermission(UUID uuid, String permission);
    List<String> getPermissions(UUID uuid);
    List<String> getEffectivePermissions(UUID uuid);
    boolean hasTemporaryPermission(UUID uuid, String permission);
    long getPermissionExpiration(UUID uuid, String permission);
}
