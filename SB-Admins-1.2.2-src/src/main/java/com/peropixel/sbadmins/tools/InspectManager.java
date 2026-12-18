package com.peropixel.sbadmins.tools;

import com.peropixel.sbadmins.SBAdmins;
import com.peropixel.sbadmins.util.Text;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;

public final class InspectManager {
    private final SBAdmins plugin;

    public InspectManager(SBAdmins plugin) { this.plugin = plugin; }

    public void invsee(Player staff, Player target) {
        staff.openInventory(target.getInventory());
        staff.sendMessage(plugin.prefix() + Text.color("&7Opened inventory of &f" + target.getName()));
        plugin.audit().log(staff, "INVSEE", target.getName(), "", "");
    }

    public void endersee(Player staff, Player target) {
        Inventory ender = target.getEnderChest();
        staff.openInventory(ender);
        staff.sendMessage(plugin.prefix() + Text.color("&7Opened ender chest of &f" + target.getName()));
        plugin.audit().log(staff, "ENDERSEE", target.getName(), "", "");
    }
}
