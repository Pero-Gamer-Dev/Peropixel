package com.peropixel.sbitems.engine;

import com.peropixel.sbitems.SBItems;
import com.peropixel.sbitems.model.*;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

import java.util.*;

/**
 * Handles all tool ability executions:
 * tree felling, seismic blast, AoE harvest, growth burst, backpacks, etc.
 * Called by AbilityEngine and ItemListener (BLOCK_BREAK events).
 */
public class ToolEngine {

    private final SBItems plugin;
    private final Random random = new Random();
    // player → currently open backpack item UUID
    private final Map<UUID, UUID> openBackpackUid = new HashMap<>();

    public ToolEngine(SBItems plugin) { this.plugin = plugin; }

    public boolean isBackpackInventory(Inventory inv) {
        if (inv == null) return false;
        String title = inv.getViewers().isEmpty() ? "" : "";
        return inv.getHolder() instanceof BackpackHolder;
    }

    public UUID getOpenBackpackUid(UUID playerId) {
        return openBackpackUid.get(playerId);
    }

    public void clearOpenBackpack(UUID playerId) {
        openBackpackUid.remove(playerId);
    }

    /** Marker holder so we can identify backpack GUIs reliably. */
    public static final class BackpackHolder implements org.bukkit.inventory.InventoryHolder {
        private final UUID backpackUid;
        private final int slots;
        private Inventory inventory;
        public BackpackHolder(UUID backpackUid, int slots) {
            this.backpackUid = backpackUid;
            this.slots = slots;
        }
        public UUID getBackpackUid() { return backpackUid; }
        public int getSlots() { return slots; }
        @Override public Inventory getInventory() { return inventory; }
        public void setInventory(Inventory inventory) { this.inventory = inventory; }
    }

    // ------------------------------------------------------------------
    // FORAGING
    // ------------------------------------------------------------------

    public void fellTree(Player player, ItemAbility ab) {
        Block target = player.getTargetBlockExact(5);
        if (target == null || !isLog(target.getType())) {
            player.sendMessage("§c✦ Tree Topple: No tree in range."); return;
        }
        int range = (int)ab.getParam("range");
        Set<Block> logs = new HashSet<>();
        findLogs(target, logs, range);
        for (Block log : logs) {
            log.getDrops(player.getInventory().getItemInMainHand()).forEach(drop ->
                player.getWorld().dropItemNaturally(log.getLocation(), drop));
            log.setType(Material.AIR);
        }
        player.sendMessage("§2✦ Tree Topple! Felled §a" + logs.size() + "§2 logs!");
        player.getWorld().playSound(player.getLocation(), Sound.BLOCK_WOOD_BREAK, 1.5f, 0.8f);
        // Grant foraging XP
        grantXp(player, "FORAGING", logs.size() * 3);
    }

    public void titanSweep(Player player, ItemAbility ab) {
        int range = (int)ab.getParam("range");
        int count = 0;
        for (Block b : getNearbyBlocks(player.getLocation(), range)) {
            if (isLog(b.getType())) {
                b.getDrops(player.getInventory().getItemInMainHand()).forEach(drop ->
                    player.getWorld().dropItemNaturally(b.getLocation(), drop));
                b.setType(Material.AIR); count++;
            }
        }
        player.sendMessage("§a✦ Titan Sweep! Cleared §f" + count + "§a logs in §f" + range + "§a block radius!");
        player.getWorld().playSound(player.getLocation(), Sound.ENTITY_IRON_GOLEM_ATTACK, 1.5f, 0.5f);
        grantXp(player, "FORAGING", count * 5);
    }

    // ------------------------------------------------------------------
    // MINING
    // ------------------------------------------------------------------

    public void seismicBlast(Player player, ItemAbility ab) {
        Block center = player.getTargetBlockExact(6);
        if (center == null) { player.sendMessage("§c✦ No target block."); return; }
        int count = 0;
        for (int x = -1; x <= 1; x++) for (int y = -1; y <= 1; y++) for (int z = -1; z <= 1; z++) {
            Block b = center.getRelative(x, y, z);
            if (b.getType() == Material.AIR || b.getType() == Material.BEDROCK) continue;
            b.getDrops(player.getInventory().getItemInMainHand()).forEach(d -> player.getWorld().dropItemNaturally(b.getLocation(), d));
            b.setType(Material.AIR); count++;
        }
        center.getWorld().spawnParticle(Particle.EXPLOSION_EMITTER, center.getLocation(), 1);
        center.getWorld().playSound(center.getLocation(), Sound.ENTITY_GENERIC_EXPLODE, 1.0f, 1.2f);
        player.sendMessage("§8✦ Seismic Blast! Mined §f" + count + "§8 blocks!");
        grantXp(player, "MINING", count * 2);
    }

    public void handleBlockBreak(Player player, Block block, ItemStack tool) {
        Optional<SBItem> def = plugin.getItemRegistry().fromItemStack(tool);
        if (def.isEmpty()) return;
        SBItem item = def.get();
        ItemStats stats = plugin.getStatEngine().getCachedStats(player);

        for (ItemAbility ab : item.getAbilities()) {
            if (ab.getTrigger() != AbilityTrigger.BLOCK_BREAK) continue;
            switch (ab.getAbilityId()) {
                case "crystal_luck" -> {
                    if (random.nextDouble() < ab.getParam("double_chance"))
                        block.getDrops(tool).forEach(d -> player.getWorld().dropItemNaturally(block.getLocation(), d));
                }
                case "cave_mastery" -> grantXp(player, "MINING", block.getLocation().getY() < 0 ? 4 : 2);
                case "golden_log"   -> {
                    if (isLog(block.getType()) && random.nextDouble() < ab.getParam("double_chance"))
                        block.getDrops(tool).forEach(d -> player.getWorld().dropItemNaturally(block.getLocation(), d));
                }
                case "aoe_harvest"  -> aoeHarvest(player, block, (int)ab.getParam("radius"));
                case "mutation_seed"-> {
                    if (random.nextDouble() < ab.getParam("mutate_chance"))
                        player.getWorld().dropItemNaturally(block.getLocation(), new ItemStack(Material.NETHER_WART, 2)); // mutated crop placeholder
                }
                case "auto_replant" -> autoReplant(player, block);
                case "void_pull"    -> {
                    if (isOre(block.getType()) && random.nextDouble() < ab.getParam("rare_chance"))
                        player.getWorld().dropItemNaturally(block.getLocation(), rareVoidDrop());
                }
                default -> {}
            }
        }

        // Mining XP
        if (item.getType() == ItemType.TOOL) {
            int xp = isMiningBlock(block.getType()) ? 4 : 1;
            grantXp(player, "MINING", xp);
            plugin.getItemManager().addItemXp(player, tool, 1);
        }
    }

    // ------------------------------------------------------------------
    // FARMING
    // ------------------------------------------------------------------

    private void aoeHarvest(Player player, Block origin, int radius) {
        for (int x = -radius; x <= radius; x++) for (int z = -radius; z <= radius; z++) {
            Block b = origin.getRelative(x, 0, z);
            if (!isMatureCrop(b)) continue;
            b.getDrops(player.getInventory().getItemInMainHand()).forEach(d -> player.getWorld().dropItemNaturally(b.getLocation(), d));
            b.setType(Material.AIR);
        }
        grantXp(player, "FARMING", 3);
    }

    private void autoReplant(Player player, Block block) {
        Material crop = block.getType();
        Material seed = seedFor(crop);
        if (seed == null) return;
        if (player.getInventory().containsAtLeast(new ItemStack(seed), 1)) {
            player.getInventory().removeItem(new ItemStack(seed, 1));
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                if (block.getRelative(0,-1,0).getType().isSolid()) block.setType(crop);
            }, 2L);
        }
    }

    public void growthBurst(Player player, ItemAbility ab) {
        int radius = (int)ab.getParam("radius");
        int count = 0;
        for (int x = -radius; x <= radius; x++) for (int z = -radius; z <= radius; z++) {
            Block b = player.getLocation().getBlock().getRelative(x, 0, z);
            if (b.getBlockData() instanceof org.bukkit.block.data.Ageable age && age.getAge() < age.getMaximumAge()) {
                age.setAge(Math.min(age.getAge() + 1, age.getMaximumAge())); b.setBlockData(age); count++;
            }
        }
        player.sendMessage("§2✦ Growth Burst! Advanced §a" + count + "§2 crops!");
        player.getWorld().spawnParticle(Particle.HAPPY_VILLAGER, player.getLocation().add(0,1,0), 30, 2, 1, 2, 0);
        grantXp(player, "FARMING", count);
    }

    // ------------------------------------------------------------------
    // BACKPACKS
    // ------------------------------------------------------------------

    public void openBackpack(Player player, ItemAbility ab, ItemStack sourceStack) {
        int slots = (int) ab.getParam("slots");
        if (slots <= 0) slots = 27;
        // Bukkit chest inventories must be a multiple of 9 between 9 and 54
        slots = Math.max(9, Math.min(54, ((slots + 8) / 9) * 9));

        UUID backpackUid = ensureBackpackUid(sourceStack);
        ItemStack[] stored = readBackpackContents(sourceStack, slots);

        BackpackHolder holder = new BackpackHolder(backpackUid, slots);
        Inventory inv = Bukkit.createInventory(holder, slots, "§5✦ Backpack §7(" + slots + " slots)");
        holder.setInventory(inv);
        inv.setContents(stored);
        openBackpackUid.put(player.getUniqueId(), backpackUid);
        player.openInventory(inv);
    }

    public void saveOpenBackpack(Player player, Inventory inv) {
        if (!(inv.getHolder() instanceof BackpackHolder holder)) return;
        UUID backpackUid = holder.getBackpackUid();
        ItemStack[] contents = inv.getContents();
        // Write back onto the matching backpack item in the player's inventory
        ItemStack target = findBackpackItem(player, backpackUid);
        if (target == null) {
            // Fallback: item in main hand if it is any backpack
            ItemStack hand = player.getInventory().getItemInMainHand();
            if (isBackpackItem(hand)) target = hand;
        }
        if (target != null) {
            writeBackpackContents(target, contents);
        }
        openBackpackUid.remove(player.getUniqueId());
    }

    public boolean isBackpackItem(ItemStack stack) {
        if (stack == null || !stack.hasItemMeta()) return false;
        Optional<SBItem> def = plugin.getItemRegistry().fromItemStack(stack);
        if (def.isEmpty()) return false;
        return def.get().getAbilities().stream()
                .anyMatch(ab -> ab.getAbilityId() != null && ab.getAbilityId().startsWith("backpack_"));
    }

    public UUID ensureBackpackUid(ItemStack stack) {
        ItemMeta meta = stack.getItemMeta();
        NamespacedKey key = new NamespacedKey(plugin, SBItem.PDC_KEY_BP_UID);
        String existing = meta.getPersistentDataContainer().get(key, PersistentDataType.STRING);
        if (existing != null && !existing.isBlank()) {
            try { return UUID.fromString(existing); } catch (IllegalArgumentException ignored) {}
        }
        UUID uid = UUID.randomUUID();
        meta.getPersistentDataContainer().set(key, PersistentDataType.STRING, uid.toString());
        stack.setItemMeta(meta);
        return uid;
    }

    public ItemStack findBackpackItem(Player player, UUID backpackUid) {
        if (backpackUid == null) return null;
        NamespacedKey key = new NamespacedKey(plugin, SBItem.PDC_KEY_BP_UID);
        for (ItemStack stack : player.getInventory().getContents()) {
            if (stack == null || !stack.hasItemMeta()) continue;
            String raw = stack.getItemMeta().getPersistentDataContainer().get(key, PersistentDataType.STRING);
            if (backpackUid.toString().equals(raw)) return stack;
        }
        return null;
    }

    public ItemStack[] readBackpackContents(ItemStack stack, int slots) {
        ItemStack[] empty = new ItemStack[slots];
        if (stack == null || !stack.hasItemMeta()) return empty;
        NamespacedKey key = new NamespacedKey(plugin, SBItem.PDC_KEY_BP_DATA);
        byte[] raw = stack.getItemMeta().getPersistentDataContainer().get(key, PersistentDataType.BYTE_ARRAY);
        if (raw == null || raw.length == 0) return empty;
        try {
            ItemStack[] stored = ItemStack.deserializeItemsFromBytes(raw);
            ItemStack[] out = new ItemStack[slots];
            System.arraycopy(stored, 0, out, 0, Math.min(stored.length, slots));
            return out;
        } catch (Exception ex) {
            plugin.getLogger().warning("Failed to read backpack contents: " + ex.getMessage());
            return empty;
        }
    }

    public void writeBackpackContents(ItemStack stack, ItemStack[] contents) {
        if (stack == null || !stack.hasItemMeta()) return;
        ItemMeta meta = stack.getItemMeta();
        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        NamespacedKey key = new NamespacedKey(plugin, SBItem.PDC_KEY_BP_DATA);
        try {
            // Never persist a backpack inside itself
            ItemStack[] sanitized = new ItemStack[contents.length];
            for (int i = 0; i < contents.length; i++) {
                ItemStack it = contents[i];
                if (it != null && isBackpackItem(it)) continue;
                sanitized[i] = it;
            }
            pdc.set(key, PersistentDataType.BYTE_ARRAY, ItemStack.serializeItemsAsBytes(Arrays.asList(sanitized)));
            stack.setItemMeta(meta);
        } catch (Exception ex) {
            plugin.getLogger().warning("Failed to write backpack contents: " + ex.getMessage());
        }
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private void findLogs(Block b, Set<Block> found, int maxRange) {
        if (!isLog(b.getType()) || found.contains(b) || found.size() > 200) return;
        found.add(b);
        for (int dx=-1;dx<=1;dx++) for (int dy=-1;dy<=2;dy++) for (int dz=-1;dz<=1;dz++) {
            Block nb = b.getRelative(dx,dy,dz);
            if (isLog(nb.getType()) && !found.contains(nb)
                && nb.getLocation().distanceSquared(b.getLocation()) <= maxRange*maxRange)
                findLogs(nb, found, maxRange);
        }
    }

    private List<Block> getNearbyBlocks(Location center, int radius) {
        List<Block> blocks = new ArrayList<>();
        for (int x=-radius;x<=radius;x++) for (int y=-radius;y<=radius;y++) for (int z=-radius;z<=radius;z++)
            blocks.add(center.getBlock().getRelative(x,y,z));
        return blocks;
    }

    private boolean isLog(Material m) { return m.name().endsWith("_LOG") || m.name().endsWith("_WOOD"); }
    private boolean isOre(Material m) { return m.name().endsWith("_ORE"); }
    private boolean isMiningBlock(Material m) { return m.name().contains("STONE") || m.name().endsWith("_ORE") || m == Material.OBSIDIAN; }
    private boolean isMatureCrop(Block b) { return b.getBlockData() instanceof org.bukkit.block.data.Ageable a && a.getAge() == a.getMaximumAge(); }

    private Material seedFor(Material crop) {
        return switch (crop) {
            case WHEAT         -> Material.WHEAT_SEEDS;
            case CARROTS       -> Material.CARROT;
            case POTATOES      -> Material.POTATO;
            case BEETROOTS     -> Material.BEETROOT_SEEDS;
            case NETHER_WART   -> Material.NETHER_WART;
            default            -> null;
        };
    }

    private ItemStack rareVoidDrop() {
        return switch (random.nextInt(3)) {
            case 0 -> new ItemStack(Material.NETHER_STAR);
            case 1 -> plugin.getItemManager().createItem("dimensional_shard");
            default -> plugin.getItemManager().createItem("blueprint_fragment");
        };
    }

    private void grantXp(Player p, String skill, int xp) {
        try {
            var sp = (com.peropixel.sbskills.SBSkills) Bukkit.getPluginManager().getPlugin("SB-Skills");
            if (sp != null) sp.getSkillManager().grantXp(p, com.peropixel.sbskills.model.SkillCategory.valueOf(skill), xp);
        } catch (Exception ignored) {}
    }
}
