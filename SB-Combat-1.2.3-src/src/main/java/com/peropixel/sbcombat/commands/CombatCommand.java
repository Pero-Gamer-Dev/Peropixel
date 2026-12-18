package com.peropixel.sbcombat.commands;

import com.peropixel.sbcombat.SBCombat;
import com.peropixel.sbcombat.mobs.*;
import org.bukkit.*;
import org.bukkit.command.*;
import org.bukkit.entity.Player;

import java.util.*;
import java.util.stream.Collectors;

/**
 * /combat — admin command for the combat system.
 *
 * /combat spawn <templateId> [level] [tier] [difficulty]  → spawn at your location
 * /combat kill <all|near|instanceId>                      → kill custom mobs
 * /combat info                                            → info about mob you are looking at
 * /combat list [templateId]                               → list live instances
 * /combat stats                                           → system stats
 * /combat reload                                          → reload templates
 */
public class CombatCommand implements CommandExecutor, TabCompleter {

    private static final List<String> TIERS  = Arrays.stream(MobTier.values()).map(Enum::name).toList();
    private static final List<String> DIFFS  = Arrays.stream(MobDifficulty.values()).map(Enum::name).toList();

    private final SBCombat plugin;

    public CombatCommand(SBCombat plugin) { this.plugin = plugin; }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!sender.hasPermission("sbcombat.admin")) { sender.sendMessage("§cNo permission."); return true; }

        if (args.length == 0) { showHelp(sender); return true; }

        switch (args[0].toLowerCase()) {

            // ── spawn ─────────────────────────────────────────────
            case "spawn" -> {
                if (!(sender instanceof Player p)) { sender.sendMessage("§cPlayers only."); return true; }
                if (args.length < 2) {
                    p.sendMessage("§cUsage: /combat spawn <templateId> [amount] [level] [tier] [difficulty]");
                    return true;
                }
                String templateId = args[1];
                if (plugin.getMobRegistry().getTemplate(templateId).isEmpty()) {
                    p.sendMessage("§cUnknown template: §e" + templateId); return true;
                }
                // Flexible: /combat spawn id amount level  OR  /combat spawn id level tier
                int amount = 1;
                int level = 1;
                MobTier tier = MobTier.COMMON;
                MobDifficulty diff = MobDifficulty.NORMAL;
                int idx = 2;
                if (args.length >= 3) {
                    int first = parseInt(args[2], -1);
                    if (first > 0 && first <= 30 && args.length >= 4) {
                        // treat as amount if next looks like level or end
                        amount = Math.min(30, first);
                        level = args.length >= 4 ? Math.max(1, parseInt(args[3], 1)) : 1;
                        idx = 4;
                    } else {
                        level = Math.max(1, first > 0 ? first : 1);
                        idx = 3;
                    }
                }
                if (args.length > idx) tier = parseTier(args[idx]);
                if (args.length > idx + 1) diff = parseDiff(args[idx + 1]);

                int spawned = 0;
                for (int i = 0; i < amount; i++) {
                    try {
                        Location loc = p.getLocation().clone().add(
                            (Math.random() - 0.5) * 3, 0, (Math.random() - 0.5) * 3);
                        CustomMob mob = plugin.getMobFactory().spawn(templateId, level, tier, diff, loc);
                        if (mob != null) spawned++;
                    } catch (Exception e) {
                        p.sendMessage("§cSpawn error: " + e.getMessage());
                        break;
                    }
                }
                p.sendMessage("§a[Combat] Spawned §e" + spawned + "x §f" + templateId + " §7(level " + level + ")");
            }

            // ── kill ──────────────────────────────────────────────
            case "kill" -> {
                String target = args.length >= 2 ? args[1].toLowerCase() : "near";
                int killed = 0;
                if (target.equals("all")) {
                    for (CustomMob mob : new ArrayList<>(plugin.getMobRegistry().getAllInstances())) {
                        if (mob.getEntity() != null) mob.getEntity().remove();
                        plugin.getMobRegistry().removeInstance(mob.getInstanceId());
                        killed++;
                    }
                    sender.sendMessage("§a[Combat] Killed §e" + killed + " §acustom mobs.");
                } else if (target.equals("near") && sender instanceof Player p) {
                    for (CustomMob mob : new ArrayList<>(plugin.getMobRegistry().getAllInstances())) {
                        if (!mob.isLoaded()) continue;
                        if (mob.getEntity().getLocation().distanceSquared(p.getLocation()) > 2500) continue;
                        if (mob.getEntity() != null) mob.getEntity().remove();
                        plugin.getMobRegistry().removeInstance(mob.getInstanceId()); killed++;
                    }
                    sender.sendMessage("§a[Combat] Killed §e" + killed + " §acustom mobs nearby.");
                } else {
                    plugin.getMobRegistry().getByInstance(args[1]).ifPresentOrElse(mob -> {
                        mob.setCurrentHealth(0);
                        if (mob.getEntity() != null) mob.getEntity().remove();
                        plugin.getMobRegistry().removeInstance(mob.getInstanceId());
                        sender.sendMessage("§a[Combat] Killed §e" + mob.getDisplayName());
                    }, () -> sender.sendMessage("§cInstance not found: §e" + args[1]));
                }
            }

            // ── info ──────────────────────────────────────────────
            case "info" -> {
                if (!(sender instanceof Player p)) { sender.sendMessage("§cPlayers only."); return true; }
                // Get mob player is looking at
                plugin.getMobRegistry().getAllInstances().stream()
                    .filter(mob -> mob.isLoaded())
                    .min(Comparator.comparingDouble(mob ->
                        mob.getEntity().getLocation().distanceSquared(p.getLocation())))
                    .ifPresentOrElse(mob -> {
                        sender.sendMessage("§6─── §eCombat Mob Info §6───");
                        sender.sendMessage("  §7ID: §e" + mob.getInstanceId().substring(0,8));
                        sender.sendMessage("  §7Template: §f" + mob.getMobId());
                        sender.sendMessage("  §7Level: §f" + mob.getLevel() + " | Tier: " + mob.getTier().getColor() + mob.getTier().getDisplayName());
                        sender.sendMessage("  §7Difficulty: §f" + mob.getDifficulty().getDisplayName());
                        sender.sendMessage("  §7HP: §a" + String.format("%.1f",mob.getCurrentHealth()) + "§7/§f" + String.format("%.1f",mob.getMaxHealth()));
                        sender.sendMessage("  §7Damage: §c" + String.format("%.1f",mob.getStats().getDamage())
                            + " §7Defense: §b" + String.format("%.1f",mob.getStats().getDefense()));
                        sender.sendMessage("  §7State: §e" + mob.getCombatState());
                        sender.sendMessage("  §7Abilities: §f" + String.join(", ", mob.getActiveAbilityIds()));
                        sender.sendMessage("  §7Contributors: §f" + mob.getDamageContribution().size());
                    }, () -> sender.sendMessage("§cNo custom mobs nearby."));
            }

            // ── list ──────────────────────────────────────────────
            case "list" -> {
                var instances = plugin.getMobRegistry().getAllInstances();
                String filter = args.length >= 2 ? args[1].toLowerCase() : null;
                var filtered = instances.stream()
                    .filter(m -> filter == null || m.getMobId().contains(filter))
                    .sorted(Comparator.comparing(CustomMob::getMobId))
                    .toList();
                sender.sendMessage("§6─── §eLive Mobs §7(" + filtered.size() + "/" + instances.size() + ") §6───");
                filtered.stream().limit(20).forEach(mob ->
                    sender.sendMessage("  §8" + mob.getInstanceId().substring(0,8)
                        + " §e" + mob.getMobId()
                        + " §7Lv." + mob.getLevel()
                        + " " + mob.getTier().getColor() + mob.getTier().name()
                        + " §7HP: §a" + (int)mob.getCurrentHealth() + "§7/§f" + (int)mob.getMaxHealth()
                        + " §7[" + mob.getCombatState() + "]"));
                if (filtered.size() > 20) sender.sendMessage("  §8... and " + (filtered.size()-20) + " more");
            }

            // ── stats ─────────────────────────────────────────────
            case "stats" -> {
                sender.sendMessage("§6─── §eSB-Combat Stats §6───");
                sender.sendMessage("  §7Templates: §e" + plugin.getMobRegistry().getAllTemplates().size());
                sender.sendMessage("  §7Live mobs: §e" + plugin.getMobRegistry().instanceCount());
                sender.sendMessage("  §7Abilities: §e" + plugin.getAbilityEngine().getAll().size());
                Map<MobTier, Long> byTier = plugin.getMobRegistry().getAllInstances().stream()
                    .collect(Collectors.groupingBy(CustomMob::getTier, Collectors.counting()));
                byTier.forEach((t,c) -> sender.sendMessage("  " + t.getColor() + t.getDisplayName() + ": §f" + c));
            }

            // ── reload ────────────────────────────────────────────
            
            case "autospawn", "as" -> {
                if (args.length < 2) {
                    sender.sendMessage("§e/combat autospawn create <id> <template> [maxAlive] [level]");
                    sender.sendMessage("§e/combat autospawn enable|disable|remove <id>");
                    sender.sendMessage("§e/combat autospawn list");
                    return true;
                }
                String sub = args[1].toLowerCase();
                var asm = plugin.getAutoSpawnManager();
                switch (sub) {
                    case "create" -> {
                        if (!(sender instanceof Player p)) { sender.sendMessage("§cPlayers only."); return true; }
                        if (args.length < 4) { p.sendMessage("§cUsage: /combat autospawn create <id> <template> [maxAlive] [level]"); return true; }
                        String id = args[2];
                        String template = args[3];
                        int max = args.length >= 5 ? parseInt(args[4], 5) : 5;
                        int level = args.length >= 6 ? parseInt(args[5], 1) : 1;
                        if (plugin.getMobRegistry().getTemplate(template).isEmpty()) {
                            p.sendMessage("§cUnknown template: " + template); return true;
                        }
                        var sp = asm.createAt(id, template, p.getLocation(), level, max);
                        p.sendMessage("§a[Combat] Auto-spawn §e" + sp.id + " §acreated (max " + sp.maxAlive + ", level " + sp.level + ")");
                    }
                    case "enable" -> {
                        if (args.length < 3) { sender.sendMessage("§cUsage: /combat autospawn enable <id>"); return true; }
                        boolean ok = asm.setEnabled(args[2], true);
                        sender.sendMessage(ok ? "§aEnabled." : "§cNot found.");
                    }
                    case "disable" -> {
                        if (args.length < 3) { sender.sendMessage("§cUsage: /combat autospawn disable <id>"); return true; }
                        boolean ok = asm.setEnabled(args[2], false);
                        sender.sendMessage(ok ? "§aDisabled." : "§cNot found.");
                    }
                    case "remove", "delete" -> {
                        if (args.length < 3) { sender.sendMessage("§cUsage: /combat autospawn remove <id>"); return true; }
                        boolean ok = asm.remove(args[2]);
                        sender.sendMessage(ok ? "§aRemoved." : "§cNot found.");
                    }
                    case "list" -> {
                        sender.sendMessage("§6Auto-spawn points:");
                        for (var sp : asm.all()) {
                            sender.sendMessage(" §e" + sp.id + " §7→ §f" + sp.templateId
                                + " §8(max=" + sp.maxAlive + ", lvl=" + sp.level + ", " + (sp.enabled ? "§aON" : "§cOFF") + "§8)");
                        }
                    }
                    default -> sender.sendMessage("§cUnknown autospawn subcommand.");
                }
            }

case "reload" -> {
                plugin.getMobRegistry().loadDefaultTemplates();
                sender.sendMessage("§a[Combat] Templates reloaded — " + plugin.getMobRegistry().getAllTemplates().size() + " loaded.");
            }

            default -> showHelp(sender);
        }
        return true;
    }

    private void showHelp(CommandSender s) {
        s.sendMessage("§6─── §eSB-Combat Commands §6───");
        s.sendMessage("§e/combat spawn §f<id> [level] [tier] [diff]");
        s.sendMessage("§e/combat kill §fall | near | <instanceId>");
        s.sendMessage("§e/combat info §7— info on nearest custom mob");
        s.sendMessage("§e/combat list §f[templateId]");
        s.sendMessage("§e/combat stats §7— system overview");
        s.sendMessage("§e/combat autospawn §fcreate <id> <template> [maxAlive] [level] §7| enable|disable|remove <id> | list");
        s.sendMessage("§e/combat reload §7— reload mob templates");
    }

    private int parseInt(String s, int def) { try { return Integer.parseInt(s); } catch (Exception e) { return def; } }
    private MobTier parseTier(String s) { try { return MobTier.valueOf(s.toUpperCase()); } catch (Exception e) { return MobTier.COMMON; } }
    private MobDifficulty parseDiff(String s) { try { return MobDifficulty.valueOf(s.toUpperCase()); } catch (Exception e) { return MobDifficulty.NORMAL; } }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command cmd, String alias, String[] args) {
        if (!sender.hasPermission("sbcombat.admin")) return List.of();
        if (args.length == 1) return List.of("spawn","kill","info","list","stats","autospawn","reload").stream().filter(s->s.startsWith(args[0].toLowerCase())).toList();
        if (args.length == 2 && args[0].equalsIgnoreCase("spawn"))
            return plugin.getMobRegistry().getAllTemplates().stream().map(MobTemplate::getTemplateId).filter(id->id.startsWith(args[1].toLowerCase())).toList();
        if (args.length == 2 && args[0].equalsIgnoreCase("kill"))
            return List.of("all","near");
        if (args.length == 2 && (args[0].equalsIgnoreCase("autospawn") || args[0].equalsIgnoreCase("as")))
            return List.of("create","enable","disable","remove","list").stream().filter(x->x.startsWith(args[1].toLowerCase())).toList();
        if (args.length == 3 && (args[0].equalsIgnoreCase("autospawn") || args[0].equalsIgnoreCase("as"))
                && !args[1].equalsIgnoreCase("create") && !args[1].equalsIgnoreCase("list"))
            return plugin.getAutoSpawnManager().all().stream().map(sp->sp.id).filter(x->x.startsWith(args[2].toLowerCase())).toList();
        if (args.length == 4 && (args[0].equalsIgnoreCase("autospawn") || args[0].equalsIgnoreCase("as")) && args[1].equalsIgnoreCase("create"))
            return plugin.getMobRegistry().getAllTemplates().stream().map(MobTemplate::getTemplateId).filter(id->id.startsWith(args[3].toLowerCase())).toList();
        if (args.length == 3 && args[0].equalsIgnoreCase("spawn"))
            return List.of("1","5","10","20","50","100");
        if (args.length == 4 && args[0].equalsIgnoreCase("spawn"))
            return TIERS.stream().filter(t->t.startsWith(args[3].toUpperCase())).toList();
        if (args.length == 5 && args[0].equalsIgnoreCase("spawn"))
            return DIFFS.stream().filter(d->d.startsWith(args[4].toUpperCase())).toList();
        return List.of();
    }
}
