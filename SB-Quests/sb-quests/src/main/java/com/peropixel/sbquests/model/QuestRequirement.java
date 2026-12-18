package com.peropixel.sbquests.model;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.util.*;

/** Defines a prerequisite that must be met before a quest can be started. */
public class QuestRequirement {
    private static final Gson G = new Gson();
    private final RequirementType type;
    private final String target;   // skill name, collection category, quest id, etc.
    private final double value;    // level, tier, amount required
    private final String displayName;

    public QuestRequirement(RequirementType type, String target, double value, String display){
        this.type=type; this.target=target; this.value=value; displayName=display;
    }

    public static QuestRequirement skillLevel(String skill, int level)     { return new QuestRequirement(RequirementType.SKILL_LEVEL,"SKILL_"+skill,level,"§b"+skill+" Level "+level); }
    public static QuestRequirement collectionTier(String cat, int tier)    { return new QuestRequirement(RequirementType.COLLECTION_TIER,"COL_"+cat,tier,"§a"+cat+" Tier "+tier); }
    public static QuestRequirement questDone(String questId)               { return new QuestRequirement(RequirementType.QUEST_COMPLETE,"QUEST_"+questId,1,"§eComplete: "+questId.replace("_"," ")); }
    public static QuestRequirement islandLevel(int level)                  { return new QuestRequirement(RequirementType.ISLAND_LEVEL,"ISLAND",level,"§dIsland Level "+level); }
    public static QuestRequirement itemOwned(String itemId)                { return new QuestRequirement(RequirementType.ITEM_OWNED,"ITEM_"+itemId,1,"§fOwn: "+itemId.replace("_"," ")); }
    public static QuestRequirement reputation(int level)                   { return new QuestRequirement(RequirementType.REPUTATION_LEVEL,"REPUTATION",level,"§6Reputation Level "+level); }

    public RequirementType getType(){ return type; }
    public String getTarget()       { return target; }
    public double getValue()        { return value; }
    public String getDisplayName()  { return displayName; }

    public String serialize(){
        return G.toJson(Map.of("type",type.name(),"target",target,"value",value,"display",displayName));
    }

    @SuppressWarnings("unchecked")
    public static QuestRequirement deserialize(String json){
        try{
            Map<String,Object> m=G.fromJson(json,new TypeToken<Map<String,Object>>(){}.getType());
            return new QuestRequirement(RequirementType.valueOf((String)m.get("type")),
                (String)m.get("target"),((Number)m.get("value")).doubleValue(),(String)m.get("display"));
        }catch(Exception e){return null;}
    }
}
