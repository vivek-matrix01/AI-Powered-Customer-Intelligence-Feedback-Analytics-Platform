package com.mini.project.service;

import com.mini.project.dto.ReviewRequest;
import com.mini.project.dto.ReviewView;
import com.mini.project.entity.Review;
import com.mini.project.entity.ReviewProcessingStatus;
import com.mini.project.entity.User;
import com.mini.project.repository.ReviewRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ReviewService {
    private final ReviewRepository reviews;

    @Transactional
    public ReviewView submitReview(ReviewRequest request, User actor) {
        Review review = new Review();
        review.setUser(actor);
        review.setProductId(request.productId());
        review.setReviewText(request.reviewText().trim());
        review.setSentiment("pending");
        review.setSeverity("pending");
        review.setProcessingStatus(ReviewProcessingStatus.PENDING);
        review.setProcessingAttempts(0);
        review.setNextAttemptAt(Instant.now());
        review.setAiResponse("Feedback received. Checking complaint features.");
        return ReviewView.from(reviews.save(review));
    }

    @Transactional(readOnly = true)
    public List<ReviewView> getReviewsByUser(Long userId) {
        return reviews.findByUserId(userId).stream()
                .sorted(Comparator.comparing(Review::getId))
                .map(ReviewView::from).toList();
    }

    @Transactional(readOnly = true)
    public ReviewView getReview(Long id, Long userId) {
        return reviews.findByIdAndUserId(id, userId).map(ReviewView::from)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Review not found"));
    }
}
