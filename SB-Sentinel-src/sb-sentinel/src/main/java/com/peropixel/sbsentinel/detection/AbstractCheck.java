package com.peropixel.sbsentinel.detection;

import com.peropixel.sbsentinel.SBSentinel;
import com.peropixel.sbsentinel.core.Confidence;
import com.peropixel.sbsentinel.player.PlayerState;
import org.bukkit.entity.Player;

public abstract class AbstractCheck implements DetectionCheck {
    protected final SBSentinel plugin;
    private final String id;
    private final Category category;
    private final String description;
    private boolean enabled = true;

    protected AbstractCheck(SBSentinel plugin, String id, Category category, String description) {
        this.plugin = plugin;
        this.id = id;
        this.category = category;
        this.description = description;
    }

    @Override public String getId() { return id; }
    @Override public Category getCategory() { return category; }
    @Override public String getDescription() { return description; }
    @Override public boolean isEnabled() { return enabled && plugin.getConfig().getBoolean("analysis.enabled", true); }
    @Override public void setEnabled(boolean enabled) { this.enabled = enabled; }
    @Override public String getVersion() { return "1"; }

    protected boolean categoryOn() {
        return plugin.checksConfig().getBoolean("checks." + category.name().toLowerCase() + ".enabled", true);
    }

    protected CheckResult flag(Player player, PlayerState state, Confidence confidence, int severity, String evidence) {
        return new CheckResult(player.getUniqueId(), id, category, confidence, severity, evidence, true);
    }

    protected CheckResult clean(Player player) {
        return CheckResult.clean(player.getUniqueId(), id, category);
    }
}
