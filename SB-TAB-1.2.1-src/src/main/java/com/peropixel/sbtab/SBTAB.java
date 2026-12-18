package com.peropixel.sbtab;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.PluginCommand;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.server.ServerListPingEvent;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.scoreboard.Criteria;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.ScoreboardManager;
import org.bukkit.scoreboard.Team;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

/**
 * Lightweight TAB + scoreboard for Peropixel SkyBlock.
 *
 * - Tablist names come from SB-Admins (rank prefix, name colour, nick, vanish).
 * - The tablist is sorted by rank weight (highest rank first).
 * - Header / footer and a sidebar scoreboard are driven by config.yml.
 * - %maxplayers% shows the configured "max-players" value (default 100).
 */
public final class SBTAB extends JavaPlugin implements Listener, CommandExecutor {

    private static final int CONFIG_VERSION = 2;
    private static final LegacyComponentSerializer LEGACY = LegacyComponentSerializer.legacySection();
    private static final String BOARD_PATH = "scoreboard.scoreboards.peropixel-skyblock";

    private final Set<UUID> hiddenScoreboard = ConcurrentHashMap.newKeySet();
    private final Set<UUID> toggledOnce = ConcurrentHashMap.newKeySet();
    private final Map<UUID, Board> boards = new HashMap<>();
    private final Map<UUID, Component> lastTabName = new HashMap<>();
    private final Map<UUID, String> lastHeaderFooter = new HashMap<>();

    private BukkitTask refreshTask;
    private int maxPlayers = 100;
    private boolean errorLogged;
    private Class<?> economyApiClass;

    /** Per-player sidebar state so lines are only rewritten when they change. */
    private static final class Board {
        final Scoreboard scoreboard;
        final Objective objective;
        List<String> entries = new ArrayList<>();
        String title = "";
        boolean visible;

        Board(Scoreboard scoreboard, Objective objective) {
            this.scoreboard = scoreboard;
            this.objective = objective;
        }
    }

    // ------------------------------------------------------------------ lifecycle

    @Override
    public void onEnable() {
        saveDefaultConfig();
        migrateConfig();
        loadSettings();
        Bukkit.getPluginManager().registerEvents(this, this);
        PluginCommand cmd = getCommand("sb");
        if (cmd != null) cmd.setExecutor(this);
        startTask();
        getLogger().info("SB-TAB enabled (max players shown: " + maxPlayers + ").");
    }

    @Override
    public void onDisable() {
        if (refreshTask != null) refreshTask.cancel();
        ScoreboardManager mgr = Bukkit.getScoreboardManager();
        for (Player p : Bukkit.getOnlinePlayers()) {
            p.setPlayerListHeader(null);
            p.setPlayerListFooter(null);
            p.playerListName(null);
            if (mgr != null) p.setScoreboard(mgr.getMainScoreboard());
        }
        boards.clear();
        lastTabName.clear();
        lastHeaderFooter.clear();
    }

    private void startTask() {
        if (refreshTask != null) refreshTask.cancel();
        long period = Math.max(5L, getConfig().getLong("refresh-ticks", 20L));
        refreshTask = Bukkit.getScheduler().runTaskTimer(this, this::refreshAll, 20L, period);
    }

    private void loadSettings() {
        maxPlayers = Math.max(1, getConfig().getInt("max-players", 100));
        applyServerMaxPlayers();
    }

    /**
     * Tries to raise the real player cap at runtime. Not every server build allows it,
     * so this is best-effort; the tablist, scoreboard and server list always show the configured value.
     */
    private void applyServerMaxPlayers() {
        if (!getConfig().getBoolean("apply-max-players-to-server", true)) return;
        if (Bukkit.getMaxPlayers() == maxPlayers) return;
        try {
            Method m = Bukkit.getServer().getClass().getMethod("setMaxPlayers", int.class);
            m.invoke(Bukkit.getServer(), maxPlayers);
            getLogger().info("Server player cap set to " + maxPlayers + ".");
        } catch (NoSuchMethodException e) {
            getLogger().info("This server build cannot change its player cap at runtime. "
                + "Set max-players=" + maxPlayers + " in server.properties for a real cap "
                + "(the tablist and scoreboard already show " + maxPlayers + ").");
        } catch (Exception e) {
            getLogger().warning("Could not set the server player cap: " + e.getMessage());
        }
    }

    /**
     * Upgrades an older config.yml in place: /spawn -> /skills on the scoreboard and
     * the new max-players / sort-by-rank settings. The old file is backed up first.
     */
    private void migrateConfig() {
        FileConfiguration cfg = getConfig();
        int version = cfg.getInt("sbtab-config-version", 0);
        if (version >= CONFIG_VERSION) return;

        File file = new File(getDataFolder(), "config.yml");
        try {
            File backup = new File(getDataFolder(), "config.old-v" + version + "-" + System.currentTimeMillis() + ".yml");
            Files.copy(file.toPath(), backup.toPath(), StandardCopyOption.REPLACE_EXISTING);
            getLogger().info("Backed up old config to " + backup.getName());
        } catch (IOException e) {
            getLogger().warning("Could not back up config.yml: " + e.getMessage());
        }

        int fixed = 0;
        fixed += replaceInList(cfg, BOARD_PATH + ".lines", "/spawn", "/skills");
        fixed += replaceInList(cfg, "header-footer.designs.default.header", "/spawn", "/skills");
        fixed += replaceInList(cfg, "header-footer.designs.default.footer", "/spawn", "/skills");

        if (!cfg.isSet("max-players")) cfg.set("max-players", 100);
        if (!cfg.isSet("apply-max-players-to-server")) cfg.set("apply-max-players-to-server", true);
        if (!cfg.isSet("apply-max-players-to-server-list")) cfg.set("apply-max-players-to-server-list", true);
        if (!cfg.isSet("sort-by-rank")) cfg.set("sort-by-rank", true);
        if (!cfg.isSet("refresh-ticks")) cfg.set("refresh-ticks", 20);
        cfg.set("sbtab-config-version", CONFIG_VERSION);
        saveConfig();
        getLogger().info("Upgraded config.yml to SB-TAB config version " + CONFIG_VERSION
            + " (" + fixed + " scoreboard line(s) changed to /skills, max-players = 100).");
    }

    private static int replaceInList(FileConfiguration cfg, String path, String from, String to) {
        if (!cfg.isSet(path)) return 0;
        List<String> in = cfg.getStringList(path);
        List<String> out = new ArrayList<>(in.size());
        int changed = 0;
        for (String line : in) {
            if (line != null && line.contains(from)) {
                out.add(line.replace(from, to));
                changed++;
            } else {
                out.add(line);
            }
        }
        if (changed > 0) cfg.set(path, out);
        return changed;
    }

    // ------------------------------------------------------------------ events

    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        Player player = e.getPlayer();
        UUID id = player.getUniqueId();
        if (!toggledOnce.contains(id) && getConfig().getBoolean("scoreboard.hidden-by-default", false)) {
            hiddenScoreboard.add(id);
        }
        Bukkit.getScheduler().runTaskLater(this, () -> {
            if (player.isOnline()) safeApply(player);
        }, 10L);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        UUID id = e.getPlayer().getUniqueId();
        boards.remove(id);
        lastTabName.remove(id);
        lastHeaderFooter.remove(id);
    }

    @EventHandler
    public void onPing(ServerListPingEvent e) {
        if (getConfig().getBoolean("apply-max-players-to-server-list", true)) {
            e.setMaxPlayers(maxPlayers);
        }
    }

    // ------------------------------------------------------------------ command

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length > 0 && args[0].equalsIgnoreCase("reload")) {
            if (!sender.hasPermission("sbtab.admin")) {
                sender.sendMessage("§cNo permission.");
                return true;
            }
            reloadConfig();
            loadSettings();
            startTask();
            lastTabName.clear();
            lastHeaderFooter.clear();
            for (Board b : boards.values()) b.entries = new ArrayList<>();
            refreshAll();
            sender.sendMessage("§aSB-TAB reloaded.");
            return true;
        }
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Players only.");
            return true;
        }
        UUID id = player.getUniqueId();
        toggledOnce.add(id);
        if (hiddenScoreboard.remove(id)) {
            safeApply(player);
            player.sendMessage("§aScoreboard enabled.");
        } else {
            hiddenScoreboard.add(id);
            safeApply(player);
            player.sendMessage("§cScoreboard disabled.");
        }
        return true;
    }

    // ------------------------------------------------------------------ refresh

    private void refreshAll() {
        for (Player p : Bukkit.getOnlinePlayers()) safeApply(p);
    }

    private void safeApply(Player player) {
        try {
            apply(player);
        } catch (Throwable t) {
            if (!errorLogged) {
                errorLogged = true;
                getLogger().log(Level.WARNING, "SB-TAB update failed (further errors are suppressed)", t);
            }
        }
    }

    private void apply(Player player) {
        applyHeaderFooter(player);
        applyTabName(player);
        applyScoreboard(player);
    }

    private void applyHeaderFooter(Player player) {
        if (!getConfig().getBoolean("header-footer.enabled", true)) return;
        ConfigurationSection design = getConfig().getConfigurationSection("header-footer.designs.default");
        if (design == null) return;
        String header = joinLines(design.getStringList("header"), player);
        String footer = joinLines(design.getStringList("footer"), player);
        String key = header + '\u0000' + footer;
        if (key.equals(lastHeaderFooter.get(player.getUniqueId()))) return;
        lastHeaderFooter.put(player.getUniqueId(), key);
        player.sendPlayerListHeaderAndFooter(LEGACY.deserialize(header), LEGACY.deserialize(footer));
    }

    private void applyTabName(Player player) {
        if (!getConfig().getBoolean("tablist-name-formatting.enabled", true)) return;
        Component name = Admins.tabName(player);
        if (name == null) name = LEGACY.deserialize("§f" + player.getName());
        UUID id = player.getUniqueId();
        if (name.equals(lastTabName.get(id))) return;
        lastTabName.put(id, name);
        player.playerListName(name);
    }

    private void applyScoreboard(Player player) {
        if (!getConfig().getBoolean("scoreboard.enabled", true)) return;
        ConfigurationSection cfg = getConfig().getConfigurationSection(BOARD_PATH);
        if (cfg == null) return;
        ScoreboardManager mgr = Bukkit.getScoreboardManager();
        if (mgr == null) return;

        UUID id = player.getUniqueId();
        Board board = boards.get(id);
        if (board == null) {
            Scoreboard sb = mgr.getNewScoreboard();
            Objective obj = sb.registerNewObjective("sbtab", Criteria.DUMMY, Component.text("PEROPIXEL"));
            board = new Board(sb, obj);
            boards.put(id, board);
        }
        if (player.getScoreboard() != board.scoreboard) player.setScoreboard(board.scoreboard);

        syncTeams(board.scoreboard);

        boolean show = !hiddenScoreboard.contains(id);
        if (!show) {
            if (board.visible) {
                board.objective.setDisplaySlot(null);
                board.visible = false;
            }
            return;
        }
        if (!board.visible) {
            board.objective.setDisplaySlot(DisplaySlot.SIDEBAR);
            board.visible = true;
        }

        String title = colorize(cfg.getString("title", "&6PEROPIXEL"), player);
        if (!title.equals(board.title)) {
            board.objective.displayName(LEGACY.deserialize(title));
            board.title = title;
        }

        List<String> lines = cfg.getStringList("lines");
        List<String> entries = new ArrayList<>(lines.size());
        Set<String> used = new HashSet<>();
        for (String line : lines) entries.add(uniqueEntry(colorize(line, player), used));
        if (entries.equals(board.entries)) return;

        for (String old : board.entries) {
            if (!entries.contains(old)) board.scoreboard.resetScores(old);
        }
        int score = entries.size();
        for (String entry : entries) board.objective.getScore(entry).setScore(score--);
        board.entries = entries;
    }

    /** Puts every online player into a team named after their rank weight so the tablist sorts by rank. */
    private void syncTeams(Scoreboard sb) {
        if (!getConfig().getBoolean("sort-by-rank", true)) return;
        Set<String> online = new HashSet<>();
        for (Player p : Bukkit.getOnlinePlayers()) {
            String teamName = teamNameFor(p);
            String entry = p.getName();
            online.add(entry);
            Team current = sb.getEntryTeam(entry);
            if (current != null && current.getName().equals(teamName)) continue;
            if (current != null) current.removeEntry(entry);
            Team team = sb.getTeam(teamName);
            if (team == null) team = sb.registerNewTeam(teamName);
            team.addEntry(entry);
        }
        for (Team team : new ArrayList<>(sb.getTeams())) {
            for (String entry : new ArrayList<>(team.getEntries())) {
                if (!online.contains(entry)) team.removeEntry(entry);
            }
            if (team.getSize() == 0) team.unregister();
        }
    }

    private static String teamNameFor(Player player) {
        Admins.RankInfo info = Admins.rank(player);
        int weight = info == null ? 0 : info.weight();
        String id = info == null || info.id() == null ? "none" : info.id();
        if (id.length() > 11) id = id.substring(0, 11);
        int order = Math.max(0, Math.min(9999, 9999 - weight));
        return String.format(Locale.ROOT, "%04d_%s", order, id);
    }

    // ------------------------------------------------------------------ text helpers

    private String joinLines(List<String> lines, Player player) {
        if (lines == null || lines.isEmpty()) return "";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < lines.size(); i++) {
            if (i > 0) sb.append('\n');
            sb.append(colorize(lines.get(i), player));
        }
        return sb.toString();
    }

    private static String uniqueEntry(String line, Set<String> used) {
        String base = line.length() > 40 ? line.substring(0, 40) : line;
        if (base.endsWith("§")) base = base.substring(0, base.length() - 1);
        String candidate = base;
        int i = 0;
        while (candidate.isEmpty() || used.contains(candidate)) {
            candidate = base + "§" + Integer.toHexString(i % 16);
            if (i >= 16) candidate = candidate + "§r";
            i++;
        }
        used.add(candidate);
        return candidate;
    }

    private String colorize(String input, Player player) {
        if (input == null) return "";
        String out = input;
        if (out.contains("%online%")) out = out.replace("%online%", String.valueOf(visibleOnline()));
        if (out.contains("%maxplayers%")) out = out.replace("%maxplayers%", String.valueOf(maxPlayers));
        if (out.contains("%player%")) out = out.replace("%player%", player.getName());
        if (out.contains("%ping%")) out = out.replace("%ping%", String.valueOf(player.getPing()));
        if (out.contains("%rank%")) out = out.replace("%rank%", Admins.rankDisplay(player));
        if (out.contains("%prefix%")) out = out.replace("%prefix%", Admins.prefix(player));
        if (out.contains("%sbeconomy_balance%")) out = out.replace("%sbeconomy_balance%", balance(player));
        // Tutorial placeholders
        if (out.contains("%sbtab_tutorial_")) out = replaceTutorial(out, player);
        // Time & Zone
        if (out.contains("%sbtab_time%")) out = out.replace("%sbtab_time%", worldTime(player));
        if (out.contains("%sbtab_zone%")) out = out.replace("%sbtab_zone%", zoneName(player));
        return out.replace('&', '§');
    }

    private String worldTime(Player player) {
        long time = player.getWorld().getTime();
        int hours = (int) ((time / 1000 + 6) % 24);
        int minutes = (int) ((time % 1000) * 60 / 1000);
        return String.format("%02d:%02d", hours, minutes);
    }

    private String zoneName(Player player) {
        try {
            Class<?> apiClass = Class.forName("com.peropixel.sbzones.api.ZonesAPI");
            var reg = Bukkit.getServicesManager().getRegistration(apiClass);
            if (reg == null) return "Wilderness";
            Object api = reg.getProvider();
            Object opt = api.getClass().getMethod("getPrimaryZone", org.bukkit.Location.class)
                    .invoke(api, player.getLocation());
            if (opt instanceof java.util.Optional<?> o && o.isPresent()) {
                Object zone = o.get();
                Object name = zone.getClass().getMethod("getDisplayName").invoke(zone);
                return name != null ? name.toString() : "Unknown";
            }
        } catch (Exception ignored) {}
        return "Wilderness";
    }

    private String replaceTutorial(String input, Player player) {
        TutorialInfo info = Tutorial.forPlayer(player);
        String out = input;
        out = out.replace("%sbtab_tutorial_current%", info.currentName);
        out = out.replace("%sbtab_tutorial_progress%", info.progressText);
        out = out.replace("%sbtab_tutorial_completed%", String.valueOf(info.completed));
        out = out.replace("%sbtab_tutorial_total%", String.valueOf(info.total));
        out = out.replace("%sbtab_tutorial_next_quest%", info.nextName);
        out = out.replace("%sbtab_tutorial_progress_bar%", info.bar);
        out = out.replace("%sbtab_tutorial_percentage%", info.percent + "%");
        out = out.replace("%sbtab_tutorial_status%", info.status);
        return out;
    }

    private static final class TutorialInfo {
        String currentName = "None";
        String progressText = "0/1";
        int completed = 0;
        int total = 10;
        String nextName = "—";
        String bar = "░░░░░░░░░░";
        int percent = 0;
        String status = "Not started";
    }

    private static final class Tutorial {
        private Tutorial() {}

        static TutorialInfo forPlayer(Player player) {
            TutorialInfo info = new TutorialInfo();
            try {
                Class<?> apiClass = Class.forName("com.peropixel.sbquests.api.QuestsAPI");
                var reg = Bukkit.getServicesManager().getRegistration(apiClass);
                if (reg == null) return info;
                Object api = reg.getProvider();
                // Get active quests
                Object active = api.getClass().getMethod("getActive", Player.class).invoke(api, player);
                if (active instanceof List<?> list && !list.isEmpty()) {
                    Object pq = list.get(0);
                    Object quest = pq.getClass().getMethod("getQuest").invoke(pq);
                    info.currentName = String.valueOf(quest.getClass().getMethod("getName").invoke(quest));
                    Object objs = pq.getClass().getMethod("getObjectives").invoke(pq);
                    if (objs instanceof List<?> olist && !olist.isEmpty()) {
                        Object obj = olist.get(0);
                        long cur = ((Number) obj.getClass().getMethod("getProgress").invoke(obj)).longValue();
                        long req = ((Number) obj.getClass().getMethod("getRequired").invoke(obj)).longValue();
                        info.progressText = cur + "/" + req;
                        info.percent = req > 0 ? (int) (cur * 100 / req) : 0;
                        info.bar = bar(info.percent);
                    }
                }
                // Count completed tutorials (hardcoded IDs for simplicity)
                String[] ids = {"welcome_peropixel","woodcutter","first_tools","island_explorer",
                    "getting_started_mining","first_minion","first_fortune","meet_collections",
                    "become_crafter","skyblock_journey"};
                info.total = ids.length;
                int done = 0;
                for (String id : ids) {
                    Object has = api.getClass().getMethod("hasCompleted", Player.class, String.class).invoke(api, player, id);
                    if (Boolean.TRUE.equals(has)) done++;
                }
                info.completed = done;
                info.status = done >= info.total ? "Complete" : (done > 0 ? "In progress" : "Not started");
                info.nextName = info.currentName;
            } catch (Exception ignored) {}
            return info;
        }

        private static String bar(int pct) {
            int filled = Math.min(10, pct / 10);
            return "§a" + "█".repeat(filled) + "§7" + "░".repeat(10 - filled);
        }
    }

    /** Online count that does not leak vanished staff. */
    private int visibleOnline() {
        int n = 0;
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (!Admins.isVanished(p)) n++;
        }
        return n;
    }

    private String balance(Player player) {
        try {
            if (economyApiClass == null) {
                economyApiClass = Class.forName("com.peropixel.sbeconomy.api.EconomyAPI");
            }
            var reg = Bukkit.getServicesManager().getRegistration(economyApiClass);
            if (reg != null) {
                Object api = reg.getProvider();
                Object bal = api.getClass().getMethod("getBalance", UUID.class).invoke(api, player.getUniqueId());
                if (bal instanceof Number n) {
                    double d = n.doubleValue();
                    if (d == Math.floor(d)) return String.format(Locale.US, "%,d", (long) d);
                    return String.format(Locale.US, "%,.2f", d);
                }
                return String.valueOf(bal);
            }
        } catch (Exception ignored) {
            // SB-Economy missing or API changed: fall through to 0
        }
        return "0";
    }

    // ------------------------------------------------------------------ SB-Admins bridge

    /**
     * Talks to SB-Admins by reflection so SB-TAB has no compile-time dependency on it.
     * Every call degrades to "no data" if SB-Admins is missing or older.
     */
    private static final class Admins {
        private Admins() {}

        record RankInfo(String id, int weight, String display) {}

        private static Object plugin() {
            Plugin p = Bukkit.getPluginManager().getPlugin("SB-Admins");
            return p != null && p.isEnabled() ? p : null;
        }

        private static Object call(Object target, String method, Class<?>[] types, Object... args) {
            if (target == null) return null;
            try {
                Method m = target.getClass().getMethod(method, types);
                return m.invoke(target, args);
            } catch (Exception e) {
                return null;
            }
        }

        private static Object chat() {
            return call(plugin(), "chat", new Class<?>[0]);
        }

        static Component tabName(Player player) {
            Object chat = chat();
            if (chat == null) return null;
            Object direct = call(chat, "tabName", new Class<?>[]{Player.class}, player);
            if (direct instanceof Component c) return c;
            // Older SB-Admins builds: build the name from prefix + display name
            Object prefix = call(chat, "prefix", new Class<?>[]{Player.class}, player);
            Object display = call(chat, "display", new Class<?>[]{Player.class}, player);
            if (prefix instanceof String ps && display instanceof String ds) {
                return LEGACY.deserialize(ps + ds);
            }
            return null;
        }

        static String prefix(Player player) {
            Object prefix = call(chat(), "prefix", new Class<?>[]{Player.class}, player);
            return prefix instanceof String s ? s : "";
        }

        static RankInfo rank(Player player) {
            Object staff = call(plugin(), "staff", new Class<?>[0]);
            Object rank = call(staff, "rankOf", new Class<?>[]{UUID.class}, player.getUniqueId());
            if (rank == null) return null;
            Object id = call(rank, "id", new Class<?>[0]);
            Object weight = call(rank, "weight", new Class<?>[0]);
            Object display = call(rank, "displayName", new Class<?>[0]);
            return new RankInfo(
                id instanceof String s ? s : null,
                weight instanceof Integer w ? w : 0,
                display instanceof String d ? d : "");
        }

        static String rankDisplay(Player player) {
            RankInfo info = rank(player);
            return info == null ? "" : info.display();
        }

        static boolean isVanished(Player player) {
            Object vanish = call(plugin(), "vanish", new Class<?>[0]);
            Object result = call(vanish, "isVanished", new Class<?>[]{UUID.class}, player.getUniqueId());
            return result instanceof Boolean b && b;
        }
    }
}
