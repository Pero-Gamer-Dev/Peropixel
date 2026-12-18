package com.peropixel.sbcrafting.model;
import java.util.UUID;
public class QueueEntry {
    public enum Status { PENDING, IN_PROGRESS, PAUSED, DONE, FAILED }
    private final String queueId; private final UUID profileId; private final String recipeId;
    private int amountRequested,amountCompleted,craftTimeMs,currentPipelineStep;
    private long craftStartedAt; private Status status;
    public QueueEntry(String id,UUID pid,String rid,int amt,int ms){
        queueId=id;profileId=pid;recipeId=rid;amountRequested=amt;craftTimeMs=ms;status=Status.PENDING;
    }
    public void startBatch(){craftStartedAt=System.currentTimeMillis();status=Status.IN_PROGRESS;}
    public double getBatchProgress(){
        if(status!=Status.IN_PROGRESS||craftStartedAt==0)return 0;
        return Math.min(1.0,(System.currentTimeMillis()-craftStartedAt)/(double)craftTimeMs);
    }
    public boolean isBatchComplete(){return craftStartedAt>0&&(System.currentTimeMillis()-craftStartedAt)>=craftTimeMs;}
    public void completeBatch(){amountCompleted++;craftStartedAt=0;status=amountCompleted>=amountRequested?Status.DONE:Status.PENDING;}
    public String getQueueId(){return queueId;} public UUID getProfileId(){return profileId;}
    public String getRecipeId(){return recipeId;} public int getAmountRequested(){return amountRequested;}
    public int getAmountCompleted(){return amountCompleted;} public int getAmountRemaining(){return amountRequested-amountCompleted;}
    public long getCraftStartedAt(){return craftStartedAt;} public int getCraftTimeMs(){return craftTimeMs;}
    public Status getStatus(){return status;} public int getCurrentPipelineStep(){return currentPipelineStep;}
    public void setStatus(Status s){status=s;} public void setCraftTimeMs(int ms){craftTimeMs=ms;}
    public void advancePipelineStep(){currentPipelineStep++;} public void setAmountCompleted(int n){amountCompleted=n;}
    public void setCraftStartedAt(long t){craftStartedAt=t;}
}
