package com.peropixel.sbcrafting.model;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.util.*;
public class PlayerCraftingProfile {
    private static final Gson GSON=new Gson();
    private final UUID profileId;
    private final Set<String> unlockedRecipes=new HashSet<>();
    private final Map<String,Integer> craftCounts=new HashMap<>();
    private final Map<String,Integer> masteryLevels=new HashMap<>();
    private final List<QueueEntry> queue=new ArrayList<>();
    private boolean autoCraftEnabled=false;
    public PlayerCraftingProfile(UUID id){profileId=id;}
    public boolean hasUnlocked(String id){return unlockedRecipes.contains(id);}
    public void unlock(String id){unlockedRecipes.add(id);}
    public Set<String> getUnlockedRecipes(){return Collections.unmodifiableSet(unlockedRecipes);}
    public int getCraftCount(String id){return craftCounts.getOrDefault(id,0);}
    public void incrementCraftCount(String id){craftCounts.merge(id,1,Integer::sum);}
    public int getMasteryLevel(String id){return masteryLevels.getOrDefault(id,0);}
    public boolean recalculateMastery(String id,List<Integer> thresholds){
        int count=getCraftCount(id),cur=getMasteryLevel(id),nw=0;
        for(int i=0;i<thresholds.size();i++) if(count>=thresholds.get(i)) nw=i+1;
        if(nw>cur){masteryLevels.put(id,nw);return true;} return false;}
    public List<QueueEntry> getQueue(){return Collections.unmodifiableList(queue);}
    public void addToQueue(QueueEntry e){queue.add(e);}
    public void removeFromQueue(String id){queue.removeIf(e->e.getQueueId().equals(id));}
    public int getQueueSize(){return queue.size();}
    public boolean isAutoCraftEnabled(){return autoCraftEnabled;}
    public void setAutoCraftEnabled(boolean b){autoCraftEnabled=b;}
    public UUID getProfileId(){return profileId;}
    public String serializeUnlocked(){return GSON.toJson(new ArrayList<>(unlockedRecipes));}
    public void deserializeUnlocked(String j){if(j==null||j.isBlank())return;try{List<String> l=GSON.fromJson(j,new TypeToken<List<String>>(){}.getType());if(l!=null)unlockedRecipes.addAll(l);}catch(Exception ignored){}}
    public String serializeCraftCounts(){return GSON.toJson(craftCounts);}
    public void deserializeCraftCounts(String j){if(j==null||j.isBlank())return;try{Map<String,Integer> m=GSON.fromJson(j,new TypeToken<Map<String,Integer>>(){}.getType());if(m!=null)craftCounts.putAll(m);}catch(Exception ignored){}}
    public String serializeMastery(){return GSON.toJson(masteryLevels);}
    public void deserializeMastery(String j){if(j==null||j.isBlank())return;try{Map<String,Integer> m=GSON.fromJson(j,new TypeToken<Map<String,Integer>>(){}.getType());if(m!=null)masteryLevels.putAll(m);}catch(Exception ignored){}}
}
