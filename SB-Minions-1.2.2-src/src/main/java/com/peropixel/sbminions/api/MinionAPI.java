package com.peropixel.sbminions.api;

import com.peropixel.sbminions.model.BehaviorMode;
import com.peropixel.sbminions.model.MinionInstance;
import com.peropixel.sbminions.model.MinionType;
import com.peropixel.sbminions.model.MinionUpgradeModule;
import org.bukkit.Location;

import java.util.Collection;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Public API for SB-Minions. Registered in Bukkit's ServicesManager.
 *
 * <pre>{@code
 * MinionAPI api = Bukkit.getServicesManager().load(MinionAPI.class);
 * }</pre>
 */
public interface MinionAPI {

    Collection<MinionInstance> getMinionsByOwner(UUID ownerUuid);
    Collection<MinionInstance> getMinionsByIsland(UUID islandOwnerUuid);
    Optional<MinionInstance>   getMinionAt(Location location);
    Optional<MinionInstance>   getMinionById(String minionId);

    boolean isAtMinionLimit(UUID ownerUuid);
    int     getMinionCount(UUID ownerUuid);
    int     getMinionLimit(UUID ownerUuid);

    CompletableFuture<Optional<MinionInstance>> createMinion(UUID ownerUuid, UUID islandOwnerUuid,
                                                              MinionType type, Location location);
    CompletableFuture<Boolean> removeMinion(String minionId);
    CompletableFuture<Boolean> upgradeTier(String minionId);

    boolean                    installModule(String minionId, MinionUpgradeModule module);
    CompletableFuture<Boolean> unlockModuleSlot(String minionId);

    void setBehaviorMode(String minionId, BehaviorMode mode);
    int  addEnergy(String minionId, int amount);

    boolean isReady();
}
