package com.peropixel.sbislands.manager;

import com.peropixel.sbcore.api.IslandData;
import com.peropixel.sbislands.SBIslands;
import com.peropixel.sbislands.model.IslandProfile;
import com.peropixel.sbislands.model.IslandReview;
import com.peropixel.sbislands.util.Lang;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.UUID;

/**
 * Manages player reviews for islands: write, update, delete, like/unlike,
 * and admin moderation.
 */
public class ReviewManager {

    private final SBIslands plugin;
    private final IslandManager islandManager;

    public ReviewManager(SBIslands plugin, IslandManager islandManager) {
        this.plugin = plugin;
        this.islandManager = islandManager;
    }

    // ------------------------------------------------------------------
    // Write / update
    // ------------------------------------------------------------------

    /**
     * Lets a player post (or replace) a review on another player's island.
     * The reviewer must have visited the island (i.e. not be the owner and
     * not already be a member — or just be any other player on a public island).
     *
     * @param reviewer the player writing the review
     * @param ownerUuid owner of the island being reviewed
     * @param rating 1–5 stars
     * @param text review body text
     * @return true if the review was saved
     */
    public boolean writeReview(Player reviewer, UUID ownerUuid, int rating, String text) {
        if (reviewer.getUniqueId().equals(ownerUuid)) {
            reviewer.sendMessage(Lang.CANNOT_REVIEW_OWN);
            return false;
        }

        IslandData island = islandManager.getIslandDataForPlayer(ownerUuid);
        if (island == null) {
            reviewer.sendMessage(Lang.ISLAND_NOT_FOUND);
            return false;
        }

        if (text == null || text.isBlank() || text.length() > 200) {
            reviewer.sendMessage(Lang.REVIEW_TEXT_INVALID);
            return false;
        }

        if (rating < 1 || rating > 5) {
            reviewer.sendMessage(Lang.REVIEW_RATING_INVALID);
            return false;
        }

        IslandProfile profile = IslandProfile.from(island);
        String reviewId = UUID.randomUUID().toString();
        IslandReview review = new IslandReview(reviewId, reviewer.getUniqueId(),
                reviewer.getName(), rating, text);

        profile.addReview(review); // replaces existing review by same player
        profile.save(island);
        islandManager.saveIsland(island);

        reviewer.sendMessage(Lang.REVIEW_POSTED
                .replace("{stars}", starsDisplay(rating)));
        return true;
    }

    // ------------------------------------------------------------------
    // Like
    // ------------------------------------------------------------------

    public boolean likeReview(Player player, UUID ownerUuid, String reviewId) {
        IslandData island = islandManager.getIslandDataForPlayer(ownerUuid);
        if (island == null) { player.sendMessage(Lang.ISLAND_NOT_FOUND); return false; }

        IslandProfile profile = IslandProfile.from(island);
        IslandReview review = profile.getReview(reviewId);
        if (review == null) { player.sendMessage(Lang.REVIEW_NOT_FOUND); return false; }

        if (review.getLikes().contains(player.getUniqueId())) {
            review.removeLike(player.getUniqueId());
            player.sendMessage(Lang.REVIEW_UNLIKED);
        } else {
            review.addLike(player.getUniqueId());
            player.sendMessage(Lang.REVIEW_LIKED);
        }

        profile.save(island);
        islandManager.saveIsland(island);
        return true;
    }

    // ------------------------------------------------------------------
    // Listing
    // ------------------------------------------------------------------

    public List<IslandReview> getReviews(UUID ownerUuid) {
        IslandData island = islandManager.getIslandDataForPlayer(ownerUuid);
        if (island == null) return List.of();
        return IslandProfile.from(island).getReviews();
    }

    // ------------------------------------------------------------------
    // Moderation
    // ------------------------------------------------------------------

    public boolean removeReview(UUID ownerUuid, String reviewId) {
        IslandData island = islandManager.getIslandDataForPlayer(ownerUuid);
        if (island == null) return false;
        IslandProfile profile = IslandProfile.from(island);
        if (!profile.removeReview(reviewId)) return false;
        profile.save(island);
        islandManager.saveIsland(island);
        return true;
    }

    public boolean clearReviews(UUID ownerUuid) {
        IslandData island = islandManager.getIslandDataForPlayer(ownerUuid);
        if (island == null) return false;
        IslandProfile profile = IslandProfile.from(island);
        profile.clearReviews();
        profile.save(island);
        islandManager.saveIsland(island);
        return true;
    }

    // ------------------------------------------------------------------
    // Helper
    // ------------------------------------------------------------------

    private String starsDisplay(int rating) {
        return "★".repeat(rating) + "☆".repeat(5 - rating);
    }
}
