package com.peropixel.sbislands.manager;

import com.peropixel.sbislands.SBIslands;
import com.peropixel.sbislands.model.ActiveIslandEvent;
import com.peropixel.sbislands.model.IslandProfile;
import com.peropixel.sbislands.model.IslandTrait;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.ScoreboardManager;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Manages a per-player sidebar scoreboard showing live island statistics.
 *
 * <p>The board is refreshed every 2 seconds (40 ticks). Players without an
 * island see nothing. The board is removed when the player quits or disables
 * it.</p>
 *
 * <pre>
 * ─── 🏝 Your Island ───
 * Level: 7
 * XP: 1240 / 6400
 * ──────────────────
 * Trait: Farming Boost ★★
 * ──────────────────
 * Farming:  Lv 12
 * Mining:   Lv  8
 * Combat:   Lv  5
 * Utility:  Lv  3
 * ──────────────────
 * 💎 Treasure Event!
 *   120s remaining
 * </pre>
 */
public class IslandScoreboardManager {

    private final SBIslands plugin;
    private final Map<UUID, Scoreboard> playerBoards = new HashMap<>();
    private BukkitTask updateTask;

    // Scoreboard lines use different numbers of § spaces to guarantee unique
    // entries (Bukkit scoreboards require unique score names).
    private static final String SEP = ChatColor.DARK_GRAY + "──────────────";

    public IslandScoreboardManager(SBIslands plugin) {
        this.plugin = plugin;
    }

    // ------------------------------------------------------------------
    // Lifecycle
    // ------------------------------------------------------------------

    public void start() {
        updateTask = Bukkit.getScheduler().runTaskTimer(plugin, this::updateAll, 20L, 40L);
    }

    public void stop() {
        if (updateTask != null) updateTask.cancel();
        // Restore default scoreboards for all players
        Bukkit.getOnlinePlayers().forEach(p -> p.setScoreboard(
                Bukkit.getScoreboardManager().getNewScoreboard()));
        playerBoards.clear();
    }

    // ------------------------------------------------------------------
    // Per-player management
    // ------------------------------------------------------------------

    public void showBoard(Player player) {
        playerBoards.computeIfAbsent(player.getUniqueId(), k -> createBlankBoard());
        update(player);
    }

    public void hideBoard(Player player) {
        playerBoards.remove(player.getUniqueId());
        player.setScoreboard(Bukkit.getScoreboardManager().getNewScoreboard());
    }

    public boolean hasBoard(UUID uuid) {
        return playerBoards.containsKey(uuid);
    }

    // ------------------------------------------------------------------
    // Update cycle
    // ------------------------------------------------------------------

    private void updateAll() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (plugin.getIslandManager().hasIsland(player.getUniqueId())) {
                if (!hasBoard(player.getUniqueId())) showBoard(player);
                else update(player);
            } else {
                hideBoard(player);
            }
        }
    }

    private void update(Player player) {
        IslandProfile profile = plugin.getIslandManager().getProfileForPlayer(player.getUniqueId());
        if (profile == null) return;

        Scoreboard board = playerBoards.get(player.getUniqueId());
        if (board == null) return;

        // Clear old entries
        Objective old = board.getObjective("island");
        if (old != null) old.unregister();

        Objective obj = board.registerNewObjective("island", "dummy",
                ChatColor.GOLD + "" + ChatColor.BOLD + "🏝 Your Island");
        obj.setDisplaySlot(DisplaySlot.SIDEBAR);

        // Assign lines top-down using descending score values
        int score = 20;

        // Island level + XP
        setLine(obj, board, ChatColor.YELLOW + "Level: " + ChatColor.WHITE + profile.getIslandLevel(), score--);
        int xp = profile.getTotalXp();
        int nextXp = profile.getXpForNextLevel();
        String xpLine = nextXp > 0
                ? ChatColor.GRAY + "XP: " + xp + " / " + nextXp
                : ChatColor.GRAY + "XP: " + xp + ChatColor.GOLD + " MAX";
        setLine(obj, board, xpLine, score--);
        setLine(obj, board, SEP, score--);

        // Trait
        IslandTrait trait = profile.getTrait();
        if (trait != null) {
            int tier = IslandTrait.tierForLevel(profile.getIslandLevel());
            String stars = "★".repeat(tier) + "☆".repeat(3 - tier);
            setLine(obj, board, ChatColor.LIGHT_PURPLE + "Trait: " + ChatColor.WHITE
                    + trait.getDisplayName() + " " + ChatColor.GOLD + stars, score--);
            setLine(obj, board, SEP + " ", score--);
        }

        // Skill levels
        for (com.peropixel.sbislands.model.SkillType skill :
                com.peropixel.sbislands.model.SkillType.values()) {
            int lvl = profile.getSkillLevel(skill);
            setLine(obj, board, ChatColor.AQUA + String.format("%-8s", skill.getDisplayName())
                    + ChatColor.WHITE + "Lv " + lvl, score--);
        }

        // Active event
        com.peropixel.sbcore.api.IslandData island =
                plugin.getIslandManager().getIslandDataForPlayer(player.getUniqueId());
        if (island != null) {
            ActiveIslandEvent event = plugin.getEventManager().getActiveEvent(island.getId());
            if (event != null) {
                setLine(obj, board, SEP + "  ", score--);
                setLine(obj, board, ChatColor.RED + "" + ChatColor.BOLD
                        + event.getType().getDisplayName(), score--);
                setLine(obj, board, ChatColor.GRAY + "  " + event.getSecondsRemaining() + "s remaining", score--);
            }
        }

        player.setScoreboard(board);
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private Scoreboard createBlankBoard() {
        ScoreboardManager mgr = Bukkit.getScoreboardManager();
        return mgr.getNewScoreboard();
    }

    /**
     * Registers a unique entry in the scoreboard at the given score slot.
     * Bukkit requires that each entry string is unique per board, so we pad
     * with invisible colour codes to disambiguate duplicate text lines like
     * the separator.
     */
    private void setLine(Objective obj, Scoreboard board, String text, int score) {
        // Trim to 40 chars (Bukkit limit for score entries)
        String entry = text.length() > 40 ? text.substring(0, 40) : text;
        // If already registered from a previous update cycle, unregister first
        if (board.getEntries().contains(entry)) {
            board.resetScores(entry);
        }
        obj.getScore(entry).setScore(score);
    }
}
