package com.peropixel.sbhub.api;

import com.peropixel.sbhub.model.bazaar.BazaarProduct;
import com.peropixel.sbhub.model.npc.NpcDefinition;
import com.peropixel.sbhub.model.npc.NpcType;
import com.peropixel.sbhub.model.shop.Shop;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.Collection;
import java.util.Optional;

/** Public API registered in Bukkit ServicesManager. */
public interface HubAPI {
    void openBazaar(Player player);
    void openShop(Player player, String shopId);
    void startDialogue(Player player, String dialogueId);
    Optional<BazaarProduct> getBazaarProduct(String productId);
    Collection<BazaarProduct> getAllBazaarProducts();
    Optional<Shop> getShop(String shopId);
    NpcDefinition createNpc(String id, NpcType type, Location loc, String displayName);
    void deleteNpc(String id);
    Optional<NpcDefinition> getNpc(String id);
    Collection<NpcDefinition> getAllNpcs();
}
