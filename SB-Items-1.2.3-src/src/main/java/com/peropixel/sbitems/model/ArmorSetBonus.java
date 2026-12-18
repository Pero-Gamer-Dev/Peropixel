package com.peropixel.sbitems.model;
import java.util.List;
/**
 * Defines the full-set bonus for an armor set (e.g. "STONE_GUARD_SET").
 * Applied in StatEngine when all 4 pieces are worn.
 */
public class ArmorSetBonus {
    private final String setId, displayName, description;
    private final ItemStats bonusStats;
    private final List<ItemAbility> bonusAbilities;
    public ArmorSetBonus(String id,String name,String desc,ItemStats stats,List<ItemAbility> abs){setId=id;displayName=name;description=desc;bonusStats=stats;bonusAbilities=abs!=null?abs:List.of();}
    public String getSetId(){return setId;} public String getDisplayName(){return displayName;}
    public String getDescription(){return description;} public ItemStats getBonusStats(){return bonusStats;}
    public List<ItemAbility> getBonusAbilities(){return bonusAbilities;}
}
