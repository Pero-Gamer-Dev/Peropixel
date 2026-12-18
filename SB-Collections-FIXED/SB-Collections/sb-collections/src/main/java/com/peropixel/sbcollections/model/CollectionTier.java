package com.peropixel.sbcollections.model;
import java.util.*;
public class CollectionTier {
    private final int tier; private final long xpRequired; private final String tierTitle;
    private final List<CollectionReward> rewards; private final List<String> recipeUnlocks; private final boolean choiceReward;
    public CollectionTier(int tier,long xp,String title,List<CollectionReward> rewards,List<String> recipes,boolean choice){
        this.tier=tier;xpRequired=xp;tierTitle=title;this.rewards=rewards!=null?rewards:List.of();this.recipeUnlocks=recipes!=null?recipes:List.of();this.choiceReward=choice;}
    public int getTier(){return tier;} public long getXpRequired(){return xpRequired;}
    public String getTierTitle(){return tierTitle;} public List<CollectionReward> getRewards(){return rewards;}
    public List<String> getRecipeUnlocks(){return recipeUnlocks;} public boolean hasChoiceReward(){return choiceReward;}
    public String getRomanTier(){String[]r={"","I","II","III","IV","V"};return tier<r.length?r[tier]:String.valueOf(tier);}
}
