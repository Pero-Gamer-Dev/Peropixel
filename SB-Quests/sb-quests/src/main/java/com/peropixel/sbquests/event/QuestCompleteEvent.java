package com.peropixel.sbquests.event;
import com.peropixel.sbquests.model.*;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
public class QuestCompleteEvent extends Event implements Cancellable {
    private static final HandlerList HANDLERS = new HandlerList();
    private boolean cancelled;
    private final Player player;
    private final Quest quest;
    private final PlayerQuestProgress progress;
    public QuestCompleteEvent(Player player, Quest quest, PlayerQuestProgress progress){this.player=player;this.quest=quest;this.progress=progress;}
    public Player getPlayer(){return player;} public Quest getQuest(){return quest;}
    public PlayerQuestProgress getProgress(){return progress;}
    @Override public boolean isCancelled(){return cancelled;} @Override public void setCancelled(boolean c){cancelled=c;}
    @Override public HandlerList getHandlers(){return HANDLERS;} public static HandlerList getHandlerList(){return HANDLERS;}
}
