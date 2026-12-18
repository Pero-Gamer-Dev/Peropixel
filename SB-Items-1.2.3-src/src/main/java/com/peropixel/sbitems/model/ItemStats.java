package com.peropixel.sbitems.model;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.util.*;
public final class ItemStats {
    private static final Gson GSON = new Gson();
    private final Map<ItemStat, Double> values;
    private ItemStats(Map<ItemStat, Double> v) { this.values = Collections.unmodifiableMap(new EnumMap<>(v)); }
    public double get(ItemStat s)  { return values.getOrDefault(s, 0.0); }
    public boolean has(ItemStat s) { return values.containsKey(s) && values.get(s) != 0; }
    public Map<ItemStat, Double> asMap() { return values; }
    public String formatValue(ItemStat stat, double v){return stat.getColor()+stat.getIcon()+" "+stat.getDisplayName()+": §f"+(v>0?"+":"")+String.format((v==(int)v?"%.0f":"%.1f"),v);}
    public ItemStats scaled(double m) { Builder b=new Builder(); values.forEach((s,v)->b.set(s,v*m)); return b.build(); }
    public ItemStats plus(ItemStats o) { Builder b=new Builder(); values.forEach(b::set); o.values.forEach((s,v)->b.set(s,b.values.getOrDefault(s,0.0)+v)); return b.build(); }
    public String serialize() { Map<String,Double> r=new LinkedHashMap<>(); values.forEach((s,v)->r.put(s.name(),v)); return GSON.toJson(r); }
    public static ItemStats deserialize(String j) {
        if(j==null||j.isBlank()) return empty();
        try { Map<String,Double> r=GSON.fromJson(j,new TypeToken<Map<String,Double>>(){}.getType()); Builder b=new Builder(); if(r!=null) r.forEach((k,v)->{try{b.set(ItemStat.valueOf(k),v);}catch(Exception ig){}}); return b.build(); } catch(Exception e){ return empty(); }
    }
    public static ItemStats empty() { return new ItemStats(new EnumMap<>(ItemStat.class)); }
    public static Builder builder() { return new Builder(); }
    public static class Builder {
        final Map<ItemStat,Double> values=new EnumMap<>(ItemStat.class);
        public Builder set(ItemStat s,double v){if(v!=0)values.put(s,v);return this;}
        public Builder dmg(double v){return set(ItemStat.DAMAGE,v);}
        public Builder def(double v){return set(ItemStat.DEFENSE,v);}
        public Builder hp(double v){return set(ItemStat.HEALTH,v);}
        public Builder str(double v){return set(ItemStat.STRENGTH,v);}
        public Builder intel(double v){return set(ItemStat.INTELLIGENCE,v);}
        public Builder spd(double v){return set(ItemStat.ATTACK_SPEED,v);}
        public Builder crit(double v){return set(ItemStat.CRIT_CHANCE,v);}
        public Builder critDmg(double v){return set(ItemStat.CRIT_DAMAGE,v);}
        public Builder mine(double v){return set(ItemStat.MINING_POWER,v);}
        public Builder farm(double v){return set(ItemStat.FARMING_FORTUNE,v);}
        public Builder luck(double v){return set(ItemStat.LUCK,v);}
        public ItemStats build(){return new ItemStats(values);}
    }
}
