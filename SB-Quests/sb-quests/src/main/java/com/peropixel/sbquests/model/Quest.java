package com.peropixel.sbquests.model;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.util.*;

/**
 * Immutable definition of a quest. Player-specific state lives in {@link PlayerQuestProgress}.
 * All quest definitions live in QuestRegistry (code-defined) or loaded from database
 * via admin creation commands.
 */
public final class Quest {

    private static final Gson G = new Gson();

    private final String questId;
    private final String name;
    private final String description;
    private final QuestType type;
    private final List<QuestObjective>   objectives;
    private final List<QuestReward>      rewards;
    private final List<QuestReward>      choiceRewards;  // player picks ONE from these
    private final List<QuestRequirement> requirements;
    private final boolean repeatable;
    private final long cooldownMs;         // 0 = no cooldown
    private final boolean hidden;
    private final String chainNextQuestId; // null = no chain
    private final String branchGroupId;    // null = no branching
    private final int difficultyScale;     // 1-5; 1=easy, 5=legendary
    private final boolean passive;         // completes via time/minion ticks, not active play
    private final String reputationGroup;  // which reputation group this quest contributes to

    private Quest(Builder b) {
        questId=b.questId; name=b.name; description=b.description; type=b.type;
        objectives=Collections.unmodifiableList(b.objectives);
        rewards=Collections.unmodifiableList(b.rewards);
        choiceRewards=Collections.unmodifiableList(b.choiceRewards);
        requirements=Collections.unmodifiableList(b.requirements);
        repeatable=b.repeatable; cooldownMs=b.cooldownMs; hidden=b.hidden;
        chainNextQuestId=b.chainNextQuestId; branchGroupId=b.branchGroupId;
        difficultyScale=b.difficultyScale; passive=b.passive; reputationGroup=b.reputationGroup;
    }

    public String getQuestId()              { return questId; }
    public String getName()                 { return name; }
    public String getDescription()          { return description; }
    public QuestType getType()              { return type; }
    public List<QuestObjective> getObjectives(){ return objectives; }
    public List<QuestReward> getRewards()   { return rewards; }
    public List<QuestReward> getChoiceRewards(){ return choiceRewards; }
    public List<QuestRequirement> getRequirements(){ return requirements; }
    public boolean isRepeatable()           { return repeatable; }
    public long getCooldownMs()             { return cooldownMs; }
    public boolean isHidden()               { return hidden; }
    public String getChainNextQuestId()     { return chainNextQuestId; }
    public String getBranchGroupId()        { return branchGroupId; }
    public int getDifficultyScale()         { return difficultyScale; }
    public boolean isPassive()              { return passive; }
    public String getReputationGroup()      { return reputationGroup; }
    public boolean hasChoiceRewards()       { return !choiceRewards.isEmpty(); }

    public String getDifficultyColor() {
        return switch (difficultyScale) {
            case 1 -> "§a"; case 2 -> "§e"; case 3 -> "§6";
            case 4 -> "§c"; default -> "§d";
        };
    }

    public String getDifficultyLabel() {
        return switch (difficultyScale) {
            case 1 -> "Easy"; case 2 -> "Normal"; case 3 -> "Hard";
            case 4 -> "Expert"; default -> "Legendary";
        };
    }

    // ── Builder ───────────────────────────────────────────────────────

    public static Builder builder(String id) { return new Builder(id); }

    public static class Builder {
        String questId,name,description,chainNextQuestId,branchGroupId,reputationGroup;
        QuestType type = QuestType.PROGRESSION;
        List<QuestObjective>   objectives   = new ArrayList<>();
        List<QuestReward>      rewards      = new ArrayList<>();
        List<QuestReward>      choiceRewards= new ArrayList<>();
        List<QuestRequirement> requirements = new ArrayList<>();
        boolean repeatable,hidden,passive;
        long cooldownMs; int difficultyScale=1;

        Builder(String id){ questId=id; }
        public Builder name(String n)                { name=n; return this; }
        public Builder desc(String d)                { description=d; return this; }
        public Builder type(QuestType t)             { type=t; return this; }
        public Builder obj(QuestObjective o)         { objectives.add(o); return this; }
        public Builder reward(QuestReward r)         { rewards.add(r); return this; }
        public Builder choice(QuestReward r)         { choiceRewards.add(r); return this; }
        public Builder req(QuestRequirement r)       { requirements.add(r); return this; }
        public Builder repeatable()                  { repeatable=true; return this; }
        public Builder cooldown(long ms)             { cooldownMs=ms; return this; }
        public Builder hidden()                      { hidden=true; return this; }
        public Builder chain(String nextId)          { chainNextQuestId=nextId; return this; }
        public Builder branch(String groupId)        { branchGroupId=groupId; return this; }
        public Builder difficulty(int d)             { difficultyScale=d; return this; }
        public Builder passive()                     { passive=true; return this; }
        public Builder reputation(String group)      { reputationGroup=group; return this; }
        public Quest build()                         { return new Quest(this); }
    }
}
