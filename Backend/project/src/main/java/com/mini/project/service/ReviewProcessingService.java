package com.mini.project.service;

import com.mini.project.entity.*;
import com.mini.project.repository.ReviewCategoryRepository;
import com.mini.project.repository.ReviewKeywordRepository;
import com.mini.project.repository.ReviewRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ReviewProcessingService {

    public record Job(Long id, String text, int attempt) { }
    private static final int MAX_ATTEMPTS = 3;
    private final ReviewRepository reviews;
    private final ReviewCategoryRepository categories;
    private final ReviewKeywordRepository keywords;
    private final TicketService tickets;
    private final ComplaintRules rules;

    @Transactional
    public Job claimNext() {
        Instant now = Instant.now();
        var candidates = reviews.findReadyJobs(
                List.of(ReviewProcessingStatus.PENDING, ReviewProcessingStatus.PROCESSING),
                now, PageRequest.of(0, 5));
        for (Long id : candidates) {
            Review review = reviews.lockById(id).orElse(null);
            if (review == null || review.getNextAttemptAt() == null || review.getNextAttemptAt().isAfter(now)
                    || (review.getProcessingStatus() != ReviewProcessingStatus.PENDING
                    && review.getProcessingStatus() != ReviewProcessingStatus.PROCESSING)) continue;
            int attempts = review.getProcessingAttempts() == null ? 0 : review.getProcessingAttempts();
            if (attempts >= MAX_ATTEMPTS) {
                finish(review, null, rules.manual(review.getReviewText(), "Analysis could not be completed after retries."),
                        ReviewProcessingStatus.FAILED);
                continue;
            }
            review.setProcessingStatus(ReviewProcessingStatus.PROCESSING);
            review.setProcessingAttempts(attempts + 1);
            review.setNextAttemptAt(now.plusSeconds(120));
            return new Job(review.getId(), review.getReviewText(), attempts + 1);
        }
        return null;
    }

    @Transactional
    public void complete(Job job, ComplaintRules.Analysis analysis, ComplaintRules.Decision decision) {
        Review review = currentJob(job);
        if (review == null) return;
        finish(review, analysis, decision, decision.manualReview()
                ? ReviewProcessingStatus.MANUAL_REVIEW : ReviewProcessingStatus.COMPLETED);
    }

    @Transactional
    public void retry(Job job) {
        Review review = currentJob(job);
        if (review == null) return;
        if (job.attempt() < MAX_ATTEMPTS) {
            review.setProcessingStatus(ReviewProcessingStatus.PENDING);
            review.setNextAttemptAt(Instant.now().plusSeconds(5L * job.attempt()));
            return;
        }
        finish(review, null, rules.manual(job.text(), "AI analysis could not be validated; human review required."),
                ReviewProcessingStatus.FAILED);
    }

    private Review currentJob(Job job) {
        Review review = reviews.lockById(job.id()).orElse(null);
        if (review == null || review.getProcessingStatus() != ReviewProcessingStatus.PROCESSING
                || !Integer.valueOf(job.attempt()).equals(review.getProcessingAttempts())) return null;
        return review;
    }

    private void finish(Review review, ComplaintRules.Analysis analysis, ComplaintRules.Decision decision,
                        ReviewProcessingStatus status) {
        review.setProcessingStatus(status);
        review.setNextAttemptAt(null);
        review.setSentiment(analysis == null ? "unknown" : analysis.sentiment());
        review.setSeverity(decision.severity());
        review.setSummary(decision.reason());
        if (analysis != null) {
            review.setAnalysisFeatures(analysis.json());
            for (String category : analysis.categories()) {
                categories.save(new ReviewCategory(null, review, category));
                keywords.save(new ReviewKeyword(null, review, category.replace('_', ' ')));
            }
        }
        tickets.createForReview(review, decision);
        String message = review.getTicket() == null
                ? "Thank you for your feedback. Your review has been recorded."
                : "Your complaint has been routed to support as ticket " + review.getTicket().getCode()
                    + " (" + decision.priority() + "). Track it in the Tickets tab.";
        review.setAiResponse(message);
    }
}
