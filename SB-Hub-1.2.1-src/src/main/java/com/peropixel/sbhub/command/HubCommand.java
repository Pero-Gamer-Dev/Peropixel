package com.peropixel.sbhub.command;

import com.peropixel.sbhub.SBHub;
import com.peropixel.sbhub.util.ColorUtil;
import com.peropixel.sbhub.model.npc.*;
import com.peropixel.sbhub.model.bazaar.*;
import org.bukkit.*;
import org.bukkit.command.*;
import org.bukkit.entity.Player;

import java.util.*;

/**
 * /hub — master admin command.
 * /bazaar — open Bazaar GUI.
 * /shop [id] — open Shop GUI.
 *
 * NPC subcommands:
 *   /hub npc create <id> <type> [name]        → create player-skin NPC at your position
 *   /hub npc delete <id>                      → remove NPC
 *   /hub npc move <id>                        → teleport NPC to your position
 *   /hub npc list                             → list all NPCs
 *   /hub npc info <id>                        → details
 *   /hub npc setname <id> <name>              → rename
 *   /hub npc skin <id> <playerName>           → set Mojang player skin
 *   /hub npc setcmd <id> <command...>         → bind a command (run as player on right-click)
 *   /hub npc clearcmd <id>                    → remove bound command, restore default routing
 *   /hub npc setdialogue <id> <dialogueId>    → link dialogue tree
 *   /hub npc setshop <id> <shopId>            → link shop
 *   /hub npc enable <id>                      → re-enable disabled NPC
 *   /hub npc disable <id>                     → hide NPC (no despawn prompt)
 *   /hub npc setperm <id> <permission>        → require permission to interact
 *   /hub npc clearperm <id>                   → remove permission requirement
 *
 * Bazaar admin:
 *   /hub bazaar price <productId>
 *   /hub bazaar setprice <id> <buy> <sell>
 *   /hub bazaar list
 *
 * /hub reload
 */
public class HubCommand implements CommandExecutor, TabCompleter {

    private static final List<String> NPC_TYPES = Arrays.stream(NpcType.values()).map(Enum::name).toList();
    private static final List<String> NPC_SUBS  = List.of(
        "create","delete","move","list","info",
        "setname","sethologram","skin","setcmd","clearcmd",
        "setdialogue","setshop","enable","disable","enableall","disableall","setperm","clearperm","colors","cleanup"
    );

    private final SBHub plugin;

    public HubCommand(SBHub plugin) { this.plugin = plugin; }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        String lbl = cmd.getName().toLowerCase();

        // ── /bazaar ───────────────────────────────────────────────
        if (lbl.equals("bazaar")) {
            if (!(sender instanceof Player p)) { sender.sendMessage("§cPlayers only."); return true; }
            plugin.getBazaarGUI().open(p); return true;
        }

        // ── /shop [id] ────────────────────────────────────────────
        if (lbl.equals("shop")) {
            if (!(sender instanceof Player p)) { sender.sendMessage("§cPlayers only."); return true; }
            String shopId = args.length >= 1 ? args[0] : plugin.getConfig().getString("shops.default-shop", "general");
            plugin.getShopGUI().open(p, shopId); return true;
        }

        // ── /hub ──────────────────────────────────────────────────
        if (args.length == 0) { showHelp(sender); return true; }

        switch (args[0].toLowerCase()) {

            case "npc" -> {
                if (!sender.hasPermission("sbhub.admin")) { sender.sendMessage("§cNo permission."); return true; }
                if (args.length < 2) { showNpcHelp(sender); return true; }
                handleNpc(sender, args);
            }

            case "bazaar" -> {
                if (args.length < 2) {
                    if (sender instanceof Player p) plugin.getBazaarGUI().open(p);
                    return true;
                }
                if (!sender.hasPermission("sbhub.admin")) { sender.sendMessage("§cNo permission."); return true; }
                handleBazaarAdmin(sender, args);
            }

            case "shop" -> {
                if (!(sender instanceof Player p)) { sender.sendMessage("§cPlayers only."); return true; }
                String shopId = args.length >= 2 ? args[1] : plugin.getConfig().getString("shops.default-shop", "general");
                plugin.getShopGUI().open(p, shopId);
            }

            case "reload" -> {
                if (!sender.hasPermission("sbhub.admin")) { sender.sendMessage("§cNo permission."); return true; }
                plugin.reloadConfig();
                plugin.getHubRegistry().load();
                plugin.getRepository().loadBazaarPrices();
                plugin.getNpcManager().reloadAll();
                sender.sendMessage("§a[Hub] Registry, prices and NPCs reloaded.");
            }

            // ── /hub spawn  (all players) ─────────────────────────
            case "spawn" -> {
                if (!(sender instanceof Player p)) { sender.sendMessage("§cPlayers only."); return true; }
                if (!p.hasPermission("sbhub.spawn")) { p.sendMessage("§cNo permission."); return true; }
                teleportToHubSpawn(p);
            }

            case "souls" -> {
                if (!(sender instanceof Player p)) { sender.sendMessage("§cPlayers only."); return true; }
                plugin.getMagicSoulManager().showStatus(p);
            }

            case "soul" -> {
                if (!(sender instanceof Player p)) { sender.sendMessage("§cPlayers only."); return true; }
                if (!p.hasPermission("sbhub.admin")) { p.sendMessage("§cNo permission."); return true; }
                if (args.length < 2) { p.sendMessage("§cUsage: /hub soul <spawn|remove> <id>"); return true; }
                String sub = args[1].toLowerCase();
                if (sub.equals("spawn")) {
                    if (args.length < 3) { p.sendMessage("§cUsage: /hub soul spawn <id>"); return true; }
                    String id = args[2];
                    if (plugin.getMagicSoulManager().spawn(id, p.getLocation())) {
                        p.sendMessage("§a✦ Soul §e" + id + " §aspawned at your location.");
                    } else {
                        p.sendMessage("§cSoul §e" + id + " §calready exists.");
                    }
                } else if (sub.equals("remove")) {
                    if (args.length < 3) { p.sendMessage("§cUsage: /hub soul remove <id>"); return true; }
                    String id = args[2];
                    if (plugin.getMagicSoulManager().remove(id)) {
                        p.sendMessage("§a✦ Soul §e" + id + " §aremoved.");
                    } else {
                        p.sendMessage("§cSoul §e" + id + " §cnot found.");
                    }
                } else {
                    p.sendMessage("§cUsage: /hub soul <spawn|remove> <id>");
                }
            }

            // ── /hub setspawn  (admin) ────────────────────────────

            case "barn" -> {
                if (!(sender instanceof Player p)) { sender.sendMessage("§cPlayers only."); return true; }
                if (!p.hasPermission("sbhub.spawn") && !p.hasPermission("sbhub.barn")) {
                    p.sendMessage("§cNo permission."); return true;
                }
                teleportToNamedSpawn(p, "barn", "Barn");
            }

            case "setbarnspawn" -> {
                if (!(sender instanceof Player p)) { sender.sendMessage("§cPlayers only."); return true; }
                if (!p.hasPermission("sbhub.admin")) { p.sendMessage("§cNo permission."); return true; }
                Location loc = p.getLocation();
                plugin.getConfig().set("barn.world", loc.getWorld().getName());
                plugin.getConfig().set("barn.x", loc.getX());
                plugin.getConfig().set("barn.y", loc.getY());
                plugin.getConfig().set("barn.z", loc.getZ());
                plugin.getConfig().set("barn.yaw", loc.getYaw());
                plugin.getConfig().set("barn.pitch", loc.getPitch());
                plugin.saveConfig();
                p.sendMessage("§a[Hub] Barn spawn set to §e"
                    + loc.getWorld().getName() + " §7"
                    + String.format("%.1f, %.1f, %.1f", loc.getX(), loc.getY(), loc.getZ()));
            }
            case "setspawn" -> {
                if (!(sender instanceof Player p)) { sender.sendMessage("§cPlayers only."); return true; }
                if (!p.hasPermission("sbhub.admin")) { p.sendMessage("§cNo permission."); return true; }
                Location loc = p.getLocation();
                plugin.getConfig().set("spawn.world", loc.getWorld().getName());
                plugin.getConfig().set("spawn.x", loc.getX());
                plugin.getConfig().set("spawn.y", loc.getY());
                plugin.getConfig().set("spawn.z", loc.getZ());
                plugin.getConfig().set("spawn.yaw", loc.getYaw());
                plugin.getConfig().set("spawn.pitch", loc.getPitch());
                plugin.saveConfig();
                p.sendMessage("§a[Hub] Hub spawn set to §e"
                    + loc.getWorld().getName() + " §7"
                    + String.format("%.1f, %.1f, %.1f", loc.getX(), loc.getY(), loc.getZ()));
            }

            default -> showHelp(sender);
        }
        return true;
    }

    // ------------------------------------------------------------------
    // NPC subcommands
    // ------------------------------------------------------------------

    private void handleNpc(CommandSender sender, String[] args) {
        // Support alternate order: /hub npc <npcId> setdialogue <dialogueId>
        final String[] a;
        final String sub;
        if (!NPC_SUBS.contains(args[1].toLowerCase()) && args.length >= 3
            && NPC_SUBS.contains(args[2].toLowerCase())) {
            String[] reordered = new String[args.length];
            reordered[0] = args[0];
            reordered[1] = args[2].toLowerCase();
            reordered[2] = args[1];
            System.arraycopy(args, 3, reordered, 3, args.length - 3);
            a = reordered;
            sub = reordered[1];
        } else {
            a = args;
            sub = args[1].toLowerCase();
        }

        switch (sub) {

            // ── create ────────────────────────────────────────────
            case "create" -> {
                if (!(sender instanceof Player p)) { sender.sendMessage("§cPlayers only."); return; }
                if (args.length < 4) {
                    p.sendMessage("§cUsage: §e/hub npc create <id> <type> [displayName]");
                    p.sendMessage("§7Types: §f" + String.join("§7, §f", NPC_TYPES));
                    return;
                }
                String id = a[2];
                if (plugin.getNpcManager().get(id).isPresent()) {
                    p.sendMessage("§cNPC §e" + id + "§c already exists. Use /hub npc delete first."); return;
                }
                NpcType type;
                try { type = NpcType.valueOf(a[3].toUpperCase()); }
                catch (Exception e) {
                    p.sendMessage("§cInvalid type '§f" + a[3] + "§c'. Valid types:");
                    p.sendMessage("§7" + String.join(", ", NPC_TYPES)); return;
                }
                String name = args.length >= 5
                    ? String.join(" ", Arrays.copyOfRange(args, 4, args.length))
                    : type.getDisplayName();

                NpcDefinition def = plugin.getNpcManager().createNpc(id, type, p.getLocation(), name);
                p.sendMessage("§a✦ NPC created!");
                p.sendMessage("  §7ID: §e" + id);
                p.sendMessage("  §7Type: " + type.getColor() + type.getDisplayName());
                p.sendMessage("  §7Name: §f" + name);
                p.sendMessage("  §7Location: §f" + p.getWorld().getName() + " " + String.format("%.1f,%.1f,%.1f", p.getX(), p.getY(), p.getZ()));
                p.sendMessage("");
                p.sendMessage("§7Next steps:");
                p.sendMessage("  §e/hub npc skin §f" + id + " §e<playerName>  §7— give it a skin");
                p.sendMessage("  §e/hub npc setcmd §f" + id + " §e<command>    §7— bind a command");
                p.sendMessage("  §e/hub npc setdialogue §f" + id + " §e<id>    §7— link a dialogue");
            }

            // ── delete ────────────────────────────────────────────
            case "delete" -> {
                if (args.length < 3) { sender.sendMessage("§cUsage: /hub npc delete <id>"); return; }
                if (plugin.getNpcManager().get(a[2]).isEmpty()) { sender.sendMessage("§cNPC not found: §e" + a[2]); return; }
                plugin.getNpcManager().deleteNpc(a[2]);
                sender.sendMessage("§a[Hub] NPC §e" + a[2] + " §adeleted.");
            }

            // ── move ──────────────────────────────────────────────
            case "move" -> {
                if (!(sender instanceof Player p)) { sender.sendMessage("§cPlayers only."); return; }
                if (args.length < 3) { p.sendMessage("§cUsage: /hub npc move <id>"); return; }
                if (plugin.getNpcManager().get(a[2]).isEmpty()) { p.sendMessage("§cNPC not found: §e" + a[2]); return; }
                plugin.getNpcManager().moveNpc(a[2], p.getLocation());
                p.sendMessage("§a[Hub] NPC §e" + a[2] + " §amoved to your position.");
            }

            // ── list ──────────────────────────────────────────────
            case "list" -> {
                Collection<NpcDefinition> npcs = plugin.getNpcManager().getAll();
                sender.sendMessage("§6─── §eNPCs §7(" + npcs.size() + ") §6───");
                npcs.stream().sorted(Comparator.comparing(NpcDefinition::getNpcId)).forEach(def ->
                    sender.sendMessage("  " + (def.isEnabled() ? "§a■" : "§c■")
                        + " §e" + def.getNpcId()
                        + " §8(" + def.getType().getColor() + def.getType().name() + "§8)"
                        + " §7skin=§f" + def.getSkinName()
                        + (def.getExtra("npc_command").isBlank() ? "" : " §7cmd=§f" + def.getExtra("npc_command"))
                        + " §7@ §f" + def.getWorldName() + " " + (int)def.getX() + "," + (int)def.getY() + "," + (int)def.getZ()));
            }

            // ── info ──────────────────────────────────────────────
            case "info" -> {
                if (args.length < 3) { sender.sendMessage("§cUsage: /hub npc info <id>"); return; }
                plugin.getNpcManager().get(a[2]).ifPresentOrElse(def -> {
                    sender.sendMessage("§6─── §eNPC: §f" + def.getNpcId() + " §6───");
                    sender.sendMessage("  §7Display Name: §f" + def.getDisplayName());
                    sender.sendMessage("  §7Type:    " + def.getType().getColor() + def.getType().getDisplayName());
                    sender.sendMessage("  §7Enabled: " + (def.isEnabled() ? "§aYes" : "§cNo"));
                    sender.sendMessage("  §7Skin:    §f" + def.getSkinName());
                    sender.sendMessage("  §7World:   §f" + def.getWorldName() + " §7at §f"
                        + String.format("%.1f, %.1f, %.1f", def.getX(), def.getY(), def.getZ()));
                    String cmd = def.getExtra("npc_command");
                    sender.sendMessage("  §7Command: " + (cmd.isBlank() ? "§8(default type routing)" : "§f/" + cmd));
                    if (def.getLinkedDialogueId() != null) sender.sendMessage("  §7Dialogue: §f" + def.getLinkedDialogueId());
                    if (def.getLinkedShopId()    != null) sender.sendMessage("  §7Shop:     §f" + def.getLinkedShopId());
                    if (def.getPermission()       != null) sender.sendMessage("  §7Permission: §f" + def.getPermission());
                }, () -> sender.sendMessage("§cNPC not found: §e" + a[2]));
            }

            // ── setname ───────────────────────────────────────────
            case "setname" -> {
                if (args.length < 4) { sender.sendMessage("§cUsage: /hub npc setname <id> <name>"); return; }
                plugin.getNpcManager().get(a[2]).ifPresentOrElse(def -> {
                    String rawName = String.join(" ", Arrays.copyOfRange(args, 3, args.length));
                    def.setDisplayName(rawName); // store raw with & codes
                    plugin.getRepository().saveNpc(def);
                    plugin.getNpcManager().despawnNpc(def.getNpcId());
                    plugin.getNpcManager().spawnNpc(def);
                    sender.sendMessage("§a[Hub] NPC §e" + a[2] + " §arenamed to " + ColorUtil.translate(rawName));
                }, () -> sender.sendMessage("§cNPC not found: §e" + a[2]));
            }

            // ── skin ──────────────────────────────────────────────
            case "skin" -> {
                if (args.length < 4) {
                    sender.sendMessage("§cUsage: §e/hub npc skin <id> <playerName>");
                    sender.sendMessage("§7Fetches the Mojang skin for <playerName> and applies it to the NPC.");
                    sender.sendMessage("§7Example: §e/hub npc skin bazaar_npc Notch");
                    return;
                }
                if (plugin.getNpcManager().get(a[2]).isEmpty()) { sender.sendMessage("§cNPC not found: §e" + a[2]); return; }
                String skinTarget = a[3];
                sender.sendMessage("§7[Hub] Fetching skin for §e" + skinTarget + "§7... (may take a moment)");
                plugin.getNpcManager().setSkin(a[2], skinTarget);
                sender.sendMessage("§a[Hub] Skin set to §e" + skinTarget + " §afor NPC §e" + a[2] + "§a. Respawning NPC...");
            }

            // ── setcmd ────────────────────────────────────────────
            case "setcmd" -> {
                if (args.length < 4) {
                    sender.sendMessage("§cUsage: §e/hub npc setcmd <id> <command>");
                    sender.sendMessage("§7The command runs AS the clicking player (no leading /).");
                    sender.sendMessage("§7Examples:");
                    sender.sendMessage("  §e/hub npc setcmd shop_npc shop          §7— opens /shop");
                    sender.sendMessage("  §e/hub npc setcmd quest_npc quest        §7— opens /quest");
                    sender.sendMessage("  §e/hub npc setcmd skill_npc skills       §7— opens /skills");
                    sender.sendMessage("  §e/hub npc setcmd bank_npc bank          §7— opens /bank");
                    sender.sendMessage("  §e/hub npc setcmd ah_npc ah              §7— opens /ah");
                    sender.sendMessage("  §e/hub npc setcmd island_npc island      §7— opens /island");
                    sender.sendMessage("  §e/hub npc setcmd craft_npc crafting     §7— opens /crafting");
                    sender.sendMessage("  §e/hub npc setcmd minion_npc minion      §7— opens /minion");
                    sender.sendMessage("  §e/hub npc setcmd col_npc collection     §7— opens /collection");
                    sender.sendMessage("  §e/hub npc setcmd ench_npc enchant       §7— opens /enchant");
                    return;
                }
                plugin.getNpcManager().get(a[2]).ifPresentOrElse(def -> {
                    String command = String.join(" ", Arrays.copyOfRange(args, 3, args.length));
                    plugin.getNpcManager().setCommand(a[2], command);
                    sender.sendMessage("§a[Hub] NPC §e" + a[2] + " §awill now run: §f/" + command);
                    sender.sendMessage("§7(Runs as the clicking player — their permissions apply)");
                }, () -> sender.sendMessage("§cNPC not found: §e" + a[2]));
            }

            // ── clearcmd ──────────────────────────────────────────
            case "clearcmd" -> {
                if (args.length < 3) { sender.sendMessage("§cUsage: /hub npc clearcmd <id>"); return; }
                plugin.getNpcManager().get(a[2]).ifPresentOrElse(def -> {
                    plugin.getNpcManager().setCommand(a[2], "");
                    sender.sendMessage("§a[Hub] Command cleared for NPC §e" + a[2] + "§a. Default type routing restored.");
                }, () -> sender.sendMessage("§cNPC not found: §e" + a[2]));
            }

            // ── setdialogue ───────────────────────────────────────
            case "setdialogue" -> {
                if (args.length < 4) {
                    sender.sendMessage("§cUsage: §e/hub npc setdialogue <npcId> <dialogueId>");
                    sender.sendMessage("§7Built-in dialogues: §ftutorial_guide§7, §fquest_giver_main§7, §fbazaar_npc_main");
                    return;
                }
                String npcId = a[2];
                String dialogueId = a[3];
                // Validate dialogue exists
                if (plugin.getHubRegistry().getDialogue(dialogueId).isEmpty()) {
                    sender.sendMessage("§cDialogue §e" + dialogueId + " §cnot found.");
                    sender.sendMessage("§7Built-in: §ftutorial_guide§7, §fquest_giver_main§7, §fbazaar_npc_main");
                    return;
                }
                plugin.getNpcManager().get(npcId).ifPresentOrElse(def -> {
                    def.setLinkedDialogueId(dialogueId);
                    def.setType(NpcType.DIALOGUE);
                    // Clear bound command so dialogue is not overridden on click
                    def.setExtra("npc_command", "");
                    plugin.getRepository().saveNpc(def);
                    sender.sendMessage("§a[Hub] NPC §e" + npcId + " §alinked to dialogue §f" + dialogueId);
                    sender.sendMessage("§7Right-click the NPC to start the dialogue. Bound command cleared.");
                }, () -> sender.sendMessage("§cNPC not found: §e" + npcId));
            }

            // ── setshop ───────────────────────────────────────────
            case "setshop" -> {
                if (args.length < 4) { sender.sendMessage("§cUsage: /hub npc setshop <id> <shopId>"); return; }
                plugin.getNpcManager().get(a[2]).ifPresentOrElse(def -> {
                    def.setLinkedShopId(a[3]);
                    def.setType(NpcType.SHOP);
                    plugin.getRepository().saveNpc(def);
                    sender.sendMessage("§a[Hub] NPC §e" + a[2] + " §alinked to shop §f" + a[3]);
                }, () -> sender.sendMessage("§cNPC not found: §e" + a[2]));
            }

            // ── enable / disable ──────────────────────────────────
            case "enable" -> {
                if (args.length < 3) { sender.sendMessage("§cUsage: /hub npc enable <id>"); return; }
                plugin.getNpcManager().get(a[2]).ifPresentOrElse(def -> {
                    def.setEnabled(true); plugin.getRepository().saveNpc(def); plugin.getNpcManager().spawnNpc(def);
                    sender.sendMessage("§a[Hub] NPC §e" + a[2] + " §aenabled and spawned.");
                }, () -> sender.sendMessage("§cNPC not found: §e" + a[2]));
            }
            case "disable" -> {
                if (args.length < 3) { sender.sendMessage("§cUsage: /hub npc disable <id>"); return; }
                plugin.getNpcManager().get(a[2]).ifPresentOrElse(def -> {
                    def.setEnabled(false); plugin.getNpcManager().despawnNpc(def.getNpcId()); plugin.getRepository().saveNpc(def);
                    sender.sendMessage("§c[Hub] NPC §e" + a[2] + " §cdisabled and despawned.");
                }, () -> sender.sendMessage("§cNPC not found: §e" + a[2]));
            }


            case "enableall" -> {
                int n = 0;
                for (NpcDefinition def : plugin.getNpcManager().getAll()) {
                    if (!def.isEnabled()) {
                        def.setEnabled(true);
                        plugin.getRepository().saveNpc(def);
                        plugin.getNpcManager().spawnNpc(def);
                        n++;
                    } else {
                        plugin.getNpcManager().spawnNpc(def);
                    }
                }
                sender.sendMessage("§a[Hub] Enabled/respawned NPCs. Newly enabled: §e" + n);
            }
            case "disableall" -> {
                int n = 0;
                for (NpcDefinition def : plugin.getNpcManager().getAll()) {
                    if (def.isEnabled()) {
                        def.setEnabled(false);
                        plugin.getNpcManager().despawnNpc(def.getNpcId());
                        plugin.getRepository().saveNpc(def);
                        n++;
                    }
                }
                sender.sendMessage("§c[Hub] Disabled §e" + n + " §cNPCs.");
            }
            // ── setperm / clearperm ───────────────────────────────
            case "setperm" -> {
                if (args.length < 4) { sender.sendMessage("§cUsage: /hub npc setperm <id> <permission>"); return; }
                plugin.getNpcManager().get(a[2]).ifPresentOrElse(def -> {
                    def.setPermission(a[3]); plugin.getRepository().saveNpc(def);
                    sender.sendMessage("§a[Hub] NPC §e" + a[2] + " §arequires permission: §f" + a[3]);
                }, () -> sender.sendMessage("§cNPC not found: §e" + a[2]));
            }
            case "clearperm" -> {
                if (args.length < 3) { sender.sendMessage("§cUsage: /hub npc clearperm <id>"); return; }
                plugin.getNpcManager().get(a[2]).ifPresentOrElse(def -> {
                    def.setPermission(null); plugin.getRepository().saveNpc(def);
                    sender.sendMessage("§a[Hub] Permission removed from NPC §e" + a[2]);
                }, () -> sender.sendMessage("§cNPC not found: §e" + a[2]));
            }

            // ── sethologram ───────────────────────────────────────
            case "sethologram" -> {
                if (args.length < 4) {
                    sender.sendMessage("§cUsage: §e/hub npc sethologram <id> <text>");
                    sender.sendMessage("§7Use & for colors, \\n to separate lines.");
                    sender.sendMessage("§7Example: §e/hub npc sethologram shop_npc &6✦ &eShop Keeper\\n&7Right-click to shop!");
                    return;
                }
                plugin.getNpcManager().get(a[2]).ifPresentOrElse(def -> {
                    String holoText = String.join(" ", Arrays.copyOfRange(args, 3, args.length));
                    def.setHologramText(holoText);
                    plugin.getRepository().saveNpc(def);
                    plugin.getNpcManager().despawnNpc(def.getNpcId());
                    plugin.getNpcManager().spawnNpc(def);
                    sender.sendMessage("§a[Hub] Hologram updated for NPC §e" + a[2]);
                    sender.sendMessage("§7Preview: " + ColorUtil.translate(holoText.split("\\n")[0]));
                }, () -> sender.sendMessage("§cNPC not found: §e" + a[2]));
            }

            // ── colors ────────────────────────────────────────────
            case "cleanup" -> {
                int n = plugin.getNpcManager().cleanupCitizensDuplicates();
                if (n < 0) sender.sendMessage("§c[Hub] Citizens is missing or too old to clean up automatically. Use §e/npc remove §con the extra copies.");
                else sender.sendMessage("§a[Hub] Removed §e" + n + " §asaved Citizens NPC copies that matched your hub NPC names."
                    + (n > 0 ? " §7Run §e/hub reload §7to respawn the clean set." : ""));
            }
            case "colors", "colour", "color", "colorcodes" -> {
                sender.sendMessage(ColorUtil.getColorGuide());
                sender.sendMessage("§7Use in: §e/hub npc setname §7and §e/hub npc sethologram");
            }

            default -> showNpcHelp(sender);
        }
    }

    // ------------------------------------------------------------------
    // Bazaar admin subcommands
    // ------------------------------------------------------------------

    private void handleBazaarAdmin(CommandSender sender, String[] args) {
        if (args.length < 2) return;
        switch (args[1].toLowerCase()) {
            case "price" -> {
                if (args.length < 3) { sender.sendMessage("§cUsage: /hub bazaar price <productId>"); return; }
                plugin.getHubRegistry().getBazaarProduct(args[2]).ifPresentOrElse(p -> {
                    sender.sendMessage("§6─── §e" + p.getDisplayName() + " §6───");
                    sender.sendMessage("  §7Buy:    §a" + String.format("%.4f", p.getCurrentBuyPrice()));
                    sender.sendMessage("  §7Sell:   §c" + String.format("%.4f", p.getCurrentSellPrice()));
                    sender.sendMessage("  §7Base:   §f" + p.getBasePrice());
                    sender.sendMessage("  §7Trend:  §f" + String.format("%.2f", p.getPriceTrend()) + "%");
                    sender.sendMessage("  §7Floor:  §f" + p.getPriceFloor() + "  Ceiling: §f" + p.getPriceCeiling());
                    sender.sendMessage("  §7Pending Buy/Sell: §f" + p.getPendingBuyVolume() + " / " + p.getPendingSellVolume());
                }, () -> sender.sendMessage("§cProduct not found: §e" + args[2]));
            }
            case "setprice" -> {
                if (args.length < 5) { sender.sendMessage("§cUsage: /hub bazaar setprice <id> <buy> <sell>"); return; }
                plugin.getHubRegistry().getBazaarProduct(args[2]).ifPresentOrElse(p -> {
                    try {
                        p.applyPriceUpdate(Double.parseDouble(args[3]), Double.parseDouble(args[4]));
                        plugin.getRepository().saveBazaarPrices(List.of(p));
                        sender.sendMessage("§a[Hub] Price updated for §e" + p.getDisplayName()
                            + "§a: buy=§f" + args[3] + " §asell=§f" + args[4]);
                    } catch (NumberFormatException e) { sender.sendMessage("§cInvalid numbers."); }
                }, () -> sender.sendMessage("§cProduct not found: §e" + args[2]));
            }
            case "list" -> {
                sender.sendMessage("§6─── §eBazaar Products §7(" + plugin.getHubRegistry().getAllBazaarProducts().size() + ") §6───");
                plugin.getHubRegistry().getAllBazaarProducts().stream()
                    .sorted(Comparator.comparing(p -> p.getCategory().name()))
                    .forEach(p -> sender.sendMessage("  §7" + p.getCategory().getIcon() + " §e"
                        + String.format("%-25s", p.getProductId())
                        + " §a" + String.format("%10.2f", p.getCurrentBuyPrice())
                        + " §7/ §c" + String.format("%-10.2f", p.getCurrentSellPrice())
                        + (p.getPriceTrend() > 1 ? " §a▲" : p.getPriceTrend() < -1 ? " §c▼" : " §7→")));
            }
            default -> sender.sendMessage("§cBazaar subcommands: §eprice <id>§c, §esetprice <id> <buy> <sell>§c, §elist");
        }
    }


    // ------------------------------------------------------------------
    // Hub spawn teleport
    // ------------------------------------------------------------------

    private void teleportToHubSpawn(Player player) {
        teleportToNamedSpawn(player, "spawn", "Hub");
    }

    private void teleportToNamedSpawn(Player player, String key, String label) {
        String worldName = plugin.getConfig().getString(key + ".world");
        if (worldName == null || worldName.isBlank()) {
            player.sendMessage("§c[Hub] " + label + " spawn is not set.");
            return;
        }
        World world = Bukkit.getWorld(worldName);
        if (world == null) {
            try { world = Bukkit.createWorld(new org.bukkit.WorldCreator(worldName)); } catch (Exception ignored) {}
        }
        if (world == null) {
            player.sendMessage("§c[Hub] " + label + " world §e" + worldName + " §cis not loaded.");
            return;
        }
        Location dest = new Location(world,
            plugin.getConfig().getDouble(key + ".x"),
            plugin.getConfig().getDouble(key + ".y"),
            plugin.getConfig().getDouble(key + ".z"),
            (float) plugin.getConfig().getDouble(key + ".yaw"),
            (float) plugin.getConfig().getDouble(key + ".pitch"));
        player.teleport(dest);
        player.sendMessage("§a✦ Teleported to " + label + ".");
        player.playSound(player.getLocation(), Sound.ENTITY_ENDERMAN_TELEPORT, 0.6f, 1.1f);
    }

    private void showHelp(CommandSender sender) {
        sender.sendMessage("§6─── §eSB-Hub §6───");
        sender.sendMessage("§e/hub spawn §7— teleport to hub spawn");
        sender.sendMessage("§e/hub barn §7— teleport to barn");
        sender.sendMessage("§e/hub bazaar §7— open Bazaar");
        sender.sendMessage("§e/hub shop [id] §7— open Shop");
        sender.sendMessage("§e/hub souls §7— show Magic Soul progress");
        if (sender.hasPermission("sbhub.admin")) {
            sender.sendMessage("§6Admin:");
            sender.sendMessage("  §e/hub setspawn | setbarnspawn");
            sender.sendMessage("  §e/hub npc enableall|disableall");
            sender.sendMessage("  §e/hub soul spawn|remove <id> §7— place/remove Magic Soul");
            sender.sendMessage("  §e/hub reload");
        }
    }

    private void showNpcHelp(CommandSender sender) {
        sender.sendMessage("§6─── §eNPC Commands §6───");
        sender.sendMessage("§e/hub npc create §f<id> <type> [name] §7— spawn NPC at your position");
        sender.sendMessage("§e/hub npc skin §f<id> <playerName> §7— apply Mojang player skin");
        sender.sendMessage("§e/hub npc setcmd §f<id> <command> §7— bind /command (runs as player)");
        sender.sendMessage("§e/hub npc clearcmd §f<id> §7— remove command binding");
        sender.sendMessage("§e/hub npc delete|move|enable|disable §f<id>");
        sender.sendMessage("§e/hub npc setname|sethologram|setdialogue|setshop|setperm|clearperm §f<id> <val>");
        sender.sendMessage("§e/hub npc colors §7— show color code reference chart");
        sender.sendMessage("§e/hub npc cleanup §7— remove duplicate NPC copies saved in Citizens");
        sender.sendMessage("§e/hub npc list §7— list all NPCs");
        sender.sendMessage("§e/hub npc info §f<id> §7— full details");
        sender.sendMessage("");
        sender.sendMessage("§7NPC Types: §f" + String.join("§7, §f", NPC_TYPES));
        sender.sendMessage("§7Common commands to bind: §fshop, quest, skills, bank, ah, island,");
        sender.sendMessage("  §fcrafting, minion, collection, enchant, bazaar");
    }

    // ------------------------------------------------------------------
    // Tab completion
    // ------------------------------------------------------------------

    @Override
    public List<String> onTabComplete(CommandSender sender, Command cmd, String alias, String[] args) {
        String lbl = cmd.getName().toLowerCase();

        if (lbl.equals("bazaar")) return List.of();
        if (lbl.equals("shop"))
            return plugin.getHubRegistry().getAllShops().stream().map(s -> s.getShopId())
                .filter(id -> args.length < 2 || id.startsWith(args[0].toLowerCase())).toList();

        if (args.length == 1)
            return java.util.stream.Stream.of("npc","bazaar","shop","reload","spawn","setspawn","barn","setbarnspawn","souls","soul")
                .filter(s -> s.startsWith(args[0].toLowerCase())).toList();

        if (args.length == 2 && args[0].equalsIgnoreCase("npc"))
            return NPC_SUBS.stream().filter(s -> s.startsWith(args[1].toLowerCase())).toList();

        if (args.length == 2 && args[0].equalsIgnoreCase("soul"))
            return List.of("spawn","remove").stream().filter(x -> x.startsWith(args[1].toLowerCase())).toList();

        if (args.length == 3 && args[0].equalsIgnoreCase("soul") && args[1].equalsIgnoreCase("remove"))
            return plugin.getMagicSoulManager().getSoulIds().stream()
                .filter(id -> id.startsWith(args[2].toLowerCase())).toList();

        if (args.length == 3 && args[0].equalsIgnoreCase("npc")) {
            if (args[1].equalsIgnoreCase("create")) return List.of(); // next arg is id
            return plugin.getNpcManager().getAll().stream().map(NpcDefinition::getNpcId)
                .filter(id -> id.startsWith(args[2].toLowerCase())).toList();
        }

        if (args.length == 4 && args[0].equalsIgnoreCase("npc")) {
            if (args[1].equalsIgnoreCase("create"))
                return NPC_TYPES.stream().filter(t -> t.startsWith(args[3].toUpperCase())).toList();
            if (args[1].equalsIgnoreCase("setcmd"))
                return List.of("shop","quest","skills","bank","ah","island","crafting","minion","collection","enchant","bazaar");
            if (args[1].equalsIgnoreCase("setshop"))
                return plugin.getHubRegistry().getAllShops().stream().map(s -> s.getShopId()).toList();
        }

        if (args.length == 3 && args[0].equalsIgnoreCase("bazaar"))
            return plugin.getHubRegistry().getAllBazaarProducts().stream().map(BazaarProduct::getProductId)
                .filter(id -> id.startsWith(args[2].toLowerCase())).toList();

        return List.of();
    }
}
