package com.peropixel.sbcrafting.model;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import java.util.*;
public class CraftingRecipe {
    private final String recipeId,displayName,skillRequired,stationRequired,category;
    private final RecipeType type;
    private final Map<Material,Integer> ingredients;
    private final Material resultMaterial;
    private final int resultAmount,craftTimeSeconds,energyCost,skillLevelRequired;
    private final List<RecipeRequirement> requirements;
    private final List<String> pipelineSteps;
    private final boolean blueprint;
    private final double baseCoinValue;
    /** Optional custom result: "sbitem:<id>", "minion:<TYPE>" or "station:<TYPE>". null = plain vanilla material. */
    private final String resultRef;

    public CraftingRecipe(String id,String name,RecipeType type,Map<Material,Integer> ing,
            Material result,int amount,int time,int energy,String skill,int skillLvl,
            String station,List<RecipeRequirement> reqs,List<String> pipeline,boolean bp,String cat,double cv){
        this(id,name,type,ing,result,amount,time,energy,skill,skillLvl,station,reqs,pipeline,bp,cat,cv,null);
    }
    public CraftingRecipe(String id,String name,RecipeType type,Map<Material,Integer> ing,
            Material result,int amount,int time,int energy,String skill,int skillLvl,
            String station,List<RecipeRequirement> reqs,List<String> pipeline,boolean bp,String cat,double cv,String ref){
        resultRef=(ref==null||ref.isBlank())?null:ref;
        recipeId=id;displayName=name;this.type=type;
        ingredients=Collections.unmodifiableMap(new LinkedHashMap<>(ing));
        resultMaterial=result;resultAmount=amount;craftTimeSeconds=time;energyCost=energy;
        skillRequired=skill;skillLevelRequired=skillLvl;stationRequired=station;
        requirements=Collections.unmodifiableList(reqs!=null?new ArrayList<>(reqs):new ArrayList<>());
        pipelineSteps=Collections.unmodifiableList(pipeline!=null?new ArrayList<>(pipeline):new ArrayList<>());
        blueprint=bp;category=cat;baseCoinValue=cv;
    }
    public String getRecipeId(){return recipeId;} public String getDisplayName(){return displayName;}
    public RecipeType getType(){return type;} public Map<Material,Integer> getIngredients(){return ingredients;}
    public Material getResultMaterial(){return resultMaterial;} public int getResultAmount(){return resultAmount;}
    public int getCraftTimeSeconds(){return craftTimeSeconds;} public int getEnergyCost(){return energyCost;}
    public String getSkillRequired(){return skillRequired;} public int getSkillLevelRequired(){return skillLevelRequired;}
    public String getStationRequired(){return stationRequired;}
    public List<RecipeRequirement> getRequirements(){return requirements;}
    public List<String> getPipelineSteps(){return pipelineSteps;}
    public boolean isBlueprint(){return blueprint;} public String getCategory(){return category;}
    public double getBaseCoinValue(){return baseCoinValue;}
    public boolean requiresStation(){return stationRequired!=null&&!stationRequired.isBlank();}
    public boolean isPipeline(){return type==RecipeType.PIPELINE;}
    public String getResultRef(){return resultRef;} public boolean hasResultRef(){return resultRef!=null;}
    /** Copy of this recipe that produces a custom item (see {@link #getResultRef()}). */
    public CraftingRecipe withResultRef(String ref){
        return new CraftingRecipe(recipeId,displayName,type,ingredients,resultMaterial,resultAmount,craftTimeSeconds,energyCost,
            skillRequired,skillLevelRequired,stationRequired,requirements,pipelineSteps,blueprint,category,baseCoinValue,ref);
    }
    public ItemStack createResult(){return new ItemStack(resultMaterial,resultAmount);}
    public boolean hasMaterials(Map<Material,Integer> avail){
        for(var e:ingredients.entrySet()) if(avail.getOrDefault(e.getKey(),0)<e.getValue()) return false;
        return true;
    }
}
