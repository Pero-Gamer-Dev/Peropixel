package com.peropixel.sbislands.command;

import com.peropixel.sbcore.api.IslandData;
import com.peropixel.sbislands.SBIslands;
import com.peropixel.sbislands.model.ActiveIslandEvent;
import com.peropixel.sbislands.model.BuildLimits;
import com.peropixel.sbislands.model.IslandEventType;
import com.peropixel.sbislands.model.IslandProfile;
import com.peropixel.sbislands.model.IslandReview;
import com.peropixel.sbislands.model.IslandRole;
import com.peropixel.sbislands.model.IslandTrait;
import com.peropixel.sbislands.model.SkillType;
import com.peropixel.sbislands.util.IslandWorldUtil;
import com.peropixel.sbislands.util.Lang;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Handles the {@code /is} (alias {@code /island}) command and all
 * subcommands. Routing is a simple switch on the first argument; each case
 * is kept as small as possible by delegating to the appropriate manager.
 */
public class IslandCommand implements CommandExecutor, TabCompleter {

    private final SBIslands plugin;

    /** Players who typed /is delete but haven't confirmed yet. */
    private final Set<UUID> pendingDelete = ConcurrentHashMap.newKeySet();

    private static final List<String> SUBCOMMANDS = List.of(
            "create", "home", "delete", "info", "invite", "accept", "deny",
            "kick", "leave", "promote", "demote", "settings", "public", "warp",
            "traits", "traitinfo", "reroll", "skills", "level", "upgrade",
            "events", "eventinfo", "visit", "rate", "review", "reviews", "like",
            "top", "featured", "limits", "stats", "help"
    );

    public IslandCommand(SBIslands plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("§cThis command can only be used by players.");
            return true;
        }

        if (args.length == 0) {
            sendHelp(player);
            return true;
        }

        String sub = args[0].toLowerCase();

        switch (sub) {
            // --------------------------------------------------------
            // Core
            // --------------------------------------------------------
            case "create"   -> plugin.getCreateGUI().open(player);
            case "home"     -> plugin.getIslandManager().teleportHome(player);
            case "delete"   -> handleDelete(player);
            case "info"     -> plugin.getInfoGUI().open(player, player.getUniqueId());

            // --------------------------------------------------------
            // Member management
            // --------------------------------------------------------
            case "invite" -> {
                Player target = getOnlinePlayer(player, args, 1); if (target == null) return true;
                plugin.getIslandManager().invitePlayer(player, target);
            }
            case "accept" -> handleAccept(player);
            case "deny"   -> handleDeny(player);
            case "kick"   -> {
                Player target = getOnlinePlayer(player, args, 1); if (target == null) return true;
                plugin.getIslandManager().kickMember(player, target);
            }
            case "leave"   -> plugin.getIslandManager().leaveIsland(player);
            case "promote" -> {
                Player target = getOnlinePlayer(player, args, 1); if (target == null) return true;
                plugin.getIslandManager().promotePlayer(player, target);
            }
            case "demote"  -> {
                Player target = getOnlinePlayer(player, args, 1); if (target == null) return true;
                plugin.getIslandManager().demotePlayer(player, target);
            }

            // --------------------------------------------------------
            // Settings
            // --------------------------------------------------------
            case "settings" -> plugin.getSettingsGUI().open(player);
            case "public"   -> handleTogglePublic(player);
            case "warp"     -> handleWarp(player, args);

            // --------------------------------------------------------
            // Traits
            // --------------------------------------------------------
            case "traits"    -> showTraitInfo(player);
            case "traitinfo" -> showAllTraits(player);
            case "reroll"    -> handleReroll(player);

            // --------------------------------------------------------
            // Skills
            // --------------------------------------------------------
            case "skills"  -> plugin.getSkillGUI().open(player);
            case "level"   -> showLevel(player);
            case "upgrade" -> plugin.getSkillGUI().open(player); // same GUI for now

            // --------------------------------------------------------
            // Events
            // --------------------------------------------------------
            case "events"    -> showActiveEvents(player);
            case "eventinfo" -> showEventInfo(player);

            // --------------------------------------------------------
            // Visit & social
            // --------------------------------------------------------
            case "visit"   -> {
                if (args.length < 2) { player.sendMessage(Lang.PREFIX + "§cUsage: /is visit <player>"); return true; }
                Player target = Bukkit.getPlayer(args[1]);
                if (target == null) { player.sendMessage(Lang.PLAYER_NOT_FOUND); return true; }
                plugin.getIslandManager().teleportToWarp(player, target.getUniqueId());
            }
            case "rate"    -> handleRate(player, args);
            case "review"  -> handleWriteReview(player, args);
            case "reviews" -> showReviews(player, args);
            case "like"    -> handleLike(player, args);

            // --------------------------------------------------------
            // Rankings
            // --------------------------------------------------------
            case "top"      -> showTop(player);
            case "featured" -> showFeatured(player);

            // --------------------------------------------------------
            // Stats
            // --------------------------------------------------------
            case "limits" -> showLimits(player);
            case "stats"  -> showStats(player);

            // --------------------------------------------------------
            // Help / fallback
            // --------------------------------------------------------
            default -> sendHelp(player);
        }

        return true;
    }

    // ------------------------------------------------------------------
    // Delete flow (requires confirmation)
    // ------------------------------------------------------------------

    private void handleDelete(Player player) {
        if (!plugin.getIslandManager().hasIsland(player.getUniqueId())) {
            player.sendMessage(Lang.NO_ISLAND); return;
        }
        if (pendingDelete.contains(player.getUniqueId())) {
            pendingDelete.remove(player.getUniqueId());
            plugin.getIslandManager().deleteIsland(player);
        } else {
            pendingDelete.add(player.getUniqueId());
            player.sendMessage(Lang.CONFIRM_DELETE);
            // Auto-expire the pending confirmation after 30 s
            Bukkit.getScheduler().runTaskLater(plugin, () ->
                    pendingDelete.remove(player.getUniqueId()), 30 * 20L);
        }
    }

    // ------------------------------------------------------------------
    // Accept / Deny invite
    // ------------------------------------------------------------------

    private void handleAccept(Player player) {
        // Find any island that has this player in its pending invites
        for (IslandData island : plugin.getIslandManager().getIslandCache()) {
            IslandProfile profile = IslandProfile.from(island);
            if (profile.getPendingInvites().contains(player.getUniqueId())) {
                plugin.getIslandManager().acceptInvite(player, island.getId());
                return;
            }
        }
        player.sendMessage(Lang.NO_PENDING_INVITE);
    }

    private void handleDeny(Player player) {
        for (IslandData island : plugin.getIslandManager().getIslandCache()) {
            IslandProfile profile = IslandProfile.from(island);
            if (profile.getPendingInvites().contains(player.getUniqueId())) {
                profile.removePendingInvite(player.getUniqueId());
                profile.save(island);
                plugin.getIslandManager().saveIsland(island);
                player.sendMessage(Lang.DENY_INVITE);
                return;
            }
        }
        player.sendMessage(Lang.NO_PENDING_INVITE);
    }

    // ------------------------------------------------------------------
    // Warp
    // ------------------------------------------------------------------

    private void handleWarp(Player player, String[] args) {
        if (args.length < 2) {
            if (!IslandWorldUtil.isInIslandWorld(player.getLocation())) {
                player.sendMessage(Lang.PREFIX + "§cYou must be on your island to set a warp.");
                return;
            }
            IslandData island = plugin.getIslandManager().getIslandDataForPlayer(player.getUniqueId());
            if (island == null) { player.sendMessage(Lang.NO_ISLAND); return; }
            IslandProfile p = IslandProfile.from(island);
            IslandRole role = plugin.getIslandManager().getRole(player.getUniqueId(), island, p);
            if (!role.isAtLeast(IslandRole.TRUSTED)) { player.sendMessage(Lang.NO_PERMISSION); return; }
            Location loc = player.getLocation();
            p.setWarp(loc.getX(), loc.getY(), loc.getZ(), loc.getWorld().getName());
            p.save(island);
            plugin.getIslandManager().saveIsland(island);
            player.sendMessage(Lang.WARP_SET);
        } else {
            Player target = Bukkit.getPlayer(args[1]);
            if (target == null) { player.sendMessage(Lang.PLAYER_NOT_FOUND); return; }
            plugin.getIslandManager().teleportToWarp(player, target.getUniqueId());
        }
    }

    // ------------------------------------------------------------------
    // Toggle public
    // ------------------------------------------------------------------

    private void handleTogglePublic(Player player) {
        IslandData island = plugin.getIslandManager().getIslandDataForPlayer(player.getUniqueId());
        if (island == null) { player.sendMessage(Lang.NO_ISLAND); return; }
        IslandProfile p = IslandProfile.from(island);
        if (!plugin.getIslandManager().getRole(player.getUniqueId(), island, p).isAtLeast(IslandRole.TRUSTED)) {
            player.sendMessage(Lang.NO_PERMISSION); return;
        }
        p.setPublic(!p.isPublic());
        p.save(island);
        plugin.getIslandManager().saveIsland(island);
        player.sendMessage(Lang.PREFIX + ChatColor.YELLOW + "Island is now "
                + (p.isPublic() ? ChatColor.GREEN + "PUBLIC" : ChatColor.RED + "PRIVATE") + ChatColor.YELLOW + ".");
    }

    // ------------------------------------------------------------------
    // Trait commands
    // ------------------------------------------------------------------

    private void showTraitInfo(Player player) {
        IslandProfile profile = plugin.getIslandManager().getProfileForPlayer(player.getUniqueId());
        if (profile == null) { player.sendMessage(Lang.NO_ISLAND); return; }
        IslandTrait trait = profile.getTrait();
        if (trait == null) { player.sendMessage(Lang.PREFIX + "§7Your island has no trait assigned."); return; }
        int level = profile.getIslandLevel();
        int tier  = IslandTrait.tierForLevel(level);
        double mag = trait.getEffectiveMagnitude(level);

        player.sendMessage(Lang.PREFIX + "§6Trait: §e" + trait.getDisplayName() + " §7(Tier " + tier + ")");
        player.sendMessage("  §7" + trait.getDescription());
        player.sendMessage("  §7Effect: §a+" + String.format("%.0f%%", mag * 100));
        player.sendMessage("  §7Synergy skill: §b" + trait.getSynergySkill().getDisplayName());
        player.sendMessage("  §7Reroll tokens: §6" + profile.getRerollTokens());
    }

    private void showAllTraits(Player player) {
        player.sendMessage(Lang.PREFIX + "§6--- §eAll Island Traits §6---");
        for (IslandTrait trait : IslandTrait.values()) {
            player.sendMessage("  §b" + trait.getDisplayName() + " §7— " + trait.getDescription());
            player.sendMessage("    §7Base: §a+" + String.format("%.0f%%", trait.getBaseMagnitude() * 100)
                    + " §7| Synergy: §e" + trait.getSynergySkill().getDisplayName());
        }
    }

    private void handleReroll(Player player) {
        IslandTrait newTrait = plugin.getTraitManager().rerollTrait(player.getUniqueId());
        if (newTrait == null) {
            player.sendMessage(Lang.NO_REROLL_TOKENS);
        } else {
            player.sendMessage(Lang.TRAIT_REROLLED.replace("{trait}", newTrait.getDisplayName()));
        }
    }

    // ------------------------------------------------------------------
    // Level / skills
    // ------------------------------------------------------------------

    private void showLevel(Player player) {
        IslandProfile profile = plugin.getIslandManager().getProfileForPlayer(player.getUniqueId());
        if (profile == null) { player.sendMessage(Lang.NO_ISLAND); return; }
        int level = profile.getIslandLevel();
        int xp    = profile.getTotalXp();
        int next  = profile.getXpForNextLevel();
        player.sendMessage(Lang.PREFIX + "§6Island Level: §e" + level);
        player.sendMessage("  §7XP: §f" + xp + (next > 0 ? " §7/ §f" + next : " §6MAX"));
        for (SkillType skill : SkillType.values()) {
            int sl = profile.getSkillLevel(skill);
            player.sendMessage("  §b" + skill.getDisplayName() + ": §fLv " + sl
                    + " §7(" + profile.getSkillXp(skill) + " XP)");
        }
    }

    // ------------------------------------------------------------------
    // Events
    // ------------------------------------------------------------------

    private void showActiveEvents(Player player) {
        IslandData island = plugin.getIslandManager().getIslandDataForPlayer(player.getUniqueId());
        if (island == null) { player.sendMessage(Lang.NO_ISLAND); return; }
        ActiveIslandEvent event = plugin.getEventManager().getActiveEvent(island.getId());
        if (event == null) {
            player.sendMessage(Lang.NO_ACTIVE_EVENT);
        } else {
            player.sendMessage(Lang.PREFIX + "§6Active: §e" + event.getType().getDisplayName()
                    + " §7— §f" + event.getSecondsRemaining() + "s remaining");
        }
    }

    private void showEventInfo(Player player) {
        player.sendMessage(Lang.PREFIX + "§6--- §eIsland Event Types §6---");
        for (IslandEventType type : IslandEventType.values()) {
            player.sendMessage("  §e" + type.getDisplayName() + " §7— " + type.getDescription());
            player.sendMessage("    §7Duration: §f" + type.getDurationSeconds() + "s");
        }
    }

    // ------------------------------------------------------------------
    // Reviews
    // ------------------------------------------------------------------

    private void handleRate(Player player, String[] args) {
        if (args.length < 3) {
            player.sendMessage(Lang.PREFIX + "§cUsage: /is rate <player> <1-5>"); return;
        }
        Player target = Bukkit.getPlayer(args[1]);
        if (target == null) { player.sendMessage(Lang.PLAYER_NOT_FOUND); return; }
        int rating;
        try { rating = Integer.parseInt(args[2]); }
        catch (NumberFormatException e) { player.sendMessage(Lang.REVIEW_RATING_INVALID); return; }
        plugin.getReviewManager().writeReview(player, target.getUniqueId(), rating, "(rated only)");
    }

    private void handleWriteReview(Player player, String[] args) {
        if (args.length < 4) {
            player.sendMessage(Lang.PREFIX + "§cUsage: /is review <player> <1-5> <text...>"); return;
        }
        Player target = Bukkit.getPlayer(args[1]);
        if (target == null) { player.sendMessage(Lang.PLAYER_NOT_FOUND); return; }
        int rating;
        try { rating = Integer.parseInt(args[2]); }
        catch (NumberFormatException e) { player.sendMessage(Lang.REVIEW_RATING_INVALID); return; }
        String text = String.join(" ", Arrays.copyOfRange(args, 3, args.length));
        plugin.getReviewManager().writeReview(player, target.getUniqueId(), rating, text);
    }

    private void showReviews(Player player, String[] args) {
        UUID ownerUuid;
        if (args.length >= 2) {
            Player t = Bukkit.getPlayer(args[1]);
            if (t == null) { player.sendMessage(Lang.PLAYER_NOT_FOUND); return; }
            ownerUuid = t.getUniqueId();
        } else {
            ownerUuid = player.getUniqueId();
        }
        List<IslandReview> reviews = plugin.getReviewManager().getReviews(ownerUuid);
        if (reviews.isEmpty()) { player.sendMessage(Lang.PREFIX + "§7No reviews yet."); return; }
        player.sendMessage(Lang.PREFIX + "§6--- §eIsland Reviews §6---");
        for (IslandReview r : reviews) {
            String stars = "★".repeat(r.getRating()) + "☆".repeat(5 - r.getRating());
            player.sendMessage("  §e" + r.getReviewerName() + " §6" + stars
                    + " §7[§fID: " + r.getReviewId().substring(0, 8) + "§7]");
            player.sendMessage("    §f" + r.getText() + " §7(" + r.getLikeCount() + " likes)");
        }
    }

    private void handleLike(Player player, String[] args) {
        if (args.length < 3) {
            player.sendMessage(Lang.PREFIX + "§cUsage: /is like <ownerPlayer> <reviewId>"); return;
        }
        Player owner = Bukkit.getPlayer(args[1]);
        if (owner == null) { player.sendMessage(Lang.PLAYER_NOT_FOUND); return; }
        plugin.getReviewManager().likeReview(player, owner.getUniqueId(), args[2]);
    }

    // ------------------------------------------------------------------
    // Top / Featured
    // ------------------------------------------------------------------

    private void showTop(Player player) {
        player.sendMessage(Lang.TOP_HEADER);
        plugin.getIslandManager().getTopIslands(10).thenAccept(islands -> {
            int rank = 1;
            for (IslandData island : islands) {
                IslandProfile profile = IslandProfile.from(island);
                String ownerName = Bukkit.getOfflinePlayer(island.getOwnerUuid()).getName();
                String traitName = profile.getTrait() != null ? profile.getTrait().getDisplayName() : "None";
                String line = Lang.TOP_ENTRY
                        .replace("{rank}",  String.valueOf(rank++))
                        .replace("{owner}", ownerName != null ? ownerName : island.getOwnerUuid().toString().substring(0, 8))
                        .replace("{level}", String.valueOf(profile.getIslandLevel()))
                        .replace("{trait}", traitName);
                Bukkit.getScheduler().runTask(plugin, () -> player.sendMessage(line));
            }
        });
    }

    private void showFeatured(Player player) {
        plugin.getIslandManager().getTopIslands(50).thenAccept(islands -> {
            islands.stream()
                    .filter(i -> IslandProfile.from(i).isFeatured())
                    .findFirst()
                    .ifPresentOrElse(
                            island -> {
                                IslandProfile p = IslandProfile.from(island);
                                String owner = Bukkit.getOfflinePlayer(island.getOwnerUuid()).getName();
                                Bukkit.getScheduler().runTask(plugin, () -> {
                                    player.sendMessage(Lang.PREFIX + "§6✦ Featured Island: §e" + owner);
                                    player.sendMessage("  §7Level §f" + p.getIslandLevel()
                                            + " §7| Trait §b" + (p.getTrait() != null ? p.getTrait().getDisplayName() : "None")
                                            + " §7| Rating §6" + String.format("%.1f★", p.getAverageRating()));
                                });
                            },
                            () -> Bukkit.getScheduler().runTask(plugin, () ->
                                    player.sendMessage(Lang.PREFIX + "§7No featured island at the moment."))
                    );
        });
    }

    // ------------------------------------------------------------------
    // Limits / Stats
    // ------------------------------------------------------------------

    private void showLimits(Player player) {
        if (!plugin.getIslandManager().hasIsland(player.getUniqueId())) {
            player.sendMessage(Lang.NO_ISLAND); return;
        }
        IslandProfile profile = plugin.getIslandManager().getProfileForPlayer(player.getUniqueId());
        BuildLimits limits = plugin.getBuildLimitManager().getLimitsFor(player.getUniqueId());

        player.sendMessage(Lang.PREFIX + "§6--- §eBuild Limits §6---");
        player.sendMessage("  §7Blocks:     §f" + profile.getBlockCount()     + " §7/ §f" + limits.getMaxBlocks());
        player.sendMessage("  §7Entities:   §f" + profile.getEntityCount()    + " §7/ §f" + limits.getMaxEntities());
        player.sendMessage("  §7Hoppers:    §f" + profile.getHopperCount()    + " §7/ §f" + limits.getMaxHoppers());
        player.sendMessage("  §7Generators: §f" + profile.getGeneratorCount() + " §7/ §f" + limits.getMaxGenerators());
        player.sendMessage("  §7Storage:    §f" + profile.getStorageCount()   + " §7/ §f" + limits.getMaxStorage());
    }

    private void showStats(Player player) {
        IslandData island = plugin.getIslandManager().getIslandDataForPlayer(player.getUniqueId());
        if (island == null) { player.sendMessage(Lang.NO_ISLAND); return; }
        IslandProfile profile = IslandProfile.from(island);

        player.sendMessage(Lang.PREFIX + "§6--- §eIsland Stats §6---");
        player.sendMessage("  §7Type:    §e" + profile.getType().getDisplayName());
        player.sendMessage("  §7Trait:   §b" + (profile.getTrait() != null ? profile.getTrait().getDisplayName() : "None"));
        player.sendMessage("  §7Level:   §f" + profile.getIslandLevel() + " §7(§f" + profile.getTotalXp() + " XP§7)");
        player.sendMessage("  §7Members: §f" + (island.getMembers().size() + 1));
        player.sendMessage("  §7Rating:  §6" + String.format("%.1f★", profile.getAverageRating())
                + " §7(" + profile.getReviews().size() + " reviews)");
        player.sendMessage("  §7Public:  §f" + (profile.isPublic() ? "§aYes" : "§cNo"));
        player.sendMessage("  §7Warp:    §f" + (profile.isWarpSet() ? "§aSet" : "§cNot set"));
        for (SkillType skill : SkillType.values()) {
            player.sendMessage("  §b" + skill.getDisplayName() + ": §fLv " + profile.getSkillLevel(skill));
        }
    }

    // ------------------------------------------------------------------
    // Help
    // ------------------------------------------------------------------

    private void sendHelp(Player player) {
        String h = ChatColor.GOLD + "--- " + ChatColor.YELLOW + "Island Commands" + ChatColor.GOLD + " ---";
        player.sendMessage(h);
        String[][] cmds = {
                {"/is create",          "Open island creation GUI"},
                {"/is home",            "Teleport to your island"},
                {"/is delete",          "Delete your island (confirm required)"},
                {"/is info",            "View island info"},
                {"/is invite <player>", "Invite a player"},
                {"/is accept",          "Accept an island invite"},
                {"/is deny",            "Deny an island invite"},
                {"/is kick <player>",   "Remove a member"},
                {"/is leave",           "Leave the island"},
                {"/is promote/demote",  "Change member roles"},
                {"/is settings",        "Open settings GUI"},
                {"/is public",          "Toggle public/private"},
                {"/is warp [player]",   "Set or go to island warp"},
                {"/is traits",          "View your island trait"},
                {"/is reroll",          "Reroll trait (token required)"},
                {"/is skills",          "Open skill tree GUI"},
                {"/is level",           "Show island level & XP"},
                {"/is events",          "Show active events"},
                {"/is visit <player>",  "Visit an island"},
                {"/is rate <p> <1-5>",  "Rate an island"},
                {"/is review <p> <1-5> <text>", "Write a review"},
                {"/is reviews [player]","View reviews"},
                {"/is like <p> <id>",   "Like a review"},
                {"/is top",             "Top islands leaderboard"},
                {"/is featured",        "Featured island"},
                {"/is limits",          "View build limits"},
                {"/is stats",           "Full island stats"},
        };
        for (String[] c : cmds) {
            player.sendMessage(ChatColor.YELLOW + c[0] + ChatColor.GRAY + " — " + c[1]);
        }
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private Player getOnlinePlayer(Player sender, String[] args, int index) {
        if (args.length <= index) {
            sender.sendMessage(Lang.PREFIX + "§cPlease specify a player name.");
            return null;
        }
        Player target = Bukkit.getPlayer(args[index]);
        if (target == null) {
            sender.sendMessage(Lang.PLAYER_NOT_FOUND);
            return null;
        }
        return target;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            List<String> matches = new ArrayList<>();
            String partial = args[0].toLowerCase();
            for (String sub : SUBCOMMANDS) {
                if (sub.startsWith(partial)) matches.add(sub);
            }
            return matches;
        }
        return List.of();
    }
}
