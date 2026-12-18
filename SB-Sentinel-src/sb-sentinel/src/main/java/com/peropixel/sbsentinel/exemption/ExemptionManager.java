package com.peropixel.sbsentinel.exemption;

import com.peropixel.sbsentinel.detection.Category;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class ExemptionManager {
    public record Grant(UUID uuid, ExemptionReason reason, long expiresAt, Set<Category> categories, String source) {
        public boolean expired() { return expiresAt > 0 && System.currentTimeMillis() > expiresAt; }
        public boolean covers(Category cat) { return categories == null || categories.isEmpty() || categories.contains(cat); }
    }

    private final Map<UUID, List<Grant>> grants = new ConcurrentHashMap<>();

    public void add(UUID uuid, ExemptionReason reason, long durationMs, String source) {
        long exp = durationMs <= 0 ? 0 : System.currentTimeMillis() + durationMs;
        grants.computeIfAbsent(uuid, k -> new ArrayList<>())
            .add(new Grant(uuid, reason, exp, EnumSet.allOf(Category.class), source));
    }

    public boolean isExempt(UUID uuid, Category category) {
        List<Grant> list = grants.get(uuid);
        if (list == null) return false;
        list.removeIf(Grant::expired);
        for (Grant g : list) if (g.covers(category)) return true;
        return false;
    }

    public void clear(UUID uuid) { grants.remove(uuid); }

    public void clear(UUID uuid, ExemptionReason reason) {
        List<Grant> list = grants.get(uuid);
        if (list == null) return;
        list.removeIf(g -> g.reason() == reason || g.expired());
    }

    public List<Grant> list(UUID uuid) {
        List<Grant> list = grants.getOrDefault(uuid, List.of());
        List<Grant> out = new ArrayList<>();
        for (Grant g : list) if (!g.expired()) out.add(g);
        return out;
    }

    public void tick() {
        for (Iterator<Map.Entry<UUID, List<Grant>>> it = grants.entrySet().iterator(); it.hasNext();) {
            Map.Entry<UUID, List<Grant>> e = it.next();
            e.getValue().removeIf(Grant::expired);
            if (e.getValue().isEmpty()) it.remove();
        }
    }
}
