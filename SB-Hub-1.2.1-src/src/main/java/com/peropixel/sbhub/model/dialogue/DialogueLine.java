package com.peropixel.sbhub.model.dialogue;

import java.util.*;

/**
 * One line/node in a dialogue tree.
 * Can contain player choices that branch to other nodes.
 */
public class DialogueLine {
    private final String lineId;
    private final String speaker;        // NPC display name
    private final String text;
    private final List<DialogueChoice> choices = new ArrayList<>();
    private String nextLineId;           // null = end dialogue
    private String triggerQuestId;       // start quest on this line
    private String triggerCommandId;     // run a command on this line
    private long displayDelayMs;         // typewriter effect delay

    public DialogueLine(String id, String speaker, String text){ lineId=id; this.speaker=speaker; this.text=text; }

    public DialogueLine next(String id){ nextLineId=id; return this; }
    public DialogueLine choice(DialogueChoice c){ choices.add(c); return this; }
    public DialogueLine startQuest(String qid){ triggerQuestId=qid; return this; }
    public DialogueLine delay(long ms){ displayDelayMs=ms; return this; }

    public String getLineId()        { return lineId; }
    public String getSpeaker()       { return speaker; }
    public String getText()          { return text; }
    public List<DialogueChoice> getChoices(){ return Collections.unmodifiableList(choices); }
    public String getNextLineId()    { return nextLineId; }
    public String getTriggerQuestId(){ return triggerQuestId; }
    public boolean hasChoices()      { return !choices.isEmpty(); }
    public long getDisplayDelayMs()  { return displayDelayMs; }
}
