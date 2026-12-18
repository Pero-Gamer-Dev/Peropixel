package com.peropixel.sbitems.model;
/** Describes a synergy between two ability IDs and the resulting combined effect. */
public class AbilitySynergy {
    private final String abilityA, abilityB, synergyAbilityId, displayName, description;
    public AbilitySynergy(String a,String b,String sid,String name,String desc){abilityA=a;abilityB=b;synergyAbilityId=sid;displayName=name;description=desc;}
    public String getAbilityA(){return abilityA;} public String getAbilityB(){return abilityB;}
    public String getSynergyAbilityId(){return synergyAbilityId;}
    public String getDisplayName(){return displayName;} public String getDescription(){return description;}
    public boolean matches(String a,String b){return(abilityA.equals(a)&&abilityB.equals(b))||(abilityA.equals(b)&&abilityB.equals(a));}
}
