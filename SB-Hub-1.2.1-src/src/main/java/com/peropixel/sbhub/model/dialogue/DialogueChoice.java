package com.peropixel.sbhub.model.dialogue;

/** A player-selectable response option within a DialogueLine. */
public class DialogueChoice {
    private final String text;
    private final String nextLineId;    // null = end dialogue
    private final String requiresQuestDone; // null = no req
    private final String triggerQuestId;    // start quest on selection

    public DialogueChoice(String text, String nextLineId){ this.text=text; this.nextLineId=nextLineId; requiresQuestDone=null; triggerQuestId=null; }
    public DialogueChoice(String text, String nextLineId, String reqQuest, String triggerQuest){
        this.text=text; this.nextLineId=nextLineId; requiresQuestDone=reqQuest; triggerQuestId=triggerQuest;
    }

    public String getText()             { return text; }
    public String getNextLineId()       { return nextLineId; }
    public String getRequiresQuestDone(){ return requiresQuestDone; }
    public String getTriggerQuestId()   { return triggerQuestId; }
    public boolean hasRequirement()     { return requiresQuestDone != null; }
}
