package com.peropixel.sbenchanting.model;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.util.HashMap;
import java.util.Map;

/**
 * Represents a single enchant applied to a specific item instance.
 * Serialized to JSON and stored in the item's PDC + sb_player_enchants table.
 */
public class EnchantInstance {

    private static final Gson GSON = new Gson();

    private final String enchantId;
    private int level;
    private boolean overEnchanted; // true if level > maxLevel

    public EnchantInstance(String enchantId, int level) {
        this.enchantId    = enchantId;
        this.level        = level;
        this.overEnchanted= false;
    }

    public String getEnchantId()    { return enchantId; }
    public int getLevel()           { return level; }
    public boolean isOverEnchanted(){ return overEnchanted; }
    public void setLevel(int l)     { level = l; }
    public void setOverEnchanted(boolean b){ overEnchanted = b; }

    public void upgrade()   { level++; }
    public void downgrade() { if (level > 0) level--; }

    public String serialize() {
        Map<String,Object> m = new HashMap<>();
        m.put("id", enchantId); m.put("level", level); m.put("over", overEnchanted);
        return GSON.toJson(m);
    }

    @SuppressWarnings("unchecked")
    public static EnchantInstance deserialize(String json) {
        try {
            Map<String,Object> m = GSON.fromJson(json, new TypeToken<Map<String,Object>>(){}.getType());
            EnchantInstance e = new EnchantInstance((String)m.get("id"), ((Number)m.get("level")).intValue());
            if (m.containsKey("over")) e.overEnchanted = (Boolean)m.get("over");
            return e;
        } catch (Exception e) { return null; }
    }
}
