package com.peropixel.sbquests.command;

import com.peropixel.sbquests.SBQuests;
import com.peropixel.sbquests.model.*;
import org.bukkit.*;
import org.bukkit.command.*;
import org.bukkit.entity.Player;

import java.util.*;
import java.util.stream.Collectors;

/**
 * /quest — master command for all quest interactions.
 *
 * Player:
 *   /quest                         → open GUI
 *   /quest list                    → list available quests
 *   /quest active                  → show active quests
 *   /quest start <id>              → start a quest
 *   /quest progress <id>           → show progress
 *   /quest claim <id> [rewardId]   → claim rewards
 *   /quest abandon <id>            → cancel quest
 *   /quest daily                   → list daily quests
 *   /quest weekly                  → list weekly quests
 *   /quest reroll daily            → reroll daily quest (once per day)
 *   /quest reputation              → show reputation stats
 *
 * Admin:
 *   /quest forcecomplete <player> <id>
 *   /quest reset <player> <id>
 *   /quest give <player> <id>
 *   /quest remove <player> <id>
 *   /quest create <id>
 *   /quest delete <id>
 *   /quest setname <id> <name>
 *   /quest setdesc <id> <desc>
 *   /quest settype <id> <type>
 *   /quest setrepeatable <id> <true|false>
 *   /quest addobjective <id> <type> <target> <amount>
 *   /quest addreward <id> coins|item|xp|unlock <args>
 *   /quest addreq <id> collection|skill|quest <args>
 *   /quest reload
 */
public class QuestCommand implements CommandExecutor, TabCompleter {

    private final SBQuests plugin;
    // Tracks admin quest builders in progress: playerUUID → questId
    private final Map<UUID, Quest.Builder> builders = new HashMap<>();

    public QuestCommand(SBQuests plugin) { this.plugin = plugin; }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (args.length == 0 || args[0].equalsIgnoreCase("menu")) {
            if (!(sender instanceof Player p)) { sender.sendMessage("§cPlayers only."); return true; }
            plugin.getQuestMenuGUI().open(p); return true;
        }

        switch (args[0].toLowerCase()) {

            // ── list ──────────────────────────────────────────────
            case "list" -> {
                if (!(sender instanceof Player p)) { sender.sendMessage("§cPlayers only."); return true; }
                UUID pid = plugin.getQuestEngine().resolveProfileId(p);
                p.sendMessage("§6─── §eAvailable Quests §6───");
                plugin.getQuestRegistry().getVisible().stream()
                    .filter(q -> !q.isHidden()).sorted(Comparator.comparing(Quest::getType).thenComparing(Quest::getName))
                    .forEach(q -> {
                        PlayerQuestProgress prog = plugin.getProgressManager().getOrCreate(pid, q.getQuestId());
                        String status = switch (prog.getStatus()) {
                            case ACTIVE -> "§e[ACTIVE]"; case COMPLETED -> "§a[DONE]";
                            case CLAIMED -> "§7[CLAIMED]"; default -> "§f[AVAILABLE]";
                        };
                        p.sendMessage("  " + q.getType().getColor() + q.getType().getIcon() + " §f" + q.getQuestId() + " §8— " + q.getName() + " " + status);
                    });
            }

            // ── active ────────────────────────────────────────────
            case "active" -> {
                if (!(sender instanceof Player p)) { sender.sendMessage("§cPlayers only."); return true; }
                UUID pid = plugin.getQuestEngine().resolveProfileId(p);
                List<PlayerQuestProgress> active = plugin.getProgressManager().getActive(pid);
                if (active.isEmpty()) { p.sendMessage("§7No active quests. Type §e/quest§7 to find some!"); return true; }
                p.sendMessage("§6─── §eActive Quests §6───");
                active.forEach(prog -> plugin.getQuestRegistry().get(prog.getQuestId()).ifPresent(q -> {
                    p.sendMessage("  §e" + q.getName() + " §8— §f" + String.format("%.0f", prog.getOverallPercent(q)) + "%");
                    q.getObjectives().forEach(o -> {
                        long cur = Math.min(prog.getProgress(o.getObjectiveId()), o.getRequired());
                        p.sendMessage("    §7▸ §f" + o.getDisplayName() + " §8[" + cur + "/" + o.getRequired() + "]");
                    });
                }));
            }

            // ── start ─────────────────────────────────────────────
            case "start" -> {
                if (!(sender instanceof Player p)) { sender.sendMessage("§cPlayers only."); return true; }
                if (args.length < 2) { p.sendMessage("§cUsage: /quest start <questId>"); return true; }
                plugin.getQuestEngine().startQuest(p, args[1]);
            }

            // ── progress ──────────────────────────────────────────
            case "progress" -> {
                if (!(sender instanceof Player p)) { sender.sendMessage("§cPlayers only."); return true; }
                if (args.length < 2) { p.sendMessage("§cUsage: /quest progress <questId>"); return true; }
                Quest quest = plugin.getQuestRegistry().get(args[1]).orElse(null);
                if (quest == null) { p.sendMessage("§cQuest not found: " + args[1]); return true; }
                UUID pid = plugin.getQuestEngine().resolveProfileId(p);
                PlayerQuestProgress prog = plugin.getProgressManager().getOrCreate(pid, args[1]);
                p.sendMessage("§6─── §e" + quest.getName() + " §6───");
                p.sendMessage("§7Status: " + prog.getStatus().name() + " | Progress: " + String.format("%.0f", prog.getOverallPercent(quest)) + "%");
                quest.getObjectives().forEach(o -> {
                    long cur = Math.min(prog.getProgress(o.getObjectiveId()), o.getRequired());
                    p.sendMessage("  §7▸ §f" + o.getDisplayName() + " §8[" + cur + "/" + o.getRequired() + "]");
                });
            }

            // ── claim ─────────────────────────────────────────────
            case "claim" -> {
                if (!(sender instanceof Player p)) { sender.sendMessage("§cPlayers only."); return true; }
                if (args.length < 2) { p.sendMessage("§cUsage: /quest claim <questId> [rewardId]"); return true; }
                String chosenReward = args.length >= 3 ? args[2] : null;
                plugin.getQuestEngine().claimRewards(p, args[1], chosenReward);
            }

            // ── abandon ───────────────────────────────────────────
            case "abandon" -> {
                if (!(sender instanceof Player p)) { sender.sendMessage("§cPlayers only."); return true; }
                if (args.length < 2) { p.sendMessage("§cUsage: /quest abandon <questId>"); return true; }
                plugin.getQuestEngine().abandonQuest(p, args[1]);
            }

            // ── daily / weekly ────────────────────────────────────
            case "daily"  -> { if (!(sender instanceof Player p)) { sender.sendMessage("§cPlayers only."); return true; }
                plugin.getQuestMenuGUI().open(p); }  // opens GUI filtered to daily tab
            case "weekly" -> { if (!(sender instanceof Player p)) { sender.sendMessage("§cPlayers only."); return true; }
                plugin.getQuestMenuGUI().open(p); }

            // ── reroll daily ──────────────────────────────────────
            case "reroll" -> {
                if (!(sender instanceof Player p)) { sender.sendMessage("§cPlayers only."); return true; }
                UUID pid = plugin.getQuestEngine().resolveProfileId(p);
                if (!plugin.getProgressManager().canRerollDaily(pid)) {
                    p.sendMessage("§c✦ You have already used your daily reroll!"); return true;
                }
                plugin.getProgressManager().useReroll(pid);
                p.sendMessage("§a✦ Daily quest rerolled! Check §e/quest daily§a for your new quest.");
            }

            // ── reputation ────────────────────────────────────────
            case "reputation", "rep" -> {
                if (!(sender instanceof Player p)) { sender.sendMessage("§cPlayers only."); return true; }
                UUID pid = plugin.getQuestEngine().resolveProfileId(p);
                int level  = plugin.getReputationManager().getLevel(pid, "GUILD");
                long rep   = plugin.getReputationManager().getReputation(pid, "GUILD");
                long next  = plugin.getReputationManager().getNextThreshold(level);
                String col = plugin.getReputationManager().getLevelColor(level);
                String name= plugin.getReputationManager().getLevelName(level);
                p.sendMessage("§6─── §eYour Reputation §6───");
                p.sendMessage("§7Guild: " + col + name + " §7(Level " + level + ")");
                p.sendMessage("§7XP: §f" + rep + " / " + next);
                p.sendMessage("§7Cooldown reduction: §a-" + (int)((1 - plugin.getReputationManager().getCooldownMultiplier(pid)) * 100) + "%");
            }

            // ── ADMIN COMMANDS ────────────────────────────────────

            case "forcecomplete" -> {
                if (!sender.hasPermission("sbquests.admin")) { sender.sendMessage("§cNo permission."); return true; }
                if (args.length < 3) { sender.sendMessage("§cUsage: /quest forcecomplete <player> <questId>"); return true; }
                Player target = Bukkit.getPlayer(args[1]); if (target == null) { sender.sendMessage("§cPlayer not found."); return true; }
                UUID pid = plugin.getQuestEngine().resolveProfileId(target);
                plugin.getQuestRegistry().get(args[2]).ifPresentOrElse(q -> {
                    PlayerQuestProgress prog = plugin.getProgressManager().getOrCreate(pid, args[2]);
                    q.getObjectives().forEach(o -> prog.setProgress(o.getObjectiveId(), o.getRequired()));
                    prog.setStatus(PlayerQuestProgress.Status.COMPLETED);
                    prog.setCompletedAt(System.currentTimeMillis());
                    plugin.getRepository().saveProgress(prog);
                    sender.sendMessage("§a[Quests] Force-completed §e" + args[2] + "§a for §e" + target.getName() + "§a.");
                    target.sendMessage("§6[§eQuests§6] Admin completed quest: §e" + q.getName());
                }, () -> sender.sendMessage("§cQuest not found: " + args[2]));
            }

            case "reset" -> {
                if (!sender.hasPermission("sbquests.admin")) { sender.sendMessage("§cNo permission."); return true; }
                if (args.length < 3) { sender.sendMessage("§cUsage: /quest reset <player> <questId>"); return true; }
                Player target = Bukkit.getPlayer(args[1]); if (target == null) { sender.sendMessage("§cPlayer not found."); return true; }
                UUID pid = plugin.getQuestEngine().resolveProfileId(target);
                PlayerQuestProgress fresh = new PlayerQuestProgress(pid, args[2]);
                plugin.getProgressManager().getOrCreate(pid, args[2]);  // ensure exists
                plugin.getRepository().saveProgress(fresh);
                sender.sendMessage("§a[Quests] Reset §e" + args[2] + "§a for §e" + target.getName() + "§a.");
            }

            case "give" -> {
                if (!sender.hasPermission("sbquests.admin")) { sender.sendMessage("§cNo permission."); return true; }
                if (args.length < 3) { sender.sendMessage("§cUsage: /quest give <player> <questId>"); return true; }
                Player target = Bukkit.getPlayer(args[1]); if (target == null) { sender.sendMessage("§cPlayer not found."); return true; }
                if (plugin.getQuestEngine().startQuest(target, args[2]))
                    sender.sendMessage("§a[Quests] Started §e" + args[2] + "§a for §e" + target.getName() + "§a.");
            }

            case "reload" -> {
                if (!sender.hasPermission("sbquests.admin")) { sender.sendMessage("§cNo permission."); return true; }
                plugin.getQuestRegistry().load();
                sender.sendMessage("§a[Quests] Registry reloaded. §f" + plugin.getQuestRegistry().size() + " §aquests loaded.");
            }

            // ── Runtime quest creation ─────────────────────────────
            case "create" -> {
                if (!sender.hasPermission("sbquests.admin")) { sender.sendMessage("§cNo permission."); return true; }
                if (args.length < 2) { sender.sendMessage("§cUsage: /quest create <id>"); return true; }
                String id = args[1];
                if (plugin.getQuestRegistry().get(id).isPresent()) { sender.sendMessage("§cQuest §e" + id + "§c already exists. Use /quest edit."); return true; }
                builders.put(sender instanceof Player p ? p.getUniqueId() : UUID.nameUUIDFromBytes("console".getBytes()), Quest.builder(id).name("New Quest: " + id).desc("No description yet."));
                sender.sendMessage("§a[Quests] Quest §e" + id + "§a created in builder. Use /quest set* and /quest add* to configure, then /quest save " + id + ".");
            }

            case "save" -> {
                if (!sender.hasPermission("sbquests.admin")) { sender.sendMessage("§cNo permission."); return true; }
                if (args.length < 2) { sender.sendMessage("§cUsage: /quest save <id>"); return true; }
                UUID uid = sender instanceof Player p ? p.getUniqueId() : UUID.nameUUIDFromBytes("console".getBytes());
                Quest.Builder b = builders.remove(uid);
                if (b == null) { sender.sendMessage("§cNo quest in builder. Use /quest create <id> first."); return true; }
                Quest q = b.build();
                plugin.getQuestRegistry().register(q);
                plugin.getRepository().saveAdminQuest(q);
                sender.sendMessage("§a[Quests] Quest §e" + q.getQuestId() + "§a saved and registered!");
            }

            case "setname" -> {
                if (!sender.hasPermission("sbquests.admin")) { sender.sendMessage("§cNo permission."); return true; }
                if (args.length < 3) { sender.sendMessage("§cUsage: /quest setname <id> <name>"); return true; }
                getBuilder(sender, args[1]).ifPresent(b -> { b.name(String.join(" ", Arrays.copyOfRange(args, 2, args.length))); sender.sendMessage("§aName set."); });
            }

            case "setdesc" -> {
                if (!sender.hasPermission("sbquests.admin")) { sender.sendMessage("§cNo permission."); return true; }
                if (args.length < 3) { sender.sendMessage("§cUsage: /quest setdesc <id> <desc>"); return true; }
                getBuilder(sender, args[1]).ifPresent(b -> { b.desc(String.join(" ", Arrays.copyOfRange(args, 2, args.length))); sender.sendMessage("§aDescription set."); });
            }

            case "settype" -> {
                if (!sender.hasPermission("sbquests.admin")) { sender.sendMessage("§cNo permission."); return true; }
                if (args.length < 3) { sender.sendMessage("§cUsage: /quest settype <id> <type>"); return true; }
                getBuilder(sender, args[1]).ifPresent(b -> { try { b.type(QuestType.valueOf(args[2].toUpperCase())); sender.sendMessage("§aType set."); } catch(Exception e){ sender.sendMessage("§cInvalid type. Options: " + Arrays.toString(QuestType.values())); } });
            }

            case "setrepeatable" -> {
                if (!sender.hasPermission("sbquests.admin")) { sender.sendMessage("§cNo permission."); return true; }
                if (args.length < 3) { sender.sendMessage("§cUsage: /quest setrepeatable <id> <true|false>"); return true; }
                getBuilder(sender, args[1]).ifPresent(b -> { if(Boolean.parseBoolean(args[2])) b.repeatable(); sender.sendMessage("§aRepeatable set."); });
            }

            case "addobjective" -> {
                if (!sender.hasPermission("sbquests.admin")) { sender.sendMessage("§cNo permission."); return true; }
                if (args.length < 5) { sender.sendMessage("§cUsage: /quest addobjective <id> <type> <target> <amount>"); return true; }
                getBuilder(sender, args[1]).ifPresent(b -> {
                    try {
                        ObjectiveType ot = ObjectiveType.valueOf(args[2].toUpperCase());
                        long amount = Long.parseLong(args[4]);
                        b.obj(new QuestObjective(args[2].toLowerCase()+"_"+args[3], ot, args[3].toUpperCase(), amount, ot.name().replace("_"," ").toLowerCase()+" "+amount+" "+args[3].toLowerCase(), Map.of()));
                        sender.sendMessage("§aObjective added: §e" + ot.name() + " §f" + args[3] + " x" + amount);
                    } catch(Exception e){ sender.sendMessage("§cError: " + e.getMessage()); }
                });
            }

            case "addreward" -> {
                if (!sender.hasPermission("sbquests.admin")) { sender.sendMessage("§cNo permission."); return true; }
                if (args.length < 4) { sender.sendMessage("§cUsage: /quest addreward <id> coins|item|xp|unlock <args>"); return true; }
                getBuilder(sender, args[1]).ifPresent(b -> {
                    try {
                        QuestReward r = switch (args[2].toLowerCase()) {
                            case "coins"  -> QuestReward.coins(Double.parseDouble(args[3]));
                            case "item"   -> QuestReward.item(args[3], args.length>=5?Double.parseDouble(args[4]):1);
                            case "xp"     -> QuestReward.skillXp(args[3], args.length>=5?Double.parseDouble(args[4]):100);
                            case "unlock" -> QuestReward.recipe(args[3]);
                            case "key"    -> QuestReward.crateKey(args[3]);
                            case "rep"    -> QuestReward.reputation(Double.parseDouble(args[3]));
                            default -> throw new IllegalArgumentException("Unknown reward type: " + args[2]);
                        };
                        b.reward(r);
                        sender.sendMessage("§aReward added: §e" + r.getDisplayName());
                    } catch(Exception e){ sender.sendMessage("§cError: " + e.getMessage()); }
                });
            }

            case "addreq" -> {
                if (!sender.hasPermission("sbquests.admin")) { sender.sendMessage("§cNo permission."); return true; }
                if (args.length < 4) { sender.sendMessage("§cUsage: /quest addreq <id> collection|skill|quest <args>"); return true; }
                getBuilder(sender, args[1]).ifPresent(b -> {
                    try {
                        QuestRequirement r = switch (args[2].toLowerCase()) {
                            case "collection" -> QuestRequirement.collectionTier(args[3], Integer.parseInt(args[4]));
                            case "skill"      -> QuestRequirement.skillLevel(args[3], Integer.parseInt(args[4]));
                            case "quest"      -> QuestRequirement.questDone(args[3]);
                            case "island"     -> QuestRequirement.islandLevel(Integer.parseInt(args[3]));
                            case "item"       -> QuestRequirement.itemOwned(args[3]);
                            case "rep"        -> QuestRequirement.reputation(Integer.parseInt(args[3]));
                            default -> throw new IllegalArgumentException("Unknown req type: " + args[2]);
                        };
                        b.req(r);
                        sender.sendMessage("§aRequirement added: §e" + r.getDisplayName());
                    } catch(Exception e){ sender.sendMessage("§cError: " + e.getMessage()); }
                });
            }

            case "delete" -> {
                if (!sender.hasPermission("sbquests.admin")) { sender.sendMessage("§cNo permission."); return true; }
                if (args.length < 2) { sender.sendMessage("§cUsage: /quest delete <id>"); return true; }
                plugin.getQuestRegistry().remove(args[1]);
                sender.sendMessage("§a[Quests] Quest §e" + args[1] + "§a removed from registry.");
            }

            default -> {
                // Try to open quest detail directly by ID
                if (sender instanceof Player p) {
                    plugin.getQuestRegistry().get(args[0]).ifPresentOrElse(
                        q -> plugin.getQuestDetailGUI().open(p, q),
                        () -> {
                            p.sendMessage("§6/quest §7— open GUI");
                            p.sendMessage("§6/quest list | active | daily | weekly | reputation");
                            p.sendMessage("§6/quest start|claim|abandon|progress <id>");
                        });
                }
            }
        }
        return true;
    }

    private Optional<Quest.Builder> getBuilder(CommandSender sender, String questId) {
        UUID uid = sender instanceof Player p ? p.getUniqueId() : UUID.nameUUIDFromBytes("console".getBytes());
        Quest.Builder b = builders.get(uid);
        if (b == null) { sender.sendMessage("§cNo quest in builder. Use /quest create " + questId + " first."); return Optional.empty(); }
        return Optional.of(b);
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command cmd, String alias, String[] args) {
        if (args.length == 1) {
            List<String> subs = new ArrayList<>(List.of("list","active","start","progress","claim","abandon","daily","weekly","reroll","reputation"));
            if (sender.hasPermission("sbquests.admin"))
                subs.addAll(List.of("forcecomplete","reset","give","reload","create","save","delete","setname","setdesc","settype","setrepeatable","addobjective","addreward","addreq"));
            return subs.stream().filter(s -> s.startsWith(args[0].toLowerCase())).toList();
        }
        if (args.length == 2 && List.of("start","progress","claim","abandon").contains(args[0].toLowerCase()))
            return plugin.getQuestRegistry().getAll().stream().map(Quest::getQuestId).filter(id -> id.startsWith(args[1].toLowerCase())).toList();
        if (args.length == 2 && List.of("forcecomplete","reset","give").contains(args[0].toLowerCase()))
            return Bukkit.getOnlinePlayers().stream().map(Player::getName).filter(n -> n.toLowerCase().startsWith(args[1].toLowerCase())).toList();
        if (args.length == 3 && List.of("forcecomplete","reset","give").contains(args[0].toLowerCase()))
            return plugin.getQuestRegistry().getAll().stream().map(Quest::getQuestId).filter(id -> id.startsWith(args[2].toLowerCase())).toList();
        if (args.length == 3 && args[0].equalsIgnoreCase("settype"))
            return Arrays.stream(QuestType.values()).map(Enum::name).filter(t -> t.startsWith(args[2].toUpperCase())).toList();
        if (args.length == 3 && args[0].equalsIgnoreCase("addobjective"))
            return Arrays.stream(ObjectiveType.values()).map(Enum::name).filter(t -> t.startsWith(args[2].toUpperCase())).toList();
        return List.of();
    }
}
