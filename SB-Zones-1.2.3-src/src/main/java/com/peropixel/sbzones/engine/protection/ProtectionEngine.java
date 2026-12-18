package com.peropixel.sbzones.engine.protection;

import com.peropixel.sbzones.SBZones;
import com.peropixel.sbzones.model.flag.ZoneFlag;
import com.peropixel.sbzones.model.zone.Zone;
import net.md_5.bungee.api.ChatMessageType;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.*;
import org.bukkit.block.data.Ageable;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Central decision-maker for all zone protection checks.
 *
 * Called by ZoneListener for every relevant event.
 * Returns true = action ALLOWED, false = action DENIED (listener cancels event).
 *
 * Bypass: players with the zone's bypass-permission node skip all checks.
 * Priority: when multiple zones overlap, highest-priority zone rules apply.
 * Spawn zones: always deny block-break, block-place, PvP, and mob damage.
 */
public class ProtectionEngine {

    private final SBZones plugin;

    public ProtectionEngine(SBZones plugin) { this.plugin = plugin; }

    // ------------------------------------------------------------------
    // Block break
    // ------------------------------------------------------------------

    public boolean canBreak(Player player, Location loc, org.bukkit.Material mat,
                             org.bukkit.block.data.BlockData blockData) {
        Optional<Zone> opt = plugin.getZoneRegistry().getPrimaryZone(loc);
        if (opt.isEmpty()) return true; // outside all zones → allow
        Zone zone = opt.get();

        if (hasBypass(player, zone)) return true;
        if (!zone.getFlagBool(ZoneFlag.BLOCK_BREAK)) {
            deny(player, zone); return false;
        }

        // SPAWN zone: never allow breaking regardless of flags
        if (zone.getType() == com.peropixel.sbzones.model.zone.ZoneType.SPAWN) {
            deny(player, zone); return false;
        }

        // Crop-only-mature check for farming zones
        if (zone.getFlagBool(ZoneFlag.CROP_ONLY_MATURE) && blockData instanceof Ageable age) {
            if (age.getAge() < age.getMaximumAge()) {
                deny(player, zone, "&cOnly break &fmature &ccrop s here!"); return false;
            }
        }

        // Block whitelist check
        if (!zone.canBreak(mat)) {
            deny(player, zone); return false;
        }

        // Skill / collection requirement checks
        if (!meetsSkillReq(player, zone))      { deny(player, zone, "&cSkill level requirement not met."); return false; }
        if (!meetsCollectionReq(player, zone)) { deny(player, zone, "&cCollection tier requirement not met."); return false; }

        return true;
    }

    // ------------------------------------------------------------------
    // Block place
    // ------------------------------------------------------------------

    public boolean canPlace(Player player, Location loc, org.bukkit.Material mat) {
        Optional<Zone> opt = plugin.getZoneRegistry().getPrimaryZone(loc);
        if (opt.isEmpty()) return true;
        Zone zone = opt.get();

        if (hasBypass(player, zone)) return true;

        // SPAWN zone: never allow placing
        if (zone.getType() == com.peropixel.sbzones.model.zone.ZoneType.SPAWN) {
            deny(player, zone); return false;
        }

        if (!zone.getFlagBool(ZoneFlag.BLOCK_PLACE)) { deny(player, zone); return false; }
        if (!zone.canPlace(mat)) { deny(player, zone); return false; }
        return true;
    }

    // ------------------------------------------------------------------
    // PvP
    // ------------------------------------------------------------------

    public boolean canPvP(Player attacker, Player victim) {
        Location aLoc = attacker.getLocation();
        Optional<Zone> opt = plugin.getZoneRegistry().getPrimaryZone(aLoc);

        // Check attacker's zone
        if (opt.isPresent()) {
            Zone zone = opt.get();
            if (hasBypass(attacker, zone)) return true;
            if (!zone.getFlagBool(ZoneFlag.PVP)) {
                deny(attacker, zone, "&cPvP is disabled in &f" + zone.getDisplayName() + "&c!");
                return false;
            }
        }

        // Also check victim's zone (victim's zone protects them)
        Optional<Zone> victimZone = plugin.getZoneRegistry().getPrimaryZone(victim.getLocation());
        if (victimZone.isPresent() && !victimZone.get().getFlagBool(ZoneFlag.PVP)) {
            deny(attacker, victimZone.get(), "&c" + victim.getName() + " is in a protected zone!");
            return false;
        }

        return true;
    }

    // ------------------------------------------------------------------
    // Mob damage to player
    // ------------------------------------------------------------------

    public boolean canMobDamage(Player victim, Location mobLoc) {
        Optional<Zone> opt = plugin.getZoneRegistry().getPrimaryZone(victim.getLocation());
        if (opt.isEmpty()) return true;
        Zone zone = opt.get();
        if (hasBypass(victim, zone)) return true;

        // SPAWN zone: never allow mob damage
        if (zone.getType() == com.peropixel.sbzones.model.zone.ZoneType.SPAWN) return false;

        return zone.getFlagBool(ZoneFlag.MOB_DAMAGE);
    }

    // ------------------------------------------------------------------
    // PvE (player attacking mob)
    // ------------------------------------------------------------------

    public boolean canPvE(Player attacker, Location entityLoc) {
        Optional<Zone> opt = plugin.getZoneRegistry().getPrimaryZone(entityLoc);
        if (opt.isEmpty()) return true;
        Zone zone = opt.get();
        if (hasBypass(attacker, zone)) return true;
        if (!zone.getFlagBool(ZoneFlag.PVE)) {
            deny(attacker, zone, "&cYou cannot attack mobs in &f" + zone.getDisplayName() + "&c!");
            return false;
        }
        return true;
    }

    // ------------------------------------------------------------------
    // Container / interaction
    // ------------------------------------------------------------------

    public boolean canInteractContainer(Player player, Location loc) {
        Optional<Zone> opt = plugin.getZoneRegistry().getPrimaryZone(loc);
        if (opt.isEmpty()) return true;
        Zone zone = opt.get();
        if (hasBypass(player, zone)) return true;
        if (!zone.getFlagBool(ZoneFlag.CONTAINER_ACCESS)) { deny(player, zone); return false; }
        return true;
    }

    // ------------------------------------------------------------------
    // Fishing
    // ------------------------------------------------------------------

    public boolean canFish(Player player, Location loc) {
        Optional<Zone> opt = plugin.getZoneRegistry().getPrimaryZone(loc);
        if (opt.isEmpty()) return true;
        Zone zone = opt.get();
        if (hasBypass(player, zone)) return true;
        if (!zone.getFlagBool(ZoneFlag.FISHING)) {
            deny(player, zone, "&cFishing is not allowed in &f" + zone.getDisplayName() + "&c.");
            return false;
        }
        return true;
    }

    // ------------------------------------------------------------------
    // Environment (explosion, fire, fluid, pistons)
    // ------------------------------------------------------------------

    public boolean canExplode(Location loc) {
        Optional<Zone> opt = plugin.getZoneRegistry().getPrimaryZone(loc);
        return opt.isEmpty() || opt.get().getFlagBool(ZoneFlag.EXPLOSION);
    }

    public boolean canFireSpread(Location loc) {
        Optional<Zone> opt = plugin.getZoneRegistry().getPrimaryZone(loc);
        return opt.isEmpty() || opt.get().getFlagBool(ZoneFlag.FIRE_SPREAD);
    }

    public boolean canFluidFlow(Location loc) {
        Optional<Zone> opt = plugin.getZoneRegistry().getPrimaryZone(loc);
        return opt.isEmpty() || opt.get().getFlagBool(ZoneFlag.FLUID_FLOW);
    }

    public boolean canPiston(Location loc) {
        Optional<Zone> opt = plugin.getZoneRegistry().getPrimaryZone(loc);
        return opt.isEmpty() || opt.get().getFlagBool(ZoneFlag.PISTON);
    }

    public boolean canMobSpawn(Location loc) {
        Optional<Zone> opt = plugin.getZoneRegistry().getPrimaryZone(loc);
        return opt.isEmpty() || opt.get().getFlagBool(ZoneFlag.MOB_SPAWN);
    }

    // ------------------------------------------------------------------
    // Item drop
    // ------------------------------------------------------------------

    public boolean canDropItem(Player player, Location loc) {
        Optional<Zone> opt = plugin.getZoneRegistry().getPrimaryZone(loc);
        if (opt.isEmpty()) return true;
        Zone zone = opt.get();
        if (hasBypass(player, zone)) return true;
        return zone.getFlagBool(ZoneFlag.ITEM_DROP);
    }

    // ------------------------------------------------------------------
    // Access requirements (skill/collection)
    // ------------------------------------------------------------------

    private boolean meetsSkillReq(Player player, Zone zone) {
        String req = zone.getFlag(ZoneFlag.MIN_SKILL_LEVEL);
        if (req.isBlank()) return true;
        // Format: "MINING:5"
        try {
            String[] parts = req.split(":");
            if (parts.length < 2) return true;
            String skill = parts[0]; int level = Integer.parseInt(parts[1]);
            var sp = (com.peropixel.sbskills.SBSkills) Bukkit.getPluginManager().getPlugin("SB-Skills");
            if (sp == null) return true;
            return sp.getSkillManager().getProfile(player)
                .getLevel(com.peropixel.sbskills.model.SkillCategory.valueOf(skill)) >= level;
        } catch (Exception e) { return true; }
    }

    private boolean meetsCollectionReq(Player player, Zone zone) {
        String req = zone.getFlag(ZoneFlag.MIN_COLLECTION_TIER);
        if (req.isBlank()) return true;
        // Format: "MINING:2"
        try {
            String[] parts = req.split(":");
            if (parts.length < 2) return true;
            String cat = parts[0]; int tier = Integer.parseInt(parts[1]);
            var api = Bukkit.getServicesManager().load(com.peropixel.sbcollections.api.CollectionsAPI.class);
            if (api == null) return true;
            UUID pid = resolveProfileId(player);
            return api.getTier(pid, com.peropixel.sbcollections.model.CollectionCategory.valueOf(cat)) >= tier;
        } catch (Exception e) { return true; }
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    public boolean hasBypass(Player player, Zone zone) {
        return player.hasPermission("sbzones.bypass") || player.hasPermission(zone.getBypassPermission());
    }

    private void deny(Player player, Zone zone) {
        deny(player, zone, zone.getDenyMessage());
    }

    private void deny(Player player, Zone zone, String rawMessage) {
        String msg = translate(rawMessage.replace("{zone}", zone.getDisplayName())
            .replace("{type}", zone.getType().getDisplayName()));
        if (zone.useActionBar()) {
            player.spigot().sendMessage(ChatMessageType.ACTION_BAR, TextComponent.fromLegacyText(msg)[0]);
        } else {
            player.sendMessage(msg);
        }
    }

    private String translate(String s) {
        return net.md_5.bungee.api.ChatColor.translateAlternateColorCodes('&', s);
    }

    private UUID resolveProfileId(Player player) {
        try {
            var api = Bukkit.getServicesManager().load(com.peropixel.sbprofiles.api.ProfilesAPI.class);
            if (api != null) { UUID v = api.getActiveVirtualUuid(player.getUniqueId()); if (v != null) return v; }
        } catch (Exception ignored) {}
        return player.getUniqueId();
    }
}
