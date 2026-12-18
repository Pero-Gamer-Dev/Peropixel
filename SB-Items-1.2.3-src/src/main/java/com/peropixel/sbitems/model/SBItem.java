package com.peropixel.sbitems.model;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import org.bukkit.Material;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.NamespacedKey;
import org.bukkit.plugin.Plugin;

import java.util.*;

/**
 * Core custom-item object. Immutable definition; player-specific mutation
 * (XP, upgrade level, RNG modifiers) lives in {@link PlayerItemData}.
 *
 * <p>Every SBItem stored in a player's inventory has its {@code itemId}
 * stamped into the PersistentDataContainer with key {@code sbitems:item_id},
 * and upgrade level with {@code sbitems:upgrade_level}.
 * The lookup chain is: PDC → ItemRegistry → SBItem definition.</p>
 */
public final class SBItem {

    private static final Gson GSON = new Gson();
    public static final String PDC_KEY_ID      = "item_id";
    public static final String PDC_KEY_UPGRADE = "upgrade_level";
    public static final String PDC_KEY_XP      = "item_xp";
    public static final String PDC_KEY_BP_UID  = "backpack_uid";
    public static final String PDC_KEY_BP_DATA = "backpack_data";

    // --- Definition fields ---
    private final String itemId;
    private final String displayName;
    private final ItemType type;
    private final ItemRarity rarity;
    private final Material material;
    private final ItemStats baseStats;
    private final List<ItemAbility> abilities;
    private final String setId;           // null if not part of a set
    private final boolean isArtifact;
    private final int maxUpgradeLevel;    // 0 = not upgradeable
    private final String description;
    private final double baseCoinValue;
    private final String skillRequired;   // null = no requirement
    private final int skillLevelRequired;

    public SBItem(Builder b) {
        itemId             = b.itemId;
        displayName        = b.displayName;
        type               = b.type;
        rarity             = b.rarity;
        material           = b.material;
        baseStats          = b.baseStats != null ? b.baseStats : ItemStats.empty();
        abilities          = Collections.unmodifiableList(b.abilities != null ? new ArrayList<>(b.abilities) : new ArrayList<>());
        setId              = b.setId;
        isArtifact         = b.isArtifact;
        maxUpgradeLevel    = b.maxUpgradeLevel;
        description        = b.description;
        baseCoinValue      = b.baseCoinValue;
        skillRequired      = b.skillRequired;
        skillLevelRequired = b.skillLevelRequired;
    }

    // --- Getters ---
    public String getItemId()            { return itemId; }
    public String getDisplayName()       { return displayName; }
    public ItemType getType()            { return type; }
    public ItemRarity getRarity()        { return rarity; }
    public Material getMaterial()        { return material; }
    public ItemStats getBaseStats()      { return baseStats; }
    public List<ItemAbility> getAbilities(){ return abilities; }
    public String getSetId()             { return setId; }
    public boolean isArtifact()          { return isArtifact; }
    public int getMaxUpgradeLevel()      { return maxUpgradeLevel; }
    public String getDescription()       { return description; }
    public double getBaseCoinValue()     { return baseCoinValue; }
    public String getSkillRequired()     { return skillRequired; }
    public int getSkillLevelRequired()   { return skillLevelRequired; }
    public boolean isUpgradeable()       { return maxUpgradeLevel > 0; }

    /**
     * Compute effective stats: base × rarity multiplier × upgrade bonus (+5% per level).
     */
    public ItemStats getEffectiveStats(int upgradeLevel) {
        double rarityMult  = rarity.getStatMultiplier();
        double upgradeMult = 1.0 + upgradeLevel * 0.05;
        return baseStats.scaled(rarityMult * upgradeMult);
    }

    /** Build the ItemStack with all lore, enchant glows, PDC tags. */
    public ItemStack buildItemStack(Plugin plugin, int upgradeLevel, int itemXp) {
        ItemStack stack = new ItemStack(material);
        ItemMeta meta = stack.getItemMeta();

        // Display name
        String lvlSuffix = upgradeLevel > 0 ? " §7[+" + upgradeLevel + "]" : "";
        meta.setDisplayName(rarity.formatName(displayName) + lvlSuffix);

        // Lore
        List<String> lore = buildLore(upgradeLevel, itemXp);
        meta.setLore(lore);

        // Unbreakable always
        meta.setUnbreakable(true);
        meta.addItemFlags(ItemFlag.HIDE_UNBREAKABLE, ItemFlag.HIDE_ATTRIBUTES);

        // Glow for RARE+
        if (rarity.isGlowing()) {
            meta.addEnchant(org.bukkit.enchantments.Enchantment.LUCK_OF_THE_SEA, 1, true);
            meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
        }

        // PDC: stamp item identity
        NamespacedKey idKey  = new NamespacedKey(plugin, PDC_KEY_ID);
        NamespacedKey upKey  = new NamespacedKey(plugin, PDC_KEY_UPGRADE);
        NamespacedKey xpKey  = new NamespacedKey(plugin, PDC_KEY_XP);
        meta.getPersistentDataContainer().set(idKey,  PersistentDataType.STRING,  itemId);
        meta.getPersistentDataContainer().set(upKey,  PersistentDataType.INTEGER, upgradeLevel);
        meta.getPersistentDataContainer().set(xpKey,  PersistentDataType.INTEGER, itemXp);

        stack.setItemMeta(meta);
        return stack;
    }

    private List<String> buildLore(int upgradeLevel, int itemXp) {
        List<String> lore = new ArrayList<>();

        // Rarity + type header
        lore.add(rarity.getColorCode() + type.getIcon() + " " + rarity.getName() + " " + type.getDisplayName());
        lore.add("");

        // Description (supports multi-line with \n)
        if (description != null && !description.isBlank()) {
            for (String line : description.split("\n")) {
                lore.add("§7" + line);
            }
            lore.add("");
        }

        // Stats
        ItemStats eff = getEffectiveStats(upgradeLevel);
        boolean hasStats = false;
        for (ItemStat stat : ItemStat.values()) {
            if (eff.has(stat)) { lore.add("§7 " + eff.formatValue(stat, eff.get(stat))); hasStats = true; }
        }
        if (hasStats) lore.add("");

        // Abilities
        for (ItemAbility ab : abilities) {
            String cdStr = ab.getCooldownMs() > 0 ? " §8[CD: " + (ab.getCooldownMs()/1000) + "s]" : "";
            String trigStr = switch (ab.getTrigger()) {
                case PASSIVE -> "§8[Passive]";
                case RIGHT_CLICK -> "§e[Right Click]";
                case LEFT_CLICK  -> "§e[Left Click]";
                case SNEAK_RIGHT_CLICK -> "§e[Sneak + Right Click]";
                case HIT_ENTITY  -> "§e[On Hit]";
                case CONSUME     -> "§e[Consume]";
                default          -> "§e[" + ab.getTrigger().name() + "]";
            };
            lore.add("§6✦ " + ab.getDisplayName() + " " + trigStr + cdStr);
            lore.add("§7  " + ab.getDescription());
            lore.add("");
        }

        // Skill requirement
        if (skillRequired != null) {
            lore.add("§cRequires: §f" + skillRequired + " level " + skillLevelRequired);
            lore.add("");
        }

        // Evolution XP if item has XP
        if (maxUpgradeLevel > 0) {
            lore.add("§eItem XP: §f" + itemXp + " §8| §eUpgrade: §f" + upgradeLevel + "/" + maxUpgradeLevel);
        }

        // Set ID
        if (setId != null) {
            lore.add("§dSet: §f" + setId);
        }

        // Value
        lore.add("§7Value: §6" + String.format("%.0f coins", baseCoinValue));

        return lore;
    }

    // --- Builder ---
    public static Builder builder(String itemId) { return new Builder(itemId); }

    public static class Builder {
        String itemId, displayName, setId, description, skillRequired;
        ItemType type = ItemType.MATERIAL;
        ItemRarity rarity = ItemRarity.COMMON;
        Material material = Material.STONE;
        ItemStats baseStats;
        List<ItemAbility> abilities = new ArrayList<>();
        boolean isArtifact; int maxUpgradeLevel; double baseCoinValue;
        int skillLevelRequired;

        Builder(String id) { this.itemId = id; }
        public Builder name(String n)         { displayName = n; return this; }
        public Builder type(ItemType t)       { type = t; return this; }
        public Builder rarity(ItemRarity r)   { rarity = r; return this; }
        public Builder material(Material m)   { material = m; return this; }
        public Builder stats(ItemStats s)     { baseStats = s; return this; }
        public Builder ability(ItemAbility a) { abilities.add(a); return this; }
        public Builder setId(String s)        { setId = s; return this; }
        public Builder artifact()             { isArtifact = true; return this; }
        public Builder maxUpgrade(int n)      { maxUpgradeLevel = n; return this; }
        public Builder desc(String d)         { description = d; return this; }
        public Builder value(double v)        { baseCoinValue = v; return this; }
        public Builder skillReq(String s, int l){ skillRequired = s; skillLevelRequired = l; return this; }
        public SBItem build()                 { return new SBItem(this); }
    }
}
