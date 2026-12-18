package com.peropixel.sbenchanting.api;
import com.peropixel.sbenchanting.model.*;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import java.util.Optional;
public interface EnchantingAPI {
    EnchantOutcome applyEnchant(Player player, ItemStack item, String enchantId);
    EnchantOutcome applyEnchant(Player player, ItemStack item, String enchantId, boolean overEnchant);
    void removeEnchant(ItemStack item, String enchantId);
    ItemEnchantData getEnchants(ItemStack item);
    double calculateSuccess(Player player, String enchantId, ItemStack item);
    Optional<EnchantDefinition> getEnchant(String enchantId);
}
