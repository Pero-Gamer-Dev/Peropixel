package com.peropixel.sbcrafting.api;
import com.peropixel.sbcrafting.model.*;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import java.util.Optional;
import java.util.UUID;
public interface CraftingAPI {
    boolean unlockRecipe(Player player, String recipeId);
    void forceUnlock(UUID profileId, String recipeId);
    CraftResult craftItem(Player player, String recipeId);
    boolean queueCrafting(Player player, String recipeId, int amount);
    CraftingStation placeStation(UUID ownerUuid, StationType type, Location location);
    void removeStation(String locationKey);
    Optional<CraftingStation> getStationAt(Location location);
    boolean upgradeStation(String locationKey);
    void setAutoCraft(UUID profileId, boolean enabled);
    /** Register a recipe programmatically (used by SB-Items, SB-Enchanting, etc.) */
    void registerRecipe(CraftingRecipe recipe);
}
