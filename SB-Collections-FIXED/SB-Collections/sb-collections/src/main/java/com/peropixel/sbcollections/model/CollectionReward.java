package com.peropixel.sbcollections.model;
import java.util.*;
public class CollectionReward {
    private final String rewardId,displayName,description; private final RewardType type; private final Map<String,Object> data;
    public CollectionReward(String id,String name,String desc,RewardType type,Map<String,Object> data){rewardId=id;displayName=name;this.description=desc;this.type=type;this.data=data!=null?data:Map.of();}
    public static CollectionReward recipeUnlock(String id,String name,String rid){return new CollectionReward(id,name,"Unlocks recipe: "+rid,RewardType.RECIPE_UNLOCK,Map.of("recipeId",rid));}
    public static CollectionReward itemUnlock(String id,String name,String iid){return new CollectionReward(id,name,"Unlocks: "+iid,RewardType.ITEM_UNLOCK,Map.of("itemId",iid));}
    public static CollectionReward statBonus(String id,String name,String stat,double v){return new CollectionReward(id,name,"+"+v+" "+stat,RewardType.STAT_BONUS,Map.of("stat",stat,"value",v));}
    public static CollectionReward craftingSpeedBonus(String id,String name,double p){return new CollectionReward(id,name,"+"+String.format("%.0f",p*100)+"% crafting speed",RewardType.CRAFTING_SPEED_BONUS,Map.of("pct",p));}
    public static CollectionReward minionBonus(String id,String name,double p){return new CollectionReward(id,name,"+"+String.format("%.0f",p*100)+"% minion output",RewardType.MINION_BONUS,Map.of("pct",p));}
    public static CollectionReward skillXpBonus(String id,String name,String skill,double p){return new CollectionReward(id,name,"+"+String.format("%.0f",p*100)+"% "+skill+" XP",RewardType.SKILL_XP_BONUS,Map.of("skill",skill,"pct",p));}
    public static CollectionReward enchantUnlock(String id,String name,String eid){return new CollectionReward(id,name,"Unlocks enchant: "+eid,RewardType.ENCHANT_UNLOCK,Map.of("enchantId",eid));}
    public String getRewardId(){return rewardId;} public String getDisplayName(){return displayName;}
    public String getDescription(){return description;} public RewardType getType(){return type;}
    public Map<String,Object> getData(){return data;}
    public String getString(String k){Object v=data.get(k);return v!=null?v.toString():null;}
    public double getDouble(String k){Object v=data.get(k);return v instanceof Number n?n.doubleValue():0;}
}
