package com.peropixel.sbitems.model;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.util.*;
/**
 * Per-profile mutable state for one item instance (stored in sb_player_items).
 * upgradeLevel, itemXp, rngModifiers, smartPlaystyleMap all live here.
 */
public class PlayerItemData {
    private static final Gson GSON = new Gson();
    private final UUID profileId;
    private final String itemId;
    private int upgradeLevel;
    private int itemXp;
    private final Map<ItemStat,Double> rngModifiers = new EnumMap<>(ItemStat.class);
    private final Map<String,Integer> smartPlaystyle = new HashMap<>(); // category→count

    public PlayerItemData(UUID pid,String iid,int ul,int xp){profileId=pid;itemId=iid;upgradeLevel=ul;itemXp=xp;}
    public UUID getProfileId(){return profileId;} public String getItemId(){return itemId;}
    public int getUpgradeLevel(){return upgradeLevel;} public void setUpgradeLevel(int l){upgradeLevel=l;}
    public int getItemXp(){return itemXp;} public void addXp(int a){itemXp+=a;}
    public Map<ItemStat,Double> getRngModifiers(){return rngModifiers;}
    public double getRngMod(ItemStat s){return rngModifiers.getOrDefault(s,0.0);}
    public void setRngMod(ItemStat s,double v){rngModifiers.put(s,v);}
    public void incrementPlaystyle(String cat){smartPlaystyle.merge(cat,1,Integer::sum);}
    public String getDominantPlaystyle(){return smartPlaystyle.entrySet().stream().max(Map.Entry.comparingByValue()).map(Map.Entry::getKey).orElse(null);}
    public String serializeRng(){Map<String,Double> m=new LinkedHashMap<>();rngModifiers.forEach((s,v)->m.put(s.name(),v));return GSON.toJson(m);}
    public void deserializeRng(String j){if(j==null||j.isBlank())return;try{Map<String,Double> m=GSON.fromJson(j,new TypeToken<Map<String,Double>>(){}.getType());if(m!=null)m.forEach((k,v)->{try{rngModifiers.put(ItemStat.valueOf(k),v);}catch(Exception ig){}});}catch(Exception ig){}}
    public String serializePlaystyle(){return GSON.toJson(smartPlaystyle);}
    public void deserializePlaystyle(String j){if(j==null||j.isBlank())return;try{Map<String,Integer> m=GSON.fromJson(j,new TypeToken<Map<String,Integer>>(){}.getType());if(m!=null)smartPlaystyle.putAll(m);}catch(Exception ig){}}
}
