package com.peropixel.sbquests.model;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.util.*;

/**
 * Mutable per-profile state for one quest instance.
 * progress map: objectiveId → current count
 * Stored in sb_player_quest_progress.
 */
public class PlayerQuestProgress {

    public enum Status { AVAILABLE, ACTIVE, COMPLETED, CLAIMED, FAILED }
    private static final Gson G = new Gson();

    private final UUID profileId;
    private final String questId;
    private Status status;
    private final Map<String,Long> progress = new LinkedHashMap<>();
    private String chosenRewardId;
    private long startedAt;
    private long completedAt;
    private long claimedAt;
    private int completionCount; // for repeatable quests

    public PlayerQuestProgress(UUID pid, String qid){
        profileId=pid; questId=qid; status=Status.AVAILABLE;
    }

    public UUID getProfileId()              { return profileId; }
    public String getQuestId()              { return questId; }
    public Status getStatus()               { return status; }
    public void setStatus(Status s)         { status=s; }
    public long getProgress(String objId)   { return progress.getOrDefault(objId,0L); }
    public void addProgress(String objId,long amt){ progress.merge(objId,amt,Long::sum); }
    public void setProgress(String objId,long v){ progress.put(objId,v); }
    public Map<String,Long> getAllProgress() { return Collections.unmodifiableMap(progress); }
    public String getChosenRewardId()       { return chosenRewardId; }
    public void setChosenRewardId(String r) { chosenRewardId=r; }
    public long getStartedAt()              { return startedAt; }
    public void setStartedAt(long t)        { startedAt=t; }
    public long getCompletedAt()            { return completedAt; }
    public void setCompletedAt(long t)      { completedAt=t; }
    public long getClaimedAt()              { return claimedAt; }
    public void setClaimedAt(long t)        { claimedAt=t; }
    public int getCompletionCount()         { return completionCount; }
    public void incrementCompletionCount()  { completionCount++; }

    public boolean isObjectiveComplete(QuestObjective obj){
        return getProgress(obj.getObjectiveId()) >= obj.getRequired();
    }

    public boolean isAllComplete(Quest quest){
        return quest.getObjectives().stream().allMatch(this::isObjectiveComplete);
    }

    public double getOverallPercent(Quest quest){
        if(quest.getObjectives().isEmpty()) return 100.0;
        double total=0;
        for(QuestObjective o : quest.getObjectives())
            total += Math.min(1.0,(double)getProgress(o.getObjectiveId())/Math.max(1,o.getRequired()));
        return total/quest.getObjectives().size()*100.0;
    }

    public String serializeProgress(){
        Map<String,String> m=new LinkedHashMap<>(); progress.forEach((k,v)->m.put(k,String.valueOf(v)));
        return G.toJson(m);
    }

    public void deserializeProgress(String json){
        if(json==null||json.isBlank()) return;
        try{
            Map<String,String> m=G.fromJson(json,new TypeToken<Map<String,String>>(){}.getType());
            if(m!=null) m.forEach((k,v)->progress.put(k,Long.parseLong(v)));
        }catch(Exception ignored){}
    }
}
