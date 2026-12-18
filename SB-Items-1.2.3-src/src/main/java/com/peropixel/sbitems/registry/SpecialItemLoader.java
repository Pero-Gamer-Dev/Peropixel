package com.peropixel.sbitems.registry;

import com.peropixel.sbitems.model.ItemRarity;
import com.peropixel.sbitems.model.ItemStats;
import com.peropixel.sbitems.model.ItemType;
import com.peropixel.sbitems.model.SBItem;
import org.bukkit.Material;

/**
 * Special event / award items. Not obtainable through normal gameplay.
 * Admins give them with /item give <id> [player].
 * Players can hold, trade, and display them.
 */
public final class SpecialItemLoader {

    private SpecialItemLoader() {}

    public static void load(ItemRegistry reg) {
        // 1. Code Breaker
        reg.register(special("code_breaker", "Code Breaker", Material.RECOVERY_COMPASS, ItemRarity.MYTHIC,
            "This item was given to an individual who\n" +
            "discovered a critical flaw in the server\n" +
            "and chose to protect the realm instead of\n" +
            "exploiting it."));

        // 2. Withered Rose of Love
        reg.register(special("withered_rose_of_love", "Withered Rose of Love", Material.WITHER_ROSE, ItemRarity.LEGENDARY,
            "A small token of gratitude for the brave\n" +
            "souls who helped test the realm and make\n" +
            "it better for everyone. ❤"));

        // 3. Mastermind's Blueprint
        reg.register(special("masterminds_blueprint", "Mastermind's Blueprint", Material.WRITABLE_BOOK, ItemRarity.LEGENDARY,
            "Awarded to a player who pitched a\n" +
            "new gamemode idea that the team\n" +
            "loved."));

        // 4. No Life
        reg.register(special("no_life", "No Life", Material.NETHER_STAR, ItemRarity.MYTHIC,
            "Given to the player who practically\n" +
            "lives on this server 24/7. Seasons\n" +
            "change and updates roll out, yet this\n" +
            "legend never leaves the realm.\n" +
            "\n§6§lONE OF A KIND"));

        // 5. Stone Lift
        reg.register(special("stone_lift", "Stone Lift", Material.STONE, ItemRarity.EPIC,
            "Manual Operation"));

        // 6. The Victor's Star
        reg.register(special("victors_star", "The Victor's Star", Material.GOLDEN_APPLE, ItemRarity.LEGENDARY,
            "Awarded to the champion who\n" +
            "stood above the rest and claimed victory\n" +
            "in an official server event. Well played!\n" +
            "\n§d§lSPECIAL"));

        // 7. Minigame Menace
        reg.register(special("minigame_menace", "Minigame Menace", Material.FIREWORK_ROCKET, ItemRarity.MYTHIC,
            "Fast rounds, wild plays, and zero\n" +
            "mercy. Nobody is safe when this\n" +
            "player joins a minigame lobby.\n" +
            "\n§6§lONE OF A KIND"));

        // 8. The Benefactor
        reg.register(special("the_benefactor", "The Benefactor", Material.EMERALD, ItemRarity.LEGENDARY,
            "Greatness isn't measured alone—it's\n" +
            "shared. Thank you for spreading\n" +
            "ranks across the server!"));
    }

    private static SBItem special(String id, String name, Material mat, ItemRarity rarity, String lore) {
        return SBItem.builder(id)
            .name(name)
            .type(ItemType.SPECIAL)
            .rarity(rarity)
            .material(mat)
            .stats(ItemStats.builder().build())
            .desc(lore)
            .value(0)
            .maxUpgrade(0)
            .build();
    }
}
