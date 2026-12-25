package com.mini.project.service;

import com.mini.project.entity.*;
import com.mini.project.repository.ReviewRepository;
import com.mini.project.repository.ReviewCategoryRepository;
import com.mini.project.repository.ReviewKeywordRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class DemoSeedService {
    private final ReviewRepository reviews;
    private final ReviewCategoryRepository categories;
    private final ReviewKeywordRepository keywords;
    private final TicketService tickets;

    public void seed(User demo) {
        sample(demo, "The headphones sound great and arrived early.", "positive", "low", null);
        sample(demo, "The battery life is excellent.", "positive", "low", null);
        Review complaint = sample(demo, "The headphones arrived two days late.", "negative", "medium", "delivery");
        tickets.createForReview(complaint, new ComplaintRules.Decision(SupportTicket.Priority.P2, false,
                "Sample demo delivery complaint requires follow-up.", "medium"));
        complaint.setAiResponse("Demo sample: delivery complaint routed to support.");
    }

    private Review sample(User demo, String text, String sentiment, String severity, String category) {
        Review review = new Review();
        review.setUser(demo);
        review.setProductId(101L);
        review.setReviewText(text);
        review.setSentiment(sentiment);
        review.setSeverity(severity);
        review.setSummary("Sample demo feedback");
        review.setAiResponse("Demo sample feedback recorded.");
        review.setProcessingStatus(ReviewProcessingStatus.COMPLETED);
        review.setProcessingAttempts(0);
        reviews.save(review);
        if (category != null) {
            categories.save(new ReviewCategory(null, review, category));
            keywords.save(new ReviewKeyword(null, review, category));
        }
        return review;
    }
}
