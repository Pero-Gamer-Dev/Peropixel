package com.peropixel.sbcombat.integrations;

import com.peropixel.sbcombat.SBCombat;
import com.peropixel.sbcombat.mobs.MobTier;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.ServicesManager;

import java.lang.reflect.Method;
import java.util.UUID;

/**
 * Reflection-based delegates to sibling SkyBlock plugins.
 * Combat compiles against Paper + SB-DatabaseCore only.
 */
public class CombatIntegrations {

    private final SBCombat plugin;

    public CombatIntegrations(SBCombat plugin) { this.plugin = plugin; }

    public void grantCoins(Player player, double amount, String reason) {
        if (player == null || amount < 0.01) return;
        try {
            Object api = load("com.peropixel.sbeconomy.api.EconomyAPI");
            if (api == null) return;
            Object res = api.getClass().getMethod("deposit", UUID.class, double.class, String.class)
                .invoke(api, player.getUniqueId(), amount, reason);
            if (res instanceof Boolean b && !b) {
                plugin.getLogger().fine("Economy deposit returned false");
            }
        } catch (Exception e) {
            plugin.getLogger().fine("EconomyAPI: " + e.getMessage());
        }
    }

    public void grantCombatSkillXp(Player player, long amount) {
        if (player == null || amount <= 0) return;
        try {
            Object sp = Bukkit.getPluginManager().getPlugin("SB-Skills");
            if (sp == null) return;
            UUID pid = resolveProfileId(player);
            Object mgr = sp.getClass().getMethod("getSkillManager").invoke(sp);
            Class<?> catCl = Class.forName("com.peropixel.sbskills.model.SkillCategory");
            Object combat = Enum.valueOf(catCl.asSubclass(Enum.class), "COMBAT");
            try {
                mgr.getClass().getMethod("grantXp", UUID.class, catCl, long.class).invoke(mgr, pid, combat, amount);
            } catch (NoSuchMethodException ex) {
                mgr.getClass().getMethod("grantXp", Player.class, catCl, long.class).invoke(mgr, player, combat, amount);
            }
        } catch (Exception e) {
            plugin.getLogger().fine("SkillsAPI: " + e.getMessage());
        }
    }

    public void grantCollectionXp(Player player, String categoryName, long amount) {
        if (player == null || amount <= 0) return;
        try {
            Object api = load("com.peropixel.sbcollections.api.CollectionsAPI");
            if (api == null) return;
            Class<?> catCl = Class.forName("com.peropixel.sbcollections.model.CollectionCategory");
            Object cat = Enum.valueOf(catCl.asSubclass(Enum.class), categoryName);
            api.getClass().getMethod("grantXp", Player.class, catCl, long.class)
                .invoke(api, player, cat, amount);
        } catch (Exception e) {
            plugin.getLogger().fine("CollectionsAPI: " + e.getMessage());
        }
    }

    public void trackMobKill(Player player, String mobId, MobTier tier) {
        if (player == null) return;
        try {
            Object api = load("com.peropixel.sbquests.api.QuestsAPI");
            if (api == null) return;
            Class<?> objCl;
            try {
                objCl = Class.forName("com.peropixel.sbquests.model.ObjectiveType");
            } catch (ClassNotFoundException e) {
                return;
            }
            Object killMob = Enum.valueOf(objCl.asSubclass(Enum.class), "KILL_MOB");
            Method track = api.getClass().getMethod("trackProgress", Player.class, objCl, String.class, int.class);
            track.invoke(api, player, killMob, mobId, 1);
            track.invoke(api, player, killMob, "tier_" + tier.name().toLowerCase(), 1);
        } catch (Exception e) {
            plugin.getLogger().fine("QuestsAPI: " + e.getMessage());
        }
    }

    public double[] getPlayerCombatStats(Player player) {
        double[] stats = {0, 0, 0};
        if (player == null) return stats;
        try {
            Object profile = playerStats(player);
            if (profile == null) return stats;
            stats[0] = invokeDouble(profile, "getBonusDamage");
            stats[1] = invokeDouble(profile, "getCritChance");
            stats[2] = invokeDouble(profile, "getCritDamage");
        } catch (Exception e) {
            plugin.getLogger().fine("ItemsAPI stats: " + e.getMessage());
        }
        return stats;
    }

    public double getPlayerDefense(Player player) {
        try {
            Object profile = playerStats(player);
            return profile == null ? 0 : invokeDouble(profile, "getDefense");
        } catch (Exception e) { return 0; }
    }

    public double getPlayerMagicResist(Player player) {
        try {
            Object profile = playerStats(player);
            if (profile == null) return 0;
            try { return invokeDouble(profile, "getMagicResistance"); }
            catch (Exception e) { return invokeDouble(profile, "getMagicResist"); }
        } catch (Exception e) { return 0; }
    }

    public ItemStack createCustomItem(String itemId) {
        try {
            Object ip = Bukkit.getPluginManager().getPlugin("SB-Items");
            if (ip == null) return null;
            Object mgr = ip.getClass().getMethod("getItemManager").invoke(ip);
            Object stack = mgr.getClass().getMethod("createItem", String.class).invoke(mgr, itemId);
            return stack instanceof ItemStack is ? is : null;
        } catch (Exception e) {
            return null;
        }
    }

    public UUID resolveProfileId(Player player) {
        try {
            Object api = load("com.peropixel.sbprofiles.api.ProfilesAPI");
            if (api != null) {
                UUID v = (UUID) api.getClass().getMethod("getActiveVirtualUuid", UUID.class)
                    .invoke(api, player.getUniqueId());
                if (v != null) return v;
            }
        } catch (Exception ignored) {}
        return player.getUniqueId();
    }

    private Object playerStats(Player player) throws Exception {
        Object ip = Bukkit.getPluginManager().getPlugin("SB-Items");
        if (ip == null) return null;
        Object engine = ip.getClass().getMethod("getStatEngine").invoke(ip);
        return engine.getClass().getMethod("getPlayerStats", Player.class).invoke(engine, player);
    }

    private Object load(String className) {
        try {
            Class<?> cl = Class.forName(className);
            ServicesManager sm = Bukkit.getServicesManager();
            Object api = sm.load(cl);
            return api;
        } catch (Exception e) {
            return null;
        }
    }

    @SuppressWarnings("unchecked")
    private static double invokeDouble(Object target, String method) throws Exception {
        Object v = target.getClass().getMethod(method).invoke(target);
        if (v instanceof Number n) return n.doubleValue();
        return 0;
    }
}
