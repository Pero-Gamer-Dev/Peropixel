package com.peropixel.sbsentinel.gui;

import com.peropixel.sbsentinel.SBSentinel;
import com.peropixel.sbsentinel.detection.DetectionCheck;
import com.peropixel.sbsentinel.evidence.EvidenceRecord;
import com.peropixel.sbsentinel.player.PlayerState;
import com.peropixel.sbsentinel.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class SentinelMenu implements InventoryHolder {
    public static final String PANEL = "sentinel_panel";
    public static final String INSPECT = "sentinel_inspect";

    private final String id;
    private Inventory inventory;

    public SentinelMenu(String id) { this.id = id; }
    public String id() { return id; }
    public void setInventory(Inventory inventory) { this.inventory = inventory; }
    @Override public Inventory getInventory() { return inventory; }

    public static void openPanel(SBSentinel plugin, Player player) {
        SentinelMenu holder = new SentinelMenu(PANEL);
        Inventory inv = Bukkit.createInventory(holder, 27, Text.component("&8SB-SENTINEL"));
        holder.setInventory(inv);
        inv.setItem(10, named(Material.REDSTONE_BLOCK, "&cCritical / High", "&7Recent staff alerts"));
        inv.setItem(12, named(Material.PLAYER_HEAD, "&ePlayer Inspection", "&7Use /sentinel inspect <player>"));
        inv.setItem(14, named(Material.COMPASS, "&bChecks", "&7" + plugin.checks().all().size() + " registered"));
        inv.setItem(16, named(Material.BOOK, "&aSafe Mode",
            plugin.getConfig().getBoolean("safe-mode", true) ? "&aON" : "&cOFF"));
        player.openInventory(inv);
    }

    public static void openInspect(SBSentinel plugin, Player viewer, UUID targetId, String name) {
        SentinelMenu holder = new SentinelMenu(INSPECT);
        Inventory inv = Bukkit.createInventory(holder, 27, Text.component("&8Inspect " + name));
        holder.setInventory(inv);
        PlayerState state = plugin.players().get(targetId);
        List<String> lore = new ArrayList<>();
        if (state == null) lore.add("&7Offline / no live state");
        else {
            lore.add("&7VL: &f" + state.violationLevel());
            lore.add("&7Confidence: &f" + state.confidence());
            lore.add("&7Zone: &f" + (state.zone().isBlank() ? "-" : state.zone()));
            lore.add("&7Ping: &f" + state.ping() + "  TPS: " + String.format("%.1f", state.tps()));
            lore.add("&7Recent: &f" + String.join(", ", state.recentDetections()));
        }
        inv.setItem(11, named(Material.PAPER, "&eProfile", lore.toArray(String[]::new)));
        List<EvidenceRecord> ev = plugin.evidence().of(targetId);
        inv.setItem(13, named(Material.WRITABLE_BOOK, "&bEvidence", "&7" + ev.size() + " records"));
        inv.setItem(15, named(Material.PACKED_ICE, "&bFreeze via SB-Admins", "&7Delegated moderation"));
        viewer.openInventory(inv);
    }

    static ItemStack named(Material mat, String name, String... lore) {
        ItemStack stack = new ItemStack(mat);
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.displayName(Text.component(name));
            List<net.kyori.adventure.text.Component> lines = new ArrayList<>();
            for (String l : lore) lines.add(Text.component(l));
            meta.lore(lines);
            stack.setItemMeta(meta);
        }
        return stack;
    }
}
