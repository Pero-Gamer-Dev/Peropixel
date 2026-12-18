package com.peropixel.sbquests.model;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.util.*;

/** Defines one objective within a quest (e.g. "Mine 200 IRON_ORE"). */
public class QuestObjective {
    private static final Gson G = new Gson();
    private final String objectiveId;
    private final ObjectiveType type;
    private final String target;   // material name, mob type, skill name, collection cat, item id, etc.
    private final long required;
    private final String displayName;
    private final Map<String,String> extra; // flexible extra params

    public QuestObjective(String id, ObjectiveType type, String target, long required, String display, Map<String,String> extra){
        objectiveId=id; this.type=type; this.target=target; this.required=required;
        displayName=display; this.extra=extra!=null?extra:Map.of();
    }

    public String getObjectiveId(){ return objectiveId; }
    public ObjectiveType getType(){ return type; }
    public String getTarget()     { return target; }
    public long getRequired()     { return required; }
    public String getDisplayName(){ return displayName; }
    public String getExtra(String k){ return extra.getOrDefault(k,""); }
    public Map<String,String> getExtra(){ return extra; }

    public String serialize(){
        Map<String,Object> m=new LinkedHashMap<>();
        m.put("id",objectiveId);m.put("type",type.name());m.put("target",target);
        m.put("required",required);m.put("display",displayName);m.put("extra",extra);
        return G.toJson(m);
    }

    @SuppressWarnings("unchecked")
    public static QuestObjective deserialize(String json){
        try{
            Map<String,Object> m=G.fromJson(json,new TypeToken<Map<String,Object>>(){}.getType());
            String id=(String)m.get("id"); ObjectiveType t=ObjectiveType.valueOf((String)m.get("type"));
            String target=(String)m.get("target"); long req=((Number)m.get("required")).longValue();
            String disp=(String)m.get("display");
            Map<String,String> extra=new HashMap<>();
            Object e=m.get("extra"); if(e instanceof Map<?,?> em) em.forEach((k,v)->extra.put(k.toString(),v.toString()));
            return new QuestObjective(id,t,target,req,disp,extra);
        }catch(Exception e){return null;}
    }
}
