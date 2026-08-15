package com.videostreaming.dto;

import com.videostreaming.entity.Review;
import com.videostreaming.entity.ReviewStatus;
import java.time.LocalDateTime;

public class ReviewResponse {

    private final Integer reviewId;
    private final Integer profileId;
    private final String profileName;
    private final Integer videoId;
    private final Integer rating;
    private final String comment;
    private final ReviewStatus status;
    private final LocalDateTime createdAt;

    public ReviewResponse(Review review, String profileName) {
        this.reviewId = review.getReviewId();
        this.profileId = review.getProfileId();
        this.profileName = profileName;
        this.videoId = review.getVideoId();
        this.rating = review.getRating();
        this.comment = review.getComment();
        this.status = review.getStatus();
        this.createdAt = review.getCreatedAt();
    }

    public Integer getReviewId() { return reviewId; }
    public Integer getProfileId() { return profileId; }
    public String getProfileName() { return profileName; }
    public Integer getVideoId() { return videoId; }
    public Integer getRating() { return rating; }
    public String getComment() { return comment; }
    public ReviewStatus getStatus() { return status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
