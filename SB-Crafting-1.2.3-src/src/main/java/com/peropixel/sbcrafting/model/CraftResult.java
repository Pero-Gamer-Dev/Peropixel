package com.peropixel.sbcrafting.model;
import org.bukkit.Material;
public class CraftResult {
    public enum Outcome { SUCCESS, OVERCRAFT, FAILURE, MUTATION }
    private final Outcome outcome; private final Material resultMaterial;
    private final int resultAmount; private final double coinsEarned; private final String message;
    private CraftResult(Outcome o,Material m,int a,double c,String msg){outcome=o;resultMaterial=m;resultAmount=a;coinsEarned=c;message=msg;}
    public static CraftResult success(Material m,int a){return new CraftResult(Outcome.SUCCESS,m,a,0.0,null);}
    public static CraftResult overcraft(Material m,int a){return new CraftResult(Outcome.OVERCRAFT,m,a,0.0,"§6✦ Overcraft! §eBonus item!");}
    public static CraftResult failure(){return new CraftResult(Outcome.FAILURE,null,0,0.0,"§c✘ Craft failed!");}
    public static CraftResult mutation(Material m){return new CraftResult(Outcome.MUTATION,m,1,0.0,"§d✦✦ MUTATION! §5Rare variant!");}
    public static CraftResult withCoins(CraftResult b,double c){return new CraftResult(b.outcome,b.resultMaterial,b.resultAmount,c,b.message);}
    public Outcome getOutcome(){return outcome;} public Material getResultMaterial(){return resultMaterial;}
    public int getResultAmount(){return resultAmount;} public double getCoinsEarned(){return coinsEarned;}
    public String getMessage(){return message;} public boolean isSuccess(){return outcome!=Outcome.FAILURE;}
    public boolean hasResult(){return resultMaterial!=null&&resultAmount>0;}
}
