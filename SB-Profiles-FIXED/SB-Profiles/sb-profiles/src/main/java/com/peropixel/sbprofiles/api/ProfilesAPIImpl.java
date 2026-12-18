package com.peropixel.sbprofiles.api;

import com.peropixel.sbprofiles.manager.ProfileManager;
import com.peropixel.sbprofiles.model.PlayerProfileState;
import com.peropixel.sbprofiles.model.Profile;

import java.util.UUID;

/**
 * Default implementation of {@link ProfilesAPI}, registered with Bukkit's
 * ServicesManager by {@code SBProfiles#onEnable}.
 */
public class ProfilesAPIImpl implements ProfilesAPI {

    private final ProfileManager profileManager;

    public ProfilesAPIImpl(ProfileManager profileManager) {
        this.profileManager = profileManager;
    }

    @Override
    public UUID getActiveVirtualUuid(UUID realUuid) {
        return profileManager.getActiveVirtualUuid(realUuid);
    }

    @Override
    public boolean hasActiveProfile(UUID realUuid) {
        return profileManager.hasState(realUuid);
    }

    @Override
    public int getActiveProfileNumber(UUID realUuid) {
        PlayerProfileState state = profileManager.getState(realUuid);
        if (state == null) return -1;
        Profile active = state.getActiveProfile();
        return active != null ? active.getDisplayNumber() : -1;
    }

    @Override
    public String getActiveProfileName(UUID realUuid) {
        PlayerProfileState state = profileManager.getState(realUuid);
        if (state == null) return null;
        Profile active = state.getActiveProfile();
        return active != null ? active.getName() : null;
    }
}
