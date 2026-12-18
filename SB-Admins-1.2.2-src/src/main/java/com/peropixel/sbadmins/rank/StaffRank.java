package com.peropixel.sbadmins.rank;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public final class StaffRank {
    private final String id;
    private String displayName;
    private int weight;
    private String prefix;
    private String suffix;
    private String nameColor;
    private String chatColor;
    private String tabPrefix;
    private String tabSuffix;
    private boolean staffAccess;
    private boolean buildAccess;
    private final Set<String> inherits = new LinkedHashSet<>();
    private final List<String> permissions = new ArrayList<>();
    private final Set<String> packs = new LinkedHashSet<>();
    private boolean enabled = true;

    public StaffRank(String id) {
        this.id = id == null ? "unknown" : id.toLowerCase(Locale.ROOT);
        this.displayName = this.id;
        this.prefix = "";
        this.suffix = "";
        this.nameColor = "&f";
        this.chatColor = "&f";
        this.tabPrefix = "";
        this.tabSuffix = "";
        this.staffAccess = true;
    }

    public String id() { return id; }
    public String displayName() { return displayName; }
    public void setDisplayName(String displayName) { this.displayName = displayName == null ? id : displayName; }
    public int weight() { return weight; }
    public void setWeight(int weight) { this.weight = weight; }
    public String prefix() { return prefix == null ? "" : prefix; }
    public void setPrefix(String prefix) { this.prefix = prefix == null ? "" : prefix; }
    public String suffix() { return suffix == null ? "" : suffix; }
    public void setSuffix(String suffix) { this.suffix = suffix == null ? "" : suffix; }
    public String nameColor() { return nameColor == null ? "&f" : nameColor; }
    public void setNameColor(String nameColor) { this.nameColor = nameColor; }
    public String chatColor() { return chatColor == null ? "&f" : chatColor; }
    public void setChatColor(String chatColor) { this.chatColor = chatColor; }
    public String tabPrefix() { return tabPrefix == null ? prefix() : tabPrefix; }
    public void setTabPrefix(String tabPrefix) { this.tabPrefix = tabPrefix; }
    public String tabSuffix() { return tabSuffix == null ? suffix() : tabSuffix; }
    public void setTabSuffix(String tabSuffix) { this.tabSuffix = tabSuffix; }
    public boolean staffAccess() { return staffAccess; }
    public void setStaffAccess(boolean staffAccess) { this.staffAccess = staffAccess; }
    public boolean buildAccess() { return buildAccess; }
    public void setBuildAccess(boolean buildAccess) { this.buildAccess = buildAccess; }
    public Set<String> inherits() { return inherits; }
    public List<String> permissions() { return permissions; }
    public Set<String> packs() { return packs; }
    public boolean enabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }
}
