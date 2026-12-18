package com.peropixel.sbsentinel.detection;

import java.util.Collection;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class CheckRegistry {
    private final Map<String, DetectionCheck> checks = new ConcurrentHashMap<>();

    public void register(DetectionCheck check) {
        checks.put(check.getId().toUpperCase(Locale.ROOT), check);
    }

    public DetectionCheck get(String id) {
        return id == null ? null : checks.get(id.toUpperCase(Locale.ROOT));
    }

    public Collection<DetectionCheck> all() { return checks.values(); }

    public boolean enable(String id, boolean on) {
        DetectionCheck c = get(id);
        if (c == null) return false;
        c.setEnabled(on);
        return true;
    }
}
