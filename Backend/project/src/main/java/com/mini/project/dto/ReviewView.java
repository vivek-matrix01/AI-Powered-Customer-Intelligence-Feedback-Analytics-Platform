package com.mini.project.dto;

import com.mini.project.entity.Review;
import com.mini.project.entity.ReviewProcessingStatus;

public record ReviewView(Long id, Long productId, String reviewText, String sentiment,
                         String severity, String summary, String aiResponse,
                         ReviewProcessingStatus processingStatus, Long ticketId, String ticketCode) {
    public static ReviewView from(Review review) {
        var ticket = review.getTicket();
        var status = review.getProcessingStatus() == null
                ? ReviewProcessingStatus.COMPLETED : review.getProcessingStatus();
        return new ReviewView(review.getId(), review.getProductId(), review.getReviewText(),
                review.getSentiment(), review.getSeverity(), review.getSummary(), review.getAiResponse(),
                status, ticket == null ? null : ticket.getId(), ticket == null ? null : ticket.getCode());
    }
}
