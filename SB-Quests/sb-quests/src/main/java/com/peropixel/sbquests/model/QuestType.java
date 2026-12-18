package com.peropixel.sbquests.model;
import org.bukkit.Material;
public enum QuestType {
    TUTORIAL   ("Tutorial",   "📖", Material.BOOK,             "§e", "New player guidance."),
    PROGRESSION("Progression","⚔", Material.DIAMOND_SWORD,   "§b", "Main questline."),
    DAILY      ("Daily",      "☀", Material.SUNFLOWER,       "§a", "Repeatable daily tasks."),
    WEEKLY     ("Weekly",     "📅", Material.CLOCK,           "§6", "Harder weekly tasks."),
    HIDDEN     ("Hidden",     "❓", Material.ENDER_EYE,       "§5", "Secret unlock quests."),
    EVENT      ("Event",      "🎉", Material.FIREWORK_ROCKET, "§c", "Limited-time quests.");
    private final String displayName,icon,description,color; private final Material guiMat;
    QuestType(String d,String i,Material m,String c,String desc){displayName=d;icon=i;guiMat=m;color=c;description=desc;}
    public String getDisplayName(){return displayName;} public String getIcon(){return icon;}
    public Material getGuiMat(){return guiMat;} public String getColor(){return color;}
    public String getDescription(){return description;}
}
