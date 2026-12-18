package com.peropixel.sbminions.model;

import org.bukkit.Material;

/**
 * Upgrade modules that can be installed in a minion's available module
 * slots. Each module enhances a specific aspect of the minion's behaviour.
 *
 * <p>A minion starts with 0 module slots. Slots are unlocked by spending
 * coins (see {@code config.yml: upgrades.module-slot-unlock-cost}). Each
 * module can only be installed once per minion.</p>
 */
public enum MinionUpgradeModule {

    SPEED_MODULE(
            "Speed Module", Material.FEATHER,
            "Reduces action interval by 15%.",
            "speed_reduction", 0.15
    ),
    LUCK_MODULE(
            "Luck Module", Material.RABBIT_FOOT,
            "Adds a 10% chance for double drops on every action.",
            "double_drop_chance", 0.10
    ),
    STORAGE_MODULE(
            "Storage Module", Material.CHEST,
            "Increases storage capacity by 15 additional item stacks.",
            "storage_bonus", 15.0
    ),
    AI_ENHANCEMENT(
            "AI Enhancement Module", Material.NETHER_STAR,
            "Doubles the adaptive learning rate — minion improves 2× faster.",
            "learning_rate_multiplier", 2.0
    ),
    AUTO_SELL_MODULE(
            "Auto-Sell Module", Material.GOLD_INGOT,
            "Automatically sells items when storage is full via SB-Economy.",
            "auto_sell", 1.0
    ),
    COMPACTOR(
            "Compactor", Material.PISTON,
            "Automatically compresses drops into block form when possible.",
            "auto_compress", 1.0
    ),
    ENERGY_CELL(
            "Energy Cell", Material.GLOWSTONE,
            "Increases maximum energy capacity by 500.",
            "energy_bonus", 500.0
    ),
    FORTUNE_MODULE(
            "Fortune Module", Material.ENCHANTED_BOOK,
            "Applies Fortune III equivalent to all block-break outputs.",
            "fortune_level", 3.0
    ),
    SHIELD_MODULE(
            "Shield Module", Material.SHIELD,
            "Combat minions take 50% less retaliatory damage from targets.",
            "damage_reduction", 0.50
    );

    private final String  displayName;
    private final Material icon;
    private final String  description;
    private final String  effectKey;
    private final double  effectValue;

    MinionUpgradeModule(String displayName, Material icon, String description,
                        String effectKey, double effectValue) {
        this.displayName  = displayName;
        this.icon         = icon;
        this.description  = description;
        this.effectKey    = effectKey;
        this.effectValue  = effectValue;
    }

    public String   getDisplayName() { return displayName; }
    public Material getIcon()        { return icon; }
    public String   getDescription() { return description; }
    public String   getEffectKey()   { return effectKey; }
    public double   getEffectValue() { return effectValue; }
}
