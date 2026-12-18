package com.peropixel.sbislands.model;

/**
 * Types of dynamic events that can randomly fire on an island.
 *
 * <p>Each event type defines:</p>
 * <ul>
 *   <li>{@link #getWeightBase()} – base probability weight used by the
 *       event scheduler (lower = rarer).</li>
 *   <li>{@link #getDurationSeconds()} – how long the event remains active
 *       after it starts.</li>
 *   <li>{@link #getDisplayName()} / {@link #getDescription()} – text shown
 *       to island members.</li>
 * </ul>
 *
 * <p>The {@code IslandEventManager} applies trait/skill modifiers before
 * rolling, so islands with {@code AGGRESSIVE_MOBS} see MOB_INVASION more
 * often, and islands with {@code FARMING_BOOST} see GROWTH_BOOST more
 * often.</p>
 */
public enum IslandEventType {

    METEOR_DROP(
            "☄ Meteor Drop",
            "A meteor crashes on your island, scattering valuable ore and " +
                    "leaving a temporary bonus-mining zone!",
            15,  // weight
            300  // 5 minutes
    ),
    MOB_INVASION(
            "⚔ Mob Invasion",
            "A wave of hostile mobs is storming your island — defend it " +
                    "for bonus combat XP and rare loot drops!",
            20,
            180  // 3 minutes
    ),
    TREASURE_EVENT(
            "💎 Treasure Event",
            "A buried treasure chest has appeared somewhere on your island — " +
                    "find it before time runs out!",
            10,  // rarest
            240  // 4 minutes
    ),
    GROWTH_BOOST(
            "🌱 Growth Boost",
            "An enchanted rain shower is blessing your island — crops grow " +
                    "at 3× speed for a limited time!",
            25,  // most common
            120  // 2 minutes
    );

    private final String displayName;
    private final String description;
    private final int weightBase;
    private final int durationSeconds;

    IslandEventType(String displayName, String description, int weightBase, int durationSeconds) {
        this.displayName = displayName;
        this.description = description;
        this.weightBase = weightBase;
        this.durationSeconds = durationSeconds;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getDescription() {
        return description;
    }

    /** Base weight for random selection — higher = more frequent. */
    public int getWeightBase() {
        return weightBase;
    }

    /** How long this event runs on an island, in seconds. */
    public int getDurationSeconds() {
        return durationSeconds;
    }
}
