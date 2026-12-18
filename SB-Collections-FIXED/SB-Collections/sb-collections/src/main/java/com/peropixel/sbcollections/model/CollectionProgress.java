package com.peropixel.sbcollections.model;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.util.*;
public class CollectionProgress {
    private static final Gson G=new Gson();
    private final UUID profileId; private final CollectionCategory category;
    private long xp; private int tier;
    private final Set<String> claimedRewards=new HashSet<>();
    private final Set<String> discoveredNodes=new HashSet<>();
    private final Map<Integer,String> selectedChoices=new HashMap<>();
    public CollectionProgress(UUID pid,CollectionCategory cat,long xp,int tier){profileId=pid;category=cat;this.xp=xp;this.tier=tier;}
    public UUID getProfileId(){return profileId;} public CollectionCategory getCategory(){return category;}
    public long getXp(){return xp;} public void addXp(long a){xp+=a;} public int getTier(){return tier;} public void setTier(int t){tier=t;}
    public boolean hasClaimed(String id){return claimedRewards.contains(id);} public void claim(String id){claimedRewards.add(id);}
    public boolean hasDiscovered(String id){return discoveredNodes.contains(id);} public void discover(String id){discoveredNodes.add(id);}
    public void selectChoice(int tier,String rid){selectedChoices.put(tier,rid);}
    public String getChoice(int tier){return selectedChoices.get(tier);}
    public String serializeClaimed(){return G.toJson(new ArrayList<>(claimedRewards));}
    public void deserializeClaimed(String j){if(j==null||j.isBlank())return;try{List<String>l=G.fromJson(j,new TypeToken<List<String>>(){}.getType());if(l!=null)claimedRewards.addAll(l);}catch(Exception ignored){}}
    public String serializeNodes(){return G.toJson(new ArrayList<>(discoveredNodes));}
    public void deserializeNodes(String j){if(j==null||j.isBlank())return;try{List<String>l=G.fromJson(j,new TypeToken<List<String>>(){}.getType());if(l!=null)discoveredNodes.addAll(l);}catch(Exception ignored){}}
    public String serializeChoices(){return G.toJson(selectedChoices);}
    public void deserializeChoices(String j){if(j==null||j.isBlank())return;try{Map<String,String>m=G.fromJson(j,new TypeToken<Map<String,String>>(){}.getType());if(m!=null)m.forEach((k,v)->selectedChoices.put(Integer.parseInt(k),v));}catch(Exception ignored){}}
}
