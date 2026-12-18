package com.peropixel.sbadmins;

import com.peropixel.sbadmins.api.ChatAPI;
import com.peropixel.sbadmins.api.NativeApis;
import com.peropixel.sbadmins.api.PermissionAPI;
import com.peropixel.sbadmins.api.StaffAPI;
import com.peropixel.sbadmins.api.StaffRankAPI;
import com.peropixel.sbadmins.audit.AuditLog;
import com.peropixel.sbadmins.chat.ChatFormatter;
import com.peropixel.sbadmins.chat.StaffChat;
import com.peropixel.sbadmins.commands.AdminsCommand;
import com.peropixel.sbadmins.commands.ModerationCommands;
import com.peropixel.sbadmins.listeners.AdminListener;
import com.peropixel.sbadmins.listeners.MenuListener;
import com.peropixel.sbadmins.moderation.ModerationManager;
import com.peropixel.sbadmins.moderation.ReportManager;
import com.peropixel.sbadmins.perm.PermissionEngine;
import com.peropixel.sbadmins.rank.RankRegistry;
import com.peropixel.sbadmins.staff.StaffManager;
import com.peropixel.sbadmins.storage.YamlStore;
import com.peropixel.sbadmins.tools.FreezeManager;
import com.peropixel.sbadmins.tools.InspectManager;
import com.peropixel.sbadmins.tools.NickManager;
import com.peropixel.sbadmins.tools.VanishManager;
import com.peropixel.sbadmins.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * SB-Admins — standalone Peropixel staff platform.
 * Owns ranks, permissions, moderation, vanish/nick, and the admin panel.
 * Does not require LuckPerms, Vault, or Essentials.
 */
public final class SBAdmins extends JavaPlugin {

    private RankRegistry ranks;
    private StaffManager staff;
    private PermissionEngine perms;
    private ModerationManager moderation;
    private ReportManager reports;
    private VanishManager vanish;
    private FreezeManager freeze;
    private NickManager nicks;
    private InspectManager inspect;
    private ChatFormatter chat;
    private StaffChat staffChat;
    private AuditLog audit;
    private YamlStore store;
    private NativeApis apis;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        saveResource("ranks.yml", false);

        ranks = new RankRegistry(this);
        staff = new StaffManager(this);
        perms = new PermissionEngine(this);
        moderation = new ModerationManager(this);
        reports = new ReportManager(this);
        vanish = new VanishManager(this);
        freeze = new FreezeManager(this);
        nicks = new NickManager(this);
        inspect = new InspectManager(this);
        chat = new ChatFormatter(this);
        staffChat = new StaffChat(this);
        audit = new AuditLog(this);
        store = new YamlStore(this);
        store.loadAll();

        apis = new NativeApis(this);
        Bukkit.getServicesManager().register(StaffAPI.class, apis, this, ServicePriority.Normal);
        Bukkit.getServicesManager().register(StaffRankAPI.class, apis, this, ServicePriority.Normal);
        Bukkit.getServicesManager().register(PermissionAPI.class, apis, this, ServicePriority.Normal);
        Bukkit.getServicesManager().register(ChatAPI.class, apis, this, ServicePriority.Normal);

        Bukkit.getPluginManager().registerEvents(new AdminListener(this), this);
        Bukkit.getPluginManager().registerEvents(new MenuListener(), this);

        AdminsCommand root = new AdminsCommand(this);
        bind("admins", root, root);
        ModerationCommands mod = new ModerationCommands(this);
        for (String name : new String[]{
            "kick", "ban", "tempban", "unban", "mute", "tempmute", "unmute", "warn",
            "freeze", "unfreeze", "vanish", "unvanish", "nick", "invsee", "endersee", "staffchat", "report", "reports"
        }) {
            bind(name, mod, mod);
        }

        Bukkit.getScheduler().runTaskTimer(this, () -> {
            moderation.tick();
            perms.tickExpiry();
            audit.flush();
        }, 20L * 30, 20L * 30);

        Bukkit.getOnlinePlayers().forEach(p -> {
            staff.ensureDefault(p);
            perms.applyAttachment(p.getUniqueId());
            chat.applyTab(p);
        });

        getLogger().info("SB-Admins enabled — native ranks/permissions/moderation.");
        getLogger().info("Ranks loaded: " + ranks.all().size());
        getLogger().info("SB-DatabaseCore: " + (Bukkit.getPluginManager().getPlugin("SB-DatabaseCore") != null
            ? "present (optional; YAML is primary)" : "not installed (YAML storage)"));
    }

    @Override
    public void onDisable() {
        if (store != null) {
            store.saveStaff();
            store.savePermissions();
            store.savePunishments();
            store.saveReports();
            store.saveState();
        }
        if (audit != null) audit.save();
        Bukkit.getOnlinePlayers().forEach(p -> perms.clearAttachment(p.getUniqueId()));
        Bukkit.getServicesManager().unregisterAll(this);
        getLogger().info("SB-Admins disabled. Staff data saved.");
    }

    private void bind(String name, org.bukkit.command.CommandExecutor exec, org.bukkit.command.TabCompleter tab) {
        PluginCommand cmd = getCommand(name);
        if (cmd == null) {
            getLogger().severe("Missing command in plugin.yml: " + name);
            return;
        }
        cmd.setExecutor(exec);
        cmd.setTabCompleter(tab);
    }

    public String prefix() {
        return Text.color(getConfig().getString("prefix", "&8[&cAdmins&8]&r "));
    }

    public RankRegistry ranks() { return ranks; }
    public StaffManager staff() { return staff; }
    public PermissionEngine perms() { return perms; }
    public ModerationManager moderation() { return moderation; }
    public ReportManager reports() { return reports; }
    public VanishManager vanish() { return vanish; }
    public FreezeManager freeze() { return freeze; }
    public NickManager nicks() { return nicks; }
    public InspectManager inspect() { return inspect; }
    public ChatFormatter chat() { return chat; }
    public StaffChat staffChat() { return staffChat; }
    public AuditLog audit() { return audit; }
    public YamlStore store() { return store; }
    public NativeApis apis() { return apis; }
}
