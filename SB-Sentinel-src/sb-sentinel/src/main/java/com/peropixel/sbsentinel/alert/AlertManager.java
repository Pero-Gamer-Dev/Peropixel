package com.peropixel.sbsentinel.alert;

import com.peropixel.sbsentinel.SBSentinel;
import com.peropixel.sbsentinel.core.Confidence;
import com.peropixel.sbsentinel.detection.CheckResult;
import com.peropixel.sbsentinel.player.PlayerState;
import com.peropixel.sbsentinel.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class AlertManager {
    private final SBSentinel plugin;
    private final Set<UUID> muted = ConcurrentHashMap.newKeySet();
    private final Map<UUID, Long> cooldown = new ConcurrentHashMap<>();
    private final Deque<String> recent = new ArrayDeque<>();

    public AlertManager(SBSentinel plugin) { this.plugin = plugin; }

    public void maybeAlert(Player player, PlayerState state, CheckResult result) {
        if (!plugin.getConfig().getBoolean("alerts.enabled", true)) return;
        Confidence min = Confidence.parse(plugin.getConfig().getString("alerts.minimum-confidence", "HIGH"), Confidence.HIGH);
        if (result.confidence().rank() < min.rank()) return;
        long cd = plugin.getConfig().getLong("alerts.cooldown-ms", 8000);
        long now = System.currentTimeMillis();
        Long last = cooldown.get(player.getUniqueId());
        if (last != null && now - last < cd) return;
        cooldown.put(player.getUniqueId(), now);

        String line = Text.color("&8[&cSENTINEL&8] &f" + player.getName()
            + " &7" + result.checkId()
            + " &8| &e" + result.confidence().name()
            + " &8| VL &f" + state.violationLevel()
            + (state.zone().isBlank() ? "" : " &8| &7" + state.zone()));
        recent.addLast(line);
        while (recent.size() > 40) recent.removeFirst();

        if (plugin.getConfig().getBoolean("alerts.console", false)) {
            plugin.getLogger().info(Text.color(line));
        }
        if (plugin.getConfig().getBoolean("alerts.staff-channel", true)) {
            for (Player staff : Bukkit.getOnlinePlayers()) {
                if (muted.contains(staff.getUniqueId())) continue;
                if (staff.hasPermission("sentinel.alerts") || staff.hasPermission("sentinel.admin") || staff.isOp()) {
                    staff.sendMessage(line);
                }
            }
        }
        plugin.integrations().adminsAlert(line);
    }

    public void toggle(UUID uuid) {
        if (!muted.add(uuid)) muted.remove(uuid);
    }

    public boolean muted(UUID uuid) { return muted.contains(uuid); }

    public Deque<String> recent() { return recent; }
}
