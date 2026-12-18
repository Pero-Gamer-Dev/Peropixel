package com.peropixel.sbitems.model;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.util.*;

/**
 * Defines a single ability on an SBItem.
 * abilityId maps to an AbilityHandler registered in AbilityRegistry.
 * params carries ability-specific values (range, duration, damage multiplier, etc.)
 */
public final class ItemAbility {

    private static final Gson GSON = new Gson();

    private final String abilityId;
    private final String displayName;
    private final String description;
    private final AbilityTrigger trigger;
    private final long cooldownMs;    // 0 for passive
    private final Map<String, Double> params;

    public ItemAbility(String id, String name, String desc, AbilityTrigger trigger, long cooldownMs, Map<String, Double> params) {
        this.abilityId   = id;
        this.displayName = name;
        this.description = desc;
        this.trigger     = trigger;
        this.cooldownMs  = cooldownMs;
        this.params      = Collections.unmodifiableMap(params != null ? new HashMap<>(params) : new HashMap<>());
    }

    public String getAbilityId()     { return abilityId; }
    public String getDisplayName()   { return displayName; }
    public String getDescription()   { return description; }
    public AbilityTrigger getTrigger(){ return trigger; }
    public long getCooldownMs()      { return cooldownMs; }
    public double getParam(String k) { return params.getOrDefault(k, 0.0); }
    public Map<String, Double> getParams() { return params; }
    public boolean isPassive()       { return trigger == AbilityTrigger.PASSIVE; }
    public boolean hasCooldown()     { return cooldownMs > 0; }

    public String serialize() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", abilityId); m.put("name", displayName); m.put("desc", description);
        m.put("trigger", trigger.name()); m.put("cooldown", cooldownMs); m.put("params", params);
        return GSON.toJson(m);
    }

    @SuppressWarnings("unchecked")
    public static ItemAbility deserialize(String json) {
        try {
            Map<String, Object> m = GSON.fromJson(json, new TypeToken<Map<String, Object>>(){}.getType());
            String id   = (String) m.get("id");
            String name = (String) m.get("name");
            String desc = (String) m.get("desc");
            AbilityTrigger trig = AbilityTrigger.valueOf((String) m.get("trigger"));
            long cd = ((Number) m.get("cooldown")).longValue();
            Map<String, Double> params = new HashMap<>();
            Object rawParams = m.get("params");
            if (rawParams instanceof Map<?,?> rp) {
                ((Map<String, Object>) rp).forEach((k, v) -> params.put(k, ((Number) v).doubleValue()));
            }
            return new ItemAbility(id, name, desc, trig, cd, params);
        } catch (Exception e) { return null; }
    }
}
