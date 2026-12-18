package com.peropixel.sbenchanting.session;

import com.peropixel.sbenchanting.model.EnchantDefinition;
import com.peropixel.sbenchanting.model.ItemEnchantData;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import java.util.*;

/** Temporary per-player enchanting context. Created when a player opens the Enchanting Table. */
public class EnchantingSession {

    private final UUID sessionId = UUID.randomUUID();
    private final Player player;
    private ItemStack targetItem;
    private EnchantDefinition selectedEnchant;
    private boolean overEnchantMode;
    private double computedSuccessChance;
    private ItemEnchantData currentEnchants;
    private final long createdAt = System.currentTimeMillis();

    public EnchantingSession(Player player, ItemStack item) {
        this.player      = player;
        this.targetItem  = item;
        this.currentEnchants = ItemEnchantData.fromItemStack(item, player.getServer().getPluginManager().getPlugin("SB-Enchanting"));
    }

    public UUID getSessionId()              { return sessionId; }
    public Player getPlayer()               { return player; }
    public ItemStack getTargetItem()        { return targetItem; }
    public void setTargetItem(ItemStack i)  { targetItem = i; }
    public EnchantDefinition getSelectedEnchant() { return selectedEnchant; }
    public void setSelectedEnchant(EnchantDefinition e){ selectedEnchant = e; }
    public boolean isOverEnchantMode()      { return overEnchantMode; }
    public void setOverEnchantMode(boolean b){ overEnchantMode = b; }
    public double getComputedSuccessChance(){ return computedSuccessChance; }
    public void setComputedSuccessChance(double d){ computedSuccessChance = d; }
    public ItemEnchantData getCurrentEnchants(){ return currentEnchants; }
    public void refreshEnchants(org.bukkit.plugin.Plugin plugin){ currentEnchants = ItemEnchantData.fromItemStack(targetItem, plugin); }
    public long getCreatedAt()              { return createdAt; }
    public boolean isExpired()              { return System.currentTimeMillis() - createdAt > 300_000; } // 5 min
}
