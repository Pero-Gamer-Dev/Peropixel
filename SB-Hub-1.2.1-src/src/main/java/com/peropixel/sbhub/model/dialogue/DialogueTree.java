package com.peropixel.sbhub.model.dialogue;

import java.util.*;

/** A complete dialogue script owned by one NPC. */
public class DialogueTree {
    private final String dialogueId;
    private final String npcId;
    private final String firstLineId;
    private final Map<String, DialogueLine> lines = new LinkedHashMap<>();
    private final boolean repeatable;  // can player see it again?

    public DialogueTree(String id, String npcId, String firstLineId, boolean repeatable){
        dialogueId=id; this.npcId=npcId; this.firstLineId=firstLineId; this.repeatable=repeatable;
    }

    public DialogueTree add(DialogueLine line){ lines.put(line.getLineId(), line); return this; }

    public String getDialogueId()  { return dialogueId; }
    public String getNpcId()       { return npcId; }
    public String getFirstLineId() { return firstLineId; }
    public boolean isRepeatable()  { return repeatable; }
    public Optional<DialogueLine> getLine(String id){ return Optional.ofNullable(lines.get(id)); }
    public Collection<DialogueLine> getAllLines(){ return lines.values(); }
}
