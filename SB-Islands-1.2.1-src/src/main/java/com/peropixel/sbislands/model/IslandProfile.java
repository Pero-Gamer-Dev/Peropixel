package com.peropixel.sbislands.model;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.annotations.SerializedName;
import com.peropixel.sbcore.api.IslandData;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The rich SB-Islands data model for one island. Everything not covered by
 * {@link IslandData}'s core fields (level, size, members, extraData) lives
 * here: island type, trait, skill XP, build counts, warp, settings,
 * reviews, and XP.
 *
 * <p>This object is serialized to JSON and stored in
 * {@link IslandData#getExtraData()} / {@link IslandData#setExtraData(String)}.
 * Call {@link #save(IslandData)} to push changes back, or
 * {@link #from(IslandData)} to read the current snapshot.</p>
 *
 * <h2>Thread-safety</h2>
 * {@code IslandProfile} is NOT thread-safe. Treat it like any other Paper
 * API object — read/write on the main server thread only, or under external
 * synchronization.
 */
public class IslandProfile {

    // -----------------------------------------------------------------
    // Serialized with Gson - field names match JSON keys
    // -----------------------------------------------------------------

    @SerializedName("type")
    private IslandType type = IslandType.NORMAL;

    @SerializedName("trait")
    private IslandTrait trait;

    @SerializedName("isPublic")
    private boolean isPublic = false;

    @SerializedName("featured")
    private boolean featured = false;

    @SerializedName("totalXp")
    private int totalXp = 0;

    @SerializedName("skillXp")
    private Map<String, Integer> skillXp = new HashMap<>();

    @SerializedName("memberRoles")
    private Map<String, String> memberRoles = new HashMap<>();  // uuid → role name

    @SerializedName("warpX")
    private double warpX;
    @SerializedName("warpY")
    private double warpY;
    @SerializedName("warpZ")
    private double warpZ;
    @SerializedName("warpWorld")
    private String warpWorld;
    @SerializedName("warpSet")
    private boolean warpSet = false;

    @SerializedName("blockCount")
    private int blockCount = 0;
    @SerializedName("entityCount")
    private int entityCount = 0;
    @SerializedName("hopperCount")
    private int hopperCount = 0;
    @SerializedName("generatorCount")
    private int generatorCount = 0;
    @SerializedName("storageCount")
    private int storageCount = 0;

    @SerializedName("reviews")
    private List<IslandReview> reviews = new ArrayList<>();

    @SerializedName("rerollTokens")
    private int rerollTokens = 0;

    @SerializedName("pendingInvites")
    private List<String> pendingInvites = new ArrayList<>(); // UUIDs as strings

    // -----------------------------------------------------------------
    // Gson instance used for serialization
    // -----------------------------------------------------------------
    private static final Gson GSON = new GsonBuilder()
            .disableHtmlEscaping()
            .enableComplexMapKeySerialization()
            .create();

    // -----------------------------------------------------------------
    // Factory methods
    // -----------------------------------------------------------------

    /** Reads the {@link IslandProfile} stored in {@code island.extraData}. */
    public static IslandProfile from(IslandData island) {
        String json = island.getExtraData();
        if (json == null || json.isBlank() || json.equals("{}")) {
            return new IslandProfile();
        }
        try {
            IslandProfile p = GSON.fromJson(json, IslandProfile.class);
            if (p == null) {
                return new IslandProfile();
            }
            if (p.skillXp == null) p.skillXp = new HashMap<>();
            if (p.memberRoles == null) p.memberRoles = new HashMap<>();
            if (p.reviews == null) p.reviews = new ArrayList<>();
            if (p.pendingInvites == null) p.pendingInvites = new ArrayList<>();
            return p;
        } catch (Exception ex) {
            return new IslandProfile();
        }
    }

    /** Serializes this profile and writes it to {@code island.extraData}. */
    public void save(IslandData island) {
        island.setExtraData(GSON.toJson(this));
    }

    // -----------------------------------------------------------------
    // Type & trait
    // -----------------------------------------------------------------

    public IslandType getType() {
        return type != null ? type : IslandType.NORMAL;
    }

    public void setType(IslandType type) {
        this.type = type;
    }

    public IslandTrait getTrait() {
        return trait;
    }

    public void setTrait(IslandTrait trait) {
        this.trait = trait;
    }

    // -----------------------------------------------------------------
    // Settings
    // -----------------------------------------------------------------

    public boolean isPublic() {
        return isPublic;
    }

    public void setPublic(boolean pub) {
        this.isPublic = pub;
    }

    public boolean isFeatured() {
        return featured;
    }

    public void setFeatured(boolean featured) {
        this.featured = featured;
    }

    // -----------------------------------------------------------------
    // XP & level
    // -----------------------------------------------------------------

    public int getTotalXp() {
        return totalXp;
    }

    public void addTotalXp(int amount) {
        this.totalXp = Math.max(0, this.totalXp + amount);
    }

    /** Island level is derived from total XP using the same curve as skills. */
    public int getIslandLevel() {
        // island level curve: level N requires 100*N^2 XP
        return Math.min(50, (int) Math.sqrt(totalXp / 100.0));
    }

    public int getXpForNextLevel() {
        int level = getIslandLevel();
        if (level >= 50) return -1;
        return 100 * (level + 1) * (level + 1);
    }

    // -----------------------------------------------------------------
    // Skill XP
    // -----------------------------------------------------------------

    public int getSkillXp(SkillType skill) {
        return skillXp.getOrDefault(skill.name(), 0);
    }

    public void addSkillXp(SkillType skill, int amount) {
        int current = getSkillXp(skill);
        skillXp.put(skill.name(), Math.max(0, current + amount));
    }

    public int getSkillLevel(SkillType skill) {
        return SkillType.levelForXp(getSkillXp(skill));
    }

    public Map<SkillType, Integer> getAllSkillLevels() {
        Map<SkillType, Integer> map = new EnumMap<>(SkillType.class);
        for (SkillType s : SkillType.values()) {
            map.put(s, getSkillLevel(s));
        }
        return map;
    }

    // -----------------------------------------------------------------
    // Member roles
    // -----------------------------------------------------------------

    public IslandRole getMemberRole(UUID uuid) {
        String roleName = memberRoles.get(uuid.toString());
        if (roleName == null) return null;
        try {
            return IslandRole.valueOf(roleName);
        } catch (IllegalArgumentException ex) {
            return IslandRole.MEMBER;
        }
    }

    public void setMemberRole(UUID uuid, IslandRole role) {
        if (role == null) {
            memberRoles.remove(uuid.toString());
        } else {
            memberRoles.put(uuid.toString(), role.name());
        }
    }

    public void removeMemberRole(UUID uuid) {
        memberRoles.remove(uuid.toString());
    }

    // -----------------------------------------------------------------
    // Warp
    // -----------------------------------------------------------------

    public boolean isWarpSet() {
        return warpSet;
    }

    public void setWarp(double x, double y, double z, String worldName) {
        this.warpX = x;
        this.warpY = y;
        this.warpZ = z;
        this.warpWorld = worldName;
        this.warpSet = true;
    }

    public double getWarpX() { return warpX; }
    public double getWarpY() { return warpY; }
    public double getWarpZ() { return warpZ; }
    public String getWarpWorld() { return warpWorld; }

    // -----------------------------------------------------------------
    // Build counters
    // -----------------------------------------------------------------

    public int getBlockCount() { return blockCount; }
    public void setBlockCount(int n) { this.blockCount = Math.max(0, n); }
    public void adjustBlockCount(int delta) { this.blockCount = Math.max(0, blockCount + delta); }

    public int getEntityCount() { return entityCount; }
    public void setEntityCount(int n) { this.entityCount = Math.max(0, n); }
    public void adjustEntityCount(int delta) { this.entityCount = Math.max(0, entityCount + delta); }

    public int getHopperCount() { return hopperCount; }
    public void setHopperCount(int n) { this.hopperCount = Math.max(0, n); }
    public void adjustHopperCount(int delta) { this.hopperCount = Math.max(0, hopperCount + delta); }

    public int getGeneratorCount() { return generatorCount; }
    public void setGeneratorCount(int n) { this.generatorCount = Math.max(0, n); }
    public void adjustGeneratorCount(int delta) { this.generatorCount = Math.max(0, generatorCount + delta); }

    public int getStorageCount() { return storageCount; }
    public void setStorageCount(int n) { this.storageCount = Math.max(0, n); }
    public void adjustStorageCount(int delta) { this.storageCount = Math.max(0, storageCount + delta); }

    // -----------------------------------------------------------------
    // Reviews
    // -----------------------------------------------------------------

    public List<IslandReview> getReviews() {
        return reviews;
    }

    public void addReview(IslandReview review) {
        reviews.removeIf(r -> r.getReviewerUuid().equals(review.getReviewerUuid()));
        reviews.add(review);
    }

    public boolean removeReview(String reviewId) {
        return reviews.removeIf(r -> r.getReviewId().equals(reviewId));
    }

    public void clearReviews() {
        reviews.clear();
    }

    public IslandReview getReview(String reviewId) {
        return reviews.stream()
                .filter(r -> r.getReviewId().equals(reviewId))
                .findFirst()
                .orElse(null);
    }

    public double getAverageRating() {
        if (reviews.isEmpty()) return 0.0;
        return reviews.stream().mapToInt(IslandReview::getRating).average().orElse(0.0);
    }

    // -----------------------------------------------------------------
    // Reroll tokens
    // -----------------------------------------------------------------

    public int getRerollTokens() { return rerollTokens; }
    public void addRerollTokens(int n) { this.rerollTokens = Math.max(0, rerollTokens + n); }

    public boolean spendRerollToken() {
        if (rerollTokens <= 0) return false;
        rerollTokens--;
        return true;
    }

    // -----------------------------------------------------------------
    // Pending invites
    // -----------------------------------------------------------------

    public List<UUID> getPendingInvites() {
        List<UUID> out = new ArrayList<>();
        for (String s : pendingInvites) {
            try {
                out.add(UUID.fromString(s));
            } catch (IllegalArgumentException ignored) {}
        }
        return out;
    }

    public void addPendingInvite(UUID uuid) {
        String key = uuid.toString();
        if (!pendingInvites.contains(key)) {
            pendingInvites.add(key);
        }
    }

    public void removePendingInvite(UUID uuid) {
        pendingInvites.remove(uuid.toString());
    }
}
