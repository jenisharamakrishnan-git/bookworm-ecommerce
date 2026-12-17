package com.bookworm.dto;

import java.time.Instant;
import java.util.UUID;

import com.bookworm.entity.Review;

public record ReviewResponse(UUID id, String reviewerName, int rating, String title, String comment,
                             Instant createdAt) {

    public static ReviewResponse from(Review review) {
        return new ReviewResponse(review.getId(), review.getReviewerName(), review.getRating(),
                review.getTitle(), review.getComment(), review.getCreatedAt());
    }
}
