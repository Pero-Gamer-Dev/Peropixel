package com.peropixel.sbhub.util;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.lang.reflect.Method;
import java.util.UUID;

/**
 * Soft-bridges to sibling SkyBlock plugins.
 * All calls go through reflection so SB-Hub compiles with only Paper + SB-DatabaseCore
 * and never crashes if Economy / Items / Collections / Profiles / Quests are missing.
 */
public final class Integrations {

    private Integrations() {}

    // ------------------------------------------------------------------
    // Economy
    // ------------------------------------------------------------------

    public static boolean withdraw(UUID uuid, double amount, String reason) {
        Object api = service("com.peropixel.sbeconomy.api.EconomyAPI");
        if (api == null) return false;
        Object result = invoke(api, "withdraw",
            new Class<?>[]{UUID.class, double.class, String.class},
            uuid, amount, reason);
        return isOk(result);
    }

    public static boolean deposit(UUID uuid, double amount, String reason) {
        Object api = service("com.peropixel.sbeconomy.api.EconomyAPI");
        if (api == null) return false;
        Object result = invoke(api, "deposit",
            new Class<?>[]{UUID.class, double.class, String.class},
            uuid, amount, reason);
        return isOk(result);
    }

    public static boolean economyAvailable() {
        return service("com.peropixel.sbeconomy.api.EconomyAPI") != null;
    }

    // ------------------------------------------------------------------
    // Items
    // ------------------------------------------------------------------

    public static boolean giveCustomItem(Player player, String itemId) {
        Plugin items = Bukkit.getPluginManager().getPlugin("SB-Items");
        if (items == null) return false;
        try {
            Object manager = items.getClass().getMethod("getItemManager").invoke(items);
            if (manager == null) return false;
            manager.getClass().getMethod("giveItem", Player.class, String.class).invoke(manager, player, itemId);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    // ------------------------------------------------------------------
    // Collections
    // ------------------------------------------------------------------

    public static int getCollectionTier(UUID profileId, String categoryName) {
        Object api = service("com.peropixel.sbcollections.api.CollectionsAPI");
        if (api == null) return Integer.MAX_VALUE; // no collections plugin = no lock
        try {
            Class<?> catCl = Class.forName("com.peropixel.sbcollections.model.CollectionCategory");
            @SuppressWarnings({"unchecked", "rawtypes"})
            Object cat = Enum.valueOf((Class<Enum>) catCl, categoryName);
            Object tier = invoke(api, "getTier", new Class<?>[]{UUID.class, catCl}, profileId, cat);
            return tier instanceof Number n ? n.intValue() : 0;
        } catch (Exception e) {
            return Integer.MAX_VALUE;
        }
    }

    // ------------------------------------------------------------------
    // Profiles
    // ------------------------------------------------------------------

    public static UUID resolveProfileId(UUID realUuid) {
        Object api = service("com.peropixel.sbprofiles.api.ProfilesAPI");
        if (api == null) return realUuid;
        Object v = invoke(api, "getActiveVirtualUuid", new Class<?>[]{UUID.class}, realUuid);
        return v instanceof UUID u ? u : realUuid;
    }

    public static UUID resolveProfileId(Player player) {
        return resolveProfileId(player.getUniqueId());
    }

    // ------------------------------------------------------------------
    // Quests
    // ------------------------------------------------------------------

    public static void startQuest(Player player, String questId) {
        Object api = service("com.peropixel.sbquests.api.QuestsAPI");
        if (api == null) return;
        invoke(api, "startQuest", new Class<?>[]{Player.class, String.class}, player, questId);
    }

    public static boolean hasCompletedQuest(Player player, String questId) {
        Object api = service("com.peropixel.sbquests.api.QuestsAPI");
        if (api == null) return true;
        Object v = invoke(api, "hasCompleted", new Class<?>[]{Player.class, String.class}, player, questId);
        return v instanceof Boolean b ? b : true;
    }

    // ------------------------------------------------------------------
    // Internals
    // ------------------------------------------------------------------

    private static Object service(String className) {
        try {
            Class<?> cl = Class.forName(className);
            return Bukkit.getServicesManager().load(cl);
        } catch (Throwable t) {
            return null;
        }
    }

    private static Object invoke(Object target, String method, Class<?>[] types, Object... args) {
        try {
            Method m = target.getClass().getMethod(method, types);
            return m.invoke(target, args);
        } catch (Exception e) {
            return null;
        }
    }

    private static boolean isOk(Object result) {
        if (result == null) return false;
        if (result instanceof Boolean b) return b;
        try {
            Object ok = result.getClass().getMethod("isSuccess").invoke(result);
            if (ok instanceof Boolean b) return b;
        } catch (Exception ignored) {}
        return true;
    }
}
