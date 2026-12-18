package com.peropixel.sbadmins.api;

import net.kyori.adventure.text.Component;

import java.util.UUID;

public interface ChatAPI {
    String getFormat(UUID uuid);
    String getPrefix(UUID uuid);
    String getSuffix(UUID uuid);
    Component formatMessage(UUID uuid, String message);
}
