package com.peropixel.sbadmins.rank;

import com.peropixel.sbadmins.SBAdmins;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class RankRegistry {
    /** Bumped whenever the shipped ranks.yml changes shape. Older files are backed up and replaced. */
    private static final int RANKS_FILE_VERSION = 3;

    /** Rank ids from older SB-Admins versions -> the id they were replaced by in the new ranks.yml. */
    private static final Map<String, String> LEGACY_ALIASES = Map.of(
        "developer", "dev",
        "jr_admin", "admin",
        "jr_mod", "mod",
        "trial_mod", "helper",
        "mvp_plusplus", "mvp_plus2"
    );

    private final SBAdmins plugin;
    private final File file;
    private final Map<String, StaffRank> ranks = new ConcurrentHashMap<>();
    /** Pack name -> permission nodes, loaded from ranks.yml packs: then config.yml permission-packs. */
    private final Map<String, List<String>> packDefinitions = new ConcurrentHashMap<>();

    public RankRegistry(SBAdmins plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "ranks.yml");
        reload();
    }

    /**
     * If the ranks.yml on disk is from an older SB-Admins (version below {@link #RANKS_FILE_VERSION}),
     * keep a backup next to it and replace it with the shipped one. Without this the server keeps
     * using the old rank list forever, because saveResource never overwrites an existing file.
     */
    private void migrateOutdatedFile() {
        if (!file.exists()) return;
        YamlConfiguration current = YamlConfiguration.loadConfiguration(file);
        int version = current.getInt("version", 0);
        if (version >= RANKS_FILE_VERSION) return;
        File backup = new File(plugin.getDataFolder(), "ranks.old-v" + version + "-" + System.currentTimeMillis() + ".yml");
        try {
            java.nio.file.Files.copy(file.toPath(), backup.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            plugin.getLogger().warning("ranks.yml is version " + version + " (current is " + RANKS_FILE_VERSION
                + "). Backed up to " + backup.getName() + " and replacing it with the new default ranks.yml.");
        } catch (IOException e) {
            plugin.getLogger().severe("Could not back up the old ranks.yml (" + e.getMessage()
                + "). Keeping it; delete it by hand to get the new ranks.");
            return;
        }
        plugin.saveResource("ranks.yml", true);
    }

    public void reload() {
        plugin.getDataFolder().mkdirs();
        if (!file.exists()) {
            plugin.saveResource("ranks.yml", false);
        } else {
            migrateOutdatedFile();
        }
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        ranks.clear();
        packDefinitions.clear();

        // 1) Load packs from ranks.yml (preferred)
        ConfigurationSection packsSec = yaml.getConfigurationSection("packs");
        if (packsSec != null) {
            for (String packId : packsSec.getKeys(false)) {
                List<String> nodes = packsSec.getStringList(packId);
                if (nodes != null && !nodes.isEmpty()) {
                    packDefinitions.put(packId.toLowerCase(Locale.ROOT), new ArrayList<>(nodes));
                }
            }
        }
        // 2) Fill missing packs from config.yml permission-packs
        ConfigurationSection cfgPacks = plugin.getConfig().getConfigurationSection("permission-packs");
        if (cfgPacks != null) {
            for (String packId : cfgPacks.getKeys(false)) {
                String key = packId.toLowerCase(Locale.ROOT);
                if (packDefinitions.containsKey(key)) continue;
                List<String> nodes = cfgPacks.getStringList(packId);
                if (nodes != null && !nodes.isEmpty()) {
                    packDefinitions.put(key, new ArrayList<>(nodes));
                }
            }
        }

        // 3) Load ranks
        ConfigurationSection root = yaml.getConfigurationSection("ranks");
        if (root != null) {
            for (String id : root.getKeys(false)) {
                ConfigurationSection s = root.getConfigurationSection(id);
                if (s == null) continue;
                StaffRank r = parseRank(id, s);
                ranks.put(r.id(), r);
            }
        }

        int fileVersion = yaml.getInt("version", 0);
        if (ranks.isEmpty()) {
            plugin.getLogger().warning("ranks.yml has no ranks — seeding built-in defaults from jar.");
            plugin.saveResource("ranks.yml", true);
            yaml = YamlConfiguration.loadConfiguration(file);
            root = yaml.getConfigurationSection("ranks");
            if (root != null) {
                for (String id : root.getKeys(false)) {
                    ConfigurationSection s = root.getConfigurationSection(id);
                    if (s == null) continue;
                    StaffRank r = parseRank(id, s);
                    ranks.put(r.id(), r);
                }
            }
            // reload packs after force extract
            packsSec = yaml.getConfigurationSection("packs");
            if (packsSec != null) {
                for (String packId : packsSec.getKeys(false)) {
                    List<String> nodes = packsSec.getStringList(packId);
                    if (nodes != null && !nodes.isEmpty()) {
                        packDefinitions.put(packId.toLowerCase(Locale.ROOT), new ArrayList<>(nodes));
                    }
                }
            }
            fileVersion = yaml.getInt("version", RANKS_FILE_VERSION);
        }

        // Merge any missing shipped ranks (upgrade path)
        ensureMissingDefaults();

        if (fileVersion < RANKS_FILE_VERSION) {
            // Persist merged ranks + version so next load is stable
            save();
            plugin.getLogger().info("Upgraded ranks.yml to version " + RANKS_FILE_VERSION
                + " (" + ranks.size() + " ranks, " + packDefinitions.size() + " packs).");
        } else {
            plugin.getLogger().info("Loaded " + ranks.size() + " ranks and " + packDefinitions.size()
                + " permission packs from ranks.yml.");
        }

        if (ranks.isEmpty()) {
            plugin.getLogger().severe("CRITICAL: No ranks loaded. Rank commands will fail.");
        }
    }

    private StaffRank parseRank(String id, ConfigurationSection s) {
        StaffRank r = new StaffRank(id);
        r.setDisplayName(s.getString("display-name", id));
        r.setWeight(s.getInt("weight", 0));
        r.setPrefix(s.getString("prefix", ""));
        r.setSuffix(s.getString("suffix", ""));
        r.setNameColor(s.getString("name-color", "&f"));
        r.setChatColor(s.getString("chat-color", "&f"));
        r.setTabPrefix(s.getString("tab-prefix", r.prefix()));
        r.setTabSuffix(s.getString("tab-suffix", r.suffix()));
        r.setStaffAccess(s.getBoolean("staff-access", true));
        r.setBuildAccess(s.getBoolean("build-access", false));
        r.setEnabled(s.getBoolean("enabled", true));
        r.inherits().clear();
        r.inherits().addAll(s.getStringList("inherits"));
        r.permissions().clear();
        r.permissions().addAll(s.getStringList("permissions"));
        r.packs().clear();
        r.packs().addAll(s.getStringList("packs"));
        if (r.packs().isEmpty()) r.packs().addAll(defaultPacks(r.id()));
        return r;
    }

    public void save() {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("version", RANKS_FILE_VERSION);
        // packs
        for (Map.Entry<String, List<String>> e : packDefinitions.entrySet()) {
            yaml.set("packs." + e.getKey(), e.getValue());
        }
        // ranks
        for (StaffRank r : ranks.values()) {
            String path = "ranks." + r.id() + ".";
            yaml.set(path + "display-name", r.displayName());
            yaml.set(path + "weight", r.weight());
            yaml.set(path + "prefix", r.prefix());
            yaml.set(path + "suffix", r.suffix());
            yaml.set(path + "name-color", r.nameColor());
            yaml.set(path + "chat-color", r.chatColor());
            yaml.set(path + "tab-prefix", r.tabPrefix());
            yaml.set(path + "tab-suffix", r.tabSuffix());
            yaml.set(path + "staff-access", r.staffAccess());
            yaml.set(path + "build-access", r.buildAccess());
            yaml.set(path + "enabled", r.enabled());
            yaml.set(path + "inherits", new ArrayList<>(r.inherits()));
            yaml.set(path + "permissions", new ArrayList<>(r.permissions()));
            yaml.set(path + "packs", new ArrayList<>(r.packs()));
        }
        try {
            yaml.save(file);
        } catch (IOException e) {
            plugin.getLogger().severe("Failed to save ranks.yml: " + e.getMessage());
        }
    }

    public StaffRank get(String id) {
        if (id == null) return null;
        String key = id.toLowerCase(Locale.ROOT);
        StaffRank direct = ranks.get(key);
        if (direct != null) return direct;
        String alias = LEGACY_ALIASES.get(key);
        return alias == null ? null : ranks.get(alias);
    }

    /**
     * Resolves display tokens such as VIP+, MVP++, mod, owner.
     */
    public StaffRank resolve(String token) {
        if (token == null || token.isBlank()) return null;
        String raw = token.trim();
        StaffRank direct = get(raw);
        if (direct != null) return direct;
        String t = raw.toLowerCase(Locale.ROOT)
            .replace(' ', '_')
            .replace('-', '_');
        // Normalize punctuation used in display names: M.Admin, Head.exe, Sr.Admin
        String compact = t.replace(".", "").replace(" ", "").replace("-", "_");

        String mapped = switch (compact) {
            // Staff
            case "owner", "own" -> "owner";
            case "madmin", "mainadmin", "m_admin", "main_admin" -> "m_admin";
            case "developer", "dev", "devel", "coder" -> "dev";
            case "headexe", "head_exe", "headofmanagement", "head" -> "head_exe";
            case "sradmin", "senioradmin", "sr_admin", "senior_admin" -> "sr_admin";
            case "admin", "administrator" -> "admin";
            case "modexe", "mod_exe", "headofmoderation" -> "mod_exe";
            case "gm", "gamemoderator", "game_moderator" -> "gm";
            case "srmod", "seniormod", "sr_mod", "senior_mod" -> "sr_mod";
            case "mod", "moderator", "jrmod", "jr_mod", "junior_mod" -> "mod";
            case "helper", "help", "trialmod", "trial_mod", "trialmoderator" -> "helper";
            case "builder", "build" -> "builder";
            case "designer", "design" -> "designer";
            // Player ranks
            case "sss+++", "sssplus3", "sss_plus3", "sssplusplusplus" -> "sss_plus3";
            case "ss++", "ssplus2", "ss_plus2", "ssplusplus" -> "ss_plus2";
            case "s+", "splus", "s_plus" -> "s_plus";
            case "s" -> "s";
            case "yt", "youtube" -> "yt";
            case "mvp++", "mvpplusplus", "mvp_plusplus", "mvpplus2", "mvp_plus2" -> "mvp_plus2";
            case "mvp+", "mvpplus", "mvp_plus" -> "mvp_plus";
            case "mvp" -> "mvp";
            case "vip+", "vipplus", "vip_plus" -> "vip_plus";
            case "vip" -> "vip";
            case "member", "default", "player", "guest" -> "member";
            case "jr_admin", "jradmin", "junior_admin" -> "admin";
            default -> compact.replace("+", "_plus").replace("__", "_");
        };
        StaffRank resolved = get(mapped);
        if (resolved != null) return resolved;

        // Fuzzy: match display-name or id ignoring case / punctuation
        for (StaffRank r : ranks.values()) {
            String id = r.id().toLowerCase(Locale.ROOT).replace(".", "").replace("_", "");
            String disp = r.displayName() == null ? "" : r.displayName().replaceAll("§[0-9a-fk-or]", "")
                .toLowerCase(Locale.ROOT).replace(".", "").replace(" ", "").replace("+", "plus");
            if (id.equals(compact.replace("_", "")) || disp.equals(compact.replace("_", ""))
                || id.equals(t) || r.id().equalsIgnoreCase(t)) {
                return r;
            }
        }
        return get(t);
    }

    public StaffRank defaultRank() {
        String id = plugin.getConfig().getString("ranks.default", "member");
        StaffRank rank = resolve(id);
        return rank != null ? rank : get("member");
    }

    public StaffRank requireCreate(String id) {
        StaffRank existing = get(id);
        if (existing != null) return existing;
        StaffRank created = new StaffRank(id);
        ranks.put(created.id(), created);
        save();
        return created;
    }

    public boolean delete(String id) {
        StaffRank removed = ranks.remove(id == null ? "" : id.toLowerCase(Locale.ROOT));
        if (removed != null) save();
        return removed != null;
    }

    public Collection<StaffRank> all() { return ranks.values(); }

    public List<StaffRank> sorted() {
        List<StaffRank> list = new ArrayList<>(ranks.values());
        list.sort(Comparator.comparingInt(StaffRank::weight).reversed().thenComparing(StaffRank::id));
        return list;
    }

    public StaffRank nextAbove(StaffRank current) {
        return nextStaffAbove(current);
    }

    public StaffRank nextBelow(StaffRank current) {
        return nextStaffBelow(current);
    }

    public StaffRank nextStaffAbove(StaffRank current) {
        int weight = current == null ? Integer.MIN_VALUE : current.weight();
        StaffRank best = null;
        for (StaffRank r : ranks.values()) {
            if (!r.staffAccess() || !r.enabled()) continue;
            if (r.weight() > weight && (best == null || r.weight() < best.weight())) best = r;
        }
        return best;
    }

    public StaffRank nextStaffBelow(StaffRank current) {
        if (current == null) return null;
        StaffRank best = null;
        for (StaffRank r : ranks.values()) {
            if (!r.staffAccess() || !r.enabled()) continue;
            if (r.weight() < current.weight() && (best == null || r.weight() > best.weight())) best = r;
        }
        return best;
    }

    /**
     * Nodes for every pack of a rank. A pack is the UNION of its definition in ranks.yml and in
     * config.yml (permission-packs). Previously ranks.yml replaced the config.yml pack completely,
     * so a short "player" pack in ranks.yml silently removed every other plugin's player permission.
     */
    public List<String> packNodes(StaffRank rank) {
        java.util.LinkedHashSet<String> out = new java.util.LinkedHashSet<>();
        if (rank == null) return new ArrayList<>(out);
        List<String> packs = rank.packs().isEmpty() ? defaultPacks(rank.id()) : new ArrayList<>(rank.packs());
        for (String pack : packs) {
            if (pack == null || pack.isBlank()) continue;
            String key = pack.toLowerCase(Locale.ROOT);
            List<String> nodes = packDefinitions.get(key);
            if (nodes != null) out.addAll(nodes);
            List<String> fromConfig = plugin.getConfig().getStringList("permission-packs." + pack);
            if (fromConfig != null) out.addAll(fromConfig);
        }
        return new ArrayList<>(out);
    }

    public static List<String> defaultPacks(String id) {
        if (id == null) return List.of("player");
        return switch (id.toLowerCase(Locale.ROOT)) {
            case "owner" -> List.of("player", "staff", "moderation", "administration", "management", "developer", "owner");
            case "m_admin", "dev", "developer" -> List.of("player", "staff", "moderation", "administration", "management", "developer");
            case "head_exe" -> List.of("player", "staff", "moderation", "administration", "management");
            case "sr_admin", "admin" -> List.of("player", "staff", "moderation", "administration");
            case "mod_exe", "gm", "sr_mod", "mod" -> List.of("player", "staff", "moderation");
            case "helper", "builder", "designer", "trial_mod", "jr_mod" -> List.of("player", "staff");
            case "sss_plus3", "ss_plus2", "s_plus", "s", "yt" -> List.of("player", "vip", "mvp");
            case "mvp_plus2", "mvp_plusplus", "mvp_plus", "mvp" -> List.of("player", "vip", "mvp");
            case "vip_plus", "vip" -> List.of("player", "vip");
            default -> List.of("player");
        };
    }

    public StaffRank lowest() {
        StaffRank best = null;
        for (StaffRank r : ranks.values()) {
            if (best == null || r.weight() < best.weight()) best = r;
        }
        return best;
    }

    public StaffRank highest() {
        StaffRank best = null;
        for (StaffRank r : ranks.values()) {
            if (best == null || r.weight() > best.weight()) best = r;
        }
        return best;
    }

    private void seedDefaults() {
        plugin.getLogger().warning("ranks.yml empty — seeding built-in defaults.");
        plugin.saveResource("ranks.yml", true);
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection root = yaml.getConfigurationSection("ranks");
        if (root == null) return;
        for (String id : root.getKeys(false)) {
            ConfigurationSection s = root.getConfigurationSection(id);
            if (s == null) continue;
            StaffRank r = new StaffRank(id);
            r.setDisplayName(s.getString("display-name", id));
            r.setWeight(s.getInt("weight", 0));
            r.setPrefix(s.getString("prefix", ""));
            r.setSuffix(s.getString("suffix", ""));
            r.setNameColor(s.getString("name-color", "&f"));
            r.setChatColor(s.getString("chat-color", "&f"));
            r.setTabPrefix(s.getString("tab-prefix", r.prefix()));
            r.setTabSuffix(s.getString("tab-suffix", r.suffix()));
            r.setStaffAccess(s.getBoolean("staff-access", true));
            r.setBuildAccess(s.getBoolean("build-access", false));
            r.setEnabled(s.getBoolean("enabled", true));
            r.inherits().addAll(s.getStringList("inherits"));
            r.permissions().addAll(s.getStringList("permissions"));
            r.packs().addAll(s.getStringList("packs"));
            if (r.packs().isEmpty()) r.packs().addAll(defaultPacks(r.id()));
            ranks.put(r.id(), r);
        }
    }

    /** Merge newly shipped ranks into an already-saved ranks.yml without wiping custom ranks. */
    private void ensureMissingDefaults() {
        String[] required = {
            // staff
            "owner", "m_admin", "dev", "head_exe", "sr_admin", "admin",
            "mod_exe", "gm", "sr_mod", "mod", "helper", "builder", "designer",
            // players
            "sss_plus3", "ss_plus2", "s_plus", "s", "yt",
            "mvp_plus2", "mvp_plus", "mvp", "vip_plus", "vip", "member"
        };
        boolean missing = false;
        for (String id : required) {
            if (!ranks.containsKey(id)) { missing = true; break; }
        }
        if (!missing) return;
        plugin.getLogger().info("Merging missing built-in ranks into ranks.yml from jar resource.");
        try (var in = plugin.getResource("ranks.yml")) {
            if (in == null) {
                plugin.getLogger().warning("Jar resource ranks.yml missing.");
                return;
            }
            YamlConfiguration pack = YamlConfiguration.loadConfiguration(
                new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8));
            ConfigurationSection root = pack.getConfigurationSection("ranks");
            if (root == null) return;

            // Also merge any packs from jar that we don't have yet
            ConfigurationSection packsSec = pack.getConfigurationSection("packs");
            if (packsSec != null) {
                for (String packId : packsSec.getKeys(false)) {
                    String key = packId.toLowerCase(Locale.ROOT);
                    if (!packDefinitions.containsKey(key)) {
                        List<String> nodes = packsSec.getStringList(packId);
                        if (nodes != null && !nodes.isEmpty()) {
                            packDefinitions.put(key, new ArrayList<>(nodes));
                        }
                    }
                }
            }

            boolean dirty = false;
            for (String id : required) {
                if (ranks.containsKey(id)) continue;
                ConfigurationSection s = root.getConfigurationSection(id);
                if (s == null) continue;
                StaffRank r = parseRank(id, s);
                ranks.put(r.id(), r);
                dirty = true;
                plugin.getLogger().info("  + added rank '" + r.id() + "'");
            }
            if (dirty) save();
        } catch (Exception e) {
            plugin.getLogger().warning("Could not merge default ranks: " + e.getMessage());
        }
    }
}

