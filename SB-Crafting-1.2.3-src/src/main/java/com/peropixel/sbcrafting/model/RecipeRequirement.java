package com.peropixel.sbcrafting.model;
public class RecipeRequirement {
    public enum Type { SKILL_LEVEL, COLLECTION, RECIPE_KNOWN, BLUEPRINT }
    private final Type type; private final String key; private final int value; private final String description;
    public RecipeRequirement(Type t,String k,int v,String d){type=t;key=k;value=v;description=d;}
    public static RecipeRequirement skillLevel(String s,int l){return new RecipeRequirement(Type.SKILL_LEVEL,s,l,s+" level "+l+" required");}
    public static RecipeRequirement collection(String m,int a){return new RecipeRequirement(Type.COLLECTION,m,a,"Collect "+a+"x "+m);}
    public static RecipeRequirement recipeKnown(String id){return new RecipeRequirement(Type.RECIPE_KNOWN,id,0,"Must know: "+id);}
    public static RecipeRequirement blueprint(String id){return new RecipeRequirement(Type.BLUEPRINT,id,0,"Requires blueprint: "+id);}
    public Type getType(){return type;} public String getKey(){return key;} public int getValue(){return value;} public String getDescription(){return description;}
}
