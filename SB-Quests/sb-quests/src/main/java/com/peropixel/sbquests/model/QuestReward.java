package com.peropixel.sbquests.model;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.util.*;

/** Defines a single reward granted on quest completion. */
public class QuestReward {
    private static final Gson G = new Gson();
    private final String rewardId;
    private final QuestRewardType type;
    private final String target;   // item id, skill name, collection cat, recipe id, etc.
    private final double amount;
    private final String displayName;

    public QuestReward(String id, QuestRewardType type, String target, double amount, String display){
        rewardId=id; this.type=type; this.target=target; this.amount=amount; displayName=display;
    }

    // Static factories for clean quest definitions
    public static QuestReward coins(double amt)                  { return new QuestReward("coins_"+amt, QuestRewardType.COINS, "coins", amt, "§6"+amt+" Coins"); }
    public static QuestReward skillXp(String skill, double amt)  { return new QuestReward("sxp_"+skill, QuestRewardType.SKILL_XP, skill, amt, "§b+"+amt+" "+skill+" XP"); }
    public static QuestReward colXp(String cat, double amt)      { return new QuestReward("cxp_"+cat, QuestRewardType.COLLECTION_XP, cat, amt, "§a+"+amt+" "+cat+" Collection XP"); }
    public static QuestReward item(String itemId, double qty)    { return new QuestReward("item_"+itemId, QuestRewardType.ITEM, itemId, qty, "§e"+qty+"x "+itemId.replace("_"," ")); }
    public static QuestReward recipe(String id)                  { return new QuestReward("recipe_"+id, QuestRewardType.RECIPE_UNLOCK, id, 1, "§dRecipe: "+id.replace("_"," ")); }
    public static QuestReward crateKey(String type)              { return new QuestReward("key_"+type, QuestRewardType.CRATE_KEY, type, 1, "§5"+type+" Crate Key"); }
    public static QuestReward reputation(double amt)             { return new QuestReward("rep_"+amt, QuestRewardType.REPUTATION, "guild", amt, "§6+"+amt+" Reputation"); }

    public String getRewardId()     { return rewardId; }
    public QuestRewardType getType(){ return type; }
    public String getTarget()       { return target; }
    public double getAmount()       { return amount; }
    public String getDisplayName()  { return displayName; }

    public String serialize(){
        return G.toJson(Map.of("id",rewardId,"type",type.name(),"target",target,"amount",amount,"display",displayName));
    }

    @SuppressWarnings("unchecked")
    public static QuestReward deserialize(String json){
        try{
            Map<String,Object> m=G.fromJson(json,new TypeToken<Map<String,Object>>(){}.getType());
            return new QuestReward((String)m.get("id"),QuestRewardType.valueOf((String)m.get("type")),
                (String)m.get("target"),((Number)m.get("amount")).doubleValue(),(String)m.get("display"));
        }catch(Exception e){return null;}
    }
}
