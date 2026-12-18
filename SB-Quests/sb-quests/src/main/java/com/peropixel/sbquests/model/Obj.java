package com.peropixel.sbquests.model;
import java.util.Map;
/** Static factory shortcuts for QuestObjective — keeps QuestRegistry readable. */
public final class Obj {
    private Obj(){}
    public static QuestObjective breakBlock(String mat,long n){ return new QuestObjective("break_"+mat,ObjectiveType.BREAK_BLOCK,mat,n,"Break "+n+" "+fmt(mat),Map.of()); }
    public static QuestObjective mine(String mat,long n)      { return new QuestObjective("mine_"+mat, ObjectiveType.BREAK_BLOCK,mat,n,"Mine "+n+" "+fmt(mat),Map.of("category","MINING")); }
    public static QuestObjective collect(String mat,long n)   { return new QuestObjective("collect_"+mat,ObjectiveType.COLLECT_ITEM,mat,n,"Collect "+n+" "+fmt(mat),Map.of()); }
    public static QuestObjective craft(String id,long n)      { return new QuestObjective("craft_"+id,ObjectiveType.CRAFT_ITEM,id,n,"Craft "+n+" "+fmt(id),Map.of()); }
    public static QuestObjective kill(String mob,long n)      { return new QuestObjective("kill_"+mob,ObjectiveType.KILL_MOB,mob,n,"Kill "+n+" "+fmt(mob),Map.of()); }
    public static QuestObjective fish(long n)                 { return new QuestObjective("fish",ObjectiveType.FISH_CATCH,"FISH",n,"Catch "+n+" fish",Map.of()); }
    public static QuestObjective chop(long n)                 { return new QuestObjective("chop_log",ObjectiveType.BREAK_BLOCK,"LOG",n,"Chop "+n+" logs",Map.of("category","FORAGING")); }
    public static QuestObjective earnCoins(long n)            { return new QuestObjective("earn_coins",ObjectiveType.EARN_COINS,"coins",n,"Earn "+n+" coins",Map.of()); }
    public static QuestObjective harvest(long n)              { return new QuestObjective("harvest",ObjectiveType.BREAK_BLOCK,"CROP",n,"Harvest "+n+" crops",Map.of("category","FARMING")); }
    public static QuestObjective colTier(String cat,int tier) { return new QuestObjective("col_"+cat+"_t"+tier,ObjectiveType.REACH_COLLECTION_TIER,cat,tier,"Reach "+cat+" Collection Tier "+tier,Map.of()); }
    public static QuestObjective placeMinion(long n)          { return new QuestObjective("place_minion",ObjectiveType.PLACE_MINION,"ANY",n,"Place "+n+" minion(s)",Map.of()); }
    public static QuestObjective useMinion(long n)            { return new QuestObjective("use_minion",ObjectiveType.USE_MINION,"ANY",n,"Collect "+n+" minion outputs",Map.of()); }
    public static QuestObjective enchant(long n)              { return new QuestObjective("enchant",ObjectiveType.ENCHANT_ITEM,"ANY",n,"Enchant "+n+" item(s)",Map.of()); }
    public static QuestObjective sell(long n)                 { return new QuestObjective("sell",ObjectiveType.SELL_ITEM,"ANY",n,"Sell "+n+" item(s)",Map.of()); }
    public static QuestObjective openGui(String gui)          { return new QuestObjective("gui_"+gui,ObjectiveType.OPEN_GUI,gui,1,"Open the "+fmt(gui),Map.of()); }
    public static QuestObjective skillLevel(String sk,int lv) { return new QuestObjective("skill_"+sk+"_"+lv,ObjectiveType.REACH_SKILL_LEVEL,sk,lv,"Reach "+sk+" Level "+lv,Map.of()); }
    private static String fmt(String s){ return s.toLowerCase().replace("_"," "); }
}
