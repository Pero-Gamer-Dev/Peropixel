package com.peropixel.sbislands.model;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * A review written by a player for an island they visited.
 *
 * <p>Reviews are stored in the island's {@code island_data} JSON blob by
 * {@code IslandProfile}, under a map keyed by {@code reviewId}. Only one
 * review per reviewer UUID is allowed per island — a second review
 * replaces the first.</p>
 */
public class IslandReview {

    private final String reviewId;    // UUID-string of the review itself
    private final UUID reviewerUuid;
    private final String reviewerName; // cached at write time
    private int rating;               // 1-5 stars
    private String text;
    private final long createdAt;
    private final Set<UUID> likes;   // players who liked this review

    public IslandReview(String reviewId, UUID reviewerUuid, String reviewerName,
                        int rating, String text) {
        this.reviewId = reviewId;
        this.reviewerUuid = reviewerUuid;
        this.reviewerName = reviewerName;
        this.rating = Math.max(1, Math.min(5, rating));
        this.text = text;
        this.createdAt = System.currentTimeMillis();
        this.likes = new HashSet<>();
    }

    public String getReviewId() {
        return reviewId;
    }

    public UUID getReviewerUuid() {
        return reviewerUuid;
    }

    public String getReviewerName() {
        return reviewerName;
    }

    public int getRating() {
        return rating;
    }

    public void setRating(int rating) {
        this.rating = Math.max(1, Math.min(5, rating));
    }

    public String getText() {
        return text;
    }

    public void setText(String text) {
        this.text = text;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public Set<UUID> getLikes() {
        return likes;
    }

    public void addLike(UUID uuid) {
        likes.add(uuid);
    }

    public void removeLike(UUID uuid) {
        likes.remove(uuid);
    }

    public int getLikeCount() {
        return likes.size();
    }
}
