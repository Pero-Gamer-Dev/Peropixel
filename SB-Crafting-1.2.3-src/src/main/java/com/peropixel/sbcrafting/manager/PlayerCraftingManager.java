package com.peropixel.sbcrafting.manager;

import com.peropixel.sbcrafting.SBCrafting;
import com.peropixel.sbcrafting.model.PlayerCraftingProfile;
import org.bukkit.entity.Player;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Handles join/quit lifecycle and auto-unlocks all vanilla recipes on first join.
 */
public class PlayerCraftingManager {

    private final SBCrafting plugin;

    public PlayerCraftingManager(SBCrafting plugin) { this.plugin = plugin; }

    public CompletableFuture<PlayerCraftingProfile> onPlayerJoin(Player player) {
        UUID pid = res(player);
        plugin.getCraftingManager().bindOwner(pid, player.getUniqueId());
        return plugin.getCraftingManager().loadProfile(pid).thenApply(profile -> {
            boolean changed = false;
            for (String id : plugin.getRecipeRegistry().getAutoUnlockIds()) {
                if (!profile.hasUnlocked(id)) { profile.unlock(id); changed = true; }
            }
            if (changed) plugin.getRepository().saveProfile(profile);
            return profile;
        });
    }

    public void onPlayerQuit(Player player) {
        plugin.getCraftingManager().unloadProfile(res(player));
    }

    private UUID res(Player p) {
        try { var api = org.bukkit.Bukkit.getServicesManager().load(com.peropixel.sbprofiles.api.ProfilesAPI.class); if (api != null) { UUID v = api.getActiveVirtualUuid(p.getUniqueId()); if (v != null) return v; } } catch (Exception ignored) {}
        return p.getUniqueId();
    }
}
