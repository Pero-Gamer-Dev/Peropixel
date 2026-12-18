package com.peropixel.sbquests.registry;

import com.peropixel.sbquests.SBQuests;
import com.peropixel.sbquests.model.*;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * Stores all quest definitions.
 * Code-defined quests loaded on startup.
 * Admin-created quests loaded from database on startup.
 * Fully runtime-modifiable (no server restart needed for new quests).
 */
public class QuestRegistry {

    private final SBQuests plugin;
    private final Map<String,Quest> quests = new ConcurrentHashMap<>();

    public QuestRegistry(SBQuests plugin){ this.plugin=plugin; }

    public void load(){
        quests.clear();
        loadTutorial();
        loadProgression();
        loadDaily();
        loadWeekly();
        loadHidden();
        plugin.getLogger().info("QuestRegistry: " + quests.size() + " quests loaded.");
    }

    public void register(Quest q){ quests.put(q.getQuestId(),q); }
    public void remove(String id){ quests.remove(id); }
    public Optional<Quest> get(String id){ return Optional.ofNullable(quests.get(id)); }
    public Collection<Quest> getAll(){ return quests.values(); }
    public List<Quest> getByType(QuestType t){ return quests.values().stream().filter(q->q.getType()==t).collect(Collectors.toList()); }
    public List<Quest> getVisible(){ return quests.values().stream().filter(q->!q.isHidden()).collect(Collectors.toList()); }
    public int size(){ return quests.size(); }

    // ── TUTORIAL QUESTS (10) ──────────────────────────────────────────

    private void loadTutorial(){
        // 1. Welcome to Peropixel
        register(Quest.builder("welcome_peropixel")
            .name("§eWelcome to Peropixel").desc("Complete the initial tutorial introduction.")
            .type(QuestType.TUTORIAL).difficulty(1)
            .obj(Obj.openGui("QUESTS"))
            .reward(QuestReward.coins(100))
            .chain("woodcutter").build());

        // 2. Woodcutter
        register(Quest.builder("woodcutter")
            .name("§eWoodcutter").desc("Learn the basics of Foraging. Collect 16 Oak Logs.")
            .type(QuestType.TUTORIAL).difficulty(1)
            .req(QuestRequirement.questDone("welcome_peropixel"))
            .obj(Obj.chop(16))
            .reward(QuestReward.coins(150)).reward(QuestReward.skillXp("FORAGING",50))
            .chain("first_tools").build());

        // 3. First Tools
        register(Quest.builder("first_tools")
            .name("§eFirst Tools").desc("Craft your first wooden pickaxe.")
            .type(QuestType.TUTORIAL).difficulty(1)
            .req(QuestRequirement.questDone("woodcutter"))
            .obj(Obj.craft("wooden_pickaxe",1))
            .reward(QuestReward.coins(150))
            .chain("island_explorer").build());

        // 4. Island Explorer
        register(Quest.builder("island_explorer")
            .name("§eIsland Explorer").desc("Create and visit your first island.")
            .type(QuestType.TUTORIAL).difficulty(1)
            .req(QuestRequirement.questDone("first_tools"))
            .obj(new QuestObjective("create_island",ObjectiveType.UPGRADE_ISLAND,"CREATE",1,"Create your island",Map.of()))
            .reward(QuestReward.coins(250))
            .chain("getting_started_mining").build());

        // 5. Getting Started with Mining
        register(Quest.builder("getting_started_mining")
            .name("§eGetting Started with Mining").desc("Mine 32 Stone.")
            .type(QuestType.TUTORIAL).difficulty(1)
            .req(QuestRequirement.questDone("island_explorer"))
            .obj(Obj.mine("STONE",32))
            .reward(QuestReward.coins(200)).reward(QuestReward.skillXp("MINING",50))
            .chain("first_minion").build());

        // 6. Your First Minion
        register(Quest.builder("first_minion")
            .name("§eYour First Minion").desc("Place your first minion.")
            .type(QuestType.TUTORIAL).difficulty(1)
            .req(QuestRequirement.questDone("getting_started_mining"))
            .obj(Obj.placeMinion(1))
            .reward(QuestReward.coins(300))
            .chain("first_fortune").build());

        // 7. Your First Fortune
        register(Quest.builder("first_fortune")
            .name("§eYour First Fortune").desc("Earn 500 Coins.")
            .type(QuestType.TUTORIAL).difficulty(1)
            .req(QuestRequirement.questDone("first_minion"))
            .obj(Obj.earnCoins(500))
            .reward(QuestReward.coins(250))
            .chain("meet_collections").build());

        // 8. Meet the Collections
        register(Quest.builder("meet_collections")
            .name("§eMeet the Collections").desc("Unlock your first collection.")
            .type(QuestType.TUTORIAL).difficulty(1)
            .req(QuestRequirement.questDone("first_fortune"))
            .obj(Obj.openGui("COLLECTIONS"))
            .reward(QuestReward.coins(300)).reward(QuestReward.colXp("MINING",50))
            .chain("become_crafter").build());

        // 9. Become a Crafter
        register(Quest.builder("become_crafter")
            .name("§eBecome a Crafter").desc("Craft 5 items using SB-Crafting.")
            .type(QuestType.TUTORIAL).difficulty(1)
            .req(QuestRequirement.questDone("meet_collections"))
            .obj(Obj.craft("ANY",5))
            .reward(QuestReward.coins(400))
            .chain("skyblock_journey").build());

        // 10. Your SkyBlock Journey Begins
        register(Quest.builder("skyblock_journey")
            .name("§eYour SkyBlock Journey Begins").desc("Complete the starter tutorial progression.")
            .type(QuestType.TUTORIAL).difficulty(1)
            .req(QuestRequirement.questDone("become_crafter"))
            .obj(new QuestObjective("complete_tutorial",ObjectiveType.OPEN_GUI,"QUESTS",1,"Finish tutorial",Map.of()))
            .reward(QuestReward.coins(500)).reward(QuestReward.crateKey("COMMON"))
            .build());
    }

    // ── PROGRESSION QUESTS (15) ───────────────────────────────────────

    private void loadProgression(){
        register(Quest.builder("jungle_master")
            .name("§bJungle Master").desc("Prove your foraging mastery by crafting the Jungle Axe and chopping 200 logs.")
            .type(QuestType.PROGRESSION).difficulty(2)
            .req(QuestRequirement.questDone("explorer"))
            .obj(Obj.craft("jungle_axe",1)).obj(Obj.chop(200))
            .reward(QuestReward.coins(1500)).reward(QuestReward.skillXp("FORAGING",500))
            .reward(QuestReward.colXp("FORAGING",200))
            .chain("golden_worker").build());

        register(Quest.builder("golden_worker")
            .name("§6Golden Worker").desc("Craft the Golden Axe to increase your foraging fortune.")
            .type(QuestType.PROGRESSION).difficulty(2)
            .req(QuestRequirement.questDone("jungle_master"))
            .obj(Obj.craft("golden_axe",1))
            .reward(QuestReward.coins(2000)).reward(QuestReward.skillXp("FORAGING",800))
            .chain("deep_miner").build());

        register(Quest.builder("deep_miner")
            .name("§7Deep Miner").desc("Dig deep — mine 1000 stone blocks.")
            .type(QuestType.PROGRESSION).difficulty(2)
            .req(QuestRequirement.questDone("explorer"))
            .obj(Obj.mine("STONE",1000))
            .reward(QuestReward.coins(2000)).reward(QuestReward.skillXp("MINING",600))
            .reward(QuestReward.colXp("MINING",300))
            .chain("ore_hunter").build());

        register(Quest.builder("ore_hunter")
            .name("§7Ore Hunter").desc("Mine 200 iron ore to gather refined materials.")
            .type(QuestType.PROGRESSION).difficulty(2)
            .req(QuestRequirement.questDone("deep_miner"))
            .obj(Obj.mine("IRON_ORE",200))
            .reward(QuestReward.coins(3000)).reward(QuestReward.skillXp("MINING",1000))
            .reward(QuestReward.item("enchanted_iron_core",2))
            .chain("skilled_fighter").build());

        register(Quest.builder("skilled_fighter")
            .name("§cSkilled Fighter").desc("Prove yourself in combat by killing 100 mobs.")
            .type(QuestType.PROGRESSION).difficulty(2)
            .req(QuestRequirement.questDone("explorer"))
            .obj(Obj.kill("ANY",100))
            .reward(QuestReward.coins(2500)).reward(QuestReward.skillXp("COMBAT",800))
            .reward(QuestReward.colXp("COMBAT",200))
            .chain("fisher_beginner").build());

        register(Quest.builder("fisher_beginner")
            .name("§3Fisher Beginner").desc("Catch 50 fish from your island waters.")
            .type(QuestType.PROGRESSION).difficulty(2)
            .req(QuestRequirement.questDone("skilled_fighter"))
            .obj(Obj.fish(50))
            .reward(QuestReward.coins(1500)).reward(QuestReward.skillXp("FISHING",400))
            .reward(QuestReward.colXp("FISHING",150))
            .chain("superior_angler").build());

        register(Quest.builder("superior_angler")
            .name("§3Superior Angler").desc("Craft the Superior Rod for faster fishing.")
            .type(QuestType.PROGRESSION).difficulty(3)
            .req(QuestRequirement.questDone("fisher_beginner"))
            .req(QuestRequirement.skillLevel("FISHING",10))
            .obj(Obj.craft("superior_rod",1)).obj(Obj.fish(100))
            .reward(QuestReward.coins(4000)).reward(QuestReward.skillXp("FISHING",1000))
            .chain("storage_expert").build());

        register(Quest.builder("storage_expert")
            .name("§eStorage Expert").desc("Craft a Stack Bag to expand your inventory.")
            .type(QuestType.PROGRESSION).difficulty(2)
            .req(QuestRequirement.questDone("explorer"))
            .obj(Obj.craft("stack_bag_small",1))
            .reward(QuestReward.coins(2000)).reward(QuestReward.item("stack_bag_medium",1))
            .chain("growth_specialist").build());

        register(Quest.builder("growth_specialist")
            .name("§aGrowth Specialist").desc("Use the Growth Wand to boost crop growth.")
            .type(QuestType.PROGRESSION).difficulty(3)
            .req(QuestRequirement.questDone("basic_farmer"))
            .req(QuestRequirement.skillLevel("FARMING",10))
            .obj(Obj.craft("growth_wand",1)).obj(Obj.harvest(500))
            .reward(QuestReward.coins(5000)).reward(QuestReward.skillXp("FARMING",2000))
            .reward(QuestReward.colXp("FARMING",500))
            .chain("advanced_crafter").build());

        register(Quest.builder("advanced_crafter")
            .name("§bAdvanced Crafter").desc("Craft 20 items to master the crafting system.")
            .type(QuestType.PROGRESSION).difficulty(2)
            .req(QuestRequirement.questDone("simple_crafter"))
            .obj(Obj.craft("ANY",20))
            .reward(QuestReward.coins(3000)).reward(QuestReward.recipe("sbitem_crystal_pickaxe"))
            .chain("energy_builder").build());

        register(Quest.builder("energy_builder")
            .name("§eEnergy Builder").desc("Craft an Energy Orb to power your minions.")
            .type(QuestType.PROGRESSION).difficulty(3)
            .req(QuestRequirement.questDone("advanced_crafter"))
            .req(QuestRequirement.questDone("first_minion"))
            .obj(Obj.craft("energy_orb",1))
            .reward(QuestReward.coins(5000)).reward(QuestReward.skillXp("MINING",500))
            .reward(QuestReward.colXp("ARTIFACT",300))
            .chain("artifact_finder").build());

        register(Quest.builder("artifact_finder")
            .name("§5Artifact Finder").desc("Obtain a Lucky Charm from the crafting system.")
            .type(QuestType.PROGRESSION).difficulty(3)
            .req(QuestRequirement.questDone("energy_builder"))
            .obj(Obj.craft("lucky_charm",1))
            .reward(QuestReward.coins(6000)).reward(QuestReward.colXp("ARTIFACT",500))
            .chain("armor_smith").build());

        register(Quest.builder("armor_smith")
            .name("§7Armor Smith").desc("Craft a complete armor set to protect yourself.")
            .type(QuestType.PROGRESSION).difficulty(3)
            .req(QuestRequirement.questDone("skilled_fighter"))
            .obj(Obj.craft("miner_helmet",1)).obj(Obj.craft("miner_chestplate",1))
            .obj(Obj.craft("miner_leggings",1)).obj(Obj.craft("miner_boots",1))
            .reward(QuestReward.coins(7000)).reward(QuestReward.skillXp("COMBAT",1000))
            .reward(QuestReward.colXp("ARMOR",500))
            .chain("flame_warrior").build());

        register(Quest.builder("flame_warrior")
            .name("§6Flame Warrior").desc("Forge the Ember Sword and prove your fiery might.")
            .type(QuestType.PROGRESSION).difficulty(3)
            .req(QuestRequirement.questDone("armor_smith"))
            .req(QuestRequirement.skillLevel("COMBAT",10))
            .obj(Obj.craft("ember_sword",1)).obj(Obj.kill("ANY",200))
            .reward(QuestReward.coins(10000)).reward(QuestReward.skillXp("COMBAT",2000))
            .reward(QuestReward.colXp("COMBAT",1000))
            .chain("shadow_path").build());

        register(Quest.builder("shadow_path")
            .name("§8Shadow Path").desc("Craft the Shadow Dagger and strike from the darkness.")
            .type(QuestType.PROGRESSION).difficulty(4)
            .req(QuestRequirement.questDone("flame_warrior"))
            .req(QuestRequirement.skillLevel("COMBAT",15))
            .obj(Obj.craft("shadow_dagger",1)).obj(Obj.kill("ANY",500))
            .reward(QuestReward.coins(15000)).reward(QuestReward.skillXp("COMBAT",5000))
            .reward(QuestReward.item("void_crystal",2)).reward(QuestReward.colXp("COMBAT",2000))
            .reward(QuestReward.crateKey("RARE")).build());
    }

    // ── DAILY QUESTS (10) ─────────────────────────────────────────────

    private void loadDaily(){
        register(Quest.builder("daily_miner")
            .name("§aDailyMiner").desc("Mine 500 stone today.")
            .type(QuestType.DAILY).difficulty(1).repeatable().cooldown(86_400_000L)
            .obj(Obj.mine("STONE",500))
            .reward(QuestReward.coins(1000)).reward(QuestReward.skillXp("MINING",300))
            .reward(QuestReward.colXp("MINING",100)).build());

        register(Quest.builder("daily_hunter")
            .name("§aDaily Hunter").desc("Kill 50 hostile mobs today.")
            .type(QuestType.DAILY).difficulty(1).repeatable().cooldown(86_400_000L)
            .obj(Obj.kill("ANY",50))
            .reward(QuestReward.coins(1000)).reward(QuestReward.skillXp("COMBAT",300))
            .reward(QuestReward.colXp("COMBAT",100)).build());

        register(Quest.builder("daily_farmer")
            .name("§aDaily Farmer").desc("Harvest 500 crops today.")
            .type(QuestType.DAILY).difficulty(1).repeatable().cooldown(86_400_000L)
            .obj(Obj.harvest(500))
            .reward(QuestReward.coins(1000)).reward(QuestReward.skillXp("FARMING",300))
            .reward(QuestReward.colXp("FARMING",100)).build());

        register(Quest.builder("daily_fisher")
            .name("§aDaily Fisher").desc("Catch 30 fish today.")
            .type(QuestType.DAILY).difficulty(1).repeatable().cooldown(86_400_000L)
            .obj(Obj.fish(30))
            .reward(QuestReward.coins(1000)).reward(QuestReward.skillXp("FISHING",300))
            .reward(QuestReward.colXp("FISHING",100)).build());

        register(Quest.builder("daily_crafter")
            .name("§aDaily Crafter").desc("Craft 10 items today.")
            .type(QuestType.DAILY).difficulty(1).repeatable().cooldown(86_400_000L)
            .obj(Obj.craft("ANY",10))
            .reward(QuestReward.coins(1200)).reward(QuestReward.colXp("UTILITY",150)).build());

        register(Quest.builder("daily_earner")
            .name("§aDaily Earner").desc("Earn 2000 coins today.")
            .type(QuestType.DAILY).difficulty(1).repeatable().cooldown(86_400_000L)
            .obj(Obj.earnCoins(2000))
            .reward(QuestReward.coins(500)).reward(QuestReward.reputation(5)).build());

        register(Quest.builder("daily_collector")
            .name("§aDaily Collector").desc("Gain 500 collection XP in any category today.")
            .type(QuestType.DAILY).difficulty(1).repeatable().cooldown(86_400_000L)
            .obj(new QuestObjective("any_col_xp",ObjectiveType.REACH_COLLECTION_TIER,"ANY_XP",500,"Gain 500 Collection XP",Map.of()))
            .reward(QuestReward.coins(1500)).reward(QuestReward.crateKey("COMMON")).build());

        register(Quest.builder("daily_forager")
            .name("§aDaily Forager").desc("Chop 200 logs today.")
            .type(QuestType.DAILY).difficulty(1).repeatable().cooldown(86_400_000L)
            .obj(Obj.chop(200))
            .reward(QuestReward.coins(1000)).reward(QuestReward.skillXp("FORAGING",300))
            .reward(QuestReward.colXp("FORAGING",100)).build());

        register(Quest.builder("daily_worker")
            .name("§aDaily Worker").desc("Collect output from your minions 10 times.")
            .type(QuestType.DAILY).difficulty(1).repeatable().cooldown(86_400_000L)
            .obj(Obj.useMinion(10))
            .reward(QuestReward.coins(1200)).reward(QuestReward.colXp("UTILITY",200)).build());

        register(Quest.builder("daily_trader")
            .name("§aDaily Trader").desc("Sell 10 items on the Auction House today.")
            .type(QuestType.DAILY).difficulty(1).repeatable().cooldown(86_400_000L)
            .obj(Obj.sell(10))
            .reward(QuestReward.coins(2000)).reward(QuestReward.reputation(10)).build());
    }

    // ── WEEKLY QUESTS ─────────────────────────────────────────────────

    private void loadWeekly(){
        register(Quest.builder("weekly_warrior")
            .name("§6Weekly Warrior").desc("Kill 500 mobs this week.")
            .type(QuestType.WEEKLY).difficulty(3).repeatable().cooldown(604_800_000L)
            .obj(Obj.kill("ANY",500))
            .reward(QuestReward.coins(10000)).reward(QuestReward.skillXp("COMBAT",3000))
            .reward(QuestReward.crateKey("RARE")).build());

        register(Quest.builder("weekly_miner")
            .name("§6Weekly Miner").desc("Mine 5000 blocks this week.")
            .type(QuestType.WEEKLY).difficulty(3).repeatable().cooldown(604_800_000L)
            .obj(Obj.mine("ANY",5000))
            .reward(QuestReward.coins(10000)).reward(QuestReward.skillXp("MINING",3000))
            .reward(QuestReward.crateKey("RARE")).build());

        register(Quest.builder("weekly_enchanter")
            .name("§6Weekly Enchanter").desc("Enchant 10 items this week.")
            .type(QuestType.WEEKLY).difficulty(3).repeatable().cooldown(604_800_000L)
            .obj(Obj.enchant(10))
            .reward(QuestReward.coins(15000)).reward(QuestReward.item("void_crystal",3))
            .reward(QuestReward.crateKey("EPIC")).build());

        register(Quest.builder("weekly_tycoon")
            .name("§6Weekly Tycoon").desc("Earn 20,000 coins this week.")
            .type(QuestType.WEEKLY).difficulty(3).repeatable().cooldown(604_800_000L)
            .obj(Obj.earnCoins(20000))
            .reward(QuestReward.coins(5000)).reward(QuestReward.reputation(50))
            .reward(QuestReward.crateKey("EPIC")).build());

        register(Quest.builder("weekly_farmer")
            .name("§6Weekly Farmer").desc("Harvest 3000 crops this week.")
            .type(QuestType.WEEKLY).difficulty(3).repeatable().cooldown(604_800_000L)
            .obj(Obj.harvest(3000))
            .reward(QuestReward.coins(8000)).reward(QuestReward.skillXp("FARMING",5000))
            .reward(QuestReward.item("bio_growth_essence",2)).build());
    }

    // ── HIDDEN QUESTS (7) ─────────────────────────────────────────────

    private void loadHidden(){
        register(Quest.builder("hidden_enchant_master")
            .name("§5??? Enchant Master").desc("Craft a rare enchanted item — only the worthy discover this.")
            .type(QuestType.HIDDEN).difficulty(4).hidden()
            .obj(Obj.craft("enchanted_ember_blade",1))
            .reward(QuestReward.coins(20000)).reward(QuestReward.item("void_crystal",5))
            .reward(QuestReward.crateKey("LEGENDARY")).reward(QuestReward.reputation(100)).build());

        register(Quest.builder("hidden_secret_smith")
            .name("§5Secret Smith").desc("Discover the art of enchanted materials.")
            .type(QuestType.HIDDEN).difficulty(3).hidden()
            .obj(Obj.craft("enchanted_iron_core",5))
            .reward(QuestReward.coins(10000)).reward(QuestReward.item("compressed_iron_plate",3))
            .reward(QuestReward.crateKey("EPIC")).build());

        register(Quest.builder("hidden_ancient_power")
            .name("§5Ancient Power").desc("Obtain an Ancient Relic from the depths of the Arcane Forge.")
            .type(QuestType.HIDDEN).difficulty(5).hidden()
            .req(QuestRequirement.skillLevel("MINING",30))
            .req(QuestRequirement.collectionTier("MAGIC",3))
            .obj(Obj.craft("ancient_relic",1))
            .reward(QuestReward.coins(50000)).reward(QuestReward.item("infinity_dust",1))
            .reward(QuestReward.crateKey("LEGENDARY")).reward(QuestReward.reputation(250)).build());

        register(Quest.builder("hidden_forbidden_knowledge")
            .name("§5Forbidden Knowledge").desc("Brew the legendary God Potion. Knowledge comes at a price.")
            .type(QuestType.HIDDEN).difficulty(5).hidden()
            .req(QuestRequirement.skillLevel("COMBAT",40))
            .req(QuestRequirement.collectionTier("MAGIC",4))
            .obj(Obj.craft("god_potion",1))
            .reward(QuestReward.coins(75000)).reward(QuestReward.item("reality_shard",2))
            .reward(QuestReward.crateKey("LEGENDARY")).reward(QuestReward.reputation(500)).build());

        register(Quest.builder("hidden_shadow_discovery")
            .name("§5Shadow Discovery").desc("Forge a void item from the darkness itself.")
            .type(QuestType.HIDDEN).difficulty(4).hidden()
            .req(QuestRequirement.collectionTier("MAGIC",3))
            .obj(Obj.craft("void_infused_blade",1))
            .reward(QuestReward.coins(30000)).reward(QuestReward.item("void_crystal",8))
            .reward(QuestReward.crateKey("EPIC")).build());

        register(Quest.builder("hidden_time_breaker")
            .name("§5Time Breaker").desc("Harness the power of time itself.")
            .type(QuestType.HIDDEN).difficulty(5).hidden()
            .req(QuestRequirement.collectionTier("SPECIAL",3))
            .obj(Obj.craft("time_fragment",3))
            .reward(QuestReward.coins(40000)).reward(QuestReward.item("timebreaker_blade",1))
            .reward(QuestReward.crateKey("LEGENDARY")).build());

        register(Quest.builder("hidden_reality_shift")
            .name("§5Reality Shift").desc("Obtain a Reality Shard and bend the laws of existence.")
            .type(QuestType.HIDDEN).difficulty(5).hidden()
            .req(QuestRequirement.skillLevel("COMBAT",42))
            .req(QuestRequirement.collectionTier("SPECIAL",4))
            .obj(Obj.craft("reality_shard",1))
            .reward(QuestReward.coins(100000)).reward(QuestReward.item("reality_splitter",1))
            .reward(QuestReward.crateKey("LEGENDARY")).reward(QuestReward.reputation(1000)).build());
    }
}
