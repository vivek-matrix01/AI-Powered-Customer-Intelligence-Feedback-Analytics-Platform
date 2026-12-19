package com.mini.project.service;

import com.mini.project.entity.Review;
import com.mini.project.dto.ReviewRequest;
import com.mini.project.entity.ReviewCategory;
import com.mini.project.entity.ReviewKeyword;
import com.mini.project.entity.User;
import com.mini.project.repository.ReviewCategoryRepository;
import com.mini.project.repository.ReviewKeywordRepository;
import com.mini.project.repository.ReviewRepository;
import com.mini.project.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class ReviewService {

    private final ReviewRepository         reviewRepository;
    private final ReviewCategoryRepository categoryRepository;
    private final ReviewKeywordRepository  keywordRepository;
    private final UserRepository           userRepository;
    private final RestTemplate             restTemplate;

    @Value("${ai.service.url:http://localhost:8000/analyze}")
    private String aiServiceUrl;

    private final ObjectMapper objectMapper = new ObjectMapper();

    public Review submitReview(ReviewRequest request) {

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) {
            throw new RuntimeException("User not authenticated");
        }
        Object principal = auth.getPrincipal();
        if (!(principal instanceof User user)) {
            throw new RuntimeException("Invalid user principal");
        }
        Review review = new Review();
        review.setUser(user);
        review.setProductId(request.productId());
        review.setReviewText(request.reviewText().trim());

        try {
            log.info("Sending review text to AI service at: {}", aiServiceUrl);
            Map<String, String> aiRequest = Map.of("review", review.getReviewText());
            String response = restTemplate.postForObject(aiServiceUrl, aiRequest, String.class);
            JsonNode json   = objectMapper.readTree(response);

            String rawSentiment = json.path("sentiment").asText("neutral").trim().toLowerCase();
            String sentiment;
            if (rawSentiment.contains("pos")) {
                sentiment = "positive";
            } else if (rawSentiment.contains("neg")) {
                sentiment = "negative";
            } else {
                sentiment = "neutral";
            }
            review.setSentiment(sentiment);

            String rawSeverity = json.path("severity").asText("low").trim().toLowerCase();
            String severity;
            if (rawSeverity.contains("high")) {
                severity = "high";
            } else if (rawSeverity.contains("med")) {
                severity = "medium";
            } else {
                severity = "low";
            }
            review.setSeverity(severity);

            review.setSummary  (json.path("summary").asText("Review processed successfully"));
            review.setAiResponse(json.path("ai_response").asText("Thank you for your feedback! Our support team has logged your review."));

            Review saved = reviewRepository.save(review);

            if (json.has("categories")) {
                for (JsonNode cat : json.get("categories")) {
                    categoryRepository.save(new ReviewCategory(null, saved, cat.asText()));
                }
            }

            if (json.has("keywords")) {
                for (JsonNode kw : json.get("keywords")) {
                    keywordRepository.save(new ReviewKeyword(null, saved, kw.asText()));
                }
            }

            log.info("✓ Review id={} successfully enriched by AI with sentiment={}", saved.getId(), saved.getSentiment());
            return saved;

        } catch (Exception e) {
            log.error("AI service call failed or timed out ({}): {}. Falling back to default response.", aiServiceUrl, e.getMessage());

            review.setSentiment("neutral");
            review.setSeverity("low");
            review.setSummary("AI service unavailable: review logged");
            review.setAiResponse("Thank you for your feedback! (Note: AI service is currently reconnecting).");

            return reviewRepository.save(review);
        }
    }

    public List<Review> getReviewsByUser(Long userId) {
        return reviewRepository.findByUserId(userId);
    }
}
