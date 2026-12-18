package com.peropixel.sbcrafting.model;
public enum RecipeType {
    SHAPED("Shaped","⚒","Standard grid recipe."),SHAPELESS("Shapeless","🔀","Any-order ingredient recipe."),
    FORGE("Forge","🔥","Requires a Forge station."),COMPRESSION("Compression","⬛","Requires a Compressor."),
    ALCHEMY("Alchemy","⚗","Requires an Alchemy Table."),ASSEMBLY("Assembly","🔧","Requires a Tech Assembler."),
    PIPELINE("Pipeline","🔗","Multi-stage recipe pipeline."),
    COOKING("Cooking","🍳","Requires a Cooking Station."),
    REFINING("Refining","⚙","Requires a Refinery station."),
    ARCANE("Arcane","🔮","Requires an Arcane Forge station."),
    ENCHANTING("Enchanting","✨","Requires an Enchanting Station.");
    private final String d,i,desc;
    RecipeType(String d,String i,String desc){this.d=d;this.i=i;this.desc=desc;}
    public String getDisplayName(){return d;} public String getIcon(){return i;} public String getDescription(){return desc;}
}
