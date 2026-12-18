package com.peropixel.sbcrafting.model;
import org.bukkit.Location;
import java.util.UUID;
public class CraftingStation {
    private final String stationId; private final UUID ownerUuid; private final StationType type;
    private int level; private final String worldName; private final int blockX,blockY,blockZ; private final long placedAt;
    public CraftingStation(String id,UUID o,StationType t,int l,String w,int x,int y,int z,long p){
        stationId=id;ownerUuid=o;type=t;level=l;worldName=w;blockX=x;blockY=y;blockZ=z;placedAt=p;}
    public static CraftingStation create(UUID o,StationType t,Location loc){
        return new CraftingStation(UUID.randomUUID().toString(),o,t,1,loc.getWorld().getName(),loc.getBlockX(),loc.getBlockY(),loc.getBlockZ(),System.currentTimeMillis());}
    public long applySpeedBonus(long ms,double bpl){return Math.max(500L,(long)(ms*(1.0-(level-1)*bpl)));}
    public void upgrade(){level++;}
    public String getStationId(){return stationId;} public UUID getOwnerUuid(){return ownerUuid;}
    public StationType getType(){return type;} public int getLevel(){return level;}
    public String getWorldName(){return worldName;} public int getBlockX(){return blockX;}
    public int getBlockY(){return blockY;} public int getBlockZ(){return blockZ;}
    public long getPlacedAt(){return placedAt;}
    public String locationKey(){return worldName+":"+blockX+":"+blockY+":"+blockZ;}
}
