package com.peropixel.sbhub.engine.dialogue;

import com.peropixel.sbhub.SBHub;
import com.peropixel.sbhub.model.dialogue.*;
import org.bukkit.*;
import org.bukkit.entity.Player;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Manages active dialogue sessions.
 * Sends typewriter-style messages in chat.
 * Presents choices as clickable text via Adventure API / legacy chat.
 */
public class DialogueEngine {

    private final SBHub plugin;
    // Active sessions: playerUUID → [dialogueId, currentLineId]
    private final Map<UUID, String[]> sessions = new ConcurrentHashMap<>();

    public DialogueEngine(SBHub plugin) { this.plugin = plugin; }

    public void startDialogue(Player player, String dialogueId) {
        DialogueTree tree = plugin.getHubRegistry().getDialogue(dialogueId).orElse(null);
        if (tree == null) { player.sendMessage("§c[Hub] Dialogue not found: " + dialogueId); return; }

        sessions.put(player.getUniqueId(), new String[]{dialogueId, tree.getFirstLineId()});
        showLine(player, tree, tree.getFirstLineId());
    }

    public void advance(Player player, String choiceNextLineId) {
        String[] session = sessions.get(player.getUniqueId());
        if (session == null) return;
        DialogueTree tree = plugin.getHubRegistry().getDialogue(session[0]).orElse(null);
        if (tree == null) { sessions.remove(player.getUniqueId()); return; }

        if (choiceNextLineId == null) {
            // End dialogue
            endDialogue(player);
            return;
        }
        session[1] = choiceNextLineId;
        showLine(player, tree, choiceNextLineId);
    }

    private void showLine(Player player, DialogueTree tree, String lineId) {
        DialogueLine line = tree.getLine(lineId).orElse(null);
        if (line == null) { endDialogue(player); return; }

        if (line.getTriggerQuestId() != null) {
            com.peropixel.sbhub.util.Integrations.startQuest(player, line.getTriggerQuestId());
        }

        // Display the line
        player.sendMessage("");
        player.sendMessage("§8───────────────────────────────");
        player.sendMessage("§6" + line.getSpeaker() + "§8: §f" + line.getText());

        if (line.hasChoices()) {
            player.sendMessage("§7Choose a response:");
            List<DialogueChoice> choices = line.getChoices();
            for (int i = 0; i < choices.size(); i++) {
                DialogueChoice choice = choices.get(i);
                // Check requirement
                boolean canSee = true;
                if (choice.hasRequirement()) {
                    canSee = com.peropixel.sbhub.util.Integrations.hasCompletedQuest(player, choice.getRequiresQuestDone());
                }
                if (canSee) {
                    player.sendMessage("§e[" + (i + 1) + "] §f" + choice.getText());
                }
            }
            player.sendMessage("§7Type the number to respond, or §eclose §7to exit.");
            player.sendMessage("§8───────────────────────────────");
        } else {
            // Auto-advance after delay, or just show continue prompt
            player.sendMessage("§8[Press ENTER or type §enext§8 to continue]");
            player.sendMessage("§8───────────────────────────────");

            // Auto-advance after delay if set
            if (line.getDisplayDelayMs() > 0 && line.getNextLineId() != null) {
                Bukkit.getScheduler().runTaskLater(plugin, () -> {
                    if (sessions.containsKey(player.getUniqueId())) advance(player, line.getNextLineId());
                }, line.getDisplayDelayMs() / 50L);
            }
        }

        player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_AMBIENT, 0.5f, 1.2f);
    }

    public void handleChat(Player player, String message) {
        String[] session = sessions.get(player.getUniqueId());
        if (session == null) return;

        DialogueTree tree = plugin.getHubRegistry().getDialogue(session[0]).orElse(null);
        if (tree == null) { sessions.remove(player.getUniqueId()); return; }

        DialogueLine line = tree.getLine(session[1]).orElse(null);
        if (line == null) { endDialogue(player); return; }

        String msg = message.trim().toLowerCase();

        if (msg.equals("next") || msg.equals("continue") || msg.equals("")) {
            advance(player, line.getNextLineId());
            return;
        }
        if (msg.equals("exit") || msg.equals("close") || msg.equals("bye")) {
            endDialogue(player); return;
        }

        // Number choice
        try {
            int choice = Integer.parseInt(msg) - 1;
            if (choice >= 0 && choice < line.getChoices().size()) {
                DialogueChoice c = line.getChoices().get(choice);
                if (c.getTriggerQuestId() != null) {
                    com.peropixel.sbhub.util.Integrations.startQuest(player, c.getTriggerQuestId());
                }
                advance(player, c.getNextLineId());
            }
        } catch (NumberFormatException ignored) {}
    }

    public boolean isInDialogue(Player player) { return sessions.containsKey(player.getUniqueId()); }

    public void endDialogueSilent(Player player) {
        sessions.remove(player.getUniqueId());
    }

    private void endDialogue(Player player) {
        sessions.remove(player.getUniqueId());
        player.sendMessage("§8───────────────────────────────");
        player.sendMessage("§7[Dialogue ended]");
    }
}
